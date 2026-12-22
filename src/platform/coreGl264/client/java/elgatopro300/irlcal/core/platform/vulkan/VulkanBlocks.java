package elgatopro300.irlcal.core.platform.vulkan;

import net.irisshaders.iris.Iris;
import net.irisshaders.iris.gl.buffer.BuiltShaderStorageInfo;
import net.irisshaders.iris.gl.buffer.ShaderStorageBufferHolder;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.pipeline.transform.PatchShaderType;

import com.mojang.blaze3d.systems.RenderSystem;

import org.lwjgl.vulkan.KHRSynchronization2;
import org.lwjgl.vulkan.VK10;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;

import java.nio.ByteBuffer;
import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The light, cluster and globals blocks as storage buffers owned by Iris: they are
 * added to the pack's {@code bufferObject} list, so Iris allocates, binds and frees
 * them together with the pack.
 */
public final class VulkanBlocks
{
    private record Block(int binding, long size)
    {
    }

    private static final Logger LOG = LoggerFactory.getLogger("IRL CAL");

    /* Iris rejects uniform blocks in composite programs. Every member of the globals is a
     * 16-byte vector, so std430 gives them the same offsets std140 did. Binding 7 is a
     * separate namespace for uniforms but already taken for storage, hence another one. */
    private static final Pattern GLOBALS = Pattern.compile("layout\\s*\\([^)]*\\)\\s*uniform\\s+IrliteVlGlobals\\b");
    private static final int GLOBALS_BINDING = 29;
    private static final String GLOBALS_STORAGE = "layout(std430, binding = " + GLOBALS_BINDING + ") readonly buffer IrliteVlGlobals";

    /* Lights: header, 2048 lights, 2048 profiles and room for 65536 replay targets.
     * Cluster: header, legacy masks and the wide masks. */
    private static final Map<String, Block> BLOCKS = Map.of(
        "IrliteLights", new Block(7, 16L + 2L * 2048L * 112L + 65536L * 4L),
        "IrliteCluster", new Block(6, 16L + 576L * 8L + 576L * 64L * 4L),
        "IrliteVlGlobals", new Block(GLOBALS_BINDING, 112L)
    );

    private VulkanBlocks()
    {
    }

    static long capacity(String name)
    {
        return BLOCKS.get(name).size;
    }

    static void write(String name, long offset, ByteBuffer data)
    {
        if (!data.hasRemaining() || !(Iris.getPipelineManager().getPipelineNullable() instanceof IrisRenderingPipeline pipeline))
        {
            return;
        }

        ShaderStorageBufferHolder buffers = pipeline.getStorageBuffers();

        if (buffers == null)
        {
            return;
        }

        /* Wait for the shaders of the previous view before overwriting what they read. */
        Iris.getRenderBackend().sync(KHRSynchronization2.VK_PIPELINE_STAGE_2_COPY_BIT_KHR, 0L, VK10.VK_ACCESS_TRANSFER_WRITE_BIT);
        RenderSystem.getDevice().createCommandEncoder().writeToBuffer(
            buffers.getBuffer(BLOCKS.get(name).binding).buffer().slice(offset, data.remaining()),
            data
        );
    }

    /** The pack's buffer objects plus the light blocks. */
    public static Int2ObjectArrayMap<BuiltShaderStorageInfo> withLightBlocks(Int2ObjectArrayMap<BuiltShaderStorageInfo> packBuffers)
    {
        Int2ObjectArrayMap<BuiltShaderStorageInfo> result = new Int2ObjectArrayMap<>(packBuffers);

        for (Block block : BLOCKS.values())
        {
            if (result.put(block.binding, new BuiltShaderStorageInfo(block.size, false, 0F, 0F, null)) != null)
            {
                LOG.warn("The shaderpack uses bufferObject.{} itself; IRL CAL replaced it and the pack may misbehave", block.binding);
            }
        }

        return result;
    }

    /** Turns the globals uniform block into a storage block in every stage that declares it. */
    public static Map<PatchShaderType, String> rewriteGlobals(Map<PatchShaderType, String> sources)
    {
        Map<PatchShaderType, String> result = null;

        for (Map.Entry<PatchShaderType, String> entry : sources.entrySet())
        {
            String source = entry.getValue();

            if (source == null || !source.contains("IrliteVlGlobals"))
            {
                continue;
            }

            if (result == null)
            {
                result = new EnumMap<>(sources);
            }

            result.put(entry.getKey(), GLOBALS.matcher(source).replaceAll(GLOBALS_STORAGE));
        }

        return result == null ? sources : result;
    }
}
