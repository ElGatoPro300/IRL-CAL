use std::env;
use std::fs;
use std::io::Write;
use std::path::{Path, PathBuf};
use std::process::{Command, Stdio};

use anyhow::{bail, Context, Result};
use serde_json::{json, Value};
use walkdir::WalkDir;
use zip::write::SimpleFileOptions;
use zip::{CompressionMethod, ZipWriter};

fn normalize_slashes(p: &Path) -> String {
    let s = p.to_string_lossy();
    s.strip_prefix(r"\\?\").unwrap_or(&s).replace('\\', "/")
}

fn find_bin(name: &str) -> PathBuf {
    let exe = if cfg!(windows) {
        format!("{name}.exe")
    } else {
        name.to_string()
    };
    if let Ok(java_home) = env::var("JAVA_HOME") {
        let candidate = PathBuf::from(java_home).join("bin").join(&exe);
        if candidate.exists() {
            return candidate;
        }
    }
    PathBuf::from(exe)
}

fn target_version(root: &Path, requested: Option<&str>) -> Result<String> {
    if let Some(mc) = requested {
        return Ok(mc.to_string());
    }
    let props = fs::read_to_string(root.join("gradle.properties"))?;
    props
        .lines()
        .find_map(|l| {
            l.strip_prefix("minecraft_version=")
                .map(|v| v.trim().to_string())
        })
        .context("Missing minecraft_version in gradle.properties")
}

fn copy_dir_recursive(src: &Path, dst: &Path) -> Result<()> {
    fs::create_dir_all(dst)?;
    for entry in WalkDir::new(src).into_iter().filter_map(|e| e.ok()) {
        let rel = entry.path().strip_prefix(src)?;
        let target = dst.join(rel);
        if entry.file_type().is_dir() {
            fs::create_dir_all(&target)?;
        } else {
            if let Some(parent) = target.parent() {
                fs::create_dir_all(parent)?;
            }
            fs::copy(entry.path(), &target)?;
        }
    }
    Ok(())
}

fn adapt_fixture(root: &Path, mc: &str, source: &Path, output: &Path) -> Result<PathBuf> {
    let fname = source
        .file_name()
        .and_then(|n| n.to_str())
        .unwrap_or("");

    if mc.starts_with("26.") {
        let generated = root
            .join("build/source-bridge/official/fixtures")
            .join(fname);
        let mut text = fs::read_to_string(&generated)?
            .replace(".afterRender(", ".afterExtract(")
            .replace("GuiGraphics", "GuiGraphicsExtractor");
        if fname == "SoftTransparencyClientCheck.java" {
            text = text
                .replace(
                    r#"getDeclaredMethod("iris$setupState", com.mojang.blaze3d.textures.GpuTextureView.class)"#,
                    r#"getDeclaredMethod("iris$setupState", java.util.HashMap.class, com.mojang.blaze3d.textures.GpuTextureView.class)"#,
                )
                .replace(
                    "apply.invoke(entity, (Object) null)",
                    "apply.invoke(entity, new java.util.HashMap<>(), null)",
                );
        }
        if matches!(mc, "26.2" | "26.3") {
            if fname == "CasterDepthClientCheck.java" {
                text = text.replace(
                    "                check();",
                    r#"                int previousClip = org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL45.GL_CLIP_DEPTH_MODE);
                double previousClear = org.lwjgl.opengl.GL11.glGetDouble(org.lwjgl.opengl.GL11.GL_DEPTH_CLEAR_VALUE);
                org.lwjgl.opengl.GL45.glClipControl(org.lwjgl.opengl.GL45.GL_LOWER_LEFT, org.lwjgl.opengl.GL45.GL_ZERO_TO_ONE);
                org.lwjgl.opengl.GL11.glClearDepth(0D);
                try
                {
                    check();
                }
                finally
                {
                    org.lwjgl.opengl.GL45.glClipControl(org.lwjgl.opengl.GL45.GL_LOWER_LEFT, previousClip);
                    org.lwjgl.opengl.GL11.glClearDepth(previousClear);
                }"#,
                );
            }
            text = text
                .replace("._disableBlend()", "._disableBlend(0)")
                .replace("._enableBlend()", "._enableBlend(0)")
                .replace("client.getOverlay()", "client.gui.overlay()")
                .replace(
                    "client.getMainRenderTarget()",
                    "client.gameRenderer.mainRenderTarget()",
                );
        }
        if mc == "26.3" {
            text = text
                .replace(
                    r#"getDeclaredMethod("iris$setupState", java.util.HashMap.class, com.mojang.blaze3d.textures.GpuTextureView.class)"#,
                    r#"getDeclaredMethod("iris$setupState", java.util.List.class)"#,
                )
                .replace(
                    "apply.invoke(entity, new java.util.HashMap<>(), null)",
                    "apply.invoke(entity, java.util.List.of())",
                )
                .replace(
                    "com.mojang.blaze3d.opengl.",
                    "com.mojang.renderpearl.backend.opengl.",
                )
                .replace(
                    "com.mojang.blaze3d.textures.GpuTextureView",
                    "com.mojang.renderpearl.api.textures.GpuTextureView",
                );
        }
        let adapted = output.join(fname);
        fs::write(&adapted, text)?;
        return Ok(adapted);
    }

    if !matches!(mc, "1.21.4" | "1.21.11") {
        return Ok(source.to_path_buf());
    }

    let mut text = fs::read_to_string(source)?;
    if mc == "1.21.4" {
        for (old, new) in [
            ("VertexSorter", "ProjectionType"),
            ("getVertexSorting()", "getProjectionType()"),
            ("ProjectionType.BY_Z", "ProjectionType.ORTHOGRAPHIC"),
            ("target.clear(false)", "target.clear()"),
            (
                "new SimpleFramebuffer(width, height, true, false)",
                "new SimpleFramebuffer(width, height, true)",
            ),
        ] {
            text = text.replace(old, new);
        }
    } else if fname == "ReplayFilmContextClientCheck.java" {
        text = text
            .replace(
                "import net.minecraft.client.gl.SimpleFramebuffer;",
                "import mchorse.bbs_mod.graphics.Framebuffer;\nimport mchorse.bbs_mod.graphics.texture.Texture;\nimport mchorse.bbs_mod.client.render.FormRenderCommands;\nimport mchorse.bbs_mod.client.hud.HudRenderScope;",
            )
            .replace("import com.mojang.blaze3d.systems.VertexSorter;", "")
            .replace("SimpleFramebuffer", "Framebuffer");

        if let Some(start) = text.find("        draw.draw();") {
            if let Some(rel_end) = text[start..].find("    private static void panels") {
                let end = start + rel_end;
                let replacement = r#"        FormRenderCommands.get().getHudGui().render(target, menu.width, menu.height, batcher ->
        {
            UIRenderingContext rendering = new UIRenderingContext(batcher.getContext());
            rendering.batcher = batcher;
            menu.context.setup(rendering);
            menu.renderMenu(rendering, -100, -100);
            rendering.executeRunnables();
        });
    }

"#;
                text.replace_range(start..end, replacement);
            }
        }
        if let Some(start) = text.find("        Matrix4f projection =") {
            if let Some(rel_end) = text[start..].find("    @Override") {
                let end = start + rel_end;
                let replacement = r#"        Framebuffer target = new Framebuffer().deleteTextures();
        Texture texture = new Texture();
        texture.setSize(width, height);
        target.attach(texture, org.lwjgl.opengl.GL30.GL_COLOR_ATTACHMENT0);
        UIBaseMenu menu = new UIBaseMenu() {};
        menu.context.setup(new UIRenderingContext(draw));
        menu.resize(width, height);
        try (HudRenderScope state = new HudRenderScope())
        {
            panels(menu, draw, target);
            contexts(menu, draw, target);
        }
        finally
        {
            target.delete();
            Framebuffer.bindMinecraft(client.getFramebuffer());
        }
    }

"#;
                text.replace_range(start..end, replacement);
            }
        }
    } else if fname == "SoftTransparencyClientCheck.java" {
        text = text
            .replace(
                "draw.draw();",
                "new mchorse.bbs_mod.ui.framework.elements.utils.Batcher2D(draw).flush();",
            )
            .replace(
                "GL30.glBindFramebuffer(",
                "com.mojang.blaze3d.opengl.GlStateManager._glBindFramebuffer(",
            )
            .replace(
                "try (RenderPassState saved = new RenderPassState())",
                "try (RenderPassState saved = new RenderPassState(); mchorse.bbs_mod.graphics.PixelReadScope read = new mchorse.bbs_mod.graphics.PixelReadScope())",
            )
            .replace(
                "RenderSystem.disableBlend()",
                "com.mojang.blaze3d.opengl.GlStateManager._disableBlend()",
            )
            .replace(
                r#"ExtendedShader.class.getDeclaredMethod(System.getProperty("irlite.platform.shaderBlendMethod", "applyBlendModes"))"#,
                r#"ExtendedShader.class.getDeclaredMethod("iris$setupState", com.mojang.blaze3d.textures.GpuTextureView.class)"#,
            )
            .replace(
                "apply.invoke(entity)",
                "apply.invoke(entity, (Object) null)",
            )
            .replace(
                r#"if (apply.getName().equals("bind"))"#,
                r#"if (apply.getName().equals("iris$setupState"))"#,
            )
            .replace(
                r#"getMethod("unbind")"#,
                r#"getMethod("iris$clearState")"#,
            );
    }

    let adapted = output.join(fname);
    fs::write(&adapted, text)?;
    Ok(adapted)
}

