package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.InterpolationParameter;
import elgatopro300.irlcal.animation.KeyframeShape;
import elgatopro300.irlcal.animation.LightInterpolation;
import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.ui.IKey;

import java.util.Locale;

/** Icons and names of the interpolations, of their parameters and of the shapes of the keyframes. */
public final class InterpolationCatalog
{
    private InterpolationCatalog()
    {
    }

    public static String label(LightInterpolation interpolation)
    {
        return IKey.lang("cal.interp." + interpolation.name().toLowerCase(Locale.ROOT)).get();
    }

    public static IKey label(InterpolationParameter parameter)
    {
        return IKey.lang("cal.interp.param." + parameter.name().toLowerCase(Locale.ROOT));
    }

    public static String label(KeyframeShape shape)
    {
        return IKey.lang("cal.keyframe.shape." + shape.name().toLowerCase(Locale.ROOT)).get();
    }

    /** Smallest and largest number of a parameter. */
    public static float[] limits(InterpolationParameter parameter)
    {
        return switch (parameter)
        {
            case STEPS, CURRENT_WEIGHT -> new float[] { 0F, 100F };
            case STEP_EASING, STEP_MODE -> new float[] { -1F, 1F };
            case TENSION, CONTINUITY, BIAS -> new float[] { -10F, 10F };
            default -> new float[] { -100F, 100F };
        };
    }

    public static Icon icon(KeyframeShape shape)
    {
        return switch (shape)
        {
            case SQUARE -> Icons.SQUARE;
            case CIRCLE -> Icons.CIRCLE;
            case TRIANGLE -> Icons.TRIANGLE;
            case DIAMOND -> Icons.DIAMOND;
            case TRI_STAR -> Icons.TRI_STAR;
            case FOUR_STAR -> Icons.FOUR_STAR;
            case FIVE_STAR -> Icons.FIVE_STAR;
            case SIX_STAR -> Icons.SIX_STAR;
        };
    }

    public static Icon icon(LightInterpolation interpolation)
    {
        return switch (interpolation)
        {
            case LINEAR -> Icons.INTERP_LINEAR;
            case CONSTANT -> Icons.INTERP_CONST;
            case STEP -> Icons.INTERP_STEP;
            case SMOOTHSTEP -> Icons.INTERP_SMOOTHSTEP;
            case SMOOTHERSTEP -> Icons.INTERP_SMOOTHERSTEP;
            case QUAD_IN -> Icons.INTERP_QUAD_IN;
            case QUAD_OUT -> Icons.INTERP_QUAD_OUT;
            case QUAD_INOUT -> Icons.INTERP_QUAD_INOUT;
            case CUBIC_IN -> Icons.INTERP_CUBIC_IN;
            case CUBIC_OUT -> Icons.INTERP_CUBIC_OUT;
            case CUBIC_INOUT -> Icons.INTERP_CUBIC_INOUT;
            case QUART_IN -> Icons.INTERP_QUART_IN;
            case QUART_OUT -> Icons.INTERP_QUART_OUT;
            case QUART_INOUT -> Icons.INTERP_QUART_INOUT;
            case QUINT_IN -> Icons.INTERP_QUINT_IN;
            case QUINT_OUT -> Icons.INTERP_QUINT_OUT;
            case QUINT_INOUT -> Icons.INTERP_QUINT_INOUT;
            case EXP_IN -> Icons.INTERP_EXP_IN;
            case EXP_OUT -> Icons.INTERP_EXP_OUT;
            case EXP_INOUT -> Icons.INTERP_EXP_INOUT;
            case SINE_IN -> Icons.INTERP_SINE_IN;
            case SINE_OUT -> Icons.INTERP_SINE_OUT;
            case SINE_INOUT -> Icons.INTERP_SINE_INOUT;
            case CIRCLE_IN -> Icons.INTERP_CIRCLE_IN;
            case CIRCLE_OUT -> Icons.INTERP_CIRCLE_OUT;
            case CIRCLE_INOUT -> Icons.INTERP_CIRCLE_INOUT;
            case BACK_IN -> Icons.INTERP_BACK_IN;
            case BACK_OUT -> Icons.INTERP_BACK_OUT;
            case BACK_INOUT -> Icons.INTERP_BACK_INOUT;
            case ELASTIC_IN -> Icons.INTERP_ELASTIC_IN;
            case ELASTIC_OUT -> Icons.INTERP_ELASTIC_OUT;
            case ELASTIC_INOUT -> Icons.INTERP_ELASTIC_INOUT;
            case BOUNCE_IN -> Icons.INTERP_BOUNCE_IN;
            case BOUNCE_OUT -> Icons.INTERP_BOUNCE_OUT;
            case BOUNCE_INOUT -> Icons.INTERP_BOUNCE_INOUT;
            case CUBIC -> Icons.INTERP_CUBIC;
            case HERMITE -> Icons.INTERP_HERMITE;
            case BEZIER -> Icons.INTERP_BEZIER;
            case BSPLINE -> Icons.INTERP_BSPLINE;
            case AKIMA -> Icons.INTERP_AKIMA;
            case MAKIMA -> Icons.INTERP_MAKIMA;
            case TCB -> Icons.INTERP_TCB;
            case MONOTONE -> Icons.INTERP_MONOTONE;
            case NURBS -> Icons.INTERP_NURBS;
            case AUTO -> Icons.INTERP_AUTO;
            case AUTO_CLAMPED -> Icons.INTERP_AUTO_CLAMPED;
        };
    }
}
