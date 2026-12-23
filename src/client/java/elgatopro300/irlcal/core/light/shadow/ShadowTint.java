package elgatopro300.irlcal.core.light.shadow;

import elgatopro300.irlcal.core.platform.NativeGl;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GL43;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;

/**
 * The color that translucent casters give to the light crossing them, on OpenGL. It follows the shadow
 * tiles: cleared with them, and copied from the static layer to the live one. Nothing is allocated until
 * a translucent caster shows up.
 */
public final class ShadowTint
{
    static final ShadowTint SHARED = new ShadowTint();

    private static final String VERT = """
        #version 150
        void main()
        {
            gl_Position = vec4(vec2((gl_VertexID << 1) & 2, gl_VertexID & 2) * 2.0 - 1.0, 0.0, 1.0);
        }
        """;

    private static final String FRAG = """
        #version 150
        uniform sampler2D uColor;
        uniform sampler2D uDepth;
        uniform vec3 uTile;
        out vec4 outTint;
        vec4 irlCaster(ivec2 texel)
        {
            return texelFetch(uDepth, texel, 0).r < 1.0 ? texelFetch(uColor, texel, 0) : vec4(0.0);
        }
        """ + ShadowTintRegion.GLSL + """
        void main()
        {
            outTint = irlTint(floor(gl_FragCoord.xy) - uTile.xy, uTile.z);
        }
        """;

    private final Layer live = new Layer();
    private final Layer fixed = new Layer();
    private int program;
    private int tileLocation;
    private boolean broken;

    /* The open shadow tile */
    private ShadowTintRegion region;
    private Layer layer;
    private int atlasSize;

    /** The image shaders sample, or 0 before the first translucent caster. */
    public static int getGlTextureId()
    {
        return SHARED.live.texture;
    }

    private ShadowTint()
    {
    }

    /** Follows a shadow tile that opens. Changes no OpenGL state. */
    void begin(ShadowTintRegion region, boolean toStatic, int x, int y, int size, int atlasSize, boolean clear)
    {
        this.region = region;
        this.layer = toStatic ? this.fixed : this.live;
        this.atlasSize = atlasSize;

        if (clear && this.layer.texture != 0)
        {
            this.layer.clear(region.cover(x, y, size, size, atlasSize));
        }
    }

    /**
     * Adds the caster whose color and depth are bound to the first two texture units, with an empty vertex
     * array. The caller restores the program and the depth test.
     */
    void add(int[] viewport, int[] scissor)
    {
        if (this.region == null || this.broken || !this.prepare())
        {
            return;
        }

        int framebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int sourceRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        int targetRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int sourceAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        int targetAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        int equationRgb = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_RGB);
        int equationAlpha = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        int[] tile = this.region.cover(viewport[0], viewport[1], viewport[2], viewport[3], this.atlasSize);
        int[] part = this.region.cover(scissor[0], scissor[1], scissor[2], scissor[3], this.atlasSize);

