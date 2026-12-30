package elgatopro300.irlcal.animation;

/** The two Bezier handles of one number of a keyframe, from its point: how far in time (ms) and in value. */
public class KeyframeHandles
{
    /** 5 ticks, as in BBS CML. */
    public static final float DEFAULT_LENGTH = 250F;

    public float lx = DEFAULT_LENGTH;
    public float ly;
    public float rx = DEFAULT_LENGTH;
    public float ry;

    public KeyframeHandles copy()
    {
        KeyframeHandles copy = new KeyframeHandles();

        copy.lx = this.lx;
        copy.ly = this.ly;
        copy.rx = this.rx;
        copy.ry = this.ry;

        return copy;
    }
}
