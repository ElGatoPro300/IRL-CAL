package elgatopro300.irlcal.math;

import elgatopro300.irlcal.manager.LightInstance;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Pure Java orientation helpers converting between Euler angles (degrees, X then Y then Z), quaternions and
 * spot direction vectors.
 */
public final class LightOrientationMath
{
    private static final float DIRECTION_EPSILON = 0.0001F;
    private static final double GIMBAL_EPSILON = 1.0E-3D;
    private static final float FULL_TURN = 360F;

    private LightOrientationMath()
    {
    }

    /**
     * Converts RX, RY, RZ Euler angles (in degrees) to a unit direction vector by rotating (0, 0, -1).
     */
    public static float[] directionFromEuler(float rx, float ry, float rz)
    {
        float radX = (float) Math.toRadians(rx);
        float radY = (float) Math.toRadians(ry);
        float radZ = (float) Math.toRadians(rz);

        float x = 0F;
        float y = 0F;
        float z = -1F;

        /* 1. Rotate around X axis */
        float cosX = (float) Math.cos(radX);
        float sinX = (float) Math.sin(radX);
        float y1 = y * cosX - z * sinX;
        float z1 = y * sinX + z * cosX;
        float x1 = x;

        /* 2. Rotate around Y axis */
        float cosY = (float) Math.cos(radY);
        float sinY = (float) Math.sin(radY);
        float x2 = x1 * cosY + z1 * sinY;
        float y2 = y1;
        float z2 = -x1 * sinY + z1 * cosY;

        /* 3. Rotate around Z axis */
        float cosZ = (float) Math.cos(radZ);
        float sinZ = (float) Math.sin(radZ);
        float x3 = x2 * cosZ - y2 * sinZ;
        float y3 = x2 * sinZ + y2 * cosZ;
        float z3 = z2;

        return new float[] { x3, y3, z3 };
    }

    /**
     * Orientation of a light with these Euler angles (degrees); it aims along its local -Z.
     */
    public static Quaternionf quaternionFromEuler(float rx, float ry, float rz)
    {
        /* Quaternionf.rotationZYX loses digits near the half turns, and the light would tremble there */
        double x = Math.toRadians(rx) * 0.5D;
        double y = Math.toRadians(ry) * 0.5D;
        double z = Math.toRadians(rz) * 0.5D;
        double sx = Math.sin(x);
        double cx = Math.cos(x);
        double sy = Math.sin(y);
        double cy = Math.cos(y);
        double sz = Math.sin(z);
        double cz = Math.cos(z);

        return new Quaternionf(
            sx * cy * cz - cx * sy * sz,
            cx * sy * cz + sx * cy * sz,
            cx * cy * sz - sx * sy * cz,
            cx * cy * cz + sx * sy * sz
        );
    }

    /**
     * Euler angles (degrees) of an orientation, out of all the equivalent ones the closest to {@code hint}, so
     * the angles never jump while a light turns past 90 or 180 degrees.
     */
    public static float[] eulerFromQuaternion(Quaternionf q, float[] hint)
    {
        Matrix3f m = new Matrix3f().rotation(new Quaternionf(q).normalize());
        double ry = Math.asin(Math.max(-1D, Math.min(1D, -m.m02())));

        if (Math.abs(Math.cos(ry)) <= GIMBAL_EPSILON)
        {
            /* X and Z turn around the same axis here: keep Z where it was and give the rest to X */
            double rx = Math.toDegrees(Math.atan2(-m.m21(), m.m11()));

            return new float[] {
                nearestTurn(rx + (ry > 0D ? hint[2] : -hint[2]), hint[0]),
                nearestTurn(Math.toDegrees(ry), hint[1]),
                hint[2]
            };
        }

        double rx = Math.toDegrees(Math.atan2(m.m12(), m.m22()));
        double rz = Math.toDegrees(Math.atan2(m.m01(), m.m00()));
        double yDegrees = Math.toDegrees(ry);
        float[] direct = { nearestTurn(rx, hint[0]), nearestTurn(yDegrees, hint[1]), nearestTurn(rz, hint[2]) };
        float[] flipped = { nearestTurn(rx + 180D, hint[0]), nearestTurn(180D - yDegrees, hint[1]), nearestTurn(rz + 180D, hint[2]) };

        return distance(flipped, hint) < distance(direct, hint) ? flipped : direct;
    }

