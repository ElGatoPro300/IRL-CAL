package elgatopro300.irlcal.animation;

import elgatopro300.irlcal.animation.interp.KeyframeSegment;

import java.util.ArrayList;
import java.util.List;

/**
 * The keyframes of one value of a light (see {@link LightProperties}).
 */
public class LightAnimationTrack
{
    public static final float DEFAULT_DURATION = 2000F;

    public String property = "";

    /** Milliseconds of one turn of the track. */
    public float duration = DEFAULT_DURATION;

    /* Not used yet, but saved */
    public float fadeIn;
    public float fadeOut;

    /** Whether it starts again at its end, going from the last keyframe to the first one. */
    public boolean looping = true;

    /** Milliseconds it goes ahead of the others. */
    public float offset;

    /** In the order of their time. */
    public List<LightKeyframe> keyframes = new ArrayList<>();

    public LightAnimationTrack()
    {
    }

    public LightAnimationTrack(String property)
    {
        this.property = property;
    }

    public boolean hasKeyframes()
    {
        return this.keyframes != null && !this.keyframes.isEmpty();
    }

    public void sort()
    {
        this.keyframes.sort((a, b) -> Float.compare(a.tick, b.tick));
    }

    /** The moment of the track at a time of the animation. */
    public float toLocalTime(float time)
    {
        float local = time + this.offset;

        if (!this.looping)
        {
            return Math.max(0F, Math.min(this.duration, local));
        }

        float length = Math.max(1F, this.duration);
        float turn = local % length;

        return turn < 0F ? turn + length : turn;
    }

    /** The value at a time of the animation, or the given one without keyframes. */
    public float[] evaluate(float time, float[] fallback)
    {
        return this.evaluateLocal(this.toLocalTime(time), fallback);
    }

    /** The value at a moment of the track. */
    public float[] evaluateLocal(float time, float[] fallback)
    {
        KeyframeSegment segment = this.hasKeyframes() ? KeyframeSegment.find(this.keyframes, time, this.duration, this.looping) : null;

        if (segment == null)
        {
            return fallback;
        }

        if (this.property.equals(LightProperties.ROTATION))
        {
            return RotationSampler.sample(segment, fallback);
        }

        float[] values = new float[fallback.length];

        for (int i = 0; i < values.length; i++)
        {
            values[i] = (float) segment.sample(i, fallback[i]);
        }

        return values;
    }
}
