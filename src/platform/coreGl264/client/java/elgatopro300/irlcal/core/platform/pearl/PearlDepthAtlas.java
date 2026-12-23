package elgatopro300.irlcal.core.platform.pearl;

import elgatopro300.irlcal.core.gpu.NativeDepthAtlas;
import elgatopro300.irlcal.core.light.shadow.ShadowTintRegion;
import elgatopro300.irlcal.core.platform.vulkan.VulkanSamplers;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

/** Live and static depth of one light kind. Each image is created the first time it is needed. */
final class PearlDepthAtlas implements NativeDepthAtlas
{
    private static final int USAGE = GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_COPY_SRC | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT;

    private final String sampler;
    private final ShadowTintRegion region;
    private final PearlShadowTint tint;
    private final int width;
    private final int height;
    private GpuTextureView live;
    private GpuTextureView fixed;

    PearlDepthAtlas(String sampler, ShadowTintRegion region, PearlShadowTint tint, int width, int height)
    {
        this.sampler = sampler;
        this.region = region;
        this.tint = tint;
        this.width = width;
        this.height = height;
    }

    GpuTextureView view(boolean toStatic)
    {
        if (toStatic)
        {
            if (this.fixed == null)
            {
                this.fixed = this.create("static");
            }

            return this.fixed;
        }

        if (this.live == null)
        {
            this.live = this.create("live");
            VulkanSamplers.set(this.sampler, this.live);
        }

        return this.live;
    }

    ShadowTintRegion region()
    {
        return this.region;
    }

    int size()
    {
        return this.width;
    }

    /** The live image, or null before its first tile. */
    GpuTextureView liveOrNull()
    {
        return this.live;
    }

    private GpuTextureView create(String layer)
    {
        GpuTexture texture = RenderSystem.getDevice().createTexture("IRL CAL " + this.sampler + " " + layer, USAGE, GpuFormat.D32_FLOAT, this.width, this.height, 1, 1);

        RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(texture, 1D);

        return RenderSystem.getDevice().createTextureView(texture);
    }

    @Override
    public void copyStaticToLive(int x, int y, int width, int height)
    {
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(this.view(true).texture(), this.view(false).texture(), 0, x, y, x, y, width, height);
        this.tint.copyStaticToLive(this.region, x, y, width, height, this.width);
    }

    @Override
    public long allocatedBytes()
    {
        long layer = (long) this.width * this.height * Float.BYTES;

        return (this.live == null ? 0L : layer) + (this.fixed == null ? 0L : layer);
    }

    @Override
    public void close()
    {
        if (this.live != null)
        {
            VulkanSamplers.clear(this.sampler, this.live);
        }

        release(this.live);
        release(this.fixed);
        this.live = null;
        this.fixed = null;
    }

    private static void release(GpuTextureView view)
    {
        if (view != null)
        {
            view.close();
            view.texture().close();
        }
    }
}
