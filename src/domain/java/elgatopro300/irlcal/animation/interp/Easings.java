package elgatopro300.irlcal.animation.interp;

import elgatopro300.irlcal.animation.LightInterpolation;

import java.util.function.DoubleUnaryOperator;

/** The interpolations that only depend on how far it is between two keyframes, with the formulas of BBS CML. */
public final class Easings
{
    private Easings()
    {
    }

    /** @return how much of the way from the first value to the second is done at {@code x} (0..1). */
    public static double ease(LightInterpolation mode, double x, double arg1, double arg2, double arg3)
    {
        return switch (mode)
        {
            case CONSTANT -> 0D;
            case STEP -> step(x, arg1, arg2, arg3);
            case SMOOTHSTEP -> x * x * (3D - 2D * x);
            case SMOOTHERSTEP -> x * x * x * (x * (6D * x - 15D) + 10D);
            case QUAD_IN, QUAD_OUT, QUAD_INOUT -> shape(mode, LightInterpolation.QUAD_IN, x, (t) -> t * t);
            case CUBIC_IN, CUBIC_OUT, CUBIC_INOUT -> shape(mode, LightInterpolation.CUBIC_IN, x, (t) -> t * t * t);
            case QUART_IN, QUART_OUT, QUART_INOUT -> shape(mode, LightInterpolation.QUART_IN, x, (t) -> t * t * t * t);
            case QUINT_IN, QUINT_OUT, QUINT_INOUT -> shape(mode, LightInterpolation.QUINT_IN, x, (t) -> t * t * t * t * t);
            case EXP_IN, EXP_OUT, EXP_INOUT -> shape(mode, LightInterpolation.EXP_IN, x, Easings::exponential);
            case SINE_IN, SINE_OUT, SINE_INOUT -> shape(mode, LightInterpolation.SINE_IN, x, (t) -> 1D - Math.sin((1D - t) * Math.PI / 2D));
            case CIRCLE_IN, CIRCLE_OUT, CIRCLE_INOUT -> shape(mode, LightInterpolation.CIRCLE_IN, x, (t) -> 1D - Math.sqrt(1D - t * t));
            case BACK_IN, BACK_OUT, BACK_INOUT -> shape(mode, LightInterpolation.BACK_IN, x, (t) -> back(t, 1.70158D + arg1));
            case ELASTIC_IN, ELASTIC_OUT, ELASTIC_INOUT -> shape(mode, LightInterpolation.ELASTIC_IN, x, (t) -> elastic(t, 10D + arg1));
            case BOUNCE_IN, BOUNCE_OUT, BOUNCE_INOUT -> shape(mode, LightInterpolation.BOUNCE_IN, x, (t) -> bounce(t, 4.5D + arg1, 5D + arg2));
            default -> x;
        };
    }

    /** The _IN, _OUT and _INOUT of each family follow one another. */
    private static double shape(LightInterpolation mode, LightInterpolation in, double x, DoubleUnaryOperator easing)
    {
        int kind = mode.ordinal() - in.ordinal();

        if (kind == 0)
        {
            return easing.applyAsDouble(x);
        }

        if (kind == 1)
        {
            return 1D - easing.applyAsDouble(1D - x);
        }

        return x < 0.5D ? easing.applyAsDouble(x * 2D) / 2D : 1D - easing.applyAsDouble(2D - x * 2D) / 2D;
    }

    private static double step(double x, double count, double easing, double rounding)
    {
        double steps = Math.floor(Math.max(1D, count));

        if (steps <= 1D)
        {
            return x < 1D ? 0D : 1D;
        }

        double amount = Math.max(-1D, Math.min(1D, easing));
        double eased = x;

        if (amount > 0D)
        {
            eased += (exponential(x) - x) * amount;
        }
        else if (amount < 0D)
        {
            eased += (1D - exponential(1D - x) - x) * -amount;
        }

        double place = eased * steps;

        return (rounding > 0D ? Math.ceil(place) : rounding < 0D ? Math.round(place) : Math.floor(place)) / steps;
    }

    private static double exponential(double x)
    {
        return (Math.pow(2D, 10D * (x - 1D)) - 0.001D) / 0.999D;
    }

    private static double back(double x, double overshoot)
    {
        return (overshoot + 1D) * x * x * x - overshoot * x * x;
    }

    private static double elastic(double x, double amount)
    {
        double t = (x + 0.025D) * 0.975D;

        return -Math.pow(2D, amount * t - amount) * Math.sin((t * 10D - 10.75D) * 2D * Math.PI / 3D);
    }

    private static double bounce(double x, double count, double decay)
    {
        double t = 1D - x;

        return Math.abs(Math.cos(count * Math.PI * t) * Math.exp(-decay * t));
    }
}
