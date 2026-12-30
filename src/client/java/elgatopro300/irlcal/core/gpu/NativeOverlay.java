package elgatopro300.irlcal.core.gpu;

import org.joml.Matrix4f;

/**
 * Editor overlays (gizmo, guides, flares) over the finished world image, drawn
 * through Minecraft's own graphics API instead of raw OpenGL. Draws are queued and reach the image on {@link #flush()}.
 * Primitive modes are the OpenGL constants the callers already use.
 */
public interface NativeOverlay
{
    /** Queues position + RGBA vertices (7 floats each), transformed by {@code projection * modelView}. */
    void color(OverlayStyle style, int glMode, float[] vertices, int count, Matrix4f modelView, Matrix4f projection, float r, float g, float b, float a);

    /** Queues position + UV + RGBA vertices (9 floats each) sampling a texture created by {@code CalPlatform}. */
    void textured(int glMode, float[] vertices, int count, Matrix4f projection, Object textureHandle);

    /** Queues one fullscreen lens flare, blended additively. The color is already normalized. */
    void flare(float u, float v, float strength, float style, float scale, float r, float g, float b);

    /** Draws everything queued since the last flush. */
    void flush();

    /** Copies the finished world image into a texture created by {@code CalPlatform}; false when the sizes differ. */
    boolean copyWorld(Object textureHandle, int width, int height);
}
