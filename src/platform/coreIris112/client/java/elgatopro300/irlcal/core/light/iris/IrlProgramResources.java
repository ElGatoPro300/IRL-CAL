package elgatopro300.irlcal.core.light.iris;

import elgatopro300.irlcal.core.light.IrlBlocks;
import elgatopro300.irlcal.core.light.IrlSamplers;

import net.irisshaders.iris.gl.IrisRenderSystem;
import net.irisshaders.iris.pipeline.GraphicsBackend;
import net.irisshaders.iris.pipeline.transform.ShaderResourceLayout;
import net.irisshaders.iris.uniforms.SystemTimeUniforms;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GL41;
import org.lwjgl.opengl.GL43;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unimi.dsi.fastutil.objects.Object2IntMap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntSupplier;

/**
 * Iris 1.12+: the IRLite resources one linked Iris program reads, wired after Iris
 * assigned its own bindings and bound before every draw.
 *
 * <p>Iris strips explicit {@code binding} qualifiers and compacts its own bindings
 * from zero, and {@link IrlResourceFilter} hides the IRLite resources from it. This
 * class therefore restores each IRLite block to its canonical binding point (moving
 * any Iris block that landed there), gives each IRLite sampler a fixed texture unit
 * at the top of the unit range, and binds the live buffers and textures. Texture
 * binds are cached per unit for one frame; the unit range is not used by Iris.</p>
 *
 * <p>A program can still list an IRLite resource in Iris's own layout when it was
 * built outside the filtered paths (BBS CML's shader bridge, for one). Iris then owns
 * that binding: blocks are left alone, and samplers keep Iris's unit and only get the
 * real texture rebound there after Iris bound its fallback.</p>
 */
public final class IrlProgramResources
{
    public static final IrlProgramResources EMPTY = new IrlProgramResources(List.of(), List.of());

    private static final Logger LOG = LoggerFactory.getLogger("IRL CAL");
    private static final int NO_TEXTURE = -1;

    private static int maxUnits;
    private static int[] boundTextures = new int[0];
    private static int boundFrame = -1;

    private final IrlBlocks.Block[] blocks;
    private final Sampler[] samplers;

    /**
     * Wires the IRLite resources of a freshly linked program. {@code bindings} is
     * Iris's name-to-binding map, updated in place for every block moved here and
     * for every IRLite sampler placed here (so other external-resource layers leave
     * them alone). Resources still in {@code managed} stay on Iris's bindings.
     */
    public static IrlProgramResources configure(int program, Object2IntMap<String> bindings, List<ShaderResourceLayout.Descriptor> managed)
    {
        if (program <= 0 || !GraphicsBackend.isOpenGL())
        {
            return EMPTY;
        }

        Set<String> irisOwned = new HashSet<>();

        for (ShaderResourceLayout.Descriptor descriptor : managed)
        {
            irisOwned.add(descriptor.name());
        }

        List<IrlBlocks.Block> blocks = assignBlocks(program, bindings, managed, irisOwned);
        List<Sampler> samplers = assignSamplers(program, bindings, irisOwned);

        return blocks.isEmpty() && samplers.isEmpty() ? EMPTY : new IrlProgramResources(blocks, samplers);
    }

    private static List<IrlBlocks.Block> assignBlocks(int program, Object2IntMap<String> bindings, List<ShaderResourceLayout.Descriptor> managed, Set<String> irisOwned)
    {
        List<IrlBlocks.Block> present = new ArrayList<>();

        for (IrlBlocks.Block block : IrlBlocks.all())
        {
            if (irisOwned.contains(block.name()))
            {
                continue;
            }

            int index = blockIndex(program, block.uniform(), block.name());

            if (index != -1)
            {
                setBlockBinding(program, block.uniform(), index, block.binding());
                present.add(block);
            }
        }

        relocateCollisions(program, bindings, managed, present, true);
        relocateCollisions(program, bindings, managed, present, false);

        return present;
    }

    /** Moves Iris blocks of one kind away from the binding points the IRLite blocks need. */
    private static void relocateCollisions(int program, Object2IntMap<String> bindings, List<ShaderResourceLayout.Descriptor> managed, List<IrlBlocks.Block> present, boolean uniform)
    {
        BitSet reserved = new BitSet();

        for (IrlBlocks.Block block : present)
        {
            if (block.uniform() == uniform)
            {
                reserved.set(block.binding());
            }
        }

        if (reserved.isEmpty())
        {
            return;
        }

        ShaderResourceLayout.Kind kind = uniform ? ShaderResourceLayout.Kind.UNIFORM_BUFFER : ShaderResourceLayout.Kind.STORAGE_BUFFER;
        BitSet used = (BitSet) reserved.clone();

        for (ShaderResourceLayout.Descriptor descriptor : managed)
        {
            if (descriptor.kind() == kind && bindings.containsKey(descriptor.name()))
            {
                int first = bindings.getInt(descriptor.name());
                used.set(first, first + descriptor.count());
            }
        }

        for (ShaderResourceLayout.Descriptor descriptor : managed)
        {
            if (descriptor.kind() != kind || !bindings.containsKey(descriptor.name()))
            {
                continue;
            }

            int first = bindings.getInt(descriptor.name());

            if (reserved.get(first, first + descriptor.count()).isEmpty())
            {
                continue;
            }

            int moved = freeRange(used, descriptor.count());

            for (int i = 0; i < descriptor.count(); i++)
            {
                int index = elementIndex(program, uniform, descriptor.name(), descriptor.count(), i);

                if (index != -1)
                {
                    setBlockBinding(program, uniform, index, moved + i);
                }
            }

            used.set(moved, moved + descriptor.count());
            bindings.put(descriptor.name(), moved);
        }
    }

