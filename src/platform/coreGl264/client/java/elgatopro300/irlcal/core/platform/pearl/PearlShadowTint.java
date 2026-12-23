package elgatopro300.irlcal.core.platform.pearl;

import elgatopro300.irlcal.core.light.shadow.ShadowTintRegion;
import elgatopro300.irlcal.core.platform.vulkan.VulkanSamplers;

import org.joml.Vector4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.util.List;

/**
 * The color that translucent casters give to the light crossing them. It follows the shadow tiles: cleared
 * with them, and copied from the static layer to the live one. Nothing is allocated until a translucent
 * caster shows up.
 */
final class PearlShadowTint
{
    private static final int USAGE = GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_COPY_SRC | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT;
    private static final int PUSH_BYTES = 16;
    private static final RenderPassLayout LAYOUT = RenderPassLayout.simple("IRL CAL shadow tint", GpuFormat.RGBA8_UNORM);

    /* Reversed depth is 0 where nothing was drawn */
    private static final String FRAG = """
        #version 450
        layout(push_constant) uniform Push
        {
            vec4 uTile;
        };
        layout(location = 0) out vec4 outTint;
        uniform sampler2D uDepth;
        uniform sampler2D uColor;
        vec4 irlCaster(ivec2 texel)
        {
            return texelFetch(uDepth, texel, 0).r > 0.0 ? texelFetch(uColor, texel, 0) : vec4(0.0);
        }
        """ + ShadowTintRegion.GLSL + """
        void main()
        {
            outTint = irlTint(floor(gl_FragCoord.xy) - uTile.xy, uTile.z);
        }
        """;

    private GpuTextureView live;
    private GpuTextureView fixed;
    private CompiledRenderPipeline pipeline;

    /** Clears and draws the part of the image that belongs to a shadow tile. */
    void draw(CommandEncoder encoder, ShadowTintRegion region, boolean toStatic, int[] tile, int[] scissor, int atlasSize, boolean clear, List<CasterTarget> casters)
    {
        if (casters.isEmpty() && (!clear || (toStatic ? this.fixed : this.live) == null))
        {
            return;
        }

        int[] area = region.cover(tile[0], tile[1], tile[2], tile[3], atlasSize);
        GpuTextureView view = this.view(toStatic);
        GpuSampler nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);

        this.compile();

        try (MemoryStack stack = MemoryStack.stackPush(); RenderPass pass = open(encoder, view, area, clear))
        {
            ByteBuffer push = stack.malloc(PUSH_BYTES);

            pass.setViewport(area[0], area[1], area[2], area[3]);

            if (scissor != null)
            {
                int[] part = region.cover(scissor[0], scissor[1], scissor[2], scissor[3], atlasSize);

                pass.enableScissor(part[0], part[1], part[2], part[3]);
            }

            for (CasterTarget caster : casters)
            {
                push.clear();
                push.putFloat(area[0]).putFloat(area[1]).putFloat((float) tile[2] / area[2]).putFloat(0F).flip();
                pass.setPipeline(this.pipeline);
                pass.setUniform("uDepth", caster.depth(), nearest);
                pass.setUniform("uColor", caster.color(), nearest);
                pass.pushConstants(push);
                pass.draw(3, 1, 0, 0);
            }
        }
    }

    void copyStaticToLive(ShadowTintRegion region, int x, int y, int width, int height, int atlasSize)
    {
        if (this.live == null && this.fixed == null)
        {
            return;
        }

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        int[] part = region.cover(x, y, width, height, atlasSize);

        if (this.fixed == null)
        {
            open(encoder, this.live, part, true).close();
        }
        else
        {
            encoder.copyTextureToTexture(this.fixed.texture(), this.view(false).texture(), 0, part[0], part[1], part[0], part[1], part[2], part[3]);
        }
    }

    /** Frees the images; they come back with the next translucent caster. */
    void release()
    {
        if (this.live != null)
        {
            VulkanSamplers.clear(ShadowTintRegion.SAMPLER, this.live);
        }

        close(this.live);
        close(this.fixed);
        this.live = null;
        this.fixed = null;
    }

    private GpuTextureView view(boolean toStatic)
    {
        if (toStatic)
        {
            if (this.fixed == null)
            {
                this.fixed = create("static");
            }

            return this.fixed;
        }

        if (this.live == null)
        {
            this.live = create("live");
            VulkanSamplers.set(ShadowTintRegion.SAMPLER, this.live);
        }

        return this.live;
    }

    private void compile()
    {
        if (this.pipeline != null)
        {
            return;
        }

        this.pipeline = PearlPipelines.compile(PearlPipelines.start("shadow/tint")
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withPushConstantSize(PUSH_BYTES)
            .withBindGroupLayout(BindGroupLayout.builder().withUniform("uDepth", UniformType.COMBINED_IMAGE_SAMPLER).withUniform("uColor", UniformType.COMBINED_IMAGE_SAMPLER).build())
            .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA)))
            .build(), LAYOUT, PearlShadows.FULLSCREEN_VERT, FRAG);
    }

    private static RenderPass open(CommandEncoder encoder, GpuTextureView view, int[] area, boolean clear)
    {
        RenderPassDescriptor.Builder descriptor = RenderPassDescriptor.builder(LAYOUT);

        if (clear)
        {
            descriptor.withAttachment(view, new Vector4f(0F));
        }
        else
        {
            descriptor.withAttachment(view);
        }

        return PearlPipelines.open(encoder, descriptor.build(new RenderPass.RenderArea(area[0], area[1], area[2], area[3])));
    }

    private static GpuTextureView create(String layer)
    {
        GpuTexture texture = RenderSystem.getDevice().createTexture("IRL CAL shadow tint " + layer, USAGE, GpuFormat.RGBA8_UNORM, ShadowTintRegion.WIDTH, ShadowTintRegion.HEIGHT, 1, 1);

        RenderSystem.getDevice().createCommandEncoder().clearColorTexture(texture, new Vector4f(0F));

        return RenderSystem.getDevice().createTextureView(texture);
    }

    private static void close(GpuTextureView view)
    {
        if (view != null)
        {
            view.close();
            view.texture().close();
        }
    }
}
