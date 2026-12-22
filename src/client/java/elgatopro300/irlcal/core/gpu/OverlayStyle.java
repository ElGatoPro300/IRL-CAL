package elgatopro300.irlcal.core.gpu;

/** Depth, cull and write state of an editor overlay draw. Every style that writes color blends by alpha. */
public enum OverlayStyle
{
    /** Over everything, both sides visible. */
    FLAT(false, false, true, false),
    /** Over everything, front faces only. */
    FLAT_CULLED(false, false, true, true),
    /** Pushes the covered pixels to the far plane, so the overlay only occludes itself. */
    DEPTH_RESET(false, true, false, false),
    /** Tested against and written to depth. */
    DEPTH_WRITE(true, true, true, false),
    /** Tested against depth without writing it. */
    DEPTH_READ(true, false, true, false);

    public final boolean depthTest;
    public final boolean depthWrite;
    public final boolean colorWrite;
    public final boolean cull;

    OverlayStyle(boolean depthTest, boolean depthWrite, boolean colorWrite, boolean cull)
    {
        this.depthTest = depthTest;
        this.depthWrite = depthWrite;
        this.colorWrite = colorWrite;
        this.cull = cull;
    }
}
