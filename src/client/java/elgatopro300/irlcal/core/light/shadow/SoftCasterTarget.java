package elgatopro300.irlcal.core.light.shadow;

import elgatopro300.irlcal.core.platform.NativeGl;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;

/**
 * Lets a translucent caster block only part of the light. A depth map has no opacity, so the caster is drawn
 * to a color and depth pair the size of the tile, whatever shader it uses, and its depth goes to the tile
 * through an ordered pattern that keeps as many texels as the caster is opaque. The shadow filters then blur
 * the pattern into a gray shadow, which {@link ShadowTint} colors.
 */
final class SoftCasterTarget
{
    private static final String VERT = """
        #version 150
        void main()
        {
            gl_Position = vec4(vec2((gl_VertexID << 1) & 2, gl_VertexID & 2) * 2.0 - 1.0, 0.0, 1.0);
        }
        """;

    private static final String FRAG = "#version 150\n" + ShadowPattern.GLSL + """
        uniform sampler2D uColor;
        uniform sampler2D uDepth;
        uniform ivec2 uOrigin;
        void main()
        {
            ivec2 texel = ivec2(gl_FragCoord.xy) - uOrigin;
            float depth = texelFetch(uDepth, texel, 0).r;
            if (depth >= 1.0 || irlPattern(texel) >= texelFetch(uColor, texel, 0).a)
            {
                discard;
            }
            gl_FragDepth = depth;
        }
        """;

    private final int[] viewport = new int[4];
    private final int[] scissor = new int[4];
    private final boolean[] colorMask = new boolean[4];
    private int program;
    private int originLocation;
    private int vao;
    private int framebuffer;
    private int color;
    private int depth;
    private int size;
    private boolean broken;

    private int tileFramebuffer;
    private int equationRgb;
    private int equationAlpha;