        NativeGl._glBindFramebuffer(GL30.GL_FRAMEBUFFER, this.layer.framebuffer);
        GL11.glViewport(tile[0], tile[1], tile[2], tile[3]);
        GL11.glScissor(part[0], part[1], part[2], part[3]);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL14.glBlendEquation(GL14.GL_FUNC_ADD);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL20.glUseProgram(this.program);
        GL20.glUniform3f(this.tileLocation, tile[0], tile[1], (float) viewport[2] / tile[2]);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);

        GL14.glBlendFuncSeparate(sourceRgb, targetRgb, sourceAlpha, targetAlpha);
        GL20.glBlendEquationSeparate(equationRgb, equationAlpha);

        if (!blend)
        {
            GL11.glDisable(GL11.GL_BLEND);
        }

        NativeGl._glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
        GL11.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
        GL11.glScissor(scissor[0], scissor[1], scissor[2], scissor[3]);
    }

    void copyStaticToLive(ShadowTintRegion region, int x, int y, int width, int height, int atlasSize)
    {
        if (this.live.texture == 0 && this.fixed.texture == 0)
        {
            return;
        }

        int[] part = region.cover(x, y, width, height, atlasSize);

        if (this.live.texture == 0)
        {
            this.live.create("live");
        }

        if (this.fixed.texture == 0)
        {
            this.live.clear(part);
        }
        else
        {
            GL43.glCopyImageSubData(
                this.fixed.texture, GL11.GL_TEXTURE_2D, 0, part[0], part[1], 0,
                this.live.texture, GL11.GL_TEXTURE_2D, 0, part[0], part[1], 0,
                part[2], part[3], 1
            );
        }
    }

    /** Frees the images; they come back with the next translucent caster. */
    void release()
    {
        this.live.delete();
        this.fixed.delete();
        this.region = null;
    }

    private boolean prepare()
    {
        if (this.program == 0 && !this.compile())
        {
            this.broken = true;
            System.err.println("[irl-core] colored shadows are unavailable");

            return false;
        }

        if (this.layer.texture == 0)
        {
            this.layer.create(this.layer == this.fixed ? "static" : "live");
        }

        return true;
    }

    private boolean compile()
    {
        int id = GL20.glCreateProgram();
        int vertex = shader(GL20.GL_VERTEX_SHADER, VERT);
        int fragment = shader(GL20.GL_FRAGMENT_SHADER, FRAG);

        GL20.glAttachShader(id, vertex);
        GL20.glAttachShader(id, fragment);
        GL20.glLinkProgram(id);
        GL20.glDeleteShader(vertex);
        GL20.glDeleteShader(fragment);

        if (GL20.glGetProgrami(id, GL20.GL_LINK_STATUS) == GL11.GL_FALSE)
        {
            System.err.println("[irl-core] shadow tint program: " + GL20.glGetProgramInfoLog(id));
            GL20.glDeleteProgram(id);

            return false;
        }

        GL20.glUseProgram(id);
        GL20.glUniform1i(GL20.glGetUniformLocation(id, "uColor"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(id, "uDepth"), 1);
        this.program = id;
        this.tileLocation = GL20.glGetUniformLocation(id, "uTile");

        return true;
    }

    private static int shader(int type, String source)
    {
        int id = GL20.glCreateShader(type);

        GL20.glShaderSource(id, source);
        GL20.glCompileShader(id);

        return id;
    }

    /** One image with its framebuffer. */
    private static final class Layer
    {
        private int texture;
        private int framebuffer;

        private void create(String name)
        {
            int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            int previousFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
            int unpack = GL11.glGetInteger(GL33.GL_PIXEL_UNPACK_BUFFER_BINDING);

            GL15.glBindBuffer(GL33.GL_PIXEL_UNPACK_BUFFER, 0);
            this.texture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.texture);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, ShadowTintRegion.WIDTH, ShadowTintRegion.HEIGHT, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 0);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
            GL15.glBindBuffer(GL33.GL_PIXEL_UNPACK_BUFFER, unpack);

            this.framebuffer = GL30.glGenFramebuffers();
            NativeGl._glBindFramebuffer(GL30.GL_FRAMEBUFFER, this.framebuffer);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, this.texture, 0);
            NativeGl._glBindFramebuffer(GL30.GL_FRAMEBUFFER, previousFramebuffer);
            this.clear(new int[] {0, 0, ShadowTintRegion.WIDTH, ShadowTintRegion.HEIGHT});
            ShadowAllocLog.log("shadow tint " + name, (long) ShadowTintRegion.WIDTH * ShadowTintRegion.HEIGHT * 4L);
        }

        private void clear(int[] part)
        {
            int previous = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
            boolean scissored = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
            int[] scissor = new int[4];

            GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, scissor);

            try (MemoryStack stack = MemoryStack.stackPush())
            {
                ByteBuffer mask = stack.malloc(4);

                GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, mask);
                NativeGl._glBindFramebuffer(GL30.GL_FRAMEBUFFER, this.framebuffer);
                GL11.glEnable(GL11.GL_SCISSOR_TEST);
                GL11.glScissor(part[0], part[1], part[2], part[3]);
                GL11.glColorMask(true, true, true, true);
                GL30.glClearBufferfv(GL11.GL_COLOR, 0, new float[4]);
                GL11.glColorMask(mask.get(0) != 0, mask.get(1) != 0, mask.get(2) != 0, mask.get(3) != 0);
            }

            GL11.glScissor(scissor[0], scissor[1], scissor[2], scissor[3]);

            if (!scissored)
            {
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
            }

            NativeGl._glBindFramebuffer(GL30.GL_FRAMEBUFFER, previous);
        }

        private void delete()
        {
            if (this.texture != 0)
            {
                NativeGl._glDeleteFramebuffers(this.framebuffer);
                NativeGl._deleteTexture(this.texture);
            }

            this.texture = 0;
            this.framebuffer = 0;
        }
    }
}
