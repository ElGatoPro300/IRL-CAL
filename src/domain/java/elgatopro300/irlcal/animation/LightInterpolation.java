package elgatopro300.irlcal.animation;

import java.util.List;

/**
 * The interpolations of the keyframes of BBS CML 3.0. The names are saved with the lights: never rename them.
 */
public enum LightInterpolation
{
    LINEAR,
    CONSTANT,
    STEP(List.of(InterpolationParameter.STEPS, InterpolationParameter.STEP_EASING, InterpolationParameter.STEP_MODE)),
    SMOOTHSTEP,
    SMOOTHERSTEP,
    QUAD_IN,
    QUAD_OUT,
    QUAD_INOUT,
    CUBIC_IN,
    CUBIC_OUT,
    CUBIC_INOUT,
    QUART_IN,
    QUART_OUT,
    QUART_INOUT,
    QUINT_IN,
    QUINT_OUT,
    QUINT_INOUT,
    EXP_IN,
    EXP_OUT,
    EXP_INOUT,
    SINE_IN,
    SINE_OUT,
    SINE_INOUT,
    CIRCLE_IN,
    CIRCLE_OUT,
    CIRCLE_INOUT,
    BACK_IN(List.of(InterpolationParameter.OVERSHOOT)),
    BACK_OUT(List.of(InterpolationParameter.OVERSHOOT)),
    BACK_INOUT(List.of(InterpolationParameter.OVERSHOOT)),
    ELASTIC_IN(List.of(InterpolationParameter.ELASTICITY)),
    ELASTIC_OUT(List.of(InterpolationParameter.ELASTICITY)),
    ELASTIC_INOUT(List.of(InterpolationParameter.ELASTICITY)),
    BOUNCE_IN(List.of(InterpolationParameter.BOUNCES, InterpolationParameter.DECAY)),
    BOUNCE_OUT(List.of(InterpolationParameter.BOUNCES, InterpolationParameter.DECAY)),
    BOUNCE_INOUT(List.of(InterpolationParameter.BOUNCES, InterpolationParameter.DECAY)),
    CUBIC(List.of(InterpolationParameter.PRE_TANGENT, InterpolationParameter.POST_TANGENT)),
    HERMITE,
    BEZIER,
    BSPLINE,
    AKIMA,
    MAKIMA,
    TCB(List.of(InterpolationParameter.TENSION, InterpolationParameter.CONTINUITY, InterpolationParameter.BIAS)),
    MONOTONE,
    NURBS(List.of(InterpolationParameter.CURRENT_WEIGHT)),
    AUTO,
    AUTO_CLAMPED;

    private final List<InterpolationParameter> parameters;

    LightInterpolation()
    {
        this(List.of());
    }

    LightInterpolation(List<InterpolationParameter> parameters)
    {
        this.parameters = parameters;
    }

    /** What can be adjusted of it, in the order of the arguments of the keyframe. */
    public List<InterpolationParameter> getParameters()
    {
        return this.parameters;
    }

    /** Whether the shape between two keyframes depends on more than how far it is from one to the other. */
    public boolean isSpline()
    {
        return this.ordinal() >= CUBIC.ordinal();
    }
}
