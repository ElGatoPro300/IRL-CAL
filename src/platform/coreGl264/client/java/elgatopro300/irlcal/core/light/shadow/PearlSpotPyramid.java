package elgatopro300.irlcal.core.light.shadow;

import elgatopro300.irlcal.core.gpu.NativeShadowFilter;
import elgatopro300.irlcal.core.platform.pearl.FilterImage;
import elgatopro300.irlcal.core.platform.pearl.FilterProgram;
import elgatopro300.irlcal.core.platform.pearl.PearlShadows;
import elgatopro300.irlcal.core.platform.vulkan.LayeredTexture;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTextureView;

/** {@link SpotShadowPyramid} for RenderPearl: nearest and farthest depth of each 2x2 block, down to one texel per tile. */
public final class PearlSpotPyramid implements NativeShadowFilter
{
    private static final FilterProgram REDUCE = new FilterProgram("spot_pyramid", GpuFormat.RG32_FLOAT, FilterProgram.HEADER + """
        uniform sampler2D uSrc;
        layout(location = 0) out vec2 fragColor;
        vec2 load(ivec2 p)
        {
            vec2 v = texelFetch(uSrc, p, 0).rg;
            return uB.x == 1 ? v.rr : v;
        }
        void main()
        {
            ivec2 s = uA.xy + (ivec2(gl_FragCoord.xy) - uA.zw) * 2;
            vec2 a = load(s);
            vec2 b = load(s + ivec2(1, 0));
            vec2 c = load(s + ivec2(0, 1));
            vec2 d = load(s + ivec2(1, 1));
            fragColor = vec2(min(min(a.x, b.x), min(c.x, d.x)), max(max(a.y, b.y), max(c.y, d.y)));
        }
        """);

    private FilterImage image;
    private FilterImage scratch;

    @Override
    public void rebuild(long tiles, long[] rects, float[] far)
    {
        GpuTextureView depth = PearlShadows.liveDepth(SpotlightDepthAtlas.nativeLayers());

        if (depth == null)
        {
            return;
        }

        if (this.image == null)
        {
            int side = Math.max(1, SpotlightDepthAtlas.getTileSize() / 4);

            this.scratch = new FilterImage("spot pyramid scratch", LayeredTexture.Shape.PLAIN, GpuFormat.RG32_FLOAT, side, side, 1, 1);
            this.image = new FilterImage("spot pyramid", LayeredTexture.Shape.PLAIN, GpuFormat.RG32_FLOAT,
                SpotlightDepthAtlas.getAtlasWidth() / 2, SpotlightDepthAtlas.getAtlasHeight() / 2, 1, Integer.numberOfTrailingZeros(SpotlightDepthAtlas.getTileSize()))
                .show("irl_spotShadowPyramid");
        }

        for (long rest = tiles; rest != 0L; rest &= rest - 1L)
        {
            this.rebuildTile(depth, Long.numberOfTrailingZeros(rest), rects);
        }
    }

    private void rebuildTile(GpuTextureView depth, int tile, long[] rects)
    {
        int size = SpotlightDepthAtlas.tileSizePx(tile);
        long rect = rects[tile] == ShadowRect.FULL ? ShadowRect.pack(0, 0, size, size) : rects[tile];

        for (int lod = 0; lod < this.image.levels(); lod++)
        {
            int region = size >> (lod + 1);

            if (region == 0)
            {
                return;
            }

            int step = 1 << (lod + 1);
            int x0 = Math.min(region - 1, ShadowRect.x0(rect) / step);
            int y0 = Math.min(region - 1, ShadowRect.y0(rect) / step);
            int x1 = Math.min(region, (ShadowRect.x1(rect) + step - 1) / step);
            int y1 = Math.min(region, (ShadowRect.y1(rect) + step - 1) / step);
            int x = (SpotlightDepthAtlas.tilePixelX(tile) >> (lod + 1)) + x0;
            int y = (SpotlightDepthAtlas.tilePixelY(tile) >> (lod + 1)) + y0;

            int width = x1 - x0;
            int height = y1 - y0;

            if (lod == 0)
            {
                REDUCE.run(this.image.layer(0, 0), depth, false, x, y, width, height, new int[] {x * 2, y * 2, x, y, 1}, 0F);
            }
            else
            {
                REDUCE.run(this.scratch.layer(0, 0), this.image.layer(0, lod - 1), false, 0, 0, width, height, new int[] {x * 2, y * 2}, 0F);
                this.scratch.copyTo(this.image, 0, 1, lod, x, y, width, height);
            }
        }
    }

    @Override
    public boolean ready(int tier, int tile)
    {
        return this.image != null;
    }

    @Override
    public int allocatedTiles(int tier)
    {
        return this.image == null ? 0 : SpotlightDepthAtlas.tierTileCount(tier);
    }

    @Override
    public long allocatedBytes()
    {
        return this.image == null ? 0L : this.image.bytes() + this.scratch.bytes();
    }

    @Override
    public void delete()
    {
        if (this.image != null)
        {
            this.image.close();
            this.scratch.close();
            this.image = null;
        }
    }
}
