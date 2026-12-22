package elgatopro300.irlcal.core.gpu;

/** One prefiltered image of a shadow atlas on a backend other than OpenGL. Spot filters have a single tier. */
public interface NativeShadowFilter
{
    /** Which atlas is filtered and how. */
    enum Kind
    {
        SPOT_PYRAMID, SPOT_MOMENTS, POINT_PYRAMID, POINT_MOMENTS
    }

    /**
     * Rebuilds the regions of the given tiles from the live depth.
     *
     * @param tiles one bit per atlas tile
     * @param rects changed area of each tile, or null to rebuild whole tiles
     * @param far   far plane of each tile, or null when the filter does not need it
     */
    void rebuild(long tiles, long[] rects, float[] far);

    /** Whether the tile, counted from the start of its tier, has storage. */
    boolean ready(int tier, int tile);

    int allocatedTiles(int tier);

    long allocatedBytes();

    void delete();
}
