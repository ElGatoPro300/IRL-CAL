package elgatopro300.irlcal.light;

import elgatopro300.irlcal.bbs.client.BbsRuntimeBridge;
import elgatopro300.irlcal.bbs.client.diag.VlProfiler;
import elgatopro300.irlcal.bbs.client.runtime.ClientRuntime;
import elgatopro300.irlcal.bbs.platform.RenderApi;
import elgatopro300.irlcal.core.light.FramePipeline;
import elgatopro300.irlcal.core.light.iris.IrisShadersState;
import elgatopro300.irlcal.core.platform.CalRenderBackend;
import elgatopro300.irlcal.gizmo.LightGizmo;
import elgatopro300.irlcal.graphics.MainTargetScope;
import elgatopro300.irlcal.graphics.WorldCapture;
import elgatopro300.irlcal.light.flare.FlareRenderer;

import net.fabricmc.loader.api.FabricLoader;

import org.joml.Matrix4f;

/**
 * Shared frame pipeline orchestrator invoked by version-specific {@code GameRendererLightMixin}
 * and {@code CapturedRenderingStateClusterMixin} across all supported Minecraft versions.
 */
public final class LightFramePipeline
{
    private static final boolean BBS_LOADED = FabricLoader.getInstance().isModLoaded("bbs");
    private static final MainTargetScope MAIN_TARGET = new MainTargetScope();
    /** The view the shader pack draws the world of this frame with: the rotation of the camera plus its roll and bobbing. */
    private static final Matrix4f worldView = new Matrix4f();
    private static boolean irisCapturedThisFrame;
    private static float frameTickDelta;

    private LightFramePipeline()
    {}

    /** Collects scene lights, runs shadow bakes, and profiles the bake pass. */
    public static void begin(float tickDelta)
    {
        irisCapturedThisFrame = false;
        frameTickDelta = tickDelta;

        if (!LightBackendGate.available())
        {
            return;
        }

        VlProfiler.frameTick();

        if (BBS_LOADED)
        {
            BbsRuntimeBridge.beginFrame();
        }

        VlProfiler.beginPass(VlProfiler.PASS_BAKE);
        long pipelineT0 = System.nanoTime();
        try
        {
            FramePipeline.frame(
                tickDelta,
                IrisShadersState::shadersDisabled,
                BBS_LOADED ? BbsRuntimeBridge::collectUnified : LightDriver::collect,
                LightDriver::resetAutoShadowRamp
            );
        }
        catch (RuntimeException | Error e)
        {
            VlProfiler.invalidateFrame();
            throw e;
        }
        finally
        {
            VlProfiler.cpuSample("pipeline", System.nanoTime() - pipelineT0);
            VlProfiler.endPass();
        }
    }

    /** Uploads pending SSBO light state after the current frame camera updates. */
    public static void upload()
    {
        if (!LightBackendGate.available())
        {
            return;
        }

        long started = System.nanoTime();
        FramePipeline.uploadIfPending();
        VlProfiler.cpuSample("upload", System.nanoTime() - started);
    }

    /** Captures Iris gbuffer matrices for cluster culling and the 3D editor gizmo/guides. */
    public static void captureMatrices(Matrix4f modelView, Matrix4f projection)
    {
        if (!LightBackendGate.available())
        {
            return;
        }

        FramePipeline.onGbufferMatricesCaptured(modelView, projection);
        LightGizmo.INSTANCE.captureMatrices(modelView, projection);
        worldView.set(modelView);
        irisCapturedThisFrame = true;
    }

    /** A copy of the view of the world pass, see {@link #worldView}; only up to date while a shader pack is on, as the lights are. */
    public static Matrix4f worldView()
    {
        return new Matrix4f(worldView);
    }

    /** Captures fallback camera matrices when Iris gbuffer capture did not run (shaders off). */
    public static void captureFallback(Matrix4f modelView, Matrix4f projection)
    {
        if (!irisCapturedThisFrame && LightBackendGate.available())
        {
            LightGizmo.INSTANCE.captureMatrices(modelView, projection);
        }
    }

    /**
     * Whether {@link #afterWorld()} draws the gizmo instead of the editor screen. Versions that
     * render through passes only collect the interface when the screen runs, and most of them
     * do it before the world, which would cover the gizmo.
     */
    public static boolean drawsGizmoAfterWorld()
    {
        return CalRenderBackend.overlay() != null || RenderApi.mainColor() != null;
    }

    /**
     * Runs after the world is composited and before the HUD: lens flares first (they
     * belong to the image, so they reach the film preview and export), then the
     * in-world wireframe light guides and BBS deferred form guides.
     */
    public static void afterWorld()
    {
        if (!LightBackendGate.available())
        {
            return;
        }

        try (MainTargetScope target = MAIN_TARGET.open())
        {
            FlareRenderer.INSTANCE.render(frameTickDelta);
            LightGuideRenderer.renderIfOutsideEditor();

            if (drawsGizmoAfterWorld())
            {
                LightGizmo.INSTANCE.renderOverlay();
            }
        }

        if (BBS_LOADED)
        {
            ClientRuntime.get().guides().flush();
        }

        if (drawsGizmoAfterWorld())
        {
            WorldCapture.INSTANCE.capture();
        }
    }
}
