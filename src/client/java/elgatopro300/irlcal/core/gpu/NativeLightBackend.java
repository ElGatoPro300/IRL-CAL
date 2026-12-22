package elgatopro300.irlcal.core.gpu;

import java.nio.ByteBuffer;

/**
 * Everything the light pipeline needs from a graphics backend other than OpenGL.
 * OpenGL has no implementation: its code stays in the classes that own each
 * resource, and they ask {@code CalRenderBackend.nativeBackend()} first.
 */
public interface NativeLightBackend
{
    /** Bytes the named GLSL block can hold; larger uploads must be truncated by the caller. */
    long blockCapacity(String block);

    /** Writes into the named GLSL block. Ignored while no shaderpack is active. */
    void writeBlock(String block, long offset, ByteBuffer data);

    /**
     * Creates a single-channel 8-bit image and binds it to the named sampler.
     *
     * @param layers 0 for a plain 2D image, otherwise the layer count of a 2D array
     *               with black outside the image
     */
    NativeMask createMask(String sampler, int size, int layers);

    NativeShadows shadows();

    GpuTimer timer();

    /** Free video memory in bytes, or -1 when unknown. */
    long freeVideoMemory();
}