    /** Redirects what is drawn next, which would have gone to the open shadow tile. */
    boolean open()
    {
        if (this.broken)
        {
            return false;
        }

        this.tileFramebuffer = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        this.equationRgb = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_RGB);
        this.equationAlpha = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA);
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, this.viewport);
        GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, this.scissor);

        try (MemoryStack stack = MemoryStack.stackPush())
        {
            ByteBuffer mask = stack.malloc(4);

            GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, mask);

            for (int i = 0; i < 4; i++)
            {
                this.colorMask[i] = mask.get(i) != 0;
            }
        }

        if (!this.prepare(Math.max(this.viewport[2], this.viewport[3])))
        {
            this.broken = true;
            NativeGl._glBindFramebuffer(GL30.GL_FRAMEBUFFER, this.tileFramebuffer);
            System.err.println("[irl-core] translucent shadows are unavailable, translucent casters stay solid");

            return false;
        }

        NativeGl._glBindFramebuffer(GL30.GL_FRAMEBUFFER, this.framebuffer);
        GL11.glViewport(0, 0, this.viewport[2], this.viewport[3]);
        GL11.glScissor(this.scissor[0] - this.viewport[0], this.scissor[1] - this.viewport[1], this.scissor[2], this.scissor[3]);
        GL11.glColorMask(true, true, true, true);
        GL11.glDepthMask(true);
        GL30.glClearBufferfv(GL11.GL_COLOR, 0, new float[4]);
        GL30.glClearBufferfv(GL11.GL_DEPTH, 0, new float[] {1F});
        /* The largest opacity stays whatever blend factors the caster asks for, which the add equation would square */
        GL14.glBlendEquation(GL14.GL_MAX);

        return true;
    }

    /** Goes back to the shadow tile and adds what was drawn to it. */
    void close()
    {
        GL20.glBlendEquationSeparate(this.equationRgb, this.equationAlpha);
        NativeGl._glBindFramebuffer(GL30.GL_FRAMEBUFFER, this.tileFramebuffer);
        GL11.glViewport(this.viewport[0], this.viewport[1], this.viewport[2], this.viewport[3]);
        GL11.glScissor(this.scissor[0], this.scissor[1], this.scissor[2], this.scissor[3]);
        this.merge();
        GL11.glColorMask(this.colorMask[0], this.colorMask[1], this.colorMask[2], this.colorMask[3]);
    }

    private void merge()
    {
        int previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int previousVao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        int previousUnit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        int previousFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        boolean previousMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        boolean previousTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean previousCull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        int[] textures = new int[2];
        int[] samplers = new int[2];

        for (int i = 0; i < 2; i++)
        {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
            textures[i] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            samplers[i] = GL11.glGetInteger(GL33.GL_SAMPLER_BINDING);
            GL33.glBindSampler(i, 0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, i == 0 ? this.color : this.depth);
        }

        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL20.glUseProgram(this.program);
        GL20.glUniform2i(this.originLocation, this.viewport[0], this.viewport[1]);
        GL30.glBindVertexArray(this.vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        ShadowTint.SHARED.add(this.viewport, this.scissor);
        GL30.glBindVertexArray(previousVao);
        GL20.glUseProgram(previousProgram);
        GL11.glDepthMask(previousMask);
        GL11.glDepthFunc(previousFunc);
        setEnabled(GL11.GL_DEPTH_TEST, previousTest);
        setEnabled(GL11.GL_CULL_FACE, previousCull);

        for (int i = 0; i < 2; i++)
        {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, textures[i]);
            GL33.glBindSampler(i, samplers[i]);
        }

        GL13.glActiveTexture(previousUnit);
    }

    private static void setEnabled(int capability, boolean enabled)
    {
        if (enabled)
        {
            GL11.glEnable(capability);
        }
        else
        {
            GL11.glDisable(capability);
        }
    }

    private boolean prepare(int needed)
    {
        if (this.program == 0 && !this.compile())
        {
            return false;
        }

        if (needed <= this.size)
        {
            return true;
        }

        this.deleteImages();

        int previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int unpack = GL11.glGetInteger(GL33.GL_PIXEL_UNPACK_BUFFER_BINDING);

        GL15.glBindBuffer(GL33.GL_PIXEL_UNPACK_BUFFER, 0);
        this.color = image(GL11.GL_RGBA8, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, needed);
        this.depth = image(GL30.GL_DEPTH_COMPONENT32F, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, needed);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, previous);
        GL15.glBindBuffer(GL33.GL_PIXEL_UNPACK_BUFFER, unpack);

        this.framebuffer = GL30.glGenFramebuffers();
        NativeGl._glBindFramebuffer(GL30.GL_FRAMEBUFFER, this.framebuffer);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, this.color, 0);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, this.depth, 0);
        this.size = needed;

        return GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) == GL30.GL_FRAMEBUFFER_COMPLETE;
    }

    private static int image(int internal, int format, int type, int size)
    {
        int id = GL11.glGenTextures();

        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internal, size, size, 0, format, type, (ByteBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 0);

        return id;
    }

    private boolean compile()
    {
        int vertex = shader(GL20.GL_VERTEX_SHADER, VERT);
        int fragment = shader(GL20.GL_FRAGMENT_SHADER, FRAG);
        int id = GL20.glCreateProgram();

        GL20.glAttachShader(id, vertex);
        GL20.glAttachShader(id, fragment);
        GL20.glLinkProgram(id);
        GL20.glDeleteShader(vertex);
        GL20.glDeleteShader(fragment);

        if (GL20.glGetProgrami(id, GL20.GL_LINK_STATUS) == GL11.GL_FALSE)
        {
            System.err.println("[irl-core] translucent shadow program: " + GL20.glGetProgramInfoLog(id));
            GL20.glDeleteProgram(id);

            return false;
        }

        int previous = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);

        GL20.glUseProgram(id);
        GL20.glUniform1i(GL20.glGetUniformLocation(id, "uColor"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(id, "uDepth"), 1);
        GL20.glUseProgram(previous);
        this.program = id;
        this.originLocation = GL20.glGetUniformLocation(id, "uOrigin");
        this.vao = GL30.glGenVertexArrays();

        return true;
    }

    private static int shader(int type, String source)
    {
        int id = GL20.glCreateShader(type);

        GL20.glShaderSource(id, source);
        GL20.glCompileShader(id);

        return id;
    }

    /** Frees the images; they come back with the next translucent caster. */
    void release()
    {
        ShadowTint.SHARED.release();
        this.deleteImages();
    }

    private void deleteImages()
    {
        if (this.size > 0)
        {
            NativeGl._glDeleteFramebuffers(this.framebuffer);
            GL11.glDeleteTextures(new int[] {this.color, this.depth});
        }

        this.size = 0;
    }
}