    /**
     * Rotation between two keyframes along the shortest arc. Only a segment authored as one or more full turns
     * keeps its angles, as a quaternion cannot tell a full turn from no turn.
     */
    public static float[] interpolateRotation(float[] from, float[] to, float t)
    {
        float[] linear = new float[3];
        boolean fullTurn = false;

        for (int i = 0; i < 3; i++)
        {
            linear[i] = from[i] + (to[i] - from[i]) * t;
            fullTurn |= Math.abs(to[i] - from[i]) >= FULL_TURN;
        }

        if (fullTurn)
        {
            return linear;
        }

        Quaternionf a = quaternionFromEuler(from[0], from[1], from[2]);
        Quaternionf b = quaternionFromEuler(to[0], to[1], to[2]);

        return eulerFromQuaternion(a.slerp(b, t), linear);
    }

    /**
     * Angle (radians) to add to the roll of a rectangle or a gobo so it follows the orientation of its light.
     *
     * <p>The shaders build the image plane from the direction alone, with +Y as up, or +Z near the vertical. That
     * plane ignores the turn of the light around its beam and jumps when the up axis changes. This is the angle
     * from that plane to the real one, whose up is {@code (upX, upY, upZ)}. The direction must be a unit vector.</p>
     */
    public static float beamTwist(float dx, float dy, float dz, float upX, float upY, float upZ)
    {
        Vector3f axis = new Vector3f(dx, dy, dz);
        Vector3f up = new Vector3f(upX, upY, upZ);

        up.fma(-up.dot(axis), axis);

        if (up.lengthSquared() < 1.0E-8F)
        {
            return 0F;
        }

        Vector3f side = Math.abs(dy) > 0.99F ? new Vector3f(0F, 0F, 1F) : new Vector3f(0F, 1F, 0F);

        axis.cross(side, side).normalize();

        Vector3f lift = side.cross(axis, new Vector3f());

        return (float) Math.atan2(up.dot(side), up.dot(lift));
    }

    /**
     * {@link #beamTwist(float, float, float, float, float, float)} of an editor light aimed along a unit direction.
     */
    public static float beamTwist(LightInstance light, float dx, float dy, float dz)
    {
        Vector3f up = quaternionFromEuler(light.rx, light.ry, light.rz).transform(new Vector3f(0F, 1F, 0F));

        return beamTwist(dx, dy, dz, up.x, up.y, up.z);
    }

    /**
     * Takes the whole turns out of the angles of a light (-180 to 180), as after turning it by hand; its
     * orientation stays the same. A keyframe made from it does not spin then.
     */
    public static void dropTurns(LightInstance light)
    {
        light.rx = nearestTurn(light.rx, 0F);
        light.ry = nearestTurn(light.ry, 0F);
        light.rz = nearestTurn(light.rz, 0F);
    }

    private static float nearestTurn(double angle, float hint)
    {
        return (float) (angle + Math.rint((hint - angle) / FULL_TURN) * FULL_TURN);
    }

    private static float distance(float[] a, float[] b)
    {
        return Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]) + Math.abs(a[2] - b[2]);
    }

    /**
     * Updates a light's direction vector (dx, dy, dz) from its Euler rotation (rx, ry, rz).
     */
    public static void applyEulerToSpotDirection(LightInstance light)
    {
        if (light == null)
        {
            return;
        }

        float[] dir = directionFromEuler(light.rx, light.ry, light.rz);

        light.dx = dir[0];
        light.dy = dir[1];
        light.dz = dir[2];
    }

    /**
     * Synchronizes a light's Euler angles (rx, ry) from its current direction vector.
     */
    public static void updateEulerFromDirection(
        LightInstance light,
        boolean normalize,
        boolean wrapRyPositive,
        boolean resetOnZero
    )
    {
        if (light == null)
        {
            return;
        }

        if (normalize)
        {
            float len = (float) Math.sqrt(light.dx * light.dx + light.dy * light.dy + light.dz * light.dz);

            if (len > DIRECTION_EPSILON)
            {
                float ndx = light.dx / len;
                float ndy = Math.max(-1F, Math.min(1F, light.dy / len));
                float ndz = light.dz / len;

                light.rx = (float) Math.toDegrees(Math.asin(ndy));
                light.ry = (float) Math.toDegrees(Math.atan2(-ndx, -ndz));

                if (wrapRyPositive && light.ry < 0F)
                {
                    light.ry += 360F;
                }
            }
            else if (resetOnZero)
            {
                light.rx = -90F;
                light.ry = 0F;
            }

            if (resetOnZero)
            {
                light.rz = 0F;
            }

            return;
        }

        float clampedDy = Math.max(-1F, Math.min(1F, light.dy));

        light.rx = (float) Math.toDegrees(Math.asin(clampedDy));
        light.ry = (float) Math.toDegrees(Math.atan2(-light.dx, -light.dz));
    }
}
