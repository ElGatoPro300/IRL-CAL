# Stage C — Native Vulkan lighting on Minecraft 26.4

Status: **C0–C5 done (2026-12-22)**. Follows Stages A and B of
[mc-26.4-port-plan.md](mc-26.4-port-plan.md).

Everything below comes from reading Minecraft 26.4, Iris 1.12.5+26.4.1, BBS CML
(branch `26.4`) and CAL itself. Items marked **(unverified)** have not been
tested in game; the C0 spike exists to settle them.

## Phase 0 — Impact analysis

### Problem

On Vulkan, the default backend of 26.4, CAL draws nothing. The IRL-patched
shaderpack also fails to load, so Iris turns shaders off for the player.
BBS CML already removed its own OpenGL path on 26.4 and only uses Minecraft's
RenderPearl API, so relying on the OpenGL backend is not a long-term option.

### What each API offers

| Need | Minecraft RenderPearl | Iris `RenderBackend` on Vulkan |
|---|---|---|
| Uniform buffers, 2D textures, depth targets, mip views | Yes | Uses RenderPearl |
| Storage buffers (SSBO) | No | Yes, `createStorageBuffer`; accepts `writeToBuffer` |
| Array and cube-array textures | No, creation throws | Samplers yes; `VulkanImage` always has 1 layer |
| Compute | No | Yes, `createComputePipeline`, tied to a pack's `PackSamplers` |

RenderPearl code runs on both backends. Neither API covers array textures, so
those need a small Vulkan adapter of our own. It can plug in cleanly:
`SamplerHolder.TextureBinding` takes any `IrisImage`, which is an interface.

### Why the patched pack fails today

`CompositeProgram` accepts storage buffers, samplers and images, but rejects
every uniform block except `iris_Uniforms`. `IrliteVlGlobals` is a `uniform`
block. Fixing only that would expose the next two failures:

1. `IrliteLights` (binding 7) and `IrliteCluster` (binding 6) resolve through
   `ShaderStorageBufferHolder`, which only knows the pack's `bufferObject.N`.
2. `ProgramSamplers.finish()` throws on any `irl_*` sampler nobody registered.

`IrlResourceFilter` avoids all this on OpenGL by hiding the resources and
binding them by hand. It is skipped on Vulkan, and must stay skipped: Vulkan
descriptors have to be declared to Iris.

### CAL code involved

About 39 files (10,800 lines) in the 26.4 source set touch OpenGL:

| Group | Main classes | GL features |
|---|---|---|
| Overlays | `GlDraw`, `GlProgram`, gizmo passes, `LightGuideRenderer`, `FlarePass` | Simple draws |
| Light data | `LightBuffer`, `ClusterGridBuffer`, `VlGlobalsBuffer` | 2 SSBOs, 1 UBO |
| Pack textures | `CookieArrayBase`, `BlueNoiseTexture`, `IrlSamplers` | 2D array, 2D |
| Shadow depth | `ShadowRenderer`, `RawBlockShadows`, `RawDepthPrograms`, `DepthTileAtlas` | 2D depth atlases, copies |
| Shadow filters | `Spot`/`PointShadowPyramid`, `Spot`/`PointShadowEvsm` | Compute, 2D and cube arrays |
| BBS glue and profiler | `ReplayOutlineContext`, `BbsSoftTransparency`, `ProfileSession` | State queries, timers |

Light models, cluster building, tile allocation and caster selection are
mostly CPU work and should be reusable.

**Blast radius:** 26.4 rendering, `irlite` interop (`IrlSamplers`, `IrlBlocks`
and the GLSL contract) and the `.irlights` patches. Targets up to 26.3 must not
change behavior.

## Phase 1 — Blueprint

### Design

- **Contract unchanged where possible.** The `.irlights` GLSL keeps its names
  and layouts. Differences are applied in memory, only on Vulkan.
- **Globals become a storage buffer on Vulkan.** Rewrite
  `layout(std140, binding = 7) uniform IrliteVlGlobals` to
  `layout(std430, binding = N) readonly buffer IrliteVlGlobals` before Iris
  discovers resources. Every member is a `vec4` or `uvec4`, so offsets are the
  same. `N` must be free: 7 is already `IrliteLights`.
- **Iris owns the storage buffers.** Add CAL's three buffers to the holder when
  Iris builds it, also for packs without any `bufferObject`. Iris then handles
  allocation, descriptors and release; CAL writes the contents each frame. If a
  pack already uses one of those indices, CAL logs it and disables itself for
  that pack.
- **Samplers are registered, not hidden.** CAL registers each `irl_*` sampler
  with `ProgramSamplers` before `finish()`.
- **First shadows without arrays.** `IRLITE_SHADOW_PYRAMID` and
  `IRLITE_SHADOW_PREFILTER` are compile-time defines. With both off, shadows
  only need two 2D depth atlases and use the existing PCSS/PCF path. No
  compute, no array textures, no `samplerCubeArray`.
