package elgatopro300.irlcal.core.light;

import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL43;

import java.util.List;
import java.util.function.IntSupplier;

/**
 * Central registry of the IRLite interface blocks the injected GLSL declares with an
 * explicit {@code binding}. Shader loaders that rewrite resource bindings (Iris 1.12+)
 * use it to restore each block to its canonical binding point and to rebind the live
 * buffer there before a draw.
 *
 * <p>Registry only — no Iris or Minecraft types. Names and bindings are part of the
 * GLSL contract and must match the {@code .irlights} patches byte for byte.</p>
 */
public final class IrlBlocks
{
    /** One interface block: its GLSL name, buffer target, binding point and live GL buffer. */
    public record Block(String name, int glTarget, int binding, IntSupplier glId)
    {
        /** True for {@code uniform} blocks, false for {@code buffer} (SSBO) blocks. */
        public boolean uniform()
        {
            return this.glTarget == GL31.GL_UNIFORM_BUFFER;
        }
    }

    private static final List<Block> BLOCKS = List.of(
        new Block("IrliteLights", GL43.GL_SHADER_STORAGE_BUFFER, LightBuffer.BINDING, LightBuffer::glId),
        new Block("IrliteCluster", GL43.GL_SHADER_STORAGE_BUFFER, ClusterGridBuffer.BINDING, ClusterGridBuffer::glId),
        new Block("IrliteVlGlobals", GL31.GL_UNIFORM_BUFFER, VlGlobalsBuffer.BINDING, VlGlobalsBuffer::glId)
    );

    private IrlBlocks()
    {
    }

    /** Every registered block, in a fixed order. */
    public static List<Block> all()
    {
        return BLOCKS;
    }

    /** The block declared under {@code name}, or null when it is not an IRLite block. */
    public static Block find(String name)
    {
        for (Block block : BLOCKS)
        {
            if (block.name().equals(name))
            {
                return block;
            }
        }

        return null;
    }
}
