package elgatopro300.irlcal.core.light.shadow;

import elgatopro300.irlcal.core.platform.pearl.FilterImage;
import elgatopro300.irlcal.core.platform.pearl.FilterProgram;
import elgatopro300.irlcal.core.platform.vulkan.LayeredTexture;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTextureView;

/** {@link PointShadowPyramid} for RenderPearl. */
public final class PearlPointPyramid extends PearlPointFilter
{
    private static final String REDUCE = """
        layout(location = 0) out vec2 fragColor;
        vec2 reduce(vec2 a, vec2 b, vec2 c, vec2 d)
        {
            return vec2(min(min(a.x, b.x), min(c.x, d.x)), max(max(a.y, b.y), max(c.y, d.y)));
        }
        """;

    /** uA: position of the block in the atlas, whose faces are laid out like the output. */
    private static final FilterProgram FIRST = new FilterProgram("point_pyramid_first", GpuFormat.RG32_FLOAT, FilterProgram.HEADER + REDUCE + """
        uniform sampler2D uSrc;
        void main()
        {
            ivec2 s = uA.xy + ivec2(gl_FragCoord.xy) * 2;
            fragColor = reduce(texelFetch(uSrc, s, 0).rr, texelFetch(uSrc, s + ivec2(1, 0), 0).rr,
                texelFetch(uSrc, s + ivec2(0, 1), 0).rr, texelFetch(uSrc, s + ivec2(1, 1), 0).rr);
        }
        """);

    /** uA: first layer, face size. */
    private static final FilterProgram NEXT = new FilterProgram("point_pyramid_next", GpuFormat.RG32_FLOAT, FilterProgram.HEADER + REDUCE + """
        uniform sampler2DArray uSrc;
        void main()
        {
            ivec2 p = ivec2(gl_FragCoord.xy);
            ivec2 cell = p / uA.y;
            ivec3 s = ivec3((p - cell * uA.y) * 2, uA.x + cell.y * 3 + cell.x);
            fragColor = reduce(texelFetch(uSrc, s, 0).rg, texelFetch(uSrc, s + ivec3(1, 0, 0), 0).rg,
                texelFetch(uSrc, s + ivec3(0, 1, 0), 0).rg, texelFetch(uSrc, s + ivec3(1, 1, 0), 0).rg);
        }
        """);

    public PearlPointPyramid()
    {
        super("irl_pointShadowPyramid", LayeredTexture.Shape.ARRAY, GpuFormat.RG32_FLOAT);
    }

    @Override
    protected void rebuildBlock(GpuTextureView depth, FilterImage image, int block, int layer, int base, float far)
    {
        this.runFaces(FIRST, depth, false, image, layer, 0, base, new int[] {PointDepthAtlas.blockPixelX(block), PointDepthAtlas.blockPixelY(block)}, 0F);

        for (int lod = 1; lod < image.levels(); lod++)
        {
            int size = base >> lod;

            this.runFaces(NEXT, image.mip(lod - 1), false, image, layer, lod, size, new int[] {layer, size}, 0F);
        }
    }
}
