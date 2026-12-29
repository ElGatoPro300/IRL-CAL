use std::fs;
use std::path::{Path, PathBuf};

use anyhow::Result;
use walkdir::WalkDir;

pub fn run(root: &Path) -> Result<u8> {
    let mut patch_files: Vec<PathBuf> = WalkDir::new(root)
        .into_iter()
        .filter_entry(|e| {
            let name = e.file_name().to_string_lossy();
            !matches!(name.as_ref(), ".git" | ".gradle" | "build" | "target" | "open-source")
        })
        .filter_map(|e| e.ok())
        .filter(|e| e.file_type().is_file())
        .map(|e| e.into_path())
        .filter(|p| p.extension().and_then(|s| s.to_str()) == Some("irlights"))
        .collect();
    patch_files.sort();

    if patch_files.is_empty() {
        println!("No .irlights patch files found.");
        return Ok(0);
    }

    let mut errors = 0usize;
    let mut total_ops = 0usize;

    for path in &patch_files {
        let rel = path
            .strip_prefix(root)
            .unwrap_or(path)
            .to_string_lossy()
            .replace('\\', "/");
        let raw = fs::read_to_string(path)?;
        let content = raw.strip_prefix('\u{feff}').unwrap_or(&raw);

        let mut has_name = false;
        let mut has_target = false;
        let mut in_block = false;
        let mut block_start_line = 0usize;
        let mut ops = 0usize;

        for (idx, line) in content.lines().enumerate() {
            let line_no = idx + 1;
            let trimmed = line.trim();
            if in_block {
                if trimmed == ">>>" {
                    in_block = false;
                }
                continue;
            }
            if trimmed.starts_with("@name ") {
                has_name = true;
            } else if trimmed.starts_with("@target ") {
                has_target = true;
            } else if trimmed == "<<<" {
                in_block = true;
                block_start_line = line_no;
            } else if trimmed == ">>>" {
                println!("[ERROR] {rel}:{line_no} — unmatched '>>>' closing delimiter");
                errors += 1;
            } else if trimmed.starts_with("replace ")
                || trimmed.starts_with("insert-after ")
                || trimmed.starts_with("insert-before ")
                || trimmed.starts_with("+file ")
            {
                ops += 1;
            }
        }

        if in_block {
            println!("[ERROR] {rel}:{block_start_line} — unclosed '<<<' block");
            errors += 1;
        }
        if !has_name {
            println!("[ERROR] {rel} — missing '@name' header");
            errors += 1;
        }
        if !has_target {
            println!("[ERROR] {rel} — missing '@target' header");
            errors += 1;
        }

        total_ops += ops;
        println!("  [OK] {rel} ({ops} operations)");
    }

    println!(
        "\nChecked {} .irlights patch files ({total_ops} total operations): {errors} errors.",
        patch_files.len()
    );

    Ok(if errors > 0 { 1 } else { 0 })
}
