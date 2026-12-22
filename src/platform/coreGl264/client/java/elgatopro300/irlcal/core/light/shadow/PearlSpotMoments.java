package elgatopro300.irlcal.core.light.shadow;

import elgatopro300.irlcal.core.gpu.NativeShadowFilter;
import elgatopro300.irlcal.core.platform.pearl.FilterImage;
import elgatopro300.irlcal.core.platform.pearl.FilterProgram;
import elgatopro300.irlcal.core.platform.pearl.PearlShadows;
import elgatopro300.irlcal.core.platform.vulkan.LayeredTexture;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTextureView;

/**
 * {@link SpotShadowEvsm} for RenderPearl. The first level is converted and blurred in
 * three passes; the others downsample and blur in one, with a bilinear tap per 2x2 average.
 */
public final class PearlSpotMoments implements NativeShadowFilter
{
    private static final FilterProgram CONVERT = new FilterProgram("spot_convert", GpuFormat.RGBA32_FLOAT, FilterProgram.HEADER + """
        uniform sampler2D uSrc;
        layout(location = 0) out vec4 fragColor;
        void main()
        {
            float far = uC.x;
            int count = uA.z;
            ivec2 s = uA.xy + ivec2(gl_FragCoord.xy) * count;
            vec4 m = vec4(0.0);
            for (int j = 0; j < count; j++)
            for (int i = 0; i < count; i++)
            {
                float ndcZ = texelFetch(uSrc, s + ivec2(i, j), 0).r * 2.0 - 1.0;
                float dist = (2.0 * far * 0.05) / max((far + 0.05) - ndcZ * (far - 0.05), 1e-6);
                float lz = clamp((dist - 0.05) / (far - 0.05), 0.0, 1.0);
                float wp = exp(42.0 * lz);
                float wn = -exp(-8.0 * lz);
                m += vec4(wp, wp * wp, wn, wn * wn);
            }
            fragColor = m / float(count * count);
        }
        """);

    private static final FilterProgram BLUR = new FilterProgram("spot_blur", GpuFormat.RGBA32_FLOAT, FilterProgram.HEADER + """
        uniform sampler2D uSrc;
        layout(location = 0) out vec4 fragColor;
        const float W[5] = float[5](0.0625, 0.25, 0.375, 0.25, 0.0625);
        void main()
        {
            ivec2 p = uA.xy + ivec2(gl_FragCoord.xy) - uA.zw;
            ivec2 axis = uB.z == 1 ? ivec2(1, 0) : ivec2(0, 1);
            fragColor = vec4(0.0);
            for (int k = -2; k <= 2; k++)
            {
                fragColor += W[k + 2] * texelFetch(uSrc, clamp(p + axis * k, ivec2(0), uB.xy), 0);
            }
        }
        """);

    private static final FilterProgram LEVEL = new FilterProgram("spot_level", GpuFormat.RGBA32_FLOAT, FilterProgram.HEADER + """
        uniform sampler2D uSrc;
        layout(location = 0) out vec4 fragColor;
        const float W[5] = float[5](0.0625, 0.25, 0.375, 0.25, 0.0625);
        void main()
        {
            ivec2 p = ivec2(gl_FragCoord.xy) + uB.xy;
            vec2 texel = 2.0 / vec2(textureSize(uSrc, 0));
            fragColor = vec4(0.0);
            for (int j = -2; j <= 2; j++)
            for (int i = -2; i <= 2; i++)
            {
                ivec2 q = clamp(p + ivec2(i, j), ivec2(0), ivec2(uA.z - 1));
                fragColor += W[i + 2] * W[j + 2] * textureLod(uSrc, (vec2(uA.xy + q) + 0.5) * texel, 0.0);
            }
        }
        """);

    private FilterImage image;
    private FilterImage scratch;
    private FilterImage temp;

    @Override
    public void rebuild(long tiles, long[] rects, float[] far)
    {
        GpuTextureView depth = PearlShadows.liveDepth(SpotlightDepthAtlas.nativeLayers());

        if (depth == null)
        {
            return;
        }

        this.create();

        for (long rest = tiles; rest != 0L; rest &= rest - 1L)
        {
            int tile = Long.numberOfTrailingZeros(rest);

            this.rebuildTile(depth, tile, rects[tile], far[tile]);
        }
    }

