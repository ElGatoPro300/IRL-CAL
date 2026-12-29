mod addon_checks;
mod hooks;
mod lint;
mod organize_imports;
mod organize_lang;
mod patches_check;
mod replay_patches;
mod source_bridge;
mod verify_bundles;

use std::path::PathBuf;
use std::process::ExitCode;

use clap::{Parser, Subcommand};

#[derive(Parser)]
#[command(name = "cal-tools", about = "IRL CAL Editor developer tools")]
struct Cli {
    /// Override project root directory (auto-detected by default)
    #[arg(long, global = true)]
    root: Option<PathBuf>,

    #[command(subcommand)]
    command: Commands,
}

#[derive(Subcommand)]
enum Commands {
    /// Clean, format, and organize Java imports for IRL CAL
    OrganizeImports {
        /// Optional Java files or directories to process (defaults to src/)
        targets: Vec<PathBuf>,
        /// Check files without modifying them
        #[arg(long)]
        dry_run: bool,
        /// Exit with code 1 if any file needs formatting (CI mode)
        #[arg(long)]
        check: bool,
        /// Print detailed status for all scanned files
        #[arg(short, long)]
        verbose: bool,
    },
    /// Sort, format, and verify parity of JSON translation files for IRL CAL
    OrganizeLang {
        /// Optional JSON files or directories to process
        targets: Vec<PathBuf>,
        /// Check files without modifying them
        #[arg(long)]
        dry_run: bool,
        /// Exit with code 1 if any file is unformatted or unsorted (CI mode)
        #[arg(long)]
        check: bool,
        /// Check key parity across all language files against en_us.json
        #[arg(long)]
        parity: bool,
        /// Audit placeholders (%s, %d, {0}) and cross-check Java IKey.lang() keys
        #[arg(long)]
        audit: bool,
        /// Print status for all scanned files
        #[arg(short, long)]
        verbose: bool,
    },
    /// Run AST-based architectural & style linter (Domain/Adapter, LOC limits, static state)
    Lint {
        /// Optional Java files or directories to lint (defaults to src/)
        targets: Vec<PathBuf>,
        /// Fail (exit 1) on warnings as well as errors
        #[arg(long)]
        strict: bool,
        /// Only report critical errors (e.g. Domain/Adapter violations)
        #[arg(long)]
        errors_only: bool,
        /// Maximum number of findings to print (0 = unlimited)
        #[arg(long, default_value_t = 50)]
        limit: usize,
    },
    /// Validate all .irlights shader patch files (headers, balanced <<< >>> blocks)
    CheckPatches,
    /// Install a fast Git pre-commit hook for staged Java, translation & patch files
    InstallHooks {
        /// Overwrite an existing unmanaged pre-commit hook
        #[arg(long)]
        force: bool,
    },
    /// Verify exact host versions, bytecode, licenses and metadata in target artifacts
    VerifyTargetBundles {
        /// Specific Minecraft target version(s) to check (repeatable)
        #[arg(long)]
        mc: Vec<String>,
    },
    /// Build an exact Yarn -> Mojang symbol map for the pinned namespace bridge
    SourceBridgeMappings {
        /// Fabric Loom cache directory
        #[arg(long)]
        cache: PathBuf,
        /// Output JSON path
        #[arg(long)]
        output: PathBuf,
    },
    /// Compile domain sources with empty engine classpath and run DomainRegression
    VerifyDomain,
    /// Compare extracted caster bounds with pinned pre-refactor implementation
    VerifyAddonRefactor {
        #[arg(long)]
        mc: Option<String>,
    },
    /// Verify actual CML geometry depth in the modern Core atlas
    VerifyModernCasters {
        #[arg(long)]
        mc: String,
    },
    /// Build and run the native Outline/replay UI regression for one target
    VerifyReplayUi {
        #[arg(long)]
        mc: Option<String>,
    },
    /// Numerical native GPU regression with an existing patched shaderpack
    VerifySoftTransparency {
        #[arg(long)]
        mc: Option<String>,
        #[arg(long)]
        shaderpack: PathBuf,
    },
    /// Check built replay port against its own core, patches and API reports
    VerifyReplayPort {
        #[arg(long)]
        addon: PathBuf,
        #[arg(long)]
        core: PathBuf,
        #[arg(long)]
        mc: String,
        #[arg(long)]
        output: PathBuf,
    },
    /// Generate anchored shader patches from pristine/working trees
    GenReplayPatches {
        /// Optional shader packs (Solas, BSL, RethinkingVoxels, Bliss, Photon)
        packs: Vec<String>,
    },
}

fn detect_project_root(override_root: Option<PathBuf>) -> anyhow::Result<PathBuf> {
    if let Some(root) = override_root {
        return Ok(root.canonicalize().unwrap_or(root));
    }
    let cwd = std::env::current_dir()?;
    if cwd.join("src").is_dir() && cwd.join("tools").is_dir() {
        return Ok(cwd);
    }
    if let Some(parent) = cwd.parent() {
        if parent.join("src").is_dir() && parent.join("tools").is_dir() {
            return Ok(parent.to_path_buf());
        }
    }
    if let Ok(exe) = std::env::current_exe() {
        for ancestor in exe.ancestors() {
            if ancestor.join("src").is_dir() && ancestor.join("tools").is_dir() {
                return Ok(ancestor.to_path_buf());
            }
        }
    }
    Ok(cwd)
}

fn main() -> ExitCode {
    let cli = Cli::parse();
    let root = match detect_project_root(cli.root) {
        Ok(r) => r,
        Err(e) => {
            eprintln!("[ERROR] Could not resolve project root: {e}");
            return ExitCode::FAILURE;
        }
    };

    let result = match cli.command {
        Commands::OrganizeImports {
            targets,
            dry_run,
            check,
            verbose,
        } => organize_imports::run(&root, &targets, dry_run, check, verbose),
        Commands::OrganizeLang {
            targets,
            dry_run,
            check,
            parity,
            audit,
            verbose,
        } => organize_lang::run(&root, &targets, dry_run, check, parity, audit, verbose),
        Commands::Lint {
            targets,
            strict,
            errors_only,
            limit,
        } => lint::run(&root, &targets, strict, errors_only, limit),
        Commands::CheckPatches => patches_check::run(&root),
        Commands::InstallHooks { force } => hooks::install(&root, force),
        Commands::VerifyTargetBundles { mc } => verify_bundles::verify_target_bundles(&root, &mc),
        Commands::SourceBridgeMappings { cache, output } => {
            source_bridge::build(&cache, &output).map(|_| 0)
        }
        Commands::VerifyDomain => addon_checks::verify_domain(&root),
        Commands::VerifyAddonRefactor { mc } => {
            addon_checks::verify_addon_refactor(&root, mc.as_deref())
        }
        Commands::VerifyModernCasters { mc } => addon_checks::verify_modern_casters(&root, &mc),
        Commands::VerifyReplayUi { mc } => addon_checks::verify_replay_ui(&root, mc.as_deref()),
        Commands::VerifySoftTransparency { mc, shaderpack } => {
            addon_checks::verify_soft_transparency(&root, mc.as_deref(), &shaderpack)
        }
        Commands::VerifyReplayPort {
            addon,
            core,
            mc,
            output,
        } => verify_bundles::verify_replay_port(&addon, &core, &mc, &output),
        Commands::GenReplayPatches { packs } => replay_patches::run(&root, &packs),
    };

    match result {
        Ok(code) => ExitCode::from(code),
        Err(e) => {
            eprintln!("[ERROR] {e:#}");
            ExitCode::FAILURE
        }
    }
}
