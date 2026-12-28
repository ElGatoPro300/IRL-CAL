use std::collections::HashSet;
use std::fs;
use std::io::{Cursor, Read};
use std::path::Path;

use anyhow::{bail, Context, Result};
use regex::Regex;
use serde_json::{json, Value};
use sha2::{Digest, Sha256};
use zip::ZipArchive;

fn read_zip_bytes<R: Read + std::io::Seek>(
    archive: &mut ZipArchive<R>,
    name: &str,
) -> Result<Vec<u8>> {
    let mut entry = archive
        .by_name(name)
        .with_context(|| format!("Missing entry '{name}' in JAR"))?;
    let mut buf = Vec::new();
    entry.read_to_end(&mut buf)?;
    Ok(buf)
}

fn read_zip_json<R: Read + std::io::Seek>(archive: &mut ZipArchive<R>, name: &str) -> Result<Value> {
    let bytes = read_zip_bytes(archive, name)?;
    Ok(serde_json::from_slice(&bytes)?)
}

fn prop_value(text: &str, key: &str) -> Result<String> {
    let prefix = format!("{key}=");
    text.lines()
        .find_map(|l| l.strip_prefix(&prefix).map(|v| v.trim().to_string()))
        .with_context(|| format!("Missing {key} in gradle.properties"))
}

pub fn verify_target_bundles(root: &Path, requested_mc: &[String]) -> Result<u8> {
    let targets: Value = serde_json::from_str(&fs::read_to_string(
        root.join("gradle/minecraft-targets.json"),
    )?)?;
    let targets_obj = targets
        .as_object()
        .context("minecraft-targets.json must be an object")?;
    let props = fs::read_to_string(root.join("gradle.properties"))?;
    let version = prop_value(&props, "mod_version")?;
    let archives_base = prop_value(&props, "archives_base_name")?;

    let mc_list: Vec<String> = if !requested_mc.is_empty() {
        requested_mc.to_vec()
    } else {
        targets_obj
            .iter()
            .filter(|(_, spec)| spec.get("status").and_then(|v| v.as_str()) == Some("available"))
            .map(|(mc, _)| mc.clone())
            .collect()
    };

    let mut reports = Vec::new();
    for mc in mc_list {
        let spec = targets_obj
            .get(&mc)
            .with_context(|| format!("Unknown Minecraft target: {mc}"))?;
        let java_ver = spec["java"].as_u64().context("Missing java version in spec")? as u16;
        let jar = root
            .join("build/targets")
            .join(&mc)
            .join("libs")
            .join(format!("{archives_base}-{version}-{mc}.jar"));
        let jar_bytes = fs::read(&jar)
            .with_context(|| format!("Failed to read target JAR {}", jar.display()))?;
        let mut archive = ZipArchive::new(Cursor::new(&jar_bytes))?;
        let names: HashSet<String> = (0..archive.len())
            .filter_map(|i| archive.by_index(i).ok().map(|f| f.name().to_string()))
            .collect();

        let metadata = read_zip_json(&mut archive, "fabric.mod.json")?;
        if metadata["id"].as_str() != Some("irlcal") {
            bail!("Unexpected mod id: {}", metadata["id"]);
        }
        let expected_ver = format!("{version}-{mc}");
        if metadata["version"].as_str() != Some(expected_ver.as_str()) {
            bail!("Unexpected mod version: {}", metadata["version"]);
        }
        let expected_dep = format!("={mc}");
        if metadata["depends"]["minecraft"].as_str() != Some(expected_dep.as_str()) {
            bail!(
                "Unexpected minecraft dependency: {}",
                metadata["depends"]["minecraft"]
            );
        }
        if names.iter().any(|n| n.starts_with("META-INF/jars/bbs-")) {
            bail!("Unexpected nested META-INF/jars/bbs-* in {mc}");
        }
        if names
            .iter()
            .any(|n| n.starts_with("META-INF/jars/irl-core"))
        {
            bail!("Unexpected nested META-INF/jars/irl-core* in {mc}");
        }
        let root_lic = format!("LICENSE_{archives_base}.md");
        if !names.contains(&root_lic) {
            bail!("Missing root license in JAR: {root_lic}");
        }
        for lic in [
            "licenses/cal-editor.md",
            "licenses/icons.md",
            "licenses/irlite-core.md",
        ] {
            if !names.contains(lic) {
                bail!("Missing {lic}");
            }
        }
        if !names.contains("assets/cal/blue_noise_128.raw") {
            bail!("Missing bundled blue_noise_128.raw");
        }
        for name in &names {
            if name.ends_with(".class") {
                let bytes = read_zip_bytes(&mut archive, name)?;
                if bytes.len() < 8 {
                    bail!("Corrupt class file: {name}");
                }
                let major = u16::from_be_bytes([bytes[6], bytes[7]]);
                if major > java_ver + 44 {
                    bail!("Class {name} has bytecode major {major} > {}", java_ver + 44);
                }
            }
        }
        for config in [
            "cal.mixins.json",
            "cal.client.mixins.json",
            "irlite.client.mixins.json",
        ] {
            let mixins = read_zip_json(&mut archive, config)?;
            let expected_compat = format!("JAVA_{java_ver}");
            if mixins["compatibilityLevel"].as_str() != Some(expected_compat.as_str()) {
                bail!(
                    "Mixin {config} compatibilityLevel {} != {expected_compat}",
                    mixins["compatibilityLevel"]
                );
            }
            let pkg = mixins["package"].as_str().unwrap_or("");
            for section in ["mixins", "client"] {
                if let Some(arr) = mixins.get(section).and_then(|v| v.as_array()) {
                    for item in arr {
                        if let Some(cls) = item.as_str() {
                            let path = format!("{}.{cls}", pkg).replace('.', "/") + ".class";
                            if !names.contains(&path) {
                                bail!("Missing mixin class {cls} ({path})");
                            }
                        }
                    }
                }
            }
        }
        for required_cls in [
            "elgatopro300/irlcal/bbs/domain/replay/ReplayFrameState.class",
            "elgatopro300/irlcal/CALLightsClient.class",
            "elgatopro300/irlcal/core/light/FramePipeline.class",
        ] {
            if !names.contains(required_cls) {
                bail!("Missing required class {required_cls}");
            }
        }

        let sha = format!("{:x}", Sha256::digest(&jar_bytes));
        reports.push(json!({
            "minecraft": mc,
            "jar": jar.to_string_lossy(),
            "sha256": sha,
            "status": "PASS"
        }));
        println!("PASS: {mc} bundle, bytecode, unified core/bbs, licenses and metadata");
    }

    let output = root.join("build/refactor-bundles.json");
    if let Some(parent) = output.parent() {
        fs::create_dir_all(parent)?;
    }
    fs::write(output, format!("{}\n", serde_json::to_string_pretty(&reports)?))?;
    Ok(0)
}

