package elgatopro300.irlcal.light;

import elgatopro300.irlcal.graphics.GlDraw;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.math.AreaLightMath;
import elgatopro300.irlcal.math.LightOrientationMath;

import org.joml.Matrix4f;

/**
 * Line wireframe of an area light: the emitting rectangle, the beam's cross
 * section at its reach (widened by the spread) and the four edges between them.
 * Shared by the editor gizmo and the in-world light guides.
 */
public final class AreaWireframe
{
    private static final float[][] SIGNS = { { -1F, -1F }, { 1F, -1F }, { 1F, 1F }, { -1F, 1F } };

    private AreaWireframe()
    {}

    /**
     * Draws the wireframe with the rectangle centered on {@code (x, y, z)} in the
     * matrix space; {@code maxReach} caps the drawn beam length.
     */
    public static void draw(GlDraw.ColorBuffer buf, Matrix4f m, float x, float y, float z, LightInstance l, float maxReach, float r, float g, float b, float a)
    {
        float dx = l.dx;
        float dy = l.dy;
        float dz = l.dz;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (len < 0.0001F)
        {
            dx = 0F;
            dy = -1F;
            dz = 0F;
        }
        else
        {
            dx /= len;
            dy /= len;
            dz /= len;
        }

        float halfW = Math.max(l.areaWidth, 0.01F) * 0.5F;
        float halfH = Math.max(l.areaHeight, 0.01F) * 0.5F;
        float roll = LightOrientationMath.beamTwist(l, dx, dy, dz) + (float) Math.toRadians(l.areaRoll);
        float reach = Math.max(0.1F, Math.min(l.distance, maxReach));
        float apexDist = AreaLightMath.apexDistance(l.areaWidth, l.areaHeight, l.areaSpread);
        float farScale = (apexDist + reach) / apexDist;
        float[][] near = new float[4][3];

        for (int i = 0; i < 4; i++)
        {
            AreaLightMath.rectCorner(dx, dy, dz, halfW, halfH, roll, SIGNS[i][0], SIGNS[i][1], near[i]);
        }

        for (int i = 0; i < 4; i++)
        {
            float[] c0 = near[i];
            float[] c1 = near[(i + 1) % 4];

            line(buf, m, x + c0[0], y + c0[1], z + c0[2], x + c1[0], y + c1[1], z + c1[2], r, g, b, a);

            float fx = x + dx * reach + c0[0] * farScale;
            float fy = y + dy * reach + c0[1] * farScale;
            float fz = z + dz * reach + c0[2] * farScale;
            float gx = x + dx * reach + c1[0] * farScale;
            float gy = y + dy * reach + c1[1] * farScale;
            float gz = z + dz * reach + c1[2] * farScale;

            line(buf, m, fx, fy, fz, gx, gy, gz, r, g, b, a * 0.5F);
            line(buf, m, x + c0[0], y + c0[1], z + c0[2], fx, fy, fz, r, g, b, a * 0.5F);
        }

        line(buf, m, x, y, z, x + dx * reach, y + dy * reach, z + dz * reach, r, g, b, a);
    }

    private static void line(GlDraw.ColorBuffer buf, Matrix4f m, float x1, float y1, float z1, float x2, float y2, float z2, float r, float g, float b, float a)
    {
        buf.vertex(m, x1, y1, z1, r, g, b, a);
        buf.vertex(m, x2, y2, z2, r, g, b, a);
    }
}
