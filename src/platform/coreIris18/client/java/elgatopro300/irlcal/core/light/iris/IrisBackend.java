package elgatopro300.irlcal.core.light.iris;

/**
 * Graphics backend Iris renders with. Iris 1.7-1.11 only renders through OpenGL.
 */
public final class IrisBackend
{
    private IrisBackend()
    {
    }

    /** True when Iris renders through a backend IRL CAL does not support. */
    public static boolean unsupported()
    {
        return false;
    }
}
