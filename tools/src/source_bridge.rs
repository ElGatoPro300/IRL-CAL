use std::collections::HashMap;
use std::fs;
use std::io::Read;
use std::path::Path;

use anyhow::{bail, Context, Result};
use regex::{Captures, Regex};
use serde::Serialize;
use serde_json::Value;
use sha1::{Digest, Sha1};

const VERSION: &str = "1.21.11";
const YARN: &str = "1.21.11+build.6";

#[derive(Serialize)]
struct MemberEntry {
    source: String,
    target: String,
    descriptor: String,
}

#[derive(Serialize)]
struct ClassEntry {
    source: String,
    target: String,
    methods: Vec<MemberEntry>,
    fields: Vec<MemberEntry>,
}

struct ClassMembers {
    methods: HashMap<(String, String), String>,
    fields: HashMap<(String, String), String>,
}

fn descriptor(java_type: &str, official_to_obfuscated: &HashMap<String, String>) -> String {
    let mut arrays = 0usize;
    let mut cur = java_type;
    while let Some(stripped) = cur.strip_suffix("[]") {
        arrays += 1;
        cur = stripped;
    }
    let base = match cur {
        "void" => "V".to_string(),
        "boolean" => "Z".to_string(),
        "byte" => "B".to_string(),
        "char" => "C".to_string(),
        "short" => "S".to_string(),
        "int" => "I".to_string(),
        "long" => "J".to_string(),
        "float" => "F".to_string(),
        "double" => "D".to_string(),
        other => {
            let mapped = official_to_obfuscated
                .get(other)
                .cloned()
                .unwrap_or_else(|| other.replace('.', "/"));
            format!("L{mapped};")
        }
    };
    format!("{}{base}", "[".repeat(arrays))
}

fn sha1_hex(bytes: &[u8]) -> String {
    format!("{:x}", Sha1::digest(bytes))
}