- **Boundaries.** Core code asks for buffers, textures and depth passes through
  small interfaces. OpenGL and Vulkan implementations live in the platform
  adapters. No `org.lwjgl.vulkan` outside one adapter package.

### Stages

Each stage compiles all 9 targets, is tested on 26.4.1 with Vulkan, and leaves
the game usable if we stop there.

#### C0 — Spike: go or no-go

Throwaway branch. Goal: **one unshadowed point light visible on Vulkan** with
the patched Complementary pack.

- Rewrite the globals block, inject the three buffers, register the samplers.
- Turn shadows, cookies and volumetric shadows off through the pack defines.
- Upload one hard-coded light.

It must answer:

1. Does Iris accept injected buffers in composite and world programs?
2. Where can the defines be forced: Iris shader options, or an `#ifdef` in the
   patches (which would mean regenerating users' packs)?
3. Does the pack compile to SPIR-V with the IRL code included?
4. Does BBS CML's own `discover` hook interfere, as it did on OpenGL?

**No-go:** if Iris cannot take the buffers without replacing its Vulkan binding
code, stop and discuss options before going further.

**Result: go.** Run on 26.4.1, Iris 1.12.5, Complementary Reimagined r5.10.1,
one NVIDIA GPU. The world's 23 visible point and spot lights were uploaded
every frame. Spot lights were visible on terrain and mobs, with and without
BBS CML. Prototype: branch `spike/vulkan-c0`, class `VulkanSpike`; do not merge.

1. **Yes.** The buffers were added through `ShaderPack.getBufferObjects()` and
   written with `CommandEncoder.writeToBuffer` before `renderLevel`. No Iris
   Vulkan code was replaced. Globals use binding 5, cluster 6, lights 7.
2. **Partly answered.** `#undef` under `#ifdef IRIS_VULKAN` in
   `irlite_lights.glsl` works, but the spike edited the test pack by hand.
   Shader options were not tried. C2 must choose between changing the
   `.irlights` files (users re-patch) and editing the source in memory.
3. **Yes**, with `IRLITE_SHADOWS` and `IRLITE_COOKIE` off. No sampler had to be
   registered: Iris did not reject `irl_blueNoise`, but it does not hold the
   real blue noise yet.
4. **No interference seen.** The globals are rewritten at the input of
   `VulkanShaderPatcher.patch`, which discovery and final patching share.

Not covered: Vulkan validation layers, other packs, other GPU vendors, area
lights, clustering (its header stays zero, so every light is tested per pixel),
resizing, pack reload and dimension changes.

The spike also exposed a crash unrelated to Vulkan: `IrliteMixinPlugin` applied
`ReplayDrawUniformMixin` without BBS CML installed. The fix is on this branch and
belongs on `master`.

#### C1 — Editor overlays (done)

- `NativeOverlay` (common) is the seam; `core/platform/pearl` in `coreGl264`
  implements it with RenderPearl pipelines. `OverlayStyle` replaces the raw
  depth, blend and cull calls, and `OverlayScope` saves OpenGL state or flushes.
- 26.4 uses it on **both** backends: with raw OpenGL the flares and guides did
  not reach the screen on this version.
- 26.4 builds the interface before the world, so the gizmo is drawn after the
  world there instead of from the editor screen.
- Lines are one pixel wide.

**Result:** gizmo, light icons, guides and flares work on Vulkan with shaders,
and without shaders and BBS CML. Flares and guides also checked on OpenGL.

#### C2 — Lights without shadows (done)

- `NativeLightBackend` (common) is the seam; `core/platform/vulkan` in
  `coreGl264` implements it. `LightBlock` hides OpenGL or native storage from
  the light, cluster, globals and profile buffers.
- Cookies use our own layered texture (`LayeredTexture`), blue noise a tiled
  one-layer mask. Shadow samplers get cleared placeholders, and the
  `imageCubeArray` device feature is enabled, so the patched pack loads
  **unmodified**: no define had to be turned off.
- `LightBackendGate.available()` means "lights can be drawn";
  `LightBackendGate.openGl()` still guards what is not ported.

**Result:** a fixed scene with a point, a spot with cookie, an area light and
an unshadowed point looks the same on Vulkan and OpenGL (cookie, clusters and
volumetrics included), with and without BBS CML. Tested with Complementary
Reimagined on one NVIDIA GPU, without validation layers.

#### C3 — Shadows (done)

- `NativeShadows` and `NativeDepthAtlas` (common) are the seam. `PearlShadows`
  queues the draws of a tile and opens one depth-only pass when the tile ends,
  because nothing can be uploaded while a pass is open.
- The vertex shader turns OpenGL's -1..1 clip range into 0..1, so the atlas
  stores the same depth the GLSL already decodes. Tiles keep their orientation.
- BBS CML models bring their own pipelines, which need a color image and
  Minecraft's reversed depth. They are drawn into a `CasterTarget` through CML's
  `OffscreenTarget`, and a small pass merges its depth into the tile.
- Without the filters of C4 the GLSL falls back to its slower sampling.

**Result:** shadows of houses, crops and the player on Vulkan; houses and crops
match OpenGL. On 26.4 with **OpenGL**, BBS CML models cast no shadow: CML no
longer draws into the framebuffer CAL binds. Not fixed, since CML only supports
Vulkan there.

#### C4 — Shadow filters (done)

- RenderPearl has no compute, so `PearlSpot*` and `PearlPoint*` redo the four
  filters as fragment passes. `NativeShadowFilter` is the seam.
- A pass may not read the texture it draws to, not even another mip, nor draw
  to a texture with layers. Those parts are drawn to a flat scratch image and
  copied; the six faces of a point light go in one pass, laid out 3x2.
- `samplerCubeArray` works on the GPU we tested (NVIDIA). Others are untested.
- Iris merges equal samplers into one slot when the pack loads, so the filter of
  an `irl_*` sampler is fixed by name in `VulkanSamplers` and never changes.

**Result:** in the wide penumbra scene the mean difference from OpenGL is 2.4
of 255. GPU cost was not measured.

#### C5 — BBS parity and cleanup (done)

- **Profiler:** queries sit behind `GpuTimer`: `GlTimer` (elapsed time
  queries) and `PearlTimer` (pairs of RenderPearl timestamps). Turning the
  profiler on used to call OpenGL directly, whatever the backend.
- **VRAM budget:** `NativeLightBackend.freeVideoMemory()` asks Vulkan's memory
  allocator, so the budget now works on every vendor there. Memory used by
  other programs may not be counted.
- **Soft transparency needs nothing.** Each Vulkan pipeline has its own blend
  per output, so Iris locks nothing. Forcing the surface blend, as OpenGL does,
  was tried and corrupts Bliss, which keeps packed data in that output.
- **Tested in game on Vulkan:** Complementary, EuphoriaPatches, BSL, Bliss,
  Photon, Solas, Rethinking Voxels and AstraLex; without BBS CML; shaders off;
  shaders toggled in game; BBS model blocks, opaque and translucent, with shadows.
- **The notice stays**, for backends without an implementation (26.3 on Vulkan).
- **The OpenGL path of 26.4 stays** until question 1 is answered.

GPU cost of the same scene (RTX 5060, 1280x720, 5 point faces and 1 spot
updated per frame):

| Pass | Vulkan | OpenGL |
|---|---|---|
| All shadow work | 3.2 ms | 1.6 ms |
| of which point moments | 2.05 ms | 0.90 ms |
| Volumetrics (`deferred2`) | 0.86 ms | 0.76 ms |

Known limits:

- Translucent BBS forms are invisible with Photon, on both backends.
- Not checked: replay outline id in game, validation layers, other GPUs,
  resizing, dimension change, shadow quality changes.

### Order

C0 decides whether C2–C5 happen as designed. C1 is useful either way, so it can
run before, after or in parallel. C2 → C3 → C4 are sequential. C5 closes.

### Risks

| Risk | Mitigation |
|---|---|
| Iris internals change between versions | Keep every hook in one adapter; pin Iris in the target |
| CML and CAL hook the same Iris methods | `@ModifyReturnValue`, never cancel; test with and without CML |
| Vulkan errors crash the driver instead of throwing | Develop with validation layers; Iris offers OpenGL after repeated crashes |
| Defines forced on Vulkan do not reach packs already patched | Settle in C0 before touching `.irlights` files |
| Shadow cost without filters | Measure in C3; lower default tile count on Vulkan if needed |

### Definition of done

- 26.4.1 on Vulkan with the patched packs: lights, cookies, volumetrics and
  shadows match OpenGL screenshots of the same scene.
- No Vulkan validation errors in a normal session.
- Editor, gizmo, guides and flares work with shaders on and off.
- Standalone CAL and CAL with BBS CML both work.
- Targets up to 26.3 unchanged.

## Phase 2 — Open questions

1. **OpenGL on 26.4:** once Vulkan reaches parity, drop CAL's OpenGL path on
   26.4 as CML did? *Recommendation: yes, but only after C5; keep both until
   then, since OpenGL is the only one that works today.*
2. **Partial releases:** ship C1, C2 and C3 as they land, with a notice about
   what is missing, or wait for parity? *Recommendation: ship from C2.*
3. **26.3 on Vulkan:** include it? *Recommendation: no. It is opt-in there and
   Stage B already keeps it safe.*
4. **`irlite`:** does it need a 26.4 Vulkan version too? If so, its sampler and
   block contract must be agreed before C2.
