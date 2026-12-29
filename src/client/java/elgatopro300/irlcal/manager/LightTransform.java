package elgatopro300.irlcal.manager;

import elgatopro300.irlcal.math.LightOrientationMath;

import org.joml.Quaternionf;

/**
 * Place and rotation of a light, to copy them from one light to another.
 */
public record LightTransform(double x, double y, double z, float rx, float ry, float rz)
{
    /** A new light points straight down. */
    private static final float DEFAULT_RX = -90F;

    public static LightTransform of(LightInstance light)
    {
        return new LightTransform(light.x, light.y, light.z, light.rx, light.ry, light.rz);
    }

    public static void resetRotation(LightInstance light)
    {
        rotate(light, DEFAULT_RX, 0F, 0F);
    }

    /**
     * Points the light to the opposite side, without turning its rectangle or picture upside down.
     */
    public static void invertDirection(LightInstance light)
    {
        Quaternionf opposite = LightOrientationMath.quaternionFromEuler(light.rx, light.ry, light.rz).rotateY((float) Math.PI);
        float[] euler = LightOrientationMath.eulerFromQuaternion(opposite, new float[] {0F, 0F, 0F});

        rotate(light, euler[0], euler[1], euler[2]);
    }

    private static void rotate(LightInstance light, float rx, float ry, float rz)
    {
        light.rx = rx;
        light.ry = ry;
        light.rz = rz;
        LightOrientationMath.applyEulerToSpotDirection(light);
    }

    public void applyPosition(LightInstance light)
    {
        light.x = this.x;
        light.y = this.y;
        light.z = this.z;
    }

    public void applyRotation(LightInstance light)
    {
        rotate(light, this.rx, this.ry, this.rz);
    }
}
