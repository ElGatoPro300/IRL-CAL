package elgatopro300.irlcal.core.platform;

import elgatopro300.irlcal.core.gpu.NativeLightBackend;
import elgatopro300.irlcal.core.gpu.NativeOverlay;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.device.GpuDevice;

/**
 * Graphics backend probe. Minecraft can render with Vulkan on this line (the
 * default from 26.4), where every OpenGL call IRL CAL makes would abort the game.
 */
public final class CalRenderBackend
{
    private static final String OPENGL = "OpenGL";

    private CalRenderBackend()
    {
    }

    /** True once the device exists and renders with OpenGL. */
    public static boolean isOpenGl()
    {
        GpuDevice device = RenderSystem.tryGetDevice();

        return device != null && OPENGL.equalsIgnoreCase(device.getDeviceInfo().backendName());
    }

    /** This Minecraft line has no lighting backend other than OpenGL. */
    public static NativeLightBackend nativeBackend()
    {
        return null;
    }

    /** Overlays drawn through Minecraft's graphics API, or null to draw them with raw OpenGL. */
    public static NativeOverlay overlay()
    {
        return null;
    }
}
