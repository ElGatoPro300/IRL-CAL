package elgatopro300.irlcal.core.light.shadow;

/** The order in which the texels of a shadow map stop blocking light, the same on every backend. */
public final class ShadowPattern
{
    /** An 8x8 ordered pattern between 0 and 1: a caster blocks the texels whose value is below its opacity. */
    public static final String GLSL = """
        float irlPattern(ivec2 p)
        {
            int x = p.x ^ p.y;
            int v = ((x & 1) << 5) | ((p.y & 1) << 4) | ((x & 2) << 2) | ((p.y & 2) << 1) | ((x & 4) >> 1) | ((p.y & 4) >> 2);
            return (float(v) + 0.5) / 64.0;
        }
        """;

    private ShadowPattern()
    {}
}