    private void create()
    {
        if (this.image != null)
        {
            return;
        }

        int shift = SpotlightDepthAtlas.evsmShift();
        int side = Math.max(1, SpotlightDepthAtlas.getTileSize() >> shift);
        int levels = Math.max(1, Integer.numberOfTrailingZeros(SpotlightDepthAtlas.getTileSize()) - shift + 1);

        this.scratch = new FilterImage("spot scratch", LayeredTexture.Shape.PLAIN, GpuFormat.RGBA32_FLOAT, side, side, 1, 1);
        this.temp = new FilterImage("spot temp", LayeredTexture.Shape.PLAIN, GpuFormat.RGBA32_FLOAT, side, side, 1, 1);
        this.image = new FilterImage("spot moments", LayeredTexture.Shape.PLAIN, GpuFormat.RGBA32_FLOAT,
            SpotlightDepthAtlas.getAtlasWidth() >> shift, SpotlightDepthAtlas.getAtlasHeight() >> shift, 1, levels)
            .show("irl_spotEvsm");
    }

    /** Same growing rectangle as the OpenGL path: each level rewrites the changed area plus the blur radius. */
    private void rebuildTile(GpuTextureView depth, int tile, long rect, float far)
    {
        int shift = SpotlightDepthAtlas.evsmShift();
        int size = SpotlightDepthAtlas.tileSizePx(tile);
        int step = 1 << shift;
        int region = size >> shift;

        if (region == 0)
        {
            return;
        }

        boolean full = rect == ShadowRect.FULL;
        int x0 = full ? 0 : Math.min(region - 1, ShadowRect.x0(rect) / step);
        int y0 = full ? 0 : Math.min(region - 1, ShadowRect.y0(rect) / step);
        int x1 = full ? region : Math.min(region, (ShadowRect.x1(rect) + step - 1) / step);
        int y1 = full ? region : Math.min(region, (ShadowRect.y1(rect) + step - 1) / step);

        for (int lod = 0; lod < this.image.levels() && region > 0; lod++, region >>= 1)
        {
            int originX = SpotlightDepthAtlas.tilePixelX(tile) >> (lod + shift);
            int originY = SpotlightDepthAtlas.tilePixelY(tile) >> (lod + shift);

            x0 = Math.max(0, x0 - 2);
            y0 = Math.max(0, y0 - 2);
            x1 = Math.min(region, x1 + 2);
            y1 = Math.min(region, y1 + 2);

            if (lod == 0)
            {
                this.firstLevel(depth, tile, region, x0, y0, x1, y1, far);
            }
            else
            {
                LEVEL.run(this.scratch.layer(0, 0), this.image.layer(0, lod - 1), true, 0, 0, x1 - x0, y1 - y0,
                    new int[] {originX, originY, region, 0, x0, y0}, 0F);
                this.scratch.copyTo(this.image, 0, 1, lod, originX + x0, originY + y0, x1 - x0, y1 - y0);
            }

            x0 >>= 1;
            y0 >>= 1;
            x1 = (x1 + 1) >> 1;
            y1 = (y1 + 1) >> 1;
        }
    }

    private void firstLevel(GpuTextureView depth, int tile, int region, int x0, int y0, int x1, int y1, float far)
    {
        int shift = SpotlightDepthAtlas.evsmShift();
        int pixelX = SpotlightDepthAtlas.tilePixelX(tile);
        int pixelY = SpotlightDepthAtlas.tilePixelY(tile);
        int sx = Math.max(0, x0 - 2);
        int sy = Math.max(0, y0 - 2);
        int width = Math.min(region, x1 + 2) - sx;
        int height = Math.min(region, y1 + 2) - sy;
        int x = (pixelX >> shift) + x0;
        int y = (pixelY >> shift) + y0;

        CONVERT.run(this.scratch.layer(0, 0), depth, false, 0, 0, width, height,
            new int[] {pixelX + (sx << shift), pixelY + (sy << shift), 1 << shift}, far);
        BLUR.run(this.temp.layer(0, 0), this.scratch.layer(0, 0), false, 0, 0, width, height,
            new int[] {0, 0, 0, 0, width - 1, height - 1, 1}, 0F);
        BLUR.run(this.image.layer(0, 0), this.temp.layer(0, 0), false, x, y, x1 - x0, y1 - y0,
            new int[] {x0 - sx, y0 - sy, x, y, width - 1, height - 1, 0}, 0F);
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
        return this.image == null ? 0L : this.image.bytes() + this.scratch.bytes() + this.temp.bytes();
    }

    @Override
    public void delete()
    {
        if (this.image != null)
        {
            this.image.close();
            this.scratch.close();
            this.temp.close();
            this.image = null;
        }
    }
}
