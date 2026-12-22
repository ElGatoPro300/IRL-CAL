package elgatopro300.irlcal.light.flare;

import elgatopro300.irlcal.core.gpu.NativeOverlay;
import elgatopro300.irlcal.core.platform.CalRenderBackend;
import elgatopro300.irlcal.graphics.GlProgram;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * OpenGL side of the lens flares: one fullscreen triangle per flare, blended
 * additively into whatever framebuffer is bound after the world (the screen, or
 * BBS's film framebuffer, so flares reach the preview and the video export).
 *
 * <p>Every piece of GL state it touches is read in {@link #begin()} and written
 * back in {@link #end()}, so Minecraft's {@code GlStateManager} cache stays true.</p>
 */
public final class FlarePass
{
    private static final String VERT_PATH = "/assets/cal/shaders/flare/flare.vsh";
    private static final String FRAG_PATH = "/assets/cal/shaders/flare/flare.fsh";

    private int program;
    private int emptyVao;
    private int lightLoc;
    private int styleLoc;
    private int colorLoc;
    private boolean failed;
    private NativeOverlay overlay;
    private float aspect = 1F;

    private int prevProgram;
    private int prevVao;
    private boolean prevBlend;
    private boolean prevDepth;
    private boolean prevCull;
    private boolean prevDepthMask;
    private int prevSrcRgb;
    private int prevDstRgb;
    private int prevSrcAlpha;
    private int prevDstAlpha;
    private int prevEqRgb;
    private int prevEqAlpha;

    /**
     * Compiles the program on first use and sets up additive blending; returns
     * false (drawing nothing) when the shader failed to build.
     */
    public boolean begin()
    {
        this.overlay = CalRenderBackend.overlay();

        if (this.overlay != null)
        {
            return true;
        }

        if (!this.ensureProgram())
        {
            return false;
        }

        this.saveState();

        int[] viewport = new int[4];

        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        this.aspect = viewport[3] > 0 ? viewport[2] / (float) viewport[3] : 1.777F;

        GL20.glUseProgram(this.program);
        GL30.glBindVertexArray(this.emptyVao);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL20.glBlendEquationSeparate(GL14.GL_FUNC_ADD, GL14.GL_FUNC_ADD);
        GL14.glBlendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);

        return true;
    }

    /**
     * Draws one flare at screen UV {@code (u, v)}; {@code (r, g, b)} is the light
     * color, normalized here so a dim color still flares at full strength.
     */
    public void draw(float u, float v, float strength, int styleOrdinal, float scale, float r, float g, float b)
    {
        float peak = Math.max(1.0E-4F, Math.max(r, Math.max(g, b)));

        if (this.overlay != null)
        {
            this.overlay.flare(u, v, strength, styleOrdinal, scale, r / peak, g / peak, b / peak);

            return;
        }

        GL20.glUniform4f(this.lightLoc, u, v, this.aspect, strength);
        GL20.glUniform4f(this.styleLoc, styleOrdinal, scale, 0F, 0F);
        GL20.glUniform3f(this.colorLoc, r / peak, g / peak, b / peak);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
    }

    /**
     * Restores every piece of GL state {@link #begin()} changed.
     */
    public void end()
    {
        if (this.overlay != null)
        {
            this.overlay.flush();

            return;
        }

        GL14.glBlendFuncSeparate(this.prevSrcRgb, this.prevDstRgb, this.prevSrcAlpha, this.prevDstAlpha);
        GL20.glBlendEquationSeparate(this.prevEqRgb, this.prevEqAlpha);
        setEnabled(GL11.GL_BLEND, this.prevBlend);
        setEnabled(GL11.GL_DEPTH_TEST, this.prevDepth);
        setEnabled(GL11.GL_CULL_FACE, this.prevCull);
        GL11.glDepthMask(this.prevDepthMask);
        GL30.glBindVertexArray(this.prevVao);
        GL20.glUseProgram(this.prevProgram);
    }

    private boolean ensureProgram()
    {
        if (this.program != 0)
        {
            return true;
        }

        if (this.failed)
        {
            return false;
        }

        try
        {
            this.program = GlProgram.compile(GlProgram.readResource(VERT_PATH), GlProgram.readResource(FRAG_PATH), "CAL flare");
        }
        catch (IllegalStateException e)
        {
            /* Log once and stay off: a broken flare must never take the frame down */
            this.failed = true;
            e.printStackTrace();

            return false;
        }

        this.lightLoc = GL20.glGetUniformLocation(this.program, "uLight");
        this.styleLoc = GL20.glGetUniformLocation(this.program, "uStyle");
        this.colorLoc = GL20.glGetUniformLocation(this.program, "uColor");
        this.emptyVao = GL30.glGenVertexArrays();

        return true;
    }

    private void saveState()
    {
        this.prevProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        this.prevVao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        this.prevBlend = GL11.glIsEnabled(GL11.GL_BLEND);
        this.prevDepth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        this.prevCull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        this.prevDepthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        this.prevSrcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        this.prevDstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        this.prevSrcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        this.prevDstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        this.prevEqRgb = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_RGB);
        this.prevEqAlpha = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA);
    }

    private static void setEnabled(int cap, boolean enabled)
    {
        if (enabled)
        {
            GL11.glEnable(cap);
        }
        else
        {
            GL11.glDisable(cap);
        }
    }
}
