package elgatopro300.irlcal.core.platform.pearl;

import elgatopro300.irlcal.core.platform.vulkan.LayeredTexture;
import elgatopro300.irlcal.core.platform.vulkan.LayeredTextureView;
import elgatopro300.irlcal.core.platform.vulkan.VulkanSamplers;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import java.util.ArrayList;
import java.util.List;

/**
 * A layered float image with mips, plus the views the filter passes draw to and read from.
 * RenderPearl does not let a pass read a texture it draws to, not even another mip, nor
 * draw to a texture with several layers. Those parts are drawn to a flat scratch image and copied.
 */
public final class FilterImage
{
    private final LayeredTexture texture;
    private final LayeredTextureView[] layers;
    private final LayeredTextureView[] mips;
    private final List<LayeredTextureView> views = new ArrayList<>();
    private final long bytes;
    private String sampler;
    private LayeredTextureView sampled;

    public FilterImage(String label, LayeredTexture.Shape shape, GpuFormat format, int width, int height, int layers, int mips)
    {
        long total = 0L;

        this.texture = LayeredTexture.create(label, shape, format, width, height, layers, mips, true);
        this.layers = new LayeredTextureView[layers * mips];
        this.mips = new LayeredTextureView[mips];

        for (int i = 0; i < mips; i++)
        {
            total += Math.max(1L, width >> i) * Math.max(1L, height >> i) * format.blockSize() * layers;
        }

        this.bytes = total;
    }

    /** Shows the image through a shader sampler until it is closed. */
    public FilterImage show(String sampler)
    {
        this.sampler = sampler;
        this.sampled = this.track(this.texture.sampledView());
        VulkanSamplers.set(sampler, this.sampled);

        return this;
    }

    /** One mip of one layer. */
    public GpuTextureView layer(int layer, int mip)
    {
        int index = layer * this.mips.length + mip;

        if (this.layers[index] == null)
        {
            this.layers[index] = this.track(this.texture.layerView(layer, mip));
        }

        return this.layers[index];
    }

    /** One mip of every layer, as a 2D array. */
    public GpuTextureView mip(int mip)
    {
        if (this.mips[mip] == null)
        {
            this.mips[mip] = this.track(this.texture.mipView(mip));
        }

        return this.mips[mip];
    }

    /** Copies {@code count} rectangles of this image, in rows of three, into as many layers of {@code target}. */
    public void copyTo(FilterImage target, int layer, int count, int mip, int x, int y, int width, int height)
    {
        this.texture.copyTo(target.texture, layer, count, mip, x, y, width, height);
    }

    public int levels()
    {
        return this.mips.length;
    }

    public long bytes()
    {
        return this.bytes;
    }

    public void close()
    {
        if (this.sampler != null)
        {
            VulkanSamplers.clear(this.sampler, this.sampled);
        }

        for (LayeredTextureView view : this.views)
        {
            view.close();
        }

        this.texture.close();
    }

    private LayeredTextureView track(LayeredTextureView view)
    {
        this.views.add(view);

        return view;
    }
}
