package elgatopro300.irlcal.core.light.shadow;

import elgatopro300.irlcal.core.platform.pearl.FilterImage;
import elgatopro300.irlcal.core.platform.pearl.FilterProgram;
import elgatopro300.irlcal.core.platform.vulkan.LayeredTexture;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTextureView;

/**
 * {@link PointShadowEvsm} for RenderPearl. As in {@link PearlSpotMoments}, only the first
 * level blurs in two passes. Taps outside a face continue on its neighbour.
 */
public final class PearlPointMoments extends PearlPointFilter
{
    /** uA: position of the block in the atlas, whose faces are laid out like the output. */
    private static final FilterProgram CONVERT = new FilterProgram("point_convert", GpuFormat.RGBA32_FLOAT, FilterProgram.HEADER + """
        uniform sampler2D uSrc;
        layout(location = 0) out vec4 fragColor;
        void main()
        {
            float far = uC.x;
            ivec2 s = uA.xy + ivec2(gl_FragCoord.xy) * 2;
            vec4 m = vec4(0.0);
            for (int j = 0; j < 2; j++)
            for (int i = 0; i < 2; i++)
            {
                float ndcZ = texelFetch(uSrc, s + ivec2(i, j), 0).r * 2.0 - 1.0;
                float dist = (2.0 * far * 0.05) / max((far + 0.05) - ndcZ * (far - 0.05), 1e-6);
                float lz = clamp((dist - 0.05) / (far - 0.05), 0.0, 1.0);
                float lz2 = lz * lz;
                m += vec4(lz, lz2, -(lz2 * lz), lz2 * lz2);
            }
            fragColor = m * 0.25;
        }
        """);

    /** uA: first layer, axis, face size. {@code find} moves a texel outside its face to the face it belongs to. */
    private static final String CUBE = """
        uniform sampler2DArray uSrc;
        layout(location = 0) out vec4 fragColor;
        const float W[5] = float[5](0.0625, 0.25, 0.375, 0.25, 0.0625);
        vec3 faceDir(int face, vec2 st)
        {
            if (face == 0) return vec3( 1.0, -st.y, -st.x);
            if (face == 1) return vec3(-1.0, -st.y,  st.x);
            if (face == 2) return vec3( st.x,  1.0,  st.y);
            if (face == 3) return vec3( st.x, -1.0, -st.y);
            if (face == 4) return vec3( st.x, -st.y,  1.0);
            return vec3(-st.x, -st.y, -1.0);
        }
        ivec3 find(int face, ivec2 p)
        {
            int size = uA.z;
            if (p.x >= 0 && p.y >= 0 && p.x < size && p.y < size)
            {
                return ivec3(p, uA.x + face);
            }
            vec3 d = faceDir(face, ((vec2(p) + 0.5) / float(size)) * 2.0 - 1.0);
            vec3 a = abs(d);
            int other;
            vec2 st;
            if (a.x >= a.y && a.x >= a.z)
            {
                other = d.x > 0.0 ? 0 : 1;
                st = vec2(d.x > 0.0 ? -d.z : d.z, -d.y) / a.x;
            }
            else if (a.y >= a.z)
            {
                other = d.y > 0.0 ? 2 : 3;
                st = vec2(d.x, d.y > 0.0 ? d.z : -d.z) / a.y;
            }
            else
            {
                other = d.z > 0.0 ? 4 : 5;
                st = vec2(d.z > 0.0 ? d.x : -d.x, -d.y) / a.z;
            }
            return ivec3(clamp(ivec2((st * 0.5 + 0.5) * float(size)), ivec2(0), ivec2(size - 1)), uA.x + other);
        }
        """;

    private static final FilterProgram BLUR = new FilterProgram("point_blur", GpuFormat.RGBA32_FLOAT, FilterProgram.HEADER + CUBE + """
        void main()
        {
            ivec2 p = ivec2(gl_FragCoord.xy);
            ivec2 cell = p / uA.z;
            ivec2 axis = uA.y == 1 ? ivec2(1, 0) : ivec2(0, 1);
            p -= cell * uA.z;
            fragColor = vec4(0.0);
            for (int k = -2; k <= 2; k++)
            {
                fragColor += W[k + 2] * texelFetch(uSrc, find(cell.y * 3 + cell.x, p + axis * k), 0);
            }
        }
        """);

    /** A single texel has no neighbours to blur with, as in the OpenGL path. */
    private static final FilterProgram LEVEL = new FilterProgram("point_level", GpuFormat.RGBA32_FLOAT, FilterProgram.HEADER + CUBE + """
        vec4 load(ivec3 p)
        {
            return textureLod(uSrc, vec3((vec2(p.xy) + 0.5) / float(uA.z), float(p.z)), 0.0);
        }
        void main()
        {
            ivec2 p = ivec2(gl_FragCoord.xy);
            ivec2 cell = p / uA.z;
            int face = cell.y * 3 + cell.x;
            p -= cell * uA.z;
            if (uA.z < 2)
            {
                fragColor = load(ivec3(p, uA.x + face));
                return;
            }
            fragColor = vec4(0.0);
            for (int j = -2; j <= 2; j++)
            for (int i = -2; i <= 2; i++)
            {
                fragColor += W[i + 2] * W[j + 2] * load(find(face, p + ivec2(i, j)));
            }
        }
        """);

    public PearlPointMoments()
    {
        super("irl_pointEvsm", LayeredTexture.Shape.CUBE_ARRAY, GpuFormat.RGBA32_FLOAT);
    }

    @Override
    protected void rebuildBlock(GpuTextureView depth, FilterImage image, int block, int layer, int base, float far)
    {
        this.runFaces(CONVERT, depth, false, image, layer, 0, base, new int[] {PointDepthAtlas.blockPixelX(block), PointDepthAtlas.blockPixelY(block)}, far);
        this.runFaces(BLUR, image.mip(0), false, image, layer, 0, base, new int[] {layer, 1, base}, 0F);
        this.runFaces(BLUR, image.mip(0), false, image, layer, 0, base, new int[] {layer, 0, base}, 0F);

        for (int lod = 1; lod < image.levels(); lod++)
        {
            int size = base >> lod;

            this.runFaces(LEVEL, image.mip(lod - 1), true, image, layer, lod, size, new int[] {layer, 0, size}, 0F);
        }
    }
}
