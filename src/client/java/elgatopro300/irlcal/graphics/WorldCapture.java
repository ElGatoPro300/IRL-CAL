package elgatopro300.irlcal.graphics;

import elgatopro300.irlcal.bbs.platform.RenderApi;
import elgatopro300.irlcal.core.gpu.NativeOverlay;
import elgatopro300.irlcal.core.platform.CalRenderBackend;
import elgatopro300.irlcal.core.platform.NativeGl;

import net.minecraft.client.MinecraftClient;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * Copy of the finished world image, for the editor to show it inside a viewport instead of
 * behind its panels. The world itself keeps being drawn at the size of the window.
 */
public final class WorldCapture
{
    public static final WorldCapture INSTANCE = new WorldCapture();

    private static final int WHITE = 0xFFFFFFFF;

    private final List<Texture> retired = new ArrayList<>();

    private boolean enabled;
    private boolean filled;
    private Texture texture;
    private int readFramebuffer;
    private int drawFramebuffer;

    private WorldCapture()
    {}

    /** Turns the copy on while the editor is open. */
    public void setEnabled(boolean enabled)
    {
        this.enabled = enabled;

        if (!enabled)
        {
            this.retire();
        }
    }

    /** Whether there is a copy to draw. */
    public boolean isReady()
    {
        return this.filled;
    }

    /** Copies the world of this frame. Call it once the world and everything over it are drawn. */
    public void capture()
    {
        /* The interface that was collected before the world can still use the texture it replaces, for one frame */
        for (Texture old : this.retired)
        {
            old.delete();
        }

        this.retired.clear();

        if (!this.enabled)
        {
            return;
        }

        NativeOverlay overlay = CalRenderBackend.overlay();

        if (overlay != null)
        {
            this.captureNative(overlay);
        }
        else
        {
            this.captureGl();
        }
    }

    public void render(Batcher2D batcher, int x, int y, int w, int h)
    {
        if (this.filled && w > 0 && h > 0)
        {
            batcher.image(this.texture, x, y, w, h, true, WHITE);
        }
    }

    private void captureNative(NativeOverlay overlay)
    {
        int width = MinecraftClient.getInstance().getWindow().getFramebufferWidth();
        int height = MinecraftClient.getInstance().getWindow().getFramebufferHeight();

        if (this.prepare(width, height))
        {
            this.filled = overlay.copyWorld(this.texture.handle, width, height);
        }
    }

    private void captureGl()
    {
        MainColor color = RenderApi.mainColor();
        int previousRead = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int previousDraw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int width = color == null ? MinecraftClient.getInstance().getWindow().getFramebufferWidth() : color.width();
        int height = color == null ? MinecraftClient.getInstance().getWindow().getFramebufferHeight() : color.height();

        if (!this.prepare(width, height))
        {
            return;
        }

        if (this.drawFramebuffer == 0)
        {
            this.readFramebuffer = GL30.glGenFramebuffers();
            this.drawFramebuffer = GL30.glGenFramebuffers();
        }

        boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);

        GL11.glDisable(GL11.GL_SCISSOR_TEST);

        /* Up to 1.21.4 the world is in the framebuffer that is bound while the screen is drawn */
        if (color == null)
        {
            NativeGl._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, previousDraw);
        }
        else
        {
            NativeGl._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, this.readFramebuffer);
            GL30.glFramebufferTexture2D(GL30.GL_READ_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, color.texture(), 0);
        }

        NativeGl._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, this.drawFramebuffer);
        GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, this.texture.id, 0);
        GL30.glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        this.fillAlpha();

        NativeGl._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, previousRead);
        NativeGl._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previousDraw);
        GlDraw.toggle(GL11.GL_SCISSOR_TEST, scissor);
        this.filled = true;
    }

    /** The interface blends what it draws, and shader packs leave anything in the alpha of the world. */
    private void fillAlpha()
    {
        try (MemoryStack stack = MemoryStack.stackPush())
        {
            ByteBuffer mask = stack.malloc(4);
            FloatBuffer clear = stack.mallocFloat(4);

            GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, mask);
            GL11.glGetFloatv(GL11.GL_COLOR_CLEAR_VALUE, clear);
            GL11.glColorMask(false, false, false, true);
            GL11.glClearColor(0F, 0F, 0F, 1F);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL11.glClearColor(clear.get(0), clear.get(1), clear.get(2), clear.get(3));
            GL11.glColorMask(mask.get(0) != 0, mask.get(1) != 0, mask.get(2) != 0, mask.get(3) != 0);
        }
    }

    private boolean prepare(int width, int height)
    {
        if (width <= 0 || height <= 0)
        {
            this.filled = false;

            return false;
        }

        if (this.texture == null || this.texture.width != width || this.texture.height != height)
        {
            this.retire();
            this.texture = new Texture(width, height);
        }

        return true;
    }

    private void retire()
    {
        if (this.texture != null)
        {
            this.retired.add(this.texture);
            this.texture = null;
        }

        this.filled = false;
    }
}
