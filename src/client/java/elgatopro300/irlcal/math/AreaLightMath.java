package elgatopro300.irlcal.math;

/**
 * Pure geometry that turns a rectangular area emitter into the spot the GPU
 * pipeline already understands: a virtual apex sits behind the rectangle on
 * its axis so the rectangle exactly fills the apex's view. Shadows, cookies
 * and the volumetric march then reuse the spot path, and the shader only adds
 * the rectangle mask and the start plane (contract v2 area vec4).
 *
 * <p>{@code spread} is the half-angle, in degrees, by which the beam widens at
 * the rectangle's corners: near the minimum the beam is practically parallel
 * (sunlight through a window), larger values give a widening panel beam.</p>
 */
public final class AreaLightMath
{
    /** Smallest spread: keeps the apex within a sane shadow depth range. */
    public static final float MIN_SPREAD_DEG = 2F;
    public static final float MAX_SPREAD_DEG = 60F;

    /** The circumscribing cone gets this tangent margin so the rectangle's
     *  corners stay strictly inside the spot cone and shadow tile. */
    private static final float CONE_MARGIN = 1.04F;

    private AreaLightMath()
    {}

    /**
     * Resolves the apex spot of a rectangle centered on {@code (x, y, z)} that
     * emits along the unit direction {@code (dx, dy, dz)}.
     */
    public static AreaSpot resolve(double x, double y, double z, float dx, float dy, float dz, float width, float height, float spreadDeg, float range)
    {
        float halfW = halfExtent(width);
        float halfH = halfExtent(height);
        float apexDist = apexDistance(width, height, spreadDeg);
        float tanOuter = tanSpread(spreadDeg) * CONE_MARGIN;
        float cosOuter = (float) (1D / Math.sqrt(1D + tanOuter * tanOuter));

        return new AreaSpot(
            x - dx * apexDist,
            y - dy * apexDist,
            z - dz * apexDist,
            apexDist + Math.max(range, 0.1F),
            cosOuter,
            halfW / apexDist,
            halfH / apexDist,
            apexDist
        );
    }

    /**
     * Distance from the virtual apex to the rectangle: the rectangle's half
     * diagonal over the tangent of the spread.
     */
    public static float apexDistance(float width, float height, float spreadDeg)
    {
        float halfW = halfExtent(width);
        float halfH = halfExtent(height);

        return (float) Math.sqrt(halfW * halfW + halfH * halfH) / tanSpread(spreadDeg);
    }

    /**
     * Writes into {@code out} the offset, from the rectangle center, of the corner
     * at {@code (signX * halfW, signY * halfH)} of a rectangle facing the unit
     * direction {@code (dx, dy, dz)} and rolled by {@code rollRad}. The basis and
     * roll mirror the shader's {@code irlite_areaMask}.
     */
    public static void rectCorner(float dx, float dy, float dz, float halfW, float halfH, float rollRad, float signX, float signY, float[] out)
    {
        /* up = +Z when the axis is nearly vertical, else +Y; s = axis x up, u = s x axis */
        boolean vertical = Math.abs(dy) > 0.99F;
        float upY = vertical ? 0F : 1F;
        float upZ = vertical ? 1F : 0F;
        float sx = dy * upZ - dz * upY;
        float sy = -dx * upZ;
        float sz = dx * upY;
        float sLen = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);

        sx /= sLen;
        sy /= sLen;
        sz /= sLen;

        float ux = sy * dz - sz * dy;
        float uy = sz * dx - sx * dz;
        float uz = sx * dy - sy * dx;

        /* The shader tests R(roll) * p against the extents, so a corner sits at R(-roll) * c */
        float cx = signX * halfW;
        float cy = signY * halfH;
        float cos = (float) Math.cos(rollRad);
        float sin = (float) Math.sin(rollRad);
        float px = cos * cx + sin * cy;
        float py = -sin * cx + cos * cy;

        out[0] = sx * px + ux * py;
        out[1] = sy * px + uy * py;
        out[2] = sz * px + uz * py;
    }

    private static float halfExtent(float size)
    {
        return Math.max(size, 0.01F) * 0.5F;
    }

    private static float tanSpread(float spreadDeg)
    {
        return (float) Math.tan(Math.toRadians(clamp(spreadDeg, MIN_SPREAD_DEG, MAX_SPREAD_DEG)));
    }

    private static float clamp(float value, float min, float max)
    {
        if (!Float.isFinite(value))
        {
            return min;
        }

        return Math.max(min, Math.min(max, value));
    }

    /**
     * The apex spot: position, total range and cone of the virtual apex, plus the
     * rectangle's half-extent tangents seen from it and the apex-to-rectangle distance.
     */
    public record AreaSpot(double apexX, double apexY, double apexZ, float range, float cosOuter, float tanHalfW, float tanHalfH, float apexDist)
    {}
}
