package elgatopro300.irlcal.core.light.shadow;

import elgatopro300.irlcal.core.gpu.NativeShadowFilter;
import elgatopro300.irlcal.core.platform.pearl.FilterImage;
import elgatopro300.irlcal.core.platform.pearl.FilterProgram;
import elgatopro300.irlcal.core.platform.pearl.PearlShadows;
import elgatopro300.irlcal.core.platform.vulkan.LayeredTexture;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Storage of the point light filters: six faces per block, one image per tier, grown as
 * {@link ShadowVramBudget} allows. A pass draws the six faces at once, in two rows of
 * three like the blocks of the atlas, and they are then copied to their layers.
 */
abstract class PearlPointFilter implements NativeShadowFilter
{
    private static final Logger LOG = LoggerFactory.getLogger("IRL CAL");
    private static final int TIERS = 3;
    private static final int RETRY_FLUSHES = 600;

    private final String sampler;
    private final LayeredTexture.Shape shape;
    private final GpuFormat format;
    private final FilterImage[] images = new FilterImage[TIERS];
    private final int[] blocks = new int[TIERS];
    private final int[] retry = new int[TIERS];
    private FilterImage scratch;
    /** Blocks whose filtered faces are up to date, except for the ones being rebuilt. */
    private long built;

    PearlPointFilter(String sampler, LayeredTexture.Shape shape, GpuFormat format)
    {
        this.sampler = sampler;
        this.shape = shape;
        this.format = format;
    }

    /** Runs a program on the six faces of a mip. */
    protected final void runFaces(FilterProgram program, GpuTextureView source, boolean linear, FilterImage image, int layer, int mip, int size, int[] ints, float value)
    {
        program.run(this.scratch.layer(0, 0), source, linear, 0, 0, size * 3, size * 2, ints, value);
        this.scratch.copyTo(image, layer, 6, mip, 0, 0, size, size);
    }

    /** Filters the six faces of one block, whose first layer is {@code layer}. */
    protected abstract void rebuildBlock(GpuTextureView depth, FilterImage image, int block, int layer, int base, float far);

    @Override
    public void rebuild(long tiles, long[] rects, float[] far)
    {
        GpuTextureView depth = PearlShadows.liveDepth(PointDepthAtlas.nativeLayers());

        if (depth == null)
        {
            return;
        }

        if (this.scratch == null)
        {
            int size = PointDepthAtlas.getTileSize() / 2;

            this.scratch = new FilterImage(this.sampler + " scratch", LayeredTexture.Shape.PLAIN, this.format, size * 3, size * 2, 1, 1);
        }

        for (int tier = 0; tier < TIERS; tier++)
        {
            int start = PointDepthAtlas.tierStartBlock(tier);
            long range = (1L << PointDepthAtlas.tierBlockCount(tier)) - 1L;
            long mask = tiles >>> start & range;

            if (mask == 0L)
            {
                continue;
            }

            if (this.grow(tier, Long.SIZE - Long.numberOfLeadingZeros(mask)))
            {
                /* The new image starts empty: bring back what the old one had */
                mask |= this.built >>> start & range;
            }

            int base = PointDepthAtlas.tierFaceSizePx(tier) / 2;

            for (long rest = mask; rest != 0L; rest &= rest - 1L)
            {
                int local = Long.numberOfTrailingZeros(rest);

                if (local < this.blocks[tier])
                {
                    this.rebuildBlock(depth, this.images[tier], start + local, local * 6, base, far == null ? 0F : far[start + local]);
                    this.built |= 1L << (start + local);
                }
            }
        }
    }

    /** Makes room for {@code needed} blocks and says whether the image was replaced. */
    private boolean grow(int tier, int needed)
    {
        if (needed <= this.blocks[tier])
        {
            return false;
        }

        if (this.retry[tier] > 0)
        {
            this.retry[tier] -= 1;

            return false;
        }

        int count = Math.min(PointDepthAtlas.tierBlockCount(tier), Math.max(needed, ShadowVramBudget.approvedPointBlocks(tier)));
        int face = PointDepthAtlas.tierFaceSizePx(tier);
        FilterImage image;

        try
        {
            image = new FilterImage(this.sampler + tier, this.shape, this.format, face / 2, face / 2, count * 6, Integer.numberOfTrailingZeros(face));
        }
        catch (RuntimeException failure)
        {
            this.retry[tier] = RETRY_FLUSHES;
            LOG.warn("Could not allocate {} blocks for {}; keeping {}", count, this.sampler, this.blocks[tier], failure);

            return false;
        }

        if (this.images[tier] != null)
        {
            this.images[tier].close();
        }

        this.images[tier] = image.show(tier == 0 ? this.sampler : this.sampler + tier);
        this.blocks[tier] = count;

        return true;
    }

    @Override
    public boolean ready(int tier, int tile)
    {
        return this.blocks[tier] > tile;
    }

    @Override
    public int allocatedTiles(int tier)
    {
        return this.blocks[tier];
    }

    @Override
    public long allocatedBytes()
    {
        long total = this.scratch == null ? 0L : this.scratch.bytes();

        for (FilterImage image : this.images)
        {
            total += image == null ? 0L : image.bytes();
        }

        return total;
    }

    @Override
    public void delete()
    {
        for (int tier = 0; tier < TIERS; tier++)
        {
            if (this.images[tier] != null)
            {
                this.images[tier].close();
                this.images[tier] = null;
            }

            this.blocks[tier] = 0;
            this.retry[tier] = 0;
        }

        if (this.scratch != null)
        {
            this.scratch.close();
            this.scratch = null;
        }

        this.built = 0L;
    }
}
