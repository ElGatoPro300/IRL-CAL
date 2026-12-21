package elgatopro300.irlcal.core.platform;

import elgatopro300.irlcal.client.mixin.gl.CalGlDeviceAccess;
import elgatopro300.irlcal.client.mixin.gl.CalGlTextureAccess;
import elgatopro300.irlcal.client.mixin.gl.CalGpuDeviceAccess;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.backend.opengl.GlStateManager;

/**
 * Minecraft 26.4 OpenGL access. The state cache is an instance owned by the GL
 * device, and both the device and the texture classes are package-private.
 * Every lookup returns null or 0 when the game runs on another backend.
 */
public final class GlStates
{
    private GlStates()
    {
    }

    /** The live GL state cache, or null when the device is not OpenGL. */
    public static GlStateManager current()
    {
        if (RenderSystem.tryGetDevice() instanceof CalGpuDeviceAccess device && device.cal$backend() instanceof CalGlDeviceAccess gl)
        {
            return gl.cal$stateManager();
        }

        return null;
    }

    public static boolean isOpenGl()
    {
        return current() != null;
    }

    /** GL name of a Minecraft texture, or 0 when it is not an OpenGL texture. */
    public static int textureId(GpuTexture texture)
    {
        return texture instanceof CalGlTextureAccess gl ? gl.cal$glId() : 0;
    }
}
