package elgatopro300.irlcal.core.platform;

import com.mojang.renderpearl.backend.opengl.GlStateManager;

import org.lwjgl.opengl.GL20;

/** Minecraft state-cache boundary. On a non-OpenGL backend every call is a no-op. */
public final class NativeGl
{
    private NativeGl()
    {
    }

    public static int _genTexture()
    {
        GlStateManager state = GlStates.current();

        return state == null ? 0 : state._genTexture();
    }

    public static void _bindTexture(int id)
    {
        GlStateManager state = GlStates.current();

        if (state != null)
        {
            state._bindTexture(id);
        }
    }

    public static void _deleteTexture(int id)
    {
        GlStateManager state = GlStates.current();

        if (state != null)
        {
            state._deleteTexture(id);
        }
    }

    public static void _glUseProgram(int id)
    {
        /* 26.4 no longer caches the bound program, so the raw call is the state. */
        if (GlStates.isOpenGl())
        {
            GL20.glUseProgram(id);
        }
    }

    public static void _glBindFramebuffer(int target, int id)
    {
        GlStateManager state = GlStates.current();

        if (state != null)
        {
            state._glBindFramebuffer(target, id);
        }
    }

    /** Sets depth writes whatever the state cache believes: raw GL calls leave it out of date, and it skips a repeated value. */
    public static void _depthMask(boolean write)
    {
        GlStateManager state = GlStates.current();

        if (state != null)
        {
            state._depthMask(!write);
            state._depthMask(write);
        }
    }

    public static void _glDeleteFramebuffers(int id)
    {
        GlStateManager state = GlStates.current();

        if (state != null)
        {
            state._glDeleteFramebuffers(id);
        }
    }
}
