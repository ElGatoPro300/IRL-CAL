package elgatopro300.irlcal.core.gpu;

import elgatopro300.irlcal.core.light.shadow.ShadowTintRegion;

import org.joml.Matrix4f;

import java.nio.FloatBuffer;

/**
 * Shadow map rendering on a backend other than OpenGL. A tile is drawn between
 * {@link #begin} and {@link #end}; matrices are OpenGL ones (near at -1, far at 1)
 * and the stored depth is the one OpenGL would store: 0 near, 1 far.
 */
public interface NativeShadows
{
    int maxTextureSize();

    /** The live image is shown through the named sampler until the atlas is closed. */
    NativeDepthAtlas createAtlas(String sampler, ShadowTintRegion tint, int width, int height);

    /**
     * Uploads triangles that stay on the GPU.
     *
     * @param mesh     the mesh to replace, or 0
     * @param vertices position, followed by block atlas UV in textured meshes
     * @return the id of the new mesh, never 0
     */
    int uploadMesh(int mesh, FloatBuffer vertices);

    void deleteMesh(int mesh);

    void begin(NativeDepthAtlas atlas, boolean toStatic, int x, int y, int size, boolean clear);

    /** Limits the open tile to a rectangle of the atlas. */
    void scissor(int x, int y, int width, int height);

    /** @param textured whether the mesh has UVs and holes where the block texture is transparent */
    void drawMesh(int mesh, int vertices, boolean textured, Matrix4f viewProjection);

    /** Draws loose position triangles. The array must not change before {@link #end}. */
    void drawTriangles(float[] vertices, int floats, Matrix4f viewProjection);

    /**
     * Announces a model that another mod draws to the open tile.
     *
     * @param soft whether its opacity decides how much of the light it blocks
     */
    void openCaster(boolean soft);

    void end();

    NativeShadowFilter filter(NativeShadowFilter.Kind kind);

    /** Frees everything but atlases, filters and meshes. */
    void releaseScratch();
}
