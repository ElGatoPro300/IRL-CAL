package elgatopro300.irlcal.light;

import elgatopro300.irlcal.core.platform.CalRenderBackend;
import elgatopro300.irlcal.platform.CalPlatform;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Single gate in front of the rendering entry points of IRL CAL. Lights are
 * drawn with OpenGL or with the native backend of the platform (Vulkan on
 * 26.4); on any other backend they can still be created, edited and saved.
 */
public final class LightBackendGate
{
    public static final String NOTICE_KEY = "message.cal.opengl_required";

    private static final Logger LOG = LoggerFactory.getLogger("IRL CAL");

    private static boolean warned;

    private LightBackendGate()
    {
    }

    /** True when IRL CAL may issue OpenGL work of its own. */
    public static boolean openGl()
    {
        return CalRenderBackend.isOpenGl();
    }

    /** True when lights can be drawn, on OpenGL or on a native backend. Logs once when they can not. */
    public static boolean available()
    {
        if (openGl() || CalRenderBackend.nativeBackend() != null)
        {
            return true;
        }

        if (!warned)
        {
            warned = true;
            LOG.warn("IRL CAL can not draw with this graphics backend; lighting stays disabled (lights can still be edited)");
        }

        return false;
    }

    /** Tells the player, on the action bar, that lighting needs the OpenGL graphics API. */
    public static void notifyPlayer()
    {
        CalPlatform.actionBarTranslatable(NOTICE_KEY);
    }
}
