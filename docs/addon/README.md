# Legacy addon documentation (historical)

These documents were written for the standalone `bbs-irlights-addon-cml-port` repository (mod ID `irlite`, package `qualet.irlite`), which was merged into IRL CAL on 2026-11-29 (`5f06d28`) and no longer exists.

They are kept as design history and as a record of verification limits. They are **not** a description of the current code:

- Package names (`qualet.irlite`, `org.qualet.irl`) are now `elgatopro300.irlcal`.
- The CML mixins described here were replaced by the CML addon API 3 (`b3b00c2`).
- The file paths, `-Pmc=` targets and `tools/` scripts they cite refer to the old tree.

The current sources of truth are [`../architecture/cal-refactor-plan.md`](../architecture/cal-refactor-plan.md) and [`../architecture/code-organization.md`](../architecture/code-organization.md).


## Where the cited classes live now

Class names in these documents are unchanged; only the packages moved. Packages below are relative to `elgatopro300.irlcal` (sources under `src/client/java` unless marked *main*). `RenderApi` now has one copy per Minecraft target under `src/platform/mc*/client/java/elgatopro300/irlcal/bbs/platform/`.

| Class | Package |
|---|---|
| `AbstractLightFormRenderer` | `bbs/client/forms` |
| `BbsMobSilhouette` | `bbs/client/light` |
| `BbsModelSilhouette` | `bbs/client/light` |
| `BbsSilhouetteBridge` | `bbs/client/light` |
| `BbsSoftTransparency` | `bbs/client/light` |
| `CasterBounds` | `core/light/shadow` |
| `CasterCollector` | `core/light/shadow` |
| `CasterGeometry` | `core/light/shadow` |
| `ClientRuntime` | `bbs/client/runtime` |
| `ConfigValues` | `bbs/config (main)` |
| `CookieArray` | `bbs/client/light/cookie` |
| `IRLightsUIKeys` | `bbs/client/ui` |
| `IRLiteBbsCasterSource` | `core/light/shadow` |
| `IrliteBbsCompat` | `bbs/client/ui/forms/editors/panels` |
| `IrliteConfig` | `bbs (main)` |
| `LightCollector` | `bbs/client/light` |
| `LightEffects` | `bbs/forms (main)` |
| `LightForm` | `bbs/forms (main)` |
| `LightFramePipeline` | `light` |
| `LightGuideRenderer` | `bbs/client/forms` |
| `LightTrackLayout` | `bbs/client/ui/replays` |
| `PatchOperations` | `bbs/client/patcher` |
| `PatcherController` | `bbs/client/ui/patcher` |
| `PointLightForm` | `bbs/forms (main)` |
| `ProfileHud` | `bbs/client/diag` |
| `ProfileSession` | `bbs/client/diag` |
| `ReplayOutlineContext` | `bbs/client/light` |
| `ReplaySelection` | `bbs/client/light` |
| `SpotGuideDrag` | `bbs/client/forms` |
| `SpotlightForm` | `bbs/forms (main)` |
| `TimingStats` | `bbs/client/diag` |
| `UIPatcherSection` | `bbs/client/ui/patcher` |
| `UIReplaySelectionKeyframeFactory` | `bbs/client/ui/replays` |
| `VlProfiler` | `bbs/client/diag` |

**Replaced, no longer present under these names:**

- `IrliteClient` → `CALLightsClient` (client entrypoint) and `bbs/client/IrlightsClientAddon` (CML addon).
- `ExtraFormSectionMixin`, `FormUtilsClientMixin`, `ReplaySelectionTrackMixin`, `UIKeyframeSheetMixin` and the other CML mixins → CML addon API 3 (`b3b00c2`).
- `ReplaySelection` serialization lives in `bbs/io/ReplaySelectionCodec` (main).

Scripts cited as `tools/<name>` now live in `tools/addon/`, except `organize_imports.py`, `organize_lang.py` and `verify-target-bundles.py`, which IRL CAL provides in `tools/`. `tools/verify-overlays.ps1` belonged to irl-core and is not in this repository. Machine-specific paths such as `C:/Users/qualet/...` are left as written.
