package elgatopro300.irlcal.math;

import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Camera movements around a point, with the yaw and pitch of Minecraft in degrees. Pure JOML.
 */
public final class OrbitMath
{
    private static final double DOLLY_STEP = 0.88D;

    private OrbitMath()
    {}

    /** Turns a direction from camera space (+Z looks forward, +X is the left) into the world. */
    public static Quaterniond rotation(float yaw, float pitch)
    {
        return new Quaterniond().rotateY(Math.toRadians(-yaw)).rotateX(Math.toRadians(pitch));
    }

    /**
     * Where the eye goes when the camera turns around the pivot. The pivot keeps its place on
     * the screen, wherever it is, so starting to orbit never makes the view jump.
     */
    public static Vector3d orbit(Vector3d eye, Vector3d pivot, float yaw, float pitch, float newYaw, float newPitch)
    {
        Vector3d offset = new Vector3d(eye).sub(pivot);

        rotation(yaw, pitch).conjugate().transform(offset);
        rotation(newYaw, newPitch).transform(offset);

        return offset.add(pivot);
    }

    /** Moves the eye towards the pivot, or away from it with negative steps, between two distances. */
    public static Vector3d dolly(Vector3d eye, Vector3d pivot, double steps, double min, double max)
    {
        Vector3d offset = new Vector3d(eye).sub(pivot);
        double distance = offset.length();

        if (distance < 1.0E-6D)
        {
            return new Vector3d(eye);
        }

        double target = Math.max(min, Math.min(max, distance * Math.pow(DOLLY_STEP, steps)));

        return offset.mul(target / distance).add(pivot);
    }

    /** Where the eye has to be to see the target in the middle of the screen. */
    public static Vector3d focus(Vector3d target, float yaw, float pitch, double distance)
    {
        return rotation(yaw, pitch).transform(new Vector3d(0D, 0D, -distance)).add(target);
    }

    /** Moves the eye across the screen, for the scene to follow the cursor. */
    public static Vector3d pan(Vector3d eye, float yaw, float pitch, double dx, double dy)
    {
        return rotation(yaw, pitch).transform(new Vector3d(dx, dy, 0D)).add(eye);
    }
}
