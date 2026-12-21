# Iris 1.12+ Shader Compatibility & Migration Guide (Handoff from BBS CML 3.0)

> **Context:** BBS CML 3.0 (`26.3`, branch `26.3-iris-1.12`) has migrated to **Sodium `mc26.3-0.9.4-fabric`** and **Iris `1.12.3+26.3-fabric`** (OpenGL backend).
> This document explains:
> 1. Why existing `*_IRLCAL` shaderpacks currently fail to compile on stock Iris 1.12+ (both OpenGL and Vulkan) when IRL-CAL is not installed.
> 2. How to make all `.irlights` patches self-contained and 100% compatible with stock Iris 1.12+ (OpenGL **and** Vulkan) using a compile-time macro guard (`#ifdef IRLITE_MOD_PRESENT`).
> 3. What Java/Mixin changes the **IRL-CAL** mod itself needs when upgrading its `26.3` target in `gradle/minecraft-targets.json` from Iris `1.11.7` / Sodium `0.9.2` to Iris `1.12.3` / Sodium `0.9.4`.
> 4. How IRL-CAL coexists with BBS CML 3.0's `IrisExternalResources` fallback layer.

---

## 1. Root Cause: Why `*_IRLCAL` Packs Fail on Stock Iris 1.12+

In Iris `<= 1.11.x`, unrecognized uniforms, UBOs, SSBOs, and custom samplers declared in GLSL were silently tolerated by the OpenGL shader compiler (unbound samplers simply returned `vec4(0)` and unused/unbound SSBO/UBO blocks did not abort shaderpack loading).

Starting with **Iris 1.12** (RenderPearl backend with OpenGL + Vulkan support), **every shaderpack program** passes through `VulkanShaderPatcher` -> `VulkanResourceTransformer` -> `ShaderResourceLayout` -> `ProgramSamplers` / `PackSamplers` on **both OpenGL and Vulkan**. Any resource declared in GLSL that Iris does not know about aborts compilation or fails validation.

Currently, all 9 `.irlights` patch files under `src/client/resources/assets/cal/assets/patches/` (e.g. `complementaryreimagined.irlights`, `bsl.irlights`, `photon.irlights`, etc.) and `vanilla_v1.0_IRLCAL` inject the following declarations **unconditionally** (with no `#ifdef` guard):

- **SSBOs:**
  - `layout(std430, binding = 7) buffer IrliteLights { ... };`
  - `layout(std430, binding = 6) buffer IrliteCluster { ... };`
- **UBO:**
  - `layout(std140, binding = 7) uniform IrliteVlGlobals { ... };` (plus `#extension GL_ARB_uniform_buffer_object` and `#extension GL_ARB_shading_language_420pack`)