pub fn build(cache: &Path, output: &Path) -> Result<()> {
    let info_path = cache.join(VERSION).join("mojang_minecraft_info.json");
    let info: Value = serde_json::from_str(
        &fs::read_to_string(&info_path)
            .with_context(|| format!("Failed to read {}", info_path.display()))?,
    )?;
    let download = &info["downloads"]["client_mappings"];
    let expected_sha1 = download["sha1"].as_str().context("Missing client_mappings sha1")?;
    let url = download["url"].as_str().context("Missing client_mappings url")?;

    let out_parent = output.parent().unwrap_or_else(|| Path::new("."));
    fs::create_dir_all(out_parent)?;
    let destination = out_parent.join("mojang-client.txt");

    let needs_download = match fs::read(&destination) {
        Ok(existing) => sha1_hex(&existing) != expected_sha1,
        Err(_) => true,
    };
    if needs_download {
        let resp = ureq::get(url)
            .set("User-Agent", "IRLights-source-bridge")
            .timeout(std::time::Duration::from_secs(60))
            .call()
            .with_context(|| format!("Failed to download Mojang client mappings from {url}"))?;
        let mut data = Vec::new();
        resp.into_reader().read_to_end(&mut data)?;
        if sha1_hex(&data) != expected_sha1 {
            bail!("Mojang client mapping checksum mismatch");
        }
        fs::write(&destination, &data)?;
    }

    let proguard_text = fs::read_to_string(&destination)?;
    let mut official_to_obfuscated: HashMap<String, String> = HashMap::new();
    for line in proguard_text.lines() {
        if !line.is_empty() && !line.starts_with(' ') && !line.starts_with('#') {
            if let Some((source, target)) = line.trim_end_matches(':').split_once(" -> ") {
                official_to_obfuscated.insert(source.to_string(), target.replace('.', "/"));
            }
        }
    }

    let line_prefix_re = Regex::new(r"^\d+:\d+:")?;
    let method_re = Regex::new(r"^(.+?) ([^ ]+)\((.*?)\)(?::\d+(?::\d+)?)?$")?;

    let mut members: HashMap<String, ClassMembers> = HashMap::new();
    let mut current: Option<String> = None;

    for line in proguard_text.lines() {
        if line.is_empty() || line.starts_with('#') {
            continue;
        }
        if !line.starts_with(' ') {
            if let Some((_, target)) = line.trim_end_matches(':').split_once(" -> ") {
                let obf = target.replace('.', "/");
                members.insert(
                    obf.clone(),
                    ClassMembers {
                        methods: HashMap::new(),
                        fields: HashMap::new(),
                    },
                );
                current = Some(obf);
            }
            continue;
        }
        let Some((raw_source, target)) = line.trim().split_once(" -> ") else {
            continue;
        };
        let Some(ref cur) = current else {
            continue;
        };
        let Some(entry) = members.get_mut(cur) else {
            continue;
        };
        let source = line_prefix_re.replace(raw_source, "");
        if let Some(caps) = method_re.captures(&source) {
            let returns = &caps[1];
            let name = &caps[2];
            let args_str = &caps[3];
            let mut desc = String::from("(");
            if !args_str.is_empty() {
                for arg in args_str.split(',') {
                    if !arg.is_empty() {
                        desc.push_str(&descriptor(arg, &official_to_obfuscated));
                    }
                }
            }
            desc.push(')');
            desc.push_str(&descriptor(returns, &official_to_obfuscated));
            entry
                .methods
                .insert((target.to_string(), desc), name.to_string());
        } else if let Some((java_type, name)) = source.rsplit_once(' ') {
            let desc = descriptor(java_type, &official_to_obfuscated);
            entry
                .fields
                .insert((target.to_string(), desc), name.to_string());
        }
    }

    let tiny_path = cache
        .join(VERSION)
        .join(format!("net.fabricmc.yarn.1_21_11.{YARN}-v2"))
        .join("mappings.tiny");
    let tiny_text = fs::read_to_string(&tiny_path)
        .with_context(|| format!("Failed to read {}", tiny_path.display()))?;
    let mut rows = tiny_text.lines();
    let header = rows.next().unwrap_or("");
    if header != "tiny\t2\t0\tofficial\tintermediary\tnamed" {
        bail!("Unexpected bridge mapping namespaces: {header}");
    }

    let row_vec: Vec<&str> = rows.collect();
    let mut classes: HashMap<&str, &str> = HashMap::new();
    for row in &row_vec {
        if let Some(rest) = row.strip_prefix("c\t") {
            let mut parts = rest.split('\t');
            if let (Some(obf), Some(_inter), Some(named)) =
                (parts.next(), parts.next(), parts.next())
            {
                classes.insert(obf, named);
            }
        }
    }

    let obfuscated_to_official: HashMap<String, String> = official_to_obfuscated
        .iter()
        .map(|(name, obf)| (obf.clone(), name.replace('.', "/")))
        .collect();

    let desc_re = Regex::new(r"L([^;]+);")?;
    let mut result: Vec<ClassEntry> = Vec::new();
    let mut current_obf: Option<&str> = None;

    for row in &row_vec {
        if let Some(rest) = row.strip_prefix("c\t") {
            let mut parts = rest.split('\t');
            if let (Some(obf), Some(_inter), Some(named)) =
                (parts.next(), parts.next(), parts.next())
            {
                current_obf = Some(obf);
                let target = obfuscated_to_official
                    .get(obf)
                    .cloned()
                    .unwrap_or_else(|| obf.to_string());
                result.push(ClassEntry {
                    source: named.to_string(),
                    target,
                    methods: Vec::new(),
                    fields: Vec::new(),
                });
            }
        } else if row.starts_with("\tm\t") || row.starts_with("\tf\t") {
            let mut parts = row.split('\t');
            let _empty = parts.next();
            let kind = parts.next().unwrap_or("");
            let desc = parts.next().unwrap_or("");
            let obf = parts.next().unwrap_or("");
            let _inter = parts.next();
            let named = parts.next().unwrap_or("");
            if let (Some(cur_obf), Some(cur_entry)) = (current_obf, result.last_mut()) {
                if let Some(cls_members) = members.get(cur_obf) {
                    let target_opt = if kind == "m" {
                        cls_members
                            .methods
                            .get(&(obf.to_string(), desc.to_string()))
                    } else {
                        cls_members.fields.get(&(obf.to_string(), desc.to_string()))
                    };
                    if let Some(target) = target_opt {
                        if named != target {
                            let named_desc = desc_re
                                .replace_all(desc, |caps: &Captures| {
                                    let cls = &caps[1];
                                    let mapped = classes.get(cls).copied().unwrap_or(cls);
                                    format!("L{mapped};")
                                })
                                .into_owned();
                            let member = MemberEntry {
                                source: named.to_string(),
                                target: target.clone(),
                                descriptor: named_desc,
                            };
                            if kind == "m" {
                                cur_entry.methods.push(member);
                            } else {
                                cur_entry.fields.push(member);
                            }
                        }
                    }
                }
            }
        }
    }

    fs::write(output, serde_json::to_string(&result)?)?;
    println!(
        "Bridge mapping: {} classes; checksum verified for {VERSION}",
        result.len()
    );
    Ok(())
}
