package elgatopro300.irlcal.core.gpu;

/** Measures GPU time between two points of a frame. Measurements may not overlap. */
public interface GpuTimer
{
    /** {@link #begin}: every measurement is still waiting for its result. */
    int FULL = -1;

    /** {@link #begin}: another profiler is measuring. */
    int BUSY = -2;

    /** {@link #poll}: the result is not ready. */
    long PENDING = -1L;

    /** Starts measuring and returns the id of the measurement, {@link #FULL} or {@link #BUSY}. */
    int begin();

    /** Stops measuring. Returns false when the measurement was lost; its id is then no longer valid. */
    boolean end(int id);

    /** Nanoseconds of a finished measurement, which frees its id, or {@link #PENDING}. */
    long poll(int id);

    /** Gives up on a measurement that was ended. */
    void discard(int id);
}