    private static List<Sampler> assignSamplers(int program, Object2IntMap<String> bindings, Set<String> irisOwned)
    {
        List<Sampler> samplers = new ArrayList<>();
        int top = maxUnits() - 1;
        int[] order = {0};

        IrlSamplers.forEach((name, glId, glTarget) ->
        {
            int unit = top - order[0]++;
            int location = GL20.glGetUniformLocation(program, name);

            if (location < 0)
            {
                return;
            }

            if (irisOwned.contains(name))
            {
                if (bindings.containsKey(name))
                {
                    samplers.add(new Sampler(bindings.getInt(name), glTarget, glId, true));
                }

                return;
            }

            if (unit < 0 || bindings.values().contains(unit))
            {
                LOG.warn("No free texture unit for IRLite sampler {}", name);

                return;
            }

            GL41.glProgramUniform1i(program, location, unit);
            bindings.put(name, unit);
            samplers.add(new Sampler(unit, glTarget, glId, false));
        });

        return samplers;
    }

    private static int maxUnits()
    {
        if (maxUnits == 0)
        {
            maxUnits = GL11.glGetInteger(GL20.GL_MAX_COMBINED_TEXTURE_IMAGE_UNITS);
            boundTextures = new int[Math.max(maxUnits, 0)];
            Arrays.fill(boundTextures, NO_TEXTURE);
        }

        return maxUnits;
    }

    private static int freeRange(BitSet used, int count)
    {
        int start = used.nextClearBit(0);

        while (!used.get(start, start + count).isEmpty())
        {
            start = used.nextClearBit(start + 1);
        }

        return start;
    }

    private static int elementIndex(int program, boolean uniform, String name, int count, int element)
    {
        if (count != 1)
        {
            return blockIndex(program, uniform, name + "[" + element + "]");
        }

        int index = blockIndex(program, uniform, name);

        return index != -1 ? index : blockIndex(program, uniform, name + "[0]");
    }

    private static int blockIndex(int program, boolean uniform, String name)
    {
        int index = uniform
            ? GL31.glGetUniformBlockIndex(program, name)
            : GL43.glGetProgramResourceIndex(program, GL43.GL_SHADER_STORAGE_BLOCK, name);

        return index == GL31.GL_INVALID_INDEX ? -1 : index;
    }

    private static void setBlockBinding(int program, boolean uniform, int index, int binding)
    {
        if (uniform)
        {
            GL31.glUniformBlockBinding(program, index, binding);
        }
        else
        {
            GL43.glShaderStorageBlockBinding(program, index, binding);
        }
    }

    private IrlProgramResources(List<IrlBlocks.Block> blocks, List<Sampler> samplers)
    {
        this.blocks = blocks.toArray(IrlBlocks.Block[]::new);
        this.samplers = samplers.toArray(Sampler[]::new);
    }

    /** Binds the live IRLite buffers and textures; call after Iris bound its own resources. */
    public void bind()
    {
        for (IrlBlocks.Block block : this.blocks)
        {
            int id = block.glId().getAsInt();

            if (id != 0)
            {
                GL30.glBindBufferBase(block.glTarget(), block.binding(), id);
            }
        }

        if (this.samplers.length == 0)
        {
            return;
        }

        int frame = SystemTimeUniforms.COUNTER.getAsInt();

        if (frame != boundFrame)
        {
            Arrays.fill(boundTextures, NO_TEXTURE);
            boundFrame = frame;
        }

        int previous = -1;

        for (Sampler sampler : this.samplers)
        {
            int id = sampler.glId().getAsInt();

            if (sampler.irisUnit())
            {
                /* Iris tracks its own units: go through its cache-aware helpers, never the frame cache. */
                IrisRenderSystem.bindTextureToUnit(sampler.glTarget(), sampler.unit(), id);
                IrisRenderSystem.bindSamplerToUnit(sampler.unit(), 0);

                continue;
            }

            if (boundTextures[sampler.unit()] == id)
            {
                continue;
            }

            if (previous < 0)
            {
                previous = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
            }

            GL13.glActiveTexture(GL13.GL_TEXTURE0 + sampler.unit());
            GL11.glBindTexture(sampler.glTarget(), id);
            GL33.glBindSampler(sampler.unit(), 0);
            boundTextures[sampler.unit()] = id;
        }

        if (previous >= 0)
        {
            GL13.glActiveTexture(previous);
        }
    }

    /** {@code irisUnit}: the unit belongs to Iris (sampler left in its layout), not to IRL CAL. */
    private record Sampler(int unit, int glTarget, IntSupplier glId, boolean irisUnit)
    {
    }
}
