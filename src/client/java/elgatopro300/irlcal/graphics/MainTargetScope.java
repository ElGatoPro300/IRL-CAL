package elgatopro300.irlcal.graphics;

import elgatopro300.irlcal.bbs.platform.RenderApi;
import elgatopro300.irlcal.core.platform.CalRenderBackend;
import elgatopro300.irlcal.core.platform.NativeGl;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;

/**
 * Points raw OpenGL draws at the framebuffer the world was drawn into. Minecraft
 * binds framebuffers per render pass from 1.21.5 on, so whatever is bound after the
 * world is unrelated to the image on screen. Has no effect where
 * {@link RenderApi#mainColor()} is null or overlays do not use OpenGL.
 */
public final class MainTargetScope implements AutoCloseable
{
    private final int[] viewport = new int[4];

    private int framebuffer;
    /** Private depth, so the gizmo can occlude itself without touching the depth of the world. */
    private int depth;
    private int depthWidth;
    private int depthHeight;
    private boolean active;
    private int prevDraw;
    private int prevRead;
    private boolean prevScissor;
    private boolean maskRed;
    private boolean maskGreen;
    private boolean maskBlue;
    private boolean maskAlpha;

    /** Binds the main color target; pair it with {@link #close()} on the same thread. */
    public MainTargetScope open()
    {
        MainColor color = CalRenderBackend.overlay() == null ? RenderApi.mainColor() : null;

        this.active = color != null;

        if (color == null)
        {
            return this;
        }

        this.saveState();

        if (this.framebuffer == 0)
        {
            this.framebuffer = GL30.glGenFramebuffers();
        }

        NativeGl._glBindFramebuffer(GL30.GL_FRAMEBUFFER, this.framebuffer);
        /* Attached every time: a resize can hand the same id to a new texture */
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, color.texture(), 0);
        this.attachDepth(color);
        GL11.glViewport(0, 0, color.width(), color.height());
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glColorMask(true, true, true, true);

        return this;
    }

    @Override
    public void close()
    {
        if (!this.active)
        {
            return;
        }

        this.active = false;

        NativeGl._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, this.prevDraw);
        NativeGl._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, this.prevRead);
        GL11.glViewport(this.viewport[0], this.viewport[1], this.viewport[2], this.viewport[3]);
        GL11.glColorMask(this.maskRed, this.maskGreen, this.maskBlue, this.maskAlpha);
        GlDraw.toggle(GL11.GL_SCISSOR_TEST, this.prevScissor);
    }

    private void attachDepth(MainColor color)
    {
        if (this.depth != 0 && this.depthWidth == color.width() && this.depthHeight == color.height())
        {
            return;
        }

        int previous = GL11.glGetInteger(GL30.GL_RENDERBUFFER_BINDING);

        if (this.depth == 0)
        {
            this.depth = GL30.glGenRenderbuffers();
        }

        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, this.depth);
        GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL30.GL_DEPTH_COMPONENT32F, color.width(), color.height());
        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, previous);
        GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL30.GL_RENDERBUFFER, this.depth);

        this.depthWidth = color.width();
        this.depthHeight = color.height();
    }

    private void saveState()
    {
        this.prevDraw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        this.prevRead = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        this.prevScissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, this.viewport);

        try (MemoryStack stack = MemoryStack.stackPush())
        {
            ByteBuffer mask = stack.malloc(4);

            GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, mask);
            this.maskRed = mask.get(0) != 0;
            this.maskGreen = mask.get(1) != 0;
            this.maskBlue = mask.get(2) != 0;
            this.maskAlpha = mask.get(3) != 0;
        }
    }
}
