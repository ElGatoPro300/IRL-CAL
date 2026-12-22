package elgatopro300.irlcal.core.platform.vulkan;

import net.irisshaders.iris.vulkan.VulkanCommandBridge;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTexture;

/**
 * A 2D, 2D array or cube array texture. Minecraft's device refuses to create
 * arrays, but its Vulkan texture class already allocates every layer it is given.
 */
public final class LayeredTexture extends VulkanGpuTexture
{
    /** How the whole texture is seen by shaders. */
    public enum Shape
    {
        PLAIN(1), ARRAY(5), CUBE_ARRAY(6);

        final int viewType;

        Shape(int viewType)
        {
            this.viewType = viewType;
        }
    }

    private static final int USAGE = GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_COPY_SRC | GpuTexture.USAGE_TEXTURE_BINDING;

    private final VulkanDevice device;
    private final Shape shape;

    private LayeredTexture(VulkanDevice device, Shape shape, int usage, String label, GpuFormat format, int width, int height, int layers, int mips)
    {
        super(device, usage, label, format, width, height, layers, mips);

        this.device = device;
        this.shape = shape;
    }

    public static LayeredTexture create(String label, Shape shape, GpuFormat format, int width, int height, int layers, int mips, boolean attachment)
    {
        int usage = USAGE;

        if (attachment)
        {
            usage |= GpuTexture.USAGE_RENDER_ATTACHMENT;
        }

        if (shape == Shape.CUBE_ARRAY)
        {
            usage |= GpuTexture.USAGE_CUBEMAP_COMPATIBLE;
        }

        return new LayeredTexture(VulkanCommandBridge.getDevice(), shape, usage, "IRL CAL " + label, format, width, height, layers, mips);
    }

    /** The whole texture, as shaders sample it. */
    public LayeredTextureView sampledView()
    {
        return new LayeredTextureView(this.device, this, this.shape.viewType, 0, this.getMipLevels(), 0, this.getDepthOrLayers());
    }

    /** One mip of one layer, as a render target or a plain 2D input. */
    public LayeredTextureView layerView(int layer, int mip)
    {
        return new LayeredTextureView(this.device, this, Shape.PLAIN.viewType, mip, 1, layer, 1);
    }

    /** Every layer of one mip, as a 2D array. */
    public LayeredTextureView mipView(int mip)
    {
        return new LayeredTextureView(this.device, this, Shape.ARRAY.viewType, mip, 1, 0, this.getDepthOrLayers());
    }
}
