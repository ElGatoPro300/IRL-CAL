package elgatopro300.irlcal.core.platform;

import elgatopro300.irlcal.core.gpu.NativeLightBackend;
import elgatopro300.irlcal.core.gpu.NativeOverlay;

/** Graphics backend probe. This Minecraft line only renders with OpenGL. */
public final class CalRenderBackend
{
    private CalRenderBackend()
    {
    }

    public static boolean isOpenGl()
    {
        return true;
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
