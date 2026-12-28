use std::fs;
use std::path::Path;

use anyhow::{bail, Result};
use regex::Regex;
use similar::TextDiff;
use walkdir::WalkDir;

const PACKS: &[(&str, &str)] = &[
    ("Solas", "solas"),
    ("BSL", "bsl"),
    ("RethinkingVoxels", "rethinkingvoxels"),
    ("Bliss", "bliss"),
    ("Photon", "photon"),
];

const TEXT_EXTS: &[&str] = &[
    "glsl",
    "fsh",
    "vsh",
    "gsh",
    "csh",
    "properties",
    "lang",
    "txt",
    "json",
];

fn body(text: &str) -> String {
    format!("<<<\n{text}\n>>>\n")
}

fn quoted(text: &str) -> String {
    format!(
        "\"{}\"",
        text.replace('\\', "\\\\")
            .replace('"', "\\\"")
            .replace('\t', "\\t")
            .replace('\n', "\\n")
    )
}

fn generate_pack(root: &Path, pack: &str, slug: &str) -> Result<()> {
    let original = root.join("Shadres/Original").join(pack);
    let modified = root.join("Shadres/Modification").join(pack);
    let output = root.join("patches").join(format!("{slug}.irlights"));

    let raw_old_patch = fs::read_to_string(&output)?;
    let old_patch = raw_old_patch.strip_prefix('\u{feff}').unwrap_or(&raw_old_patch);
    let header_re = Regex::new(r"(?m)^@(?:name|target|packversion|irlite|marker)\s+.*")?;
    let headers: Vec<&str> = header_re.find_iter(old_patch).map(|m| m.as_str()).collect();

    let mut parts = vec![
        "# IRLights: surface, per-light profiles, independent Lit/Outline Replays.\n".to_string(),
        format!("{}\n\n", headers.join("\n")),
    ];

    let mut files: Vec<_> = WalkDir::new(modified.join("shaders"))
        .into_iter()
        .filter_map(|e| e.ok())
        .filter(|e| e.file_type().is_file())
        .map(|e| e.into_path())
        .collect();
    files.sort();

    let mut count = 0usize;
    for path in files {
        let rel = path.strip_prefix(&modified)?;
        let rel_posix = rel.to_string_lossy().replace('\\', "/");
        let source = original.join(rel);
        let new_bytes = fs::read(&path)?;
        if source.exists() && fs::read(&source)? == new_bytes {
            continue;
        }
        let ext = path.extension().and_then(|s| s.to_str()).unwrap_or("");
        if !TEXT_EXTS.contains(&ext) {
            bail!("Unsupported binary difference: {rel_posix}");
        }
        let new_text = String::from_utf8(new_bytes)?;
        if !source.exists() {
            parts.push(format!("+file {rel_posix}\n"));
            parts.push(body(&new_text));
            parts.push("\n".to_string());
            count += 1;
            continue;
        }
        let old_text = fs::read_to_string(&source)?;
        if old_text == new_text {
            continue;
        }

        let diff = TextDiff::from_lines(&old_text, &new_text);
        let old_lines: Vec<&str> = old_text.split_inclusive('\n').collect();
        let new_lines: Vec<&str> = new_text.split_inclusive('\n').collect();

        let mut context = 1usize;
        let edits: Vec<(String, String)> = loop {
            let mut candidate = Vec::new();
            for group in diff.grouped_ops(context) {
                if group.is_empty() {
                    continue;
                }
                let first = group.first().unwrap();
                let last = group.last().unwrap();
                let anchor: String = old_lines[first.old_range().start..last.old_range().end]
                    .concat();
                let replacement: String =
                    new_lines[first.new_range().start..last.new_range().end].concat();
                candidate.push((anchor, replacement));
            }
            if candidate
                .iter()
                .all(|(a, _)| !a.is_empty() && old_text.matches(a.as_str()).count() == 1)
            {
                break candidate;
            }
            context *= 2;
            if context > old_lines.len() + 1 {
                bail!("Cannot find unique anchors: {rel_posix}");
            }
        };

        parts.push(format!("@file {rel_posix}\n"));
        let mut check = old_text.clone();
        for (anchor, replacement) in edits.into_iter().rev() {
            if check.matches(anchor.as_str()).count() != 1 {
                bail!("Sequential anchor ambiguity: {rel_posix}");
            }
            check = check.replacen(&anchor, &replacement, 1);
            parts.push(format!("replace {}\n", quoted(&anchor)));
            parts.push(body(&replacement));
            count += 1;
        }
        if check != new_text {
            bail!("Round-trip mismatch: {rel_posix}");
        }
        parts.push("\n".to_string());
    }

    fs::write(&output, parts.concat())?;
    println!(
        "{pack}: {count} operations -> {}",
        output.file_name().unwrap().to_string_lossy()
    );
    Ok(())
}

pub fn run(root: &Path, requested: &[String]) -> Result<u8> {
    let selected: Vec<(&str, &str)> = if requested.is_empty() {
        PACKS.to_vec()
    } else {
        let mut out = Vec::new();
        for name in requested {
            let Some(&entry) = PACKS.iter().find(|(k, _)| k == name) else {
                bail!("Unknown shader pack '{name}'. Expected one of: Solas, BSL, RethinkingVoxels, Bliss, Photon");
            };
            out.push(entry);
        }
        out
    };

    for (pack, slug) in selected {
        generate_pack(root, pack, slug)?;
    }
    Ok(0)
}
