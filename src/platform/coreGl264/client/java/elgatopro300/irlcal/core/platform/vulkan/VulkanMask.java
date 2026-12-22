package elgatopro300.irlcal.core.platform.vulkan;

import elgatopro300.irlcal.core.gpu.NativeMask;

import net.irisshaders.iris.gl.sampler.GlSampler;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;

import java.nio.ByteBuffer;

/** Single-channel image: the cookie array or the blue noise tile. */
final class VulkanMask implements NativeMask
{
    private static BorderSampler border;

    private final String sampler;
    private final int size;
    private final LayeredTexture texture;
    private final LayeredTextureView view;

    VulkanMask(String sampler, int size, int layers, boolean tiled)
    {
        LayeredTexture.Shape shape = layers == 0 ? LayeredTexture.Shape.PLAIN : LayeredTexture.Shape.ARRAY;

        if (border == null)
        {
            border = new BorderSampler();
        }

        this.sampler = sampler;
        this.size = size;
        this.texture = LayeredTexture.create(sampler, shape, GpuFormat.R8_UNORM, size, size, Math.max(1, layers), 1, false);
        this.view = this.texture.sampledView();

        VulkanSamplers.set(sampler, this.view, tiled ? GlSampler.NEAREST_REPEAT : GlSampler.LINEAR, tiled ? null : border);
    }

    @Override
    public void upload(int layer, ByteBuffer pixels)
    {
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(this.texture, pixels, 0, layer, 0, 0, this.size, this.size);
    }

    @Override
    public void close()
    {
        VulkanSamplers.clear(this.sampler, this.view);
        this.view.close();
        this.texture.close();
    }
}
