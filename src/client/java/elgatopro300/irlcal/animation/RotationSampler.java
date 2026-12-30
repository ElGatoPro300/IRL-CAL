package elgatopro300.irlcal.animation;

import elgatopro300.irlcal.animation.interp.KeyframeSegment;
import elgatopro300.irlcal.math.LightOrientationMath;

import org.joml.Quaternionf;

/**
 * Rotation of a light between keyframes. It takes the shortest way, unless the keyframes were written one or more
 * full turns apart; Bezier curves go through the angles, as their handles are drawn over them.
 */
public final class RotationSampler
{
    private static final float HALF_TURN = 180F;
    private static final float FULL_TURN = 360F;

    private RotationSampler()
    {
    }

    static float[] sample(KeyframeSegment segment, float[] fallback)
    {
        float[] from = angles(segment.from, fallback);

        if (segment.isHeld())
        {
            return from;
        }

        float[] to = angles(segment.to, fallback);
        LightInterpolation interpolation = segment.getInterpolation();

        if (!interpolation.isSpline())
        {
            return LightOrientationMath.interpolateRotation(from, to, (float) segment.ease());
        }

        float distance = largestTurn(from, to);

        if (interpolation == LightInterpolation.BEZIER || distance >= FULL_TURN)
        {
            float[] target = distance > HALF_TURN && distance < FULL_TURN ? nearest(to, from) : to;

            return new float[] {
                (float) segment.sample(0, fallback[0], target[0]),
                (float) segment.sample(1, fallback[1], target[1]),
                (float) segment.sample(2, fallback[2], target[2])
            };
        }

        return throughOrientations(segment, from, to, fallback);
    }

    private static float[] throughOrientations(KeyframeSegment segment, float[] from, float[] to, float[] fallback)
    {
        LightKeyframe[] keyframes = segment.getKeyframes();
        double[][] numbers = new double[4][keyframes.length];
        Quaternionf last = null;

        for (int i = 0; i < keyframes.length; i++)
        {
            Quaternionf orientation = orientation(angles(keyframes[i], fallback));

            /* A quaternion and its opposite are the same orientation, and only the closest one is not a detour */
            if (last != null && last.dot(orientation) < 0F)
            {
                orientation.set(-orientation.x, -orientation.y, -orientation.z, -orientation.w);
            }

            numbers[0][i] = orientation.x;
            numbers[1][i] = orientation.y;
            numbers[2][i] = orientation.z;
            numbers[3][i] = orientation.w;
            last = orientation;
        }

        Quaternionf result = new Quaternionf(
            (float) segment.interpolate(numbers[0]),
            (float) segment.interpolate(numbers[1]),
            (float) segment.interpolate(numbers[2]),
            (float) segment.interpolate(numbers[3])
        );
        float[] hint = new float[3];

        for (int i = 0; i < hint.length; i++)
        {
            hint[i] = from[i] + (to[i] - from[i]) * (float) segment.linear();
        }

        return LightOrientationMath.eulerFromQuaternion(result, hint);
    }

    /** The same orientation written with the angles closest to the ones of another. */
    public static float[] nearest(float[] angles, float[] other)
    {
        return LightOrientationMath.eulerFromQuaternion(orientation(angles), other);
    }

    static float largestTurn(float[] from, float[] to)
    {
        return Math.max(Math.abs(to[0] - from[0]), Math.max(Math.abs(to[1] - from[1]), Math.abs(to[2] - from[2])));
    }

    private static Quaternionf orientation(float[] angles)
    {
        return LightOrientationMath.quaternionFromEuler(angles[0], angles[1], angles[2]);
    }

    private static float[] angles(LightKeyframe keyframe, float[] fallback)
    {
        return new float[] { keyframe.get(0, fallback[0]), keyframe.get(1, fallback[1]), keyframe.get(2, fallback[2]) };
    }
}
