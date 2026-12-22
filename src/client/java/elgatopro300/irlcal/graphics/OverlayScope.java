package elgatopro300.irlcal.graphics;

import elgatopro300.irlcal.core.gpu.NativeOverlay;
import elgatopro300.irlcal.core.gpu.OverlayStyle;
import elgatopro300.irlcal.core.platform.CalRenderBackend;

import org.lwjgl.opengl.GL11;

/**
 * Brackets a group of overlay draws. With raw OpenGL it saves the state that
 * {@link GlDraw#style} changes and restores it on close; with a
 * {@link NativeOverlay} closing sends the queued draws.
 */
public final class OverlayScope implements AutoCloseable
{
    private final NativeOverlay overlay = CalRenderBackend.overlay();

    private boolean depth;
    private boolean blend;
    private boolean cull;
    private boolean depthMask;
    private int depthFunc;

    public OverlayScope()
    {
        if (this.overlay == null)
        {
            this.depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
            this.blend = GL11.glIsEnabled(GL11.GL_BLEND);
            this.cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
            this.depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
            this.depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        }

        GlDraw.style(OverlayStyle.FLAT);
    }

    @Override
    public void close()
    {
        if (this.overlay != null)
        {
            this.overlay.flush();

            return;
        }

        GL11.glColorMask(true, true, true, true);
        GL11.glDepthRange(0D, 1D);
        GL11.glDepthMask(this.depthMask);
        GL11.glDepthFunc(this.depthFunc);
        GlDraw.toggle(GL11.GL_DEPTH_TEST, this.depth);
        GlDraw.toggle(GL11.GL_BLEND, this.blend);
        GlDraw.toggle(GL11.GL_CULL_FACE, this.cull);
    }
}
