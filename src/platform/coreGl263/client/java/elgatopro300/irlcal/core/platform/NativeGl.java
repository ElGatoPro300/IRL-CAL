package elgatopro300.irlcal.core.platform;

import com.mojang.renderpearl.backend.opengl.GlStateManager;

/** Minecraft state-cache boundary. */
public final class NativeGl
{
    private NativeGl()
    {
    }

    public static int _genTexture()
    {
        return GlStateManager._genTexture();
    }

    public static void _bindTexture(int id)
    {
        GlStateManager._bindTexture(id);
    }

    public static void _deleteTexture(int id)
    {
        GlStateManager._deleteTexture(id);
    }

    public static void _glUseProgram(int id)
    {
        GlStateManager._glUseProgram(id);
    }

    public static void _glBindFramebuffer(int target, int id)
    {
        GlStateManager._glBindFramebuffer(target, id);
    }

    /** Sets depth writes whatever the state cache believes: raw GL calls leave it out of date, and it skips a repeated value. */
    public static void _depthMask(boolean write)
    {
        GlStateManager._depthMask(!write);
        GlStateManager._depthMask(write);
    }

    public static void _glDeleteFramebuffers(int id)
    {
        GlStateManager._glDeleteFramebuffers(id);
    }
}
