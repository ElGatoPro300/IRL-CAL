package elgatopro300.irlcal.animation;

/**
 * A keyframe of a track of a light: its value, one or three numbers, at a time in milliseconds.
 */
public class LightKeyframe
{
    private static final KeyframeHandles DEFAULT_HANDLES = new KeyframeHandles();
    private static final int COMPONENTS = 3;
    private static final int ARGUMENTS = 4;

    /** Time from the start of the track in milliseconds. */
    public float tick;

    /** The value, or its first number when it has three. */
    public float value;

    /** The other numbers of a position, a rotation or a color. */
    public Float vecY;
    public Float vecZ;

    /** From this keyframe to the next one. */
    public LightInterpolation interp = LightInterpolation.LINEAR;

    /** Milliseconds it takes to reach the next keyframe, which then waits; 0 = all the time between them. */
    public float duration;

    public KeyframeShape shape;

    /** Its own color (0xRRGGBB) on the timeline, or null for the one of its track. */
    public Integer color;

    /** See {@link LightInterpolation#getParameters()}; null while none was changed. */
    public float[] args;

    /** One for each number of the value; null while none was moved. */
    public KeyframeHandles[] handles;

    public LightKeyframe()
    {
    }

    public LightKeyframe(float tick, float[] values)
    {
        this.tick = tick;
        this.setValues(values);
    }

    public float get(int component, float fallback)
    {
        Float number = component == 0 ? (Float) this.value : component == 1 ? this.vecY : this.vecZ;

        return number == null ? fallback : number;
    }

    public void set(int component, float number)
    {
        if (component == 0)
        {
            this.value = number;
        }
        else if (component == 1)
        {
            this.vecY = number;
        }
        else
        {
            this.vecZ = number;
        }
    }

    public void setValues(float[] values)
    {
        for (int i = 0; i < values.length; i++)
        {
            this.set(i, values[i]);
        }
    }

    public LightInterpolation getInterpolation()
    {
        /* Null when the light comes from a version with more of them */
        return this.interp == null ? LightInterpolation.LINEAR : this.interp;
    }

    public KeyframeShape getShape()
    {
        return this.shape == null ? KeyframeShape.SQUARE : this.shape;
    }

    public float getArgument(int index)
    {
        return this.args == null || index >= this.args.length ? 0F : this.args[index];
    }

    public void setArgument(int index, float number)
    {
        if (this.args == null)
        {
            this.args = new float[ARGUMENTS];
        }

        this.args[index] = number;
    }

    /** Only to read them, as they can be the default ones. */
    public KeyframeHandles getHandles(int component)
    {
        KeyframeHandles own = this.handles == null || component >= this.handles.length ? null : this.handles[component];

        return own == null ? DEFAULT_HANDLES : own;
    }

    public KeyframeHandles editHandles(int component)
    {
        if (this.handles == null)
        {
            this.handles = new KeyframeHandles[COMPONENTS];
        }

        if (this.handles[component] == null)
        {
            this.handles[component] = new KeyframeHandles();
        }

        return this.handles[component];
    }

    public LightKeyframe copy()
    {
        LightKeyframe copy = new LightKeyframe();

        copy.tick = this.tick;
        copy.copyFrom(this);

        return copy;
    }

    /** Everything but the time. */
    public void copyFrom(LightKeyframe other)
    {
        this.value = other.value;
        this.vecY = other.vecY;
        this.vecZ = other.vecZ;
        this.duration = other.duration;
        this.shape = other.shape;
        this.color = other.color;
        this.copyInterpolation(other);
        this.handles = null;

        if (other.handles != null)
        {
            this.handles = new KeyframeHandles[other.handles.length];

            for (int i = 0; i < this.handles.length; i++)
            {
                this.handles[i] = other.handles[i] == null ? null : other.handles[i].copy();
            }
        }
    }

    public void copyInterpolation(LightKeyframe other)
    {
        this.interp = other.interp;
        this.args = other.args == null ? null : other.args.clone();
    }
}
