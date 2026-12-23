package elgatopro300.irlcal.core.light.shadow;

/**
 * Where each shadow atlas keeps the color of its translucent casters. Both share one small image, so a
 * shader needs a single sampler more. Its size does not follow the shadow quality: a tint has no fine detail.
 *
 * <p>MIRROR: {@code irlite_shadowTint} in the shader library reads the same layout.</p>
 */
public enum ShadowTintRegion
{
    SPOT(0, 2048),
    POINT(2048, 1536);

    public static final String SAMPLER = "irl_shadowTint";
    public static final int WIDTH = 4096;
    public static final int HEIGHT = 2048;

    /**
     * Averages the caster behind one texel of the image. The host shader defines {@code irlCaster}, which returns
     * the color and opacity of a caster texel, or zero where there is no caster. An opaque part lets no light
     * through, so it leaves no color.
     */
    public static final String GLSL = """
        vec4 irlTint(vec2 texel, float scale)
        {
            vec4 sum = vec4(0.0);
            for (int i = 0; i < 16; i++)
            {
                vec4 color = irlCaster(ivec2((texel + (vec2(i & 3, i >> 2) + 0.5) * 0.25) * scale));
                float share = color.a * clamp((1.0 - color.a) * 10.0, 0.0, 1.0);
                sum += vec4(color.rgb * share, share);
            }
            return sum / 16.0;
        }
        """;

    private final int left;
    private final int size;

    ShadowTintRegion(int left, int size)
    {
        this.left = left;
        this.size = size;
    }

    /** The part of the image, as x, y, width and height, that covers a rectangle of an atlas {@code atlasSize} wide. */
    public int[] cover(int x, int y, int width, int height, int atlasSize)
    {
        int x0 = this.scale(x, atlasSize, 0);
        int y0 = this.scale(y, atlasSize, 0);

        return new int[] {
            this.left + x0,
            y0,
            this.scale(x + width, atlasSize, atlasSize - 1) - x0,
            this.scale(y + height, atlasSize, atlasSize - 1) - y0
        };
    }

    private int scale(int pixel, int atlasSize, int round)
    {
        return (int) (((long) pixel * this.size + round) / atlasSize);
    }
}
