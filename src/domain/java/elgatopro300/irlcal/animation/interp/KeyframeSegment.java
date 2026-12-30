package elgatopro300.irlcal.animation.interp;

import elgatopro300.irlcal.animation.KeyframeHandles;
import elgatopro300.irlcal.animation.LightInterpolation;
import elgatopro300.irlcal.animation.LightKeyframe;

import java.util.List;

/** The two keyframes around a moment, with the ones before and after them, which some interpolations need. */
public final class KeyframeSegment
{
    public final LightKeyframe from;
    public final LightKeyframe to;

    private final LightKeyframe previous;
    private final LightKeyframe following;
    private final double[] times;
    private final double x;

    private KeyframeSegment(LightKeyframe previous, LightKeyframe from, LightKeyframe to, LightKeyframe following, double[] times, double time)
    {
        this.previous = previous;
        this.from = from;
        this.to = to;
        this.following = following;
        this.times = times;

        double length = from.duration > 0F ? from.duration : times[2] - times[1];

        this.x = from == to || length <= 0D ? 0D : Math.max(0D, Math.min(1D, (time - times[1]) / length));
    }

    /**
     * @param keyframes in the order of their time
     * @param length of the whole track, after which a looping one goes on from its last keyframe to its first one
     * @return null without keyframes
     */
    public static KeyframeSegment find(List<LightKeyframe> keyframes, float time, float length, boolean looping)
    {
        int count = keyframes.size();

        if (count == 0)
        {
            return null;
        }

        int index = -1;

        while (index + 1 < count && keyframes.get(index + 1).tick <= time)
        {
            index++;
        }

        if (count == 1 || !looping && (index < 0 || index == count - 1))
        {
            return hold(keyframes.get(Math.max(0, index)));
        }

        int previous = index - 1;
        int following = index + 2;

        if (!looping)
        {
            previous = Math.max(0, previous);
            following = Math.min(count - 1, following);
        }

        double[] times = new double[4];

        times[0] = time(keyframes, previous, length);
        times[1] = time(keyframes, index, length);
        times[2] = time(keyframes, index + 1, length);
        times[3] = time(keyframes, following, length);

        return new KeyframeSegment(
            keyframes.get(Math.floorMod(previous, count)),
            keyframes.get(Math.floorMod(index, count)),
            keyframes.get(Math.floorMod(index + 1, count)),
            keyframes.get(Math.floorMod(following, count)),
            times,
            time
        );
    }

    private static KeyframeSegment hold(LightKeyframe keyframe)
    {
        return new KeyframeSegment(keyframe, keyframe, keyframe, keyframe, new double[4], 0D);
    }

    /** Before the first keyframe and after the last one, those of the turn before and after of a loop. */
    private static double time(List<LightKeyframe> keyframes, int index, float length)
    {
        int count = keyframes.size();

        return keyframes.get(Math.floorMod(index, count)).tick + (double) length * Math.floorDiv(index, count);
    }

    public boolean isHeld()
    {
        return this.from == this.to;
    }

    public LightInterpolation getInterpolation()
    {
        return this.from.getInterpolation();
    }

    /** How much of the way is done, for the interpolations that are not a spline. */
    public double ease()
    {
        return Easings.ease(this.getInterpolation(), this.x, this.from.getArgument(0), this.from.getArgument(1), this.from.getArgument(2));
    }

    public double linear()
    {
        return this.x;
    }

    /** One of the numbers of the value at the moment of the segment. */
    public double sample(int component, float fallback)
    {
        return this.sample(component, fallback, this.to.get(component, fallback));
    }

    /** @param target the number to go to, when it is not the one written in the next keyframe */
    public double sample(int component, float fallback, double target)
    {
        double start = this.from.get(component, fallback);

        if (this.isHeld())
        {
            return start;
        }

        if (this.getInterpolation() == LightInterpolation.BEZIER)
        {
            KeyframeHandles right = this.from.getHandles(component);
            KeyframeHandles left = this.to.getHandles(component);

            return BezierMath.between(start, target, this.times[2] - this.times[1], right.rx, right.ry, left.lx, left.ly, this.x);
        }

        return this.interpolate(new double[] {
            this.previous.get(component, fallback),
            start,
            target,
            this.following.get(component, fallback)
        });
    }

    /** The same curve for other numbers of the four keyframes, such as the ones of a quaternion. It has no Bezier handles. */
    public double interpolate(double[] values)
    {
        double a0 = values[0];
        double a = values[1];
        double b = values[2];
        double b0 = values[3];

        return switch (this.getInterpolation())
        {
            case CUBIC -> SplineMath.cubic(a0 + this.from.getArgument(0), a, b, b0 + this.from.getArgument(1), this.x);
            case HERMITE, BEZIER -> SplineMath.catmullRom(a0, a, b, b0, this.x);
            case BSPLINE, NURBS -> this.near(a0, a, b, b0);
            case AKIMA -> SplineMath.akima(a0, a, b, b0, this.x, false);
            case MAKIMA -> SplineMath.akima(a0, a, b, b0, this.x, true);
            case TCB -> SplineMath.tcb(a0, a, b, b0, this.x, this.from.getArgument(0), this.from.getArgument(1), this.from.getArgument(2));
            case MONOTONE -> SplineMath.monotone(a0, a, b, b0, this.x);
            case AUTO -> BezierMath.automatic(this.times, values, false, this.x);
            case AUTO_CLAMPED -> BezierMath.automatic(this.times, values, true, this.x);
            default -> a + (b - a) * this.ease();
        };
    }

    /** @return the numbers of the four keyframes, for {@link #interpolate}. */
    public LightKeyframe[] getKeyframes()
    {
        return new LightKeyframe[] { this.previous, this.from, this.to, this.following };
    }

    private double near(double a0, double a, double b, double b0)
    {
        boolean weighted = this.getInterpolation() == LightInterpolation.NURBS;
        double[] weights = {
            weighted ? weight(this.previous) : 1D,
            weighted ? weight(this.from) : 1D,
            weighted ? weight(this.to) : 1D,
            weighted ? weight(this.following) : 1D
        };

        /* At the ends the curve would not reach the value without a keyframe on the other side */
        return SplineMath.nurbs(
            this.previous == this.from ? 2D * a - b : a0,
            a,
            b,
            this.following == this.to ? 2D * b - a : b0,
            this.x,
            weights
        );
    }

    private static double weight(LightKeyframe keyframe)
    {
        return keyframe.getInterpolation() == LightInterpolation.NURBS ? keyframe.getArgument(0) : 1D;
    }
}