fn run_client_check(
    root: &Path,
    mc_opt: Option<&str>,
    name: &str,
    source_rel: &str,
    entrypoint: &str,
    marker: &str,
    shaderpack: Option<&Path>,
    extra_sources: &[PathBuf],
) -> Result<u8> {
    let mc = target_version(root, mc_opt)?;
    let build = root.join("build/targets").join(&mc);
    let output = build.join(format!("{name}-check"));
    fs::create_dir_all(&output)?;
    let run_dir = build.join(format!("{name}-run"));

    let mut options: Vec<String> = Vec::new();
    if let Some(pack) = shaderpack {
        let source_pack = pack.canonicalize()?;
        let pack_name = if source_pack.is_file() {
            "compatibility-pack.zip"
        } else {
            "compatibility-pack"
        };
        let dest = run_dir.join("shaderpacks").join(pack_name);
        if let Some(parent) = dest.parent() {
            fs::create_dir_all(parent)?;
        }
        if source_pack.is_dir() {
            copy_dir_recursive(&source_pack, &dest)?;
        } else {
            fs::copy(&source_pack, &dest)?;
        }
        options.push(format!("-Dirlite.softCheck.shaderpack={pack_name}"));
    }

    let gradlew = root.join(if cfg!(windows) {
        "gradlew.bat"
    } else {
        "gradlew"
    });
    let cache_dir = root.join(".gradle/targets").join(&mc);
    let base_args = vec![
        format!("-Pmc={mc}"),
        "--project-cache-dir".to_string(),
        cache_dir.to_string_lossy().to_string(),
        "--console=plain".to_string(),
    ];

    let status = Command::new(&gradlew)
        .args(&base_args)
        .args([
            "build",
            "profileTestClasspath",
            "-I",
            "tools/addon/profiles/classpath.init.gradle",
        ])
        .current_dir(root)
        .status()?;
    if !status.success() {
        return Ok(1);
    }

    let classpath = fs::read_to_string(build.join("profiles-bbs-test/classpath.txt"))?;
    let targets: Value = serde_json::from_str(&fs::read_to_string(
        root.join("gradle/minecraft-targets.json"),
    )?)?;
    let java_ver = targets[&mc]["java"]
        .as_u64()
        .context("Missing java version in minecraft-targets.json")?;
    let adapted_source = adapt_fixture(root, &mc, &root.join(source_rel), &output)?;

    let mut values = vec![
        "--release".to_string(),
        java_ver.to_string(),
        "-encoding".to_string(),
        "UTF-8".to_string(),
        "-proc:none".to_string(),
        "-cp".to_string(),
        classpath,
        "-d".to_string(),
        output.to_string_lossy().to_string(),
        adapted_source.to_string_lossy().to_string(),
    ];
    for extra in extra_sources {
        values.push(extra.to_string_lossy().to_string());
    }

    let compile_args = output.join("compile.args");
    let formatted: Vec<String> = values
        .iter()
        .map(|v| format!("\"{}\"", v.replace('\\', "/")))
        .collect();
    fs::write(&compile_args, formatted.join("\n"))?;

    let javac = find_bin("javac");
    if !Command::new(&javac)
        .arg(format!("@{}", compile_args.display()))
        .current_dir(root)
        .status()?
        .success()
    {
        return Ok(1);
    }

    let jar_path = output.join(format!("{name}.jar"));
    let jar_file = fs::File::create(&jar_path)?;
    let mut zip = ZipWriter::new(jar_file);
    let zip_opts = SimpleFileOptions::default().compression_method(CompressionMethod::Deflated);
    for entry in WalkDir::new(&output).into_iter().filter_map(|e| e.ok()) {
        if entry.file_type().is_file()
            && entry.path().extension().and_then(|s| s.to_str()) == Some("class")
        {
            let rel = normalize_slashes(entry.path().strip_prefix(&output)?);
            zip.start_file(rel, zip_opts)?;
            zip.write_all(&fs::read(entry.path())?)?;
        }
    }
    let manifest = json!({
        "schemaVersion": 1,
        "id": format!("irl_{}", name.replace('-', "_")),
        "version": "1.0.0",
        "environment": "client",
        "entrypoints": { "client": [entrypoint] },
        "depends": { "irlite": "*" }
    });
    zip.start_file("fabric.mod.json", zip_opts)?;
    zip.write_all(serde_json::to_string(&manifest)?.as_bytes())?;
    zip.finish()?;

    options.insert(0, format!("-Dfabric.addMods={}", normalize_slashes(&jar_path)));
    let existing = env::var("JAVA_TOOL_OPTIONS").unwrap_or_default();
    let new_opts = format!("{existing} {}", options.join(" ")).trim().to_string();

    let logfile = output.join("client.log");
    let log_file = fs::File::create(&logfile)?;
    let log_err = log_file.try_clone()?;

    let status = Command::new(&gradlew)
        .args(&base_args)
        .args([
            "runClient",
            &format!("-PrunDir={}", normalize_slashes(&run_dir)),
        ])
        .current_dir(root)
        .env("JAVA_TOOL_OPTIONS", new_opts)
        .stdout(Stdio::from(log_file))
        .stderr(Stdio::from(log_err))
        .status()?;

    let text = String::from_utf8_lossy(&fs::read(&logfile)?).into_owned();
    for line in text.lines() {
        if line.contains("PASS:") || line.contains("FAIL:") || line.contains("CHECKED:") {
            println!("{line}");
        }
    }
    if !status.success() || text.contains("FAIL:") || !text.contains(marker) {
        bail!("Client check failed; see {}", logfile.display());
    }
    Ok(0)
}

