package elgatopro300.irlcal.core.gpu;

/** Two depth images of the same size: the live one shaders sample and a static one with cached geometry. */
public interface NativeDepthAtlas extends AutoCloseable
{
    /** Copies a rectangle of the static image over the live one. */
    void copyStaticToLive(int x, int y, int width, int height);

    long allocatedBytes();

    @Override
    void close();
}