- **12 Custom Samplers (including array types unsupported by Iris's `TextureType`):**
  - `sampler2DArray`: `irl_cookieArray`, `irl_pointShadowPyramid`, `irl_pointShadowPyramid1`, `irl_pointShadowPyramid2`
  - `samplerCubeArray`: `irl_pointEvsm`, `irl_pointEvsm1`, `irl_pointEvsm2`
  - `sampler2D`: `irl_spotShadowAtlas`, `irl_pointShadowAtlas`, `irl_spotShadowPyramid`, `irl_spotEvsm`, `irl_blueNoise`

Because these declarations are unconditional:
- On **stock Iris 1.12 OpenGL** (without BBS 3.0's temporary fallback): shaderpack loading fails with unknown descriptor/sampler/buffer errors.
- On **stock Iris 1.12 Vulkan**: SPIR-V / `VulkanResourceTransformer` rejects the unrecognized `binding = 6/7` blocks and `sampler2DArray`/`samplerCubeArray` descriptors immediately.
- In contrast, unpatched stock packs (like vanilla Complementary) compile cleanly on both OpenGL and Vulkan in Iris 1.12.

---

## 2. Recommended Shader Patch Architecture: `#ifdef IRLITE_MOD_PRESENT`

To preserve the expected behavior where a `*_IRLCAL` shaderpack works identically to the stock shaderpack whenever IRL-CAL is absent (on **both** Iris 1.12 OpenGL and Vulkan), and activates IRL-CAL dynamic lighting when IRL-CAL is present:

### 2.1 Macro Injection in the IRL-CAL Mod
When IRL-CAL is loaded on a supported backend, inject a standard Iris preprocessor define:

```glsl
#define IRLITE_MOD_PRESENT 1
```

- Hook into Iris's shaderpack preprocessor/environment defines (`StandardMacros` or `JcppProcessor` / `ShaderPack` defines list) **only when IRL-CAL's GPU light backend is active** (e.g., on OpenGL today, or on Vulkan once a Vulkan backend is implemented).
- When IRL-CAL is not installed — or when running on a backend where IRL-CAL is disabled — `IRLITE_MOD_PRESENT` is **not defined**.

### 2.2 Guarding All `.irlights` Patch Blocks
In every `.irlights` patch file (and `vanilla_v1.0_IRLCAL`), wrap all IRL-CAL declarations and helper bodies with `#ifdef IRLITE_MOD_PRESENT`:

```glsl
#ifdef IRLITE_MOD_PRESENT
#extension GL_ARB_uniform_buffer_object : enable
#extension GL_ARB_shading_language_420pack : enable

layout(std430, binding = 7) readonly buffer IrliteLights { ... };
layout(std140, binding = 7) uniform IrliteVlGlobals { ... };
layout(std430, binding = 6) readonly buffer IrliteCluster { ... };

uniform sampler2DArray irl_cookieArray;
uniform sampler2D irl_spotShadowAtlas;
uniform sampler2D irl_pointShadowAtlas;
uniform sampler2D irl_spotShadowPyramid;
uniform sampler2DArray irl_pointShadowPyramid;
uniform sampler2DArray irl_pointShadowPyramid1;
uniform sampler2DArray irl_pointShadowPyramid2;
uniform sampler2D irl_spotEvsm;
uniform samplerCubeArray irl_pointEvsm;
uniform samplerCubeArray irl_pointEvsm1;
uniform samplerCubeArray irl_pointEvsm2;
uniform sampler2D irl_blueNoise;

/* ... full IRL-CAL lighting & volumetric implementation ... */
#endif
```

And at every injection call site inside stock shader files (`gbuffers_*`, `deferred*`, `composite*`, `dh_*`):

```glsl
#ifdef IRLITE_MOD_PRESENT
    /* existing IRL-CAL lighting / volumetric call */
#endif
```

(Or provide zero-cost no-op stubs in an `#else` branch if call sites expect a function symbol.)

### 2.3 Result
- **Without IRL-CAL (or on Iris 1.12 Vulkan before IRL-CAL supports Vulkan):** the preprocessor strips all `IrliteLights` / `IrliteVlGlobals` / `IrliteCluster` blocks and all 12 `irl_*` samplers before `VulkanShaderPatcher` ever sees the GLSL. The `*_IRLCAL` pack compiles 100% natively on **both OpenGL and Vulkan**, behaving identically to the stock pack.
- **With IRL-CAL active:** `IRLITE_MOD_PRESENT` is defined and the full IRL-CAL pipeline activates automatically with zero duplicate shaderpacks needed.
- **Bonus for Vulkan readiness:** Avoid `#extension GL_ARB_shading_language_420pack` / `GL_ARB_uniform_buffer_object` outside `#ifdef IRLITE_MOD_PRESENT` (Vulkan GLSL 450 does not need or want legacy ARB extensions), and consider adding `readonly` on `IrliteLights`/`IrliteCluster` SSBOs so Iris 1.12 does not treat them as storage-write barriers.

---

## 3. Java & Mixin Migration Checklist for IRL-CAL on MC `26.3` (Iris `1.12.3`)

In `IRL-CAL/gradle/minecraft-targets.json`, target `26.3` currently pins:
- `sodium`: `mc26.3-0.9.2-fabric` -> update to **`mc26.3-0.9.4-fabric`**
- `iris`: `1.11.7+26.3-fabric` -> update to **`1.12.3+26.3-fabric`**

Iris `1.12.3` replaced `net.irisshaders.iris.gl.program.*` and `net.irisshaders.iris.gl.sampler.*` with RenderPearl-based `ProgramSamplers` / `PackSamplers` / `GlShaderBindings`. Key IRL-CAL classes/mixins that must be adapted:

1. **`ProgramSamplersBuilderMixin` (`src/client/java/elgatopro300/irlcal/client/mixin/iris/ProgramSamplersBuilderMixin.java`)**
   - **Removed target:** `net.irisshaders.iris.gl.program.ProgramSamplers$Builder` no longer exists.
   - **Iris 1.12 replacement:**
     - Descriptor registration & layout planning now happens via `net.irisshaders.iris.pipeline.transform.vulkan.VulkanShaderPatcher` / `VulkanResourceTransformer` -> `ShaderResourceLayout` (descriptors with `Kind.SAMPLER`, `Kind.UNIFORM_BUFFER`, `Kind.STORAGE_BUFFER`).
     - Sampler binding plans live in `net.irisshaders.iris.samplers.PackSamplers` and `net.irisshaders.iris.samplers.ProgramSamplers` (which take `GpuTextureView` + `GpuSampler` / `TextureAccess` rather than raw GL int texture IDs).
     - On OpenGL, actual GL texture/buffer binding happens in `net.irisshaders.iris.opengl.GlShaderBindings#bind(ProgramSamplers, DrawUniforms)` and `GlRenderBackend$GlPackResources`.

2. **`SamplerBindingCubeArrayMixin` (`src/client/java/elgatopro300/irlcal/client/mixin/iris/SamplerBindingCubeArrayMixin.java`)**
   - **Removed target:** `net.irisshaders.iris.gl.sampler.SamplerBinding` no longer exists.
   - **Iris 1.12 replacement:**
     - Iris's `TextureType` enum still does not natively include `TEXTURE_2D_ARRAY` or `TEXTURE_CUBE_MAP_ARRAY` (`GL_TEXTURE_2D_ARRAY = 0x8C1A`, `GL_TEXTURE_CUBE_MAP_ARRAY = 0x9009`).
     - Bind `irl_cookieArray`, `irl_pointShadowPyramid*` (`GL_TEXTURE_2D_ARRAY`), and `irl_pointEvsm*` (`GL_TEXTURE_CUBE_MAP_ARRAY`) inside an `@Inject` on `GlShaderBindings#bind` (using the assigned texture unit from `GlShaderBindings.bindings` / `ShaderResourceLayout.descriptors()`), making sure to restore/respect `GlStateManager._activeTexture` so RenderPearl's GL state cache stays coherent.
     - Note: in MC 26.3 / RenderPearl, `GlStateManager` lives in `com.mojang.renderpearl.backend.opengl.GlStateManager` (not `com.mojang.blaze3d.opengl.GlStateManager`).

3. **`IrlSamplers`, `LightBuffer`, `VlGlobalsBuffer`, `ClusterGridBuffer`**
   - UBO/SSBO binding points: Iris 1.12's `GlShaderBindings` binds UBOs (`GL_UNIFORM_BUFFER`) and SSBOs (`GL_SHADER_STORAGE_BUFFER`) using `glBindBufferRange` / `glUniformBlockBinding` / `glShaderStorageBlockBinding` based on `ShaderResourceLayout.descriptors()`.
   - Make sure `IrliteLights` (SSBO 7), `IrliteCluster` (SSBO 6), and `IrliteVlGlobals` (UBO 7) do not collide with Iris's auto-assigned block bindings in `GlShaderBindings` (either keep their explicit `binding = 6/7` or read the resolved binding index from `GlShaderBindings.bindings`).
   - Whenever IRL-CAL creates or uploads raw GL textures/buffers, do not leave stale texture bindings on `GL_TEXTURE0` without syncing `GlStateManager._bindTexture(...)` (RenderPearl caches `TEXTURES[unit].binding` and can hit `GL_INVALID_OPERATION` if raw `GL11.glBindTexture` diverges from the cache).

4. **Other Iris Mixins to Re-verify on `1.12.3`**
   - Audit all mixins in `elgatopro300.irlcal.client.mixin.iris.*` (such as `CompositeRendererTimerMixin`, `ReplayUniformMixin`, and any `IrisRenderingPipeline` / `ExtendedShader` / `HandRenderer` hooks):
     - `ExtendedShader` is no longer a `GlProgram`; it wraps `GlGraphicsShader` / `FrontendRenderPipeline` overrides.
     - Uniforms now flow through `FrameUniforms` (`iris_FrameUniforms`), `DrawUniforms`, `BufferUniformHolder`, and `GlLooseUniforms` (OpenGL) instead of `GlProgram` / `UniformHolder` GL locations.
     - `TextureTracker` and `PBRTextureManager` now track `GpuTexture` instead of raw `int` GL texture IDs.
     - `DepthCopyStrategy` was removed (replaced by RenderPearl texture copies).

---

## 4. Compatibility Contract with BBS CML 3.0 (`IrisExternalResources`)

To keep existing `*_IRLCAL` shaderpacks working immediately during the `26.3` Iris 1.12 transition (even before all packs are updated with `#ifdef IRLITE_MOD_PRESENT`), BBS CML 3.0 currently includes a fallback compatibility helper (`mchorse.bbs_mod.utils.iris.IrisExternalResources`):

- **What BBS 3.0's fallback does (OpenGL only):**
  - Recognizes undeclared shaderpack UBOs, SSBOs, and samplers (such as `IrliteLights`, `IrliteVlGlobals`, `IrliteCluster`, `irl_*`) during `VulkanShaderPatcher` / `ShaderResourceLayout` construction so Iris 1.12 does not abort compilation.
  - Preserves explicit `binding = N` indices and allocates zero-filled fallback UBO/SSBO buffers and 1x1 black fallback textures (`2D`, `2D_ARRAY`, `CUBE_MAP_ARRAY`) **only when no real buffer/sampler is already bound**.
- **Coexistence guarantee when IRL-CAL runs alongside BBS 3.0:**
  - For UBOs/SSBOs, BBS checks `GL_UNIFORM_BUFFER_BINDING` / `GL_SHADER_STORAGE_BUFFER_BINDING` at the target slot before binding a fallback dummy buffer, so **if IRL-CAL binds real buffers to SSBO 6/7 and UBO 7, BBS will NOT overwrite them**.
  - For samplers, BBS checks whether Iris's `PackSamplers` / `ProgramSamplers` already manages the sampler; once IRL-CAL registers `irl_*` samplers in Iris 1.12 (or binds them after `GlShaderBindings#bind`), IRL-CAL's real textures take precedence.
  - Once `.irlights` patches are guarded with `#ifdef IRLITE_MOD_PRESENT`, stock Iris 1.12 (both OpenGL and Vulkan) will compile `*_IRLCAL` packs cleanly with zero fallback needed when IRL-CAL is absent, and BBS's fallback remains harmlessly dormant.