pub fn verify_domain(root: &Path) -> Result<u8> {
    let output = root.join("build/domain-check");
    fs::create_dir_all(&output)?;
    let mut sources: Vec<PathBuf> = WalkDir::new(root.join("src/domain/java"))
        .into_iter()
        .filter_map(|e| e.ok())
        .filter(|e| e.file_type().is_file())
        .map(|e| e.into_path())
        .filter(|p| p.extension().and_then(|s| s.to_str()) == Some("java"))
        .collect();
    sources.sort();
    sources.push(root.join("tools/addon/domain/DomainRegression.java"));

    let mut values = vec![
        "--release".to_string(),
        "17".to_string(),
        "-encoding".to_string(),
        "UTF-8".to_string(),
        "-cp".to_string(),
        output.to_string_lossy().to_string(),
        "-d".to_string(),
        output.to_string_lossy().to_string(),
    ];
    for s in &sources {
        values.push(s.to_string_lossy().to_string());
    }
    let compile_args = output.join("compile.args");
    let formatted: Vec<String> = values
        .iter()
        .map(|v| format!("\"{}\"", v.replace('\\', "/")))
        .collect();
    fs::write(&compile_args, formatted.join("\n"))?;

    let javac = find_bin("javac");
    if !Command::new(&javac)
        .arg(format!("@{}", compile_args.display()))
        .current_dir(root)
        .status()?
        .success()
    {
        return Ok(1);
    }

    let java = find_bin("java");
    let status = Command::new(&java)
        .args(["-cp", &output.to_string_lossy(), "DomainRegression"])
        .current_dir(root)
        .status()?;
    Ok(if status.success() { 0 } else { 1 })
}

