package elgatopro300.irlcal.core.gpu;

import java.nio.ByteBuffer;

/** A single-channel image owned by a {@link NativeLightBackend}. */
public interface NativeMask
{
    /** Replaces one full layer; plain 2D images only have layer 0. */
    void upload(int layer, ByteBuffer pixels);

    void close();
}
