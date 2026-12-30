package elgatopro300.irlcal.animation.interp;

/** Curves through the values of four keyframes in a row, {@code a0, a, b, b0}, between {@code a} and {@code b} (BBS CML). */
public final class SplineMath
{
    private SplineMath()
    {
    }

    public static double cubic(double a0, double a, double b, double b0, double x)
    {
        double third = b0 - b - a0 + a;
        double second = a0 - a - third;

        return ((third * x + second) * x + b - a0) * x + a;
    }

    public static double catmullRom(double a0, double a, double b, double b0, double x)
    {
        double third = -0.5D * a0 + 1.5D * a - 1.5D * b + 0.5D * b0;
        double second = a0 - 2.5D * a + 2D * b - 0.5D * b0;

        return ((third * x + second) * x + 0.5D * (b - a0)) * x + a;
    }

    /** With the same weights it is a B-spline, which passes near the values instead of through them. */
    public static double nurbs(double a0, double a, double b, double b0, double x, double[] weights)
    {
        double square = x * x;
        double cube = square * x;
        double n0 = (1D - 3D * x + 3D * square - cube) * weight(weights[0]);
        double n1 = (4D - 6D * square + 3D * cube) * weight(weights[1]);
        double n2 = (1D + 3D * x + 3D * square - 3D * cube) * weight(weights[2]);
        double n3 = cube * weight(weights[3]);

        return (n0 * a0 + n1 * a + n2 * b + n3 * b0) / (n0 + n1 + n2 + n3);
    }

    public static double akima(double a0, double a, double b, double b0, double x, boolean modified)
    {
        double left = a - a0;
        double middle = b - a;
        double right = b0 - b;
        double before = 2D * left - middle;
        double after = 2D * right - middle;

        if (modified)
        {
            return hermite(
                a,
                b,
                blend(left, middle, Math.abs(right - middle) + Math.abs(right + middle) / 2D, Math.abs(left - before) + Math.abs(left + before) / 2D),
                blend(middle, right, Math.abs(after - right) + Math.abs(after + right) / 2D, Math.abs(middle - left) + Math.abs(middle + left) / 2D),
                x
            );
        }

        return hermite(
            a,
            b,
            blend(left, middle, Math.abs(middle - left), Math.abs(before - left)),
            blend(middle, right, Math.abs(right - middle), Math.abs(middle - left)),
            x
        );
    }

    public static double tcb(double a0, double a, double b, double b0, double x, double tension, double continuity, double bias)
    {
        double left = a - a0;
        double middle = b - a;
        double right = b0 - b;
        double outgoing = (1D - tension) * ((1D + continuity) * (1D + bias) * left + (1D - continuity) * (1D - bias) * middle) / 2D;
        double incoming = (1D - tension) * ((1D - continuity) * (1D + bias) * middle + (1D + continuity) * (1D - bias) * right) / 2D;

        return hermite(a, b, outgoing, incoming, x);
    }

    /** Never goes past the values. */
    public static double monotone(double a0, double a, double b, double b0, double x)
    {
        return hermite(a, b, harmonicMean(a - a0, b - a), harmonicMean(b - a, b0 - b), x);
    }

    private static double hermite(double a, double b, double outgoing, double incoming, double x)
    {
        double square = x * x;
        double cube = square * x;

        return (2D * cube - 3D * square + 1D) * a
            + (3D * square - 2D * cube) * b
            + (cube - 2D * square + x) * outgoing
            + (cube - square) * incoming;
    }

    private static double blend(double a, double b, double first, double second)
    {
        double total = first + second;

        return total < 1E-9D ? (a + b) / 2D : (first * a + second * b) / total;
    }

    private static double harmonicMean(double a, double b)
    {
        return a * b <= 0D ? 0D : 2D / (1D / a + 1D / b);
    }

    private static double weight(double value)
    {
        return value > 0D ? value : 1D;
    }
}