pub fn verify_addon_refactor(root: &Path, mc_opt: Option<&str>) -> Result<u8> {
    let mc = target_version(root, mc_opt)?;
    let output = root.join("build/targets").join(&mc).join("refactor-baseline");
    fs::create_dir_all(&output)?;

    let git_out = Command::new("git")
        .args([
            "show",
            "9c93d2a:src/client/java/org/qualet/irl/light/shadow/IRLiteBbsCasterSource.java",
        ])
        .current_dir(root)
        .output()?;
    if !git_out.status.success() {
        bail!("git show 9c93d2a failed");
    }
    let mut source = String::from_utf8(git_out.stdout)?
        .replace("IRLiteBbsCasterSource", "LegacyBbsCasterSource");
    if mc == "1.21.4" {
        source = source
            .replace(
                "LivingEntityRenderer.getOverlay(living, 0f)",
                "qualet.irlite.platform.RenderApi.overlay(living, tickDelta)",
            )
            .replace(
                "dispatcher.render(entity, cx, cy, cz, yaw, tickDelta, matrices, immediate, FULL_LIGHT)",
                "qualet.irlite.platform.RenderApi.renderEntity(entity, cx, cy, cz, yaw, tickDelta, matrices, immediate, FULL_LIGHT)",
            );
    }
    let legacy = output.join("LegacyBbsCasterSource.java");
    fs::write(&legacy, source)?;

    run_client_check(
        root,
        Some(&mc),
        "addon-refactor",
        "tools/addon/refactor/AddonRefactorClientCheck.java",
        "AddonRefactorClientCheck",
        "PASS: addon refactor native contracts",
        None,
        &[legacy],
    )
}

pub fn verify_modern_casters(root: &Path, mc: &str) -> Result<u8> {
    run_client_check(
        root,
        Some(mc),
        "modern-casters",
        "tools/addon/modern/CasterDepthClientCheck.java",
        "CasterDepthClientCheck",
        "PASS: native CML caster depth",
        None,
        &[],
    )
}

pub fn verify_replay_ui(root: &Path, mc_opt: Option<&str>) -> Result<u8> {
    run_client_check(
        root,
        mc_opt,
        "replay-ui",
        "tools/addon/replays/ReplayFilmContextClientCheck.java",
        "ReplayFilmContextClientCheck",
        "PASS: replay film context client regression",
        None,
        &[],
    )
}

pub fn verify_soft_transparency(
    root: &Path,
    mc_opt: Option<&str>,
    shaderpack: &Path,
) -> Result<u8> {
    run_client_check(
        root,
        mc_opt,
        "soft-transparency",
        "tools/addon/soft/SoftTransparencyClientCheck.java",
        "SoftTransparencyClientCheck",
        "PASS: soft transparency GPU blend",
        Some(shaderpack),
        &[],
    )
}
