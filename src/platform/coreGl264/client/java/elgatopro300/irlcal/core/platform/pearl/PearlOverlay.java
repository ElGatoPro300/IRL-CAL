package elgatopro300.irlcal.core.platform.pearl;

import elgatopro300.irlcal.core.gpu.NativeOverlay;
import elgatopro300.irlcal.core.gpu.OverlayStyle;
import elgatopro300.irlcal.graphics.GlProgram;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureResources;

import org.joml.Matrix4f;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.pipeline.UniformType;

import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Gizmo, guides and flares drawn over Minecraft's main target in a single pass per flush. */
public final class PearlOverlay implements NativeOverlay
{
    private static final int PUSH_BYTES = 80;
    private static final int COLOR_FLOATS = 7;
    private static final int TEXTURED_FLOATS = 9;
    private static final BlendFunction ALPHA = new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA);
    private static final BlendFunction ADDITIVE = new BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE);

    private static final String PUSH = """
        #version 450
        layout(push_constant) uniform Push
        {
            mat4 uMvp;
            vec4 uTint;
        };
        """;

    private static final String COLOR_VERT = PUSH + """
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec4 aColor;
        layout(location = 0) out vec4 vColor;
        void main()
        {
            vColor = aColor;
            gl_Position = uMvp * vec4(aPos, 1.0);
        #ifdef FAR
            #ifdef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
            gl_Position.z = 0.0;
            #else
            gl_Position.z = -gl_Position.w;
            #endif
        #endif
        }
        """;

    private static final String COLOR_FRAG = PUSH + """
        layout(location = 0) in vec4 vColor;
        layout(location = 0) out vec4 fragColor;
        void main()
        {
            fragColor = vColor * uTint;
        }
        """;

    private static final String TEX_VERT = PUSH + """
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec2 aUv;
        layout(location = 2) in vec4 aColor;
        layout(location = 0) out vec2 vUv;
        layout(location = 1) out vec4 vColor;
        void main()
        {
            vUv = aUv;
            vColor = aColor;
            gl_Position = uMvp * vec4(aPos, 1.0);
        }
        """;

    private static final String TEX_FRAG = """
        #version 450
        layout(location = 0) in vec2 vUv;
        layout(location = 1) in vec4 vColor;
        layout(location = 0) out vec4 fragColor;
        uniform sampler2D uTex;
        void main()
        {
            fragColor = texture(uTex, vUv) * vColor;
        }
        """;

    private static final String FLARE_VERT = """
        #version 450
        layout(location = 0) out vec2 vUv;
        void main()
        {
            vec2 pos = vec2(float((gl_VertexIndex << 1) & 2), float(gl_VertexIndex & 2));
            vUv = pos;
            gl_Position = vec4(pos * 2.0 - 1.0, 0.0, 1.0);
        }
        """;

    private static final String FLARE_PUSH = """
        layout(push_constant) uniform Push
        {
            vec4 uLight;
            vec4 uStyle;
            vec4 uColorPad;
        };
        #define uColor uColorPad.xyz
        """;

    private enum Kind
    {
        COLOR, TEXTURED, FLARE
    }

    private record Key(Kind kind, OverlayStyle style, PrimitiveTopology topology, GpuFormat color, GpuFormat depth)
    {
    }

    /** {@code push} holds the matrix and tint, or the flare parameters without the aspect ratio. */
    private record Draw(Kind kind, OverlayStyle style, PrimitiveTopology topology, float[] vertices, int count, float[] push, TextureResources texture)
    {
    }

    private final List<Draw> queue = new ArrayList<>();
    private final Map<Key, CompiledRenderPipeline> pipelines = new HashMap<>();

    @Override
    public void color(OverlayStyle style, int glMode, float[] vertices, int count, Matrix4f modelView, Matrix4f projection, float r, float g, float b, float a)
    {
        this.queue.add(new Draw(Kind.COLOR, style, topology(glMode), vertices, count, push(modelView, projection, r, g, b, a), null));
    }

    @Override
    public void textured(int glMode, float[] vertices, int count, Matrix4f projection, Object textureHandle)
    {
        this.queue.add(new Draw(Kind.TEXTURED, OverlayStyle.FLAT, topology(glMode), vertices, count, push(new Matrix4f(), projection, 1F, 1F, 1F, 1F), (TextureResources) textureHandle));
    }

    @Override
    public void flare(float u, float v, float strength, float style, float scale, float r, float g, float b)
    {
        float[] push = new float[PUSH_BYTES / Float.BYTES];

        push[0] = u;
        push[1] = v;
        push[3] = strength;
        push[4] = style;
        push[5] = scale;
        push[8] = r;
        push[9] = g;
        push[10] = b;

        this.queue.add(new Draw(Kind.FLARE, OverlayStyle.FLAT, PrimitiveTopology.TRIANGLES, new float[0], 3, push, null));
    }

    @Override
    public void flush()
    {
        if (this.queue.isEmpty())
        {
            return;
        }

        try
        {
            this.draw(Minecraft.getInstance().gameRenderer.mainRenderTarget());
        }
        finally
        {
            this.queue.clear();
        }
    }

    @Override
    public boolean copyWorld(Object textureHandle, int width, int height)
    {
        RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();

        if (!(textureHandle instanceof TextureResources texture) || target.getColorTexture() == null || target.width != width || target.height != height)
        {
            return false;
        }

        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(target.getColorTexture(), texture.texture(), 0, 0, 0, 0, 0, width, height);

        return true;
    }

    private void draw(RenderTarget target)
    {
        GpuFormat color = target.getColorTexture().getFormat();
        GpuFormat depth = target.getDepthTexture().getFormat();
        RenderPassLayout layout = RenderPassLayout.simple("IRL CAL overlay", color, depth);
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        RenderPassDescriptor.Builder descriptor = RenderPassDescriptor.builder(layout);
        float aspect = target.width / (float) target.height;
        long[] offsets = new long[this.queue.size()];
        ByteBuffer data = this.vertices(offsets);
        ByteBuffer push = MemoryUtil.memAlloc(PUSH_BYTES);

        descriptor.withAttachment(target.getColorTextureView());
        descriptor.withAttachment(target.getDepthTextureView());

        try
        {
            GpuBufferSlice vertices = data.hasRemaining() ? encoder.transientMemory().uploadStaging(data, 16L, GpuBuffer.USAGE_VERTEX) : null;

            /* Compiling submits nothing, but it must not happen inside the pass */
            for (Draw draw : this.queue)
            {
                this.pipeline(draw, layout, color, depth);
            }

            try (RenderPass pass = PearlPipelines.open(encoder, descriptor.build()))
            {
                for (int i = 0; i < offsets.length; i++)
                {
                    Draw draw = this.queue.get(i);

                    pass.setPipeline(this.pipeline(draw, layout, color, depth));

                    if (draw.kind == Kind.FLARE)
                    {
                        draw.push[2] = aspect;
                    }
                    else
                    {
                        pass.setVertexBuffer(0, vertices.slice(offsets[i], (long) draw.count * floats(draw.kind) * Float.BYTES));
                    }

                    if (draw.texture != null)
                    {
                        pass.setUniform("uTex", draw.texture.textureView(), draw.texture.sampler());
                    }

                    push.clear();
                    push.asFloatBuffer().put(draw.push);
                    pass.pushConstants(push);
                    pass.draw(draw.count, 1, 0, 0);
                }
            }
        }
        finally
        {
            MemoryUtil.memFree(push);
            MemoryUtil.memFree(data);
        }
    }

    /** Copies every queued vertex into one buffer and records where each draw starts. */
    private ByteBuffer vertices(long[] offsets)
    {
        int bytes = 0;

        for (Draw draw : this.queue)
        {
            bytes += draw.count * floats(draw.kind) * Float.BYTES;
        }

        ByteBuffer data = MemoryUtil.memAlloc(bytes);

        for (int i = 0; i < offsets.length; i++)
        {
            Draw draw = this.queue.get(i);
            int size = draw.count * floats(draw.kind);

            offsets[i] = data.position();
            data.asFloatBuffer().put(draw.vertices, 0, size);
            data.position(data.position() + size * Float.BYTES);
        }

        return data.flip();
    }

    private CompiledRenderPipeline pipeline(Draw draw, RenderPassLayout layout, GpuFormat color, GpuFormat depth)
    {
        return this.pipelines.computeIfAbsent(new Key(draw.kind, draw.style, draw.topology, color, depth), key -> compile(key, layout));
    }

    private static CompiledRenderPipeline compile(Key key, RenderPassLayout layout)
    {
        OverlayStyle style = key.style;
        CompareOp compare = style.depthTest ? CompareOp.GREATER_THAN_OR_EQUAL : CompareOp.ALWAYS_PASS;
        RenderPipeline.Builder builder = PearlPipelines.start("overlay/" + key.kind.name().toLowerCase(Locale.ROOT))
            .withPrimitiveTopology(key.topology)
            .withCull(style.cull)
            .withPushConstantSize(PUSH_BYTES)
            .withDepthStencilState(new DepthStencilState(compare, style.depthWrite))
            .withColorTargetState(new ColorTargetState(Optional.of(key.kind == Kind.FLARE ? ADDITIVE : ALPHA), style.colorWrite ? ColorTargetState.WRITE_ALL : ColorTargetState.WRITE_NONE));

        if (key.kind == Kind.FLARE)
        {
            return PearlPipelines.compile(builder.build(), layout, FLARE_VERT, flareFragment());
        }

        if (key.kind == Kind.TEXTURED)
        {
            builder.withVertexBinding(0, VertexFormat.builder(0)
                .addAttribute("aPos", GpuFormat.RGB32_FLOAT)
                .addAttribute("aUv", GpuFormat.RG32_FLOAT)
                .addAttribute("aColor", GpuFormat.RGBA32_FLOAT)
                .build());
            builder.withBindGroupLayout(BindGroupLayout.builder().withUniform("uTex", UniformType.COMBINED_IMAGE_SAMPLER).build());

            return PearlPipelines.compile(builder.build(), layout, TEX_VERT, TEX_FRAG);
        }

        builder.withVertexBinding(0, VertexFormat.builder(0)
            .addAttribute("aPos", GpuFormat.RGB32_FLOAT)
            .addAttribute("aColor", GpuFormat.RGBA32_FLOAT)
            .build());

        if (style == OverlayStyle.DEPTH_RESET)
        {
            builder.withShaderDefine("FAR");
        }

        return PearlPipelines.compile(builder.build(), layout, COLOR_VERT, COLOR_FRAG);
    }

    /** The OpenGL flare shader with its uniforms moved to push constants. */
    private static String flareFragment()
    {
        return GlProgram.readResource("/assets/cal/shaders/flare/flare.fsh")
            .replace("#version 330 core", "#version 450\n" + FLARE_PUSH)
            .replace("uniform vec4 uLight;", "")
            .replace("uniform vec4 uStyle;", "")
            .replace("uniform vec3 uColor;", "")
            .replace("in vec2 vUv;", "layout(location = 0) in vec2 vUv;")
            .replace("out vec4 fragColor;", "layout(location = 0) out vec4 fragColor;");
    }

    private static float[] push(Matrix4f modelView, Matrix4f projection, float r, float g, float b, float a)
    {
        float[] push = new float[PUSH_BYTES / Float.BYTES];

        reverseDepth(projection).mul(modelView).get(push);
        push[16] = r;
        push[17] = g;
        push[18] = b;
        push[19] = a;

        return push;
    }

    /**
     * Iris hands out OpenGL projections (near at -1, far at 1) and Minecraft
     * reversed ones (the far plane has the lowest value). The main target stores
     * the latter.
     */
    private static Matrix4f reverseDepth(Matrix4f projection)
    {
        Matrix4f result = new Matrix4f(projection);

        if (projection.m32() >= 0F)
        {
            return result;
        }

        boolean zeroToOne = RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
        float z = zeroToOne ? -0.5F : -1F;
        float w = zeroToOne ? 0.5F : 0F;

        return result
            .m02(z * projection.m02() + w * projection.m03())
            .m12(z * projection.m12() + w * projection.m13())
            .m22(z * projection.m22() + w * projection.m23())
            .m32(z * projection.m32() + w * projection.m33());
    }

    private static int floats(Kind kind)
    {
        return switch (kind)
        {
            case COLOR -> COLOR_FLOATS;
            case TEXTURED -> TEXTURED_FLOATS;
            case FLARE -> 0;
        };
    }

    private static PrimitiveTopology topology(int glMode)
    {
        return switch (glMode)
        {
            case GL11.GL_LINES -> PrimitiveTopology.DEBUG_LINES;
            case GL11.GL_LINE_STRIP -> PrimitiveTopology.DEBUG_LINE_STRIP;
            default -> PrimitiveTopology.TRIANGLES;
        };
    }
}