pub fn verify_replay_port(addon: &Path, core_path: &Path, mc: &str, output: &Path) -> Result<u8> {
    let props = fs::read_to_string(addon.join("gradle.properties"))?;
    let version = prop_value(&props, "mod_version")?;
    let build_gradle = fs::read_to_string(addon.join("build.gradle"))?;
    let core_re = Regex::new(r#""org\.qualet:irl-core:([^"]+)""#)?;
    let core_version = core_re
        .captures(&build_gradle)
        .context("Could not find org.qualet:irl-core version in build.gradle")?[1]
        .to_string();

    let jar = addon.join(format!("build/libs/irlite-{version}+mc{mc}.jar"));
    let expected_major: u16 = if mc.starts_with("1.20.") { 61 } else { 65 };
    let jar_bytes = fs::read(&jar)?;
    let mut archive = ZipArchive::new(Cursor::new(&jar_bytes))?;
    let names: HashSet<String> = (0..archive.len())
        .filter_map(|i| archive.by_index(i).ok().map(|f| f.name().to_string()))
        .collect();

    let cores: Vec<&String> = names
        .iter()
        .filter(|n| n.starts_with("META-INF/jars/irl-core"))
        .collect();
    if cores.len() != 1 {
        bail!("Expected 1 nested irl-core jar, found {}", cores.len());
    }
    let core_bytes = read_zip_bytes(&mut archive, cores[0])?;
    if core_bytes != fs::read(core_path)? {
        bail!("Nested core differs from this MC build");
    }

    let mut core_zip = ZipArchive::new(Cursor::new(&core_bytes))?;
    let core_names: HashSet<String> = (0..core_zip.len())
        .filter_map(|i| core_zip.by_index(i).ok().map(|f| f.name().to_string()))
        .collect();
    if !core_names.contains("org/qualet/irl/light/LightProfilesBuffer.class") {
        bail!("Missing LightProfilesBuffer.class in nested core");
    }
    let lb = read_zip_bytes(&mut core_zip, "org/qualet/irl/light/LightBuffer.class")?;
    let major = u16::from_be_bytes([lb[6], lb[7]]);
    if major != expected_major {
        bail!("Unexpected core bytecode major: {major} != {expected_major}");
    }
    let core_meta = read_zip_json(&mut core_zip, "fabric.mod.json")?;
    if core_meta["version"].as_str() != Some(core_version.as_str()) {
        bail!("Unexpected nested core version: {}", core_meta["version"]);
    }

    let patches: Vec<_> = fs::read_dir(addon.join("patches"))?
        .filter_map(|e| e.ok())
        .map(|e| e.path())
        .filter(|p| p.extension().and_then(|s| s.to_str()) == Some("irlights"))
        .collect();
    if patches.len() != 7 {
        bail!("Expected 7 .irlights patches, found {}", patches.len());
    }
    for patch in &patches {
        let fname = patch.file_name().and_then(|n| n.to_str()).unwrap_or("");
        let bundled = read_zip_bytes(&mut archive, &format!("assets/irlite/patches/{fname}"))?;
        if bundled != fs::read(patch)? {
            bail!("Bundled patch differs: {}", patch.display());
        }
    }

    let metadata = read_zip_json(&mut archive, "fabric.mod.json")?;
    if metadata["version"].as_str() != Some(&format!("{version}+mc{mc}")) {
        bail!("Unexpected addon version: {}", metadata["version"]);
    }
    if metadata["entrypoints"].get("bbs-client-addon").is_none() {
        bail!("Missing bbs-client-addon entrypoint");
    }
    if !mc.starts_with("1.20.")
        && metadata["depends"]["minecraft"].as_str() != Some(&format!("~{mc}"))
    {
        bail!(
            "Unexpected minecraft dependency: {}",
            metadata["depends"]["minecraft"]
        );
    }
    for mixin_config in ["irlite.mixins.json", "irlite.client.mixins.json"] {
        let cfg = read_zip_json(&mut archive, mixin_config)?;
        let pkg = cfg["package"].as_str().unwrap_or("");
        for section in ["mixins", "client"] {
            if let Some(arr) = cfg.get(section).and_then(|v| v.as_array()) {
                for item in arr {
                    if let Some(cls) = item.as_str() {
                        let path = format!("{pkg}.{cls}").replace('.', "/") + ".class";
                        if !names.contains(&path) {
                            bail!("Missing mixin class {cls}");
                        }
                    }
                }
            }
        }
    }

    let api: Value = serde_json::from_str(&fs::read_to_string(
        addon.join("build/profiles-bbs-test/api-report.json"),
    )?)?;
    if api["minecraft"].as_str() != Some(mc) || api["status"].as_str() != Some("PASS") {
        bail!("API report failed or mismatched: {api}");
    }

    let result = json!({
        "minecraft": mc,
        "jar": jar.canonicalize().unwrap_or(jar).to_string_lossy(),
        "sha256": format!("{:x}", Sha256::digest(&jar_bytes)),
        "nestedCoreMatches": true,
        "coreSha256": format!("{:x}", Sha256::digest(&core_bytes)),
        "javaClassMajor": major,
        "bundledPatches": patches.len(),
        "api": api,
        "status": "PASS",
    });

    if let Some(parent) = output.parent() {
        fs::create_dir_all(parent)?;
    }
    fs::write(output, format!("{}\n", serde_json::to_string_pretty(&result)?))?;
    println!(
        "Replay port bundle PASS: {mc}; core, {} patches, mixin classes, bytecode anchors",
        patches.len()
    );
    Ok(0)
}
