package elgatopro300.irlcal.animation.interp;

/** Bezier curves between two keyframes, with handles moved by hand or placed as the automatic ones of Blender (BBS CML). */
public final class BezierMath
{
    private static final double AUTO_LENGTH = 2.5614D;
    private static final int SOLVER_STEPS = 48;

    private BezierMath()
    {
    }

    /**
     * @param x how much of the time from {@code a} to {@code b} has passed (0..1)
     * @param time milliseconds between them
     * @param rx how far the handle of {@code a} reaches in time, and {@code ry} in value
     * @param lx how far back the one of {@code b} reaches, and {@code ly} in value
     */
    public static double between(double a, double b, double time, double rx, double ry, double lx, double ly, double x)
    {
        if (x <= 0D || time <= 0D)
        {
            return a;
        }

        if (x >= 1D)
        {
            return b;
        }

        double t = solve(clamp(rx / time), clamp(1D - lx / time), x);

        return bezier(a, a + ry, b + ly, b, t);
    }

    /** Times and values of the four keyframes; the ones at the ends repeat the time of their neighbour. */
    public static double automatic(double[] times, double[] values, boolean clamped, double x)
    {
        double[] start = handles(times, values, 0, times[0] != times[1], true, clamped);
        double[] end = handles(times, values, 1, true, times[3] != times[2], clamped);

        return between(
            values[1],
            values[2],
            times[2] - times[1],
            start[2],
            start[3],
            -end[0],
            end[1],
            x
        );
    }

    /** @return the left and the right handle, in time and value, from the keyframe after {@code from}. */
    private static double[] handles(double[] times, double[] values, int from, boolean hasPrevious, boolean hasNext, boolean clamped)
    {
        double time = times[from + 1];
        double value = values[from + 1];
        double afterTime = times[from + 2] - time;
        double afterValue = values[from + 2] - value;
        double beforeTime = time - times[from];
        double beforeValue = value - values[from];

        if (!hasPrevious)
        {
            beforeTime = afterTime;
            beforeValue = afterValue;
        }

        if (!hasNext)
        {
            afterTime = beforeTime;
            afterValue = beforeValue;
        }

        if (beforeTime <= 0D || afterTime <= 0D)
        {
            return new double[4];
        }

        double slope = (afterValue / afterTime + beforeValue / beforeTime) / 2D;
        double left = Math.min(beforeTime, 5D * afterTime) / AUTO_LENGTH;
        double right = Math.min(afterTime, 5D * beforeTime) / AUTO_LENGTH;
        double leftValue = -slope * left;
        double rightValue = slope * right;

        if (clamped && hasPrevious && hasNext)
        {
            if (beforeValue * afterValue <= 0D)
            {
                leftValue = 0D;
                rightValue = 0D;
            }
            else if (Math.abs(leftValue) > Math.abs(beforeValue))
            {
                leftValue = -beforeValue;
                rightValue = beforeValue / left * right;
            }
            else if (Math.abs(rightValue) > Math.abs(afterValue))
            {
                rightValue = afterValue;
                leftValue = -afterValue / right * left;
            }
        }

        return new double[] { -left, leftValue, right, rightValue };
    }

    /** The point of the curve at a time. The handles are inside of the segment, so the time only grows along it. */
    private static double solve(double x1, double x2, double x)
    {
        double low = 0D;
        double high = 1D;

        for (int i = 0; i < SOLVER_STEPS; i++)
        {
            double middle = (low + high) / 2D;

            if (bezier(0D, x1, x2, 1D, middle) < x)
            {
                low = middle;
            }
            else
            {
                high = middle;
            }
        }

        return (low + high) / 2D;
    }

    private static double bezier(double p0, double p1, double p2, double p3, double t)
    {
        double u = 1D - t;

        return u * u * u * p0 + 3D * u * u * t * p1 + 3D * u * t * t * p2 + t * t * t * p3;
    }

    private static double clamp(double value)
    {
        return Math.max(0D, Math.min(1D, value));
    }
}
