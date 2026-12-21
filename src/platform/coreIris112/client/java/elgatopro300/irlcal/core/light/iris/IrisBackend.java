package elgatopro300.irlcal.core.light.iris;

import net.irisshaders.iris.pipeline.GraphicsBackend;

/**
 * Graphics backend Iris renders with. Iris 1.12+ can render through Vulkan, which
 * IRL CAL's OpenGL light pipeline does not support.
 */
public final class IrisBackend
{
    private IrisBackend()
    {
    }

    /** True when Iris renders through a backend IRL CAL does not support. */
    public static boolean unsupported()
    {
        return GraphicsBackend.isVulkan();
    }
}
