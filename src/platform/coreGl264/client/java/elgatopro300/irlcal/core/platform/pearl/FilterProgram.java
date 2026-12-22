package elgatopro300.irlcal.core.platform.pearl;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.util.Optional;

/** A shader that fills a rectangle of a float image from the image in {@code uSrc}. */
public final class FilterProgram
{
    /** Declares the 48 bytes of {@link #run}: eight integers and four floats. */
    public static final String HEADER = """
        #version 450
        layout(push_constant) uniform Push
        {
            ivec4 uA;
            ivec4 uB;
            vec4 uC;
        };
        """;

    private static final int PUSH_BYTES = 48;

    private static final String VERT = """
        #version 450
        void main()
        {
            gl_Position = vec4(vec2((gl_VertexIndex << 1) & 2, gl_VertexIndex & 2) * 2.0 - 1.0, 0.0, 1.0);
        }
        """;

    private final String name;
    private final String fragment;
    private final RenderPassLayout layout;
    private CompiledRenderPipeline pipeline;

    public FilterProgram(String name, GpuFormat format, String fragment)
    {
        this.name = name;
        this.fragment = fragment;
        this.layout = RenderPassLayout.simple("IRL CAL " + name, format);
    }

    public void run(GpuTextureView target, GpuTextureView source, boolean linear, int x, int y, int width, int height, int[] ints, float value)
    {
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        RenderPassDescriptor.Builder descriptor = RenderPassDescriptor.builder(this.layout);

        descriptor.withAttachment(target);

        if (this.pipeline == null)
        {
            this.pipeline = this.compile();
        }

        try (MemoryStack stack = MemoryStack.stackPush();
            RenderPass pass = PearlPipelines.open(encoder, descriptor.build(new RenderPass.RenderArea(x, y, width, height))))
        {
            ByteBuffer push = stack.calloc(PUSH_BYTES);

            push.asIntBuffer().put(ints);
            push.putFloat(32, value);
            pass.setViewport(x, y, width, height);
            pass.setPipeline(this.pipeline);
            pass.setUniform("uSrc", source, RenderSystem.getSamplerCache().getClampToEdge(linear ? FilterMode.LINEAR : FilterMode.NEAREST));
            pass.pushConstants(push);
            pass.draw(3, 1, 0, 0);
        }
    }

    private CompiledRenderPipeline compile()
    {
        RenderPipeline pipeline = PearlPipelines.start("filter/" + this.name)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withPushConstantSize(PUSH_BYTES)
            .withBindGroupLayout(BindGroupLayout.builder().withUniform("uSrc", UniformType.COMBINED_IMAGE_SAMPLER).build())
            .withColorTargetState(0, new ColorTargetState(Optional.empty(), ColorTargetState.WRITE_ALL))
            .build();

        return PearlPipelines.compile(pipeline, this.layout, VERT, this.fragment);
    }
}
