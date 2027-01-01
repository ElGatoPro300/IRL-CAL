# Legacy addon scripts (not maintained)

Copied from the old `bbs-irlights-addon-cml-port` repository. They were written against its source layout (`qualet.irlite`, `src/domain`, `lib/<mc>/`) and are **not adapted** to IRL CAL: most `verify-*` scripts, fixtures and profilers will fail until their paths and packages are rewritten. Their fixtures also keep the Yarn names of Minecraft, which the code no longer uses. Do not use them as passing evidence for the current code.

Not copied on purpose:
- `organize_imports.py`, `organize_lang.py`, `source_bridge`, `verify-target-bundles.py`: IRL CAL already has its own versions in `tools/`.
- `sync-memory.py`: it mirrored one developer's local Claude memory folder.

The `gen-*-patch.ps1` generators and `release.ps1` are the most likely to be worth porting first.
