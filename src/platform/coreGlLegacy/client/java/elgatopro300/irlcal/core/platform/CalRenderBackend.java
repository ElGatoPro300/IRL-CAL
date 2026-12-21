package elgatopro300.irlcal.core.platform;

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
}
