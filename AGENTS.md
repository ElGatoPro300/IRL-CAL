# AGENTS.md — IRL CAL

This file provides guidance to all AI assistants (Cursor, Antigravity, Claude Code, Codex, Copilot) and developers working in this repository.

## Project Overview

**IRL CAL** (`irlcal`, mod ID `cal`) is a standalone client-focused lighting graphics engine and visual light editor built on top of `irl-core` for Minecraft 1.21.1 (Fabric) and the other versions of `gradle/minecraft-targets.json`. It is also the IRL lights of [BBS CML 3.0](https://github.com/ElGatoPro300/BBS-CML-3.0) (formerly the IRLights addon, mod ID `irlite`), 3.1 or later.

To eliminate legacy technical debt, monolithic UI panels, and mutable global state, the codebase follows the **BBS CML 3.0** engineering standards:
1. Strict **Domain / Adapter** separation and modular class boundaries.
2. **Orchestrator Panels** and **zero-UI processors/renderers** with strict class and method size limits.
3. Full **DRY centralization**, **zero mutable global state**, and complete **localization** across every supported language.

### Ecosystem & Compatibility

- **Core Engine**: `irl-core` (packaged in `libs/irl-core-<version>-<mc>.jar`) owns the shared lighting pipeline (`FramePipeline`, `ShadowEngine`, `Patcher`, `IrlSamplers`).
- **BBS CML Interop**: The code of the former `irlite` addon is part of this mod (`elgatopro300.irlcal.bbs`) and uses the addon API of BBS CML. The `irlite:` ids of its forms and tracks are saved in films: never rename them.
- **Reference Folder**: `open-source/` is kept purely as read-only reference material and is not part of the compiled source sets.

### Changes that need both repositories

IRL CAL and [BBS CML 3.0](https://github.com/ElGatoPro300/BBS-CML-3.0) work together, and some fixes or features need a change in each one (the addon API, the lights of imported projects, the shaders). When a task needs the other repository:

1. **Ask the user** whether they already have BBS CML 3.0 on their PC, and whether you may look for it or they prefer to give you its folder. Do not ask again when the folder is already known.
2. Do not guess the folder, search the disk or clone the repository before they answer.
3. Read the `AGENTS.md` of the other repository before changing it, and follow its rules there.
4. Keep the change of each repository in its own commit, and tell the user which one has to be updated first, or the lowest version that it needs.
5. If they do not have it, finish what can be done here and tell them exactly what is left for the other side.

## ⚠️ Mandatory Engineering Standards (Read First)

ALL AI agents (Cursor, Antigravity, Claude Code, Copilot) and developers **MUST** strictly follow the two-part Feature Development Rules before writing, proposing, or modifying any code:

- **Part 1: Planning Protocol & AI Interaction**
  - Cursor: `.cursor/rules/FEATURE-RULES-PROTOCOL.mdc`
  - Antigravity / Generic: `.agents/rules/feature-rules-protocol.md`
  *(Enforces mandatory Phase 0–4 planning, NO code on first turn, search before create, and interrogation)*

- **Part 2: Architecture & Greenfield Standards**
  - Cursor: `.cursor/rules/FEATURE-RULES-ARCHITECTURE.mdc`
  - Antigravity / Generic: `.agents/rules/feature-rules-architecture.md`
  *(Enforces Domain/Adapter separation, DRY centralization, zero mutable global state, and strict LOC limits)*

## Strategic Roadmap & Architecture Docs

Before implementing or refactoring any subsystem in **IRL CAL**, consult:

1. [`docs/architecture/cal-refactor-plan.md`](docs/architecture/cal-refactor-plan.md) — Incremental refactoring roadmap (`R0`–`R5`), dependency order, and Definition of Done.
2. [`docs/architecture/code-organization.md`](docs/architecture/code-organization.md) — Structural design patterns: Panels as Orchestrators, zero-UI processors, pass pipelines, and Domain/Adapter boundaries.
3. `.cursor/rules/PROJECT-STRUCTURE.mdc` (or `.agents/rules/project-structure.md`) — Short subsystem map; populated as subsystems are refactored and documented. Also see [`docs/architecture/README.md`](docs/architecture/README.md).

### Optional: Cursor + Antigravity CLI (`agy`) mode

When the user explicitly asks for **CLI mode** / **CLI + Cursor** / **modo CLI** (or similar), follow `.cursor/rules/SUBAGENT-AGY.mdc` or `.agents/rules/subagent-agy.md`. Default remains single-agent without invoking `agy`.

## Build Commands

```bash
./gradlew build              # Build the project
./gradlew compileClientJava  # Fast compilation check for main + client sources
./gradlew runClient          # Launch Minecraft client with the mod (primary testing method)
./gradlew jar                # Create JAR artifact only
./gradlew clean              # Clean build directory
```

**Java version.** The build runs with the Java of `gradle/gradle-daemon-jvm.properties` (25, which Fabric Loom and the 26.x targets need), whatever `JAVA_HOME` is. Gradle finds it on the PC or downloads it. Each target still compiles for its own Java (17, 21 or 25, see `gradle/minecraft-targets.json`). Never set `org.gradle.java.home` in the repository: it is a path that only exists on one PC.

There is no automated in-game test suite yet — runtime verification is done via `./gradlew runClient` (with and without Iris shaders). Domain modules must still be designed as pure Java so they can be unit-tested independently later.

**Do not modify gradle configuration** (`gradle/`, `gradlew`, `gradlew.bat`, `gradle.properties`, `build.gradle`) without explicit developer approval — this is an explicit rule from `CONTRIBUTING.md`.

## Code Style (from CONTRIBUTING.md — strictly enforced)

- Braces on new lines: `if (condition)\n{\n    ...\n}`
- All instance field/method access must use `this.`
- Max ~150 lines per method
- Soft limit ~600–800 lines per class (zero god objects)
- Float/Double/Long literals require capital suffixes: `1F`, `2D`, `3L` (omit `.0` on whole numbers unless decimal precision is intended, e.g. `1F`, `0.5F`)
- No `var` keyword; no redundant generic type args: use `new ArrayList<>()` not `new ArrayList<String>()`
- Comments in English; inline body comments use `/* */` not `//`
- Field/method order per class: constants → static fields → instance fields → static constructor → static methods → constructors → instance methods → nested types
- Mandatory import organization: always run `tools/target/release/cal-tools organize-imports` (built from `tools/Cargo.toml`) on every code change to enforce strict import ordering.
- **Rust developer tools (`tools/`):** Developer CLI utilities (`organize-imports`, `organize-lang`, `verify-target-bundles`, `verify-domain`, etc.) live in the standalone Rust crate at `tools/Cargo.toml` (`cal-tools`). Build once with `cargo build --release --manifest-path tools/Cargo.toml`. If Rust (`cargo`/`rustc`) is not found in `PATH` (nor in `~/.cargo/bin`), **do not** install it silently and do not recreate Python scripts — ask the user whether they want you to install Rust or if they prefer to install it manually.
- No pure AI-generated unreviewed code (must be understood, architected, and tested).

## Mandatory Localization Rule — All AI Assistants

This rule applies to all AI assistants and developers, including UI widgets, tooltips, notifications, and exported data.

- All developer-authored user-facing labels, tooltips, dialogs, notifications, default content, and enum descriptions must use centralized `CALKeys` / `IKey` (`L10n`) backed by localization JSON files under `src/client/resources/assets/cal/assets/strings/` (for editor UI) and `src/main/resources/assets/cal/lang/` (for Minecraft keybinds/registry strings). Never hardcode displayed English or other natural-language text in Java or concatenate translated sentence fragments.
- Every added or changed translation key must be supplied in **every supported language** in the same change (`en_us`, `es_es`, `fr_fr`, `pt_br`, `pt_pt`, `ru_ru` in `assets/cal/assets/strings/`, and every language file present in `assets/cal/lang/`). English-only fallback copies, empty translations, and placeholders in non-English locales are prohibited.
- Review each translation in its actual target language: meaning, terminology, grammar, native script, formatting, and substitution placeholders. Parity checks do not establish linguistic correctness. If a translation cannot be verified confidently, explicitly report the uncertainty; never mark an English copy as a completed translation.
- Run `tools/target/release/cal-tools organize-lang --parity`, check JSON validity and placeholder parity, and inspect the changed strings for accidental English contamination. Verify language switching and translated UI labels in the client before reporting a localization change complete.
- Proper names, standard technical identifiers, file paths, serialized keys, and text supplied or imported by the user are data rather than developer-authored UI messages. Preserve these values; localize the surrounding labels and built-in defaults.

## Names of Minecraft and Versions

- All the code uses the **official (Mojang) names**, in every version. Do not add Yarn names, also not in the text targets of mixins or in comments.
- `src/client` is compiled for all the versions. A game member that Mojang renamed between versions goes in `GameNames` (`src/platform/names120`, `names1214` and `names12111`, chosen by `namesAdapter` in `gradle/minecraft-targets.json`).
- `-PcmlJar=<jar>` builds with a local BBS CML of that version, also for 26.x. `-PlibDir=<folder>` takes it from `<folder>/<version>/`, and is the one for `buildAll`.

## Core Architectural Boundaries

### Module Split
- `src/main/java/` — Mod entrypoint (`CALLights`), shared/common definitions, and pure engine-agnostic domain models when shared.
- `src/client/java/` — Client lifecycle, rendering, gizmos, shaders/cookies, mixins, and editor UI.

### Domain vs Adapter Rule
- **Domain Layer**: Light models, animation tracks, keyframes, interpolation, undo snapshots, ray/drag/Euler math, and DTOs. Must be pure Java (plus JOML where applicable) with **zero** `net.minecraft.*`, `com.mojang.*`, or `net.irisshaders.*` imports.
- **Adapter Layer**: OpenGL state, Minecraft renderers, `PoseStack` / `BufferBuilder`, `Minecraft` hooks, Iris/Sodium integrations, file I/O, and screen/widget rendering.
