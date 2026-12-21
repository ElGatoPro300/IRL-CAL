package elgatopro300.irlcal.light;

import elgatopro300.irlcal.core.platform.CalRenderBackend;
import elgatopro300.irlcal.platform.CalPlatform;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Single gate in front of every OpenGL entry point of IRL CAL. When Minecraft
 * renders with another backend (Vulkan, the 26.4 default) lighting, shadows,
 * gizmos and flares stay off; lights can still be created, edited and saved.
 */
public final class LightBackendGate
{
    public static final String NOTICE_KEY = "message.cal.opengl_required";

    private static final Logger LOG = LoggerFactory.getLogger("IRL CAL");

    private static boolean warned;

    private LightBackendGate()
    {
    }

    /** True when IRL CAL may issue OpenGL work. Logs once when it may not. */
    public static boolean openGl()
    {
        if (CalRenderBackend.isOpenGl())
        {
            return true;
        }

        if (!warned)
        {
            warned = true;
            LOG.warn("Minecraft is not rendering with OpenGL; IRL CAL lighting stays disabled (lights can still be edited)");
        }

        return false;
    }

    /** Tells the player, on the action bar, that lighting needs the OpenGL graphics API. */
    public static void notifyPlayer()
    {
        CalPlatform.actionBarTranslatable(NOTICE_KEY);
    }
}
