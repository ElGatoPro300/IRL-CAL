package elgatopro300.irlcal.core.platform.vulkan;

import elgatopro300.irlcal.core.light.IrlSamplers;
import elgatopro300.irlcal.core.light.shadow.ShadowTintRegion;

import net.irisshaders.iris.gl.sampler.GlSampler;
import net.irisshaders.iris.gl.sampler.SamplerHolder;
import net.irisshaders.iris.pipeline.transform.ShaderResourceLayout;
import net.irisshaders.iris.samplers.ProgramSamplers;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The images behind the {@code irl_*} samplers. Iris resolves each image every
 * time it uses it, so images may appear, change or go away while a pack is loaded.
 * The filter may not: Iris gives one slot to all samplers that look the same when
 * the pack loads, so changing one later would change the others too.
 */
public final class VulkanSamplers
{
    private static final String COOKIES = "irl_cookieArray";

    private static final Map<String, GpuTextureView> SOURCES = new HashMap<>();
    private static final Map<LayeredTexture.Shape, GpuTextureView> EMPTY = new EnumMap<>(LayeredTexture.Shape.class);

    private static BorderSampler border;

    private VulkanSamplers()
    {
    }

    /** Shows {@code view} through the sampler. */
    public static void set(String name, GpuTextureView view)
    {
        SOURCES.put(name, view);
    }

    /** Goes back to an empty image, unless the sampler already shows something newer. */
    public static void clear(String name, GpuTextureView view)
    {
        SOURCES.remove(name, view);
    }

    /** Registers every {@code irl_*} sampler the program declares, before Iris checks for missing ones. */
    public static void register(ProgramSamplers samplers)
    {
        for (ShaderResourceLayout.Descriptor descriptor : samplers.getLayout().descriptors())
        {
            String name = descriptor.name();

            if (descriptor.kind() == ShaderResourceLayout.Kind.SAMPLER && IrlSamplers.isRegistered(name))
            {
                samplers.addTextureSampler(binding(name, shape(descriptor.type())), false, name);
            }
        }
    }

    private static SamplerHolder.TextureBinding binding(String name, LayeredTexture.Shape shape)
    {
        GlSampler filter = filter(name);
        Supplier<GpuTextureView> view = () ->
        {
            GpuTextureView source = SOURCES.get(name);

            return source == null || source.isClosed() ? empty(shape) : source;
        };

        return new SamplerHolder.TextureBinding("cal/" + name, view, () -> filter, () -> name.equals(COOKIES) ? border() : null);
    }

    /** Must match the parameters the OpenGL textures are created with. */
    private static GlSampler filter(String name)
    {
        return switch (name)
        {
            case "irl_blueNoise" -> GlSampler.NEAREST_REPEAT;
            case "irl_spotEvsm", "irl_pointEvsm", "irl_pointEvsm1", "irl_pointEvsm2" -> GlSampler.MIPPED_LINEAR;
            case COOKIES, ShadowTintRegion.SAMPLER -> GlSampler.LINEAR;
            default -> GlSampler.NEAREST;
        };
    }

    private static GpuSampler border()
    {
        if (border == null)
        {
            border = new BorderSampler();
        }

        return border;
    }

    private static LayeredTexture.Shape shape(String type)
    {
        return switch (type)
        {
            case "SAMPLER2DARRAY" -> LayeredTexture.Shape.ARRAY;
            case "SAMPLERCUBEARRAY" -> LayeredTexture.Shape.CUBE_ARRAY;
            default -> LayeredTexture.Shape.PLAIN;
        };
    }

    /* Never sampled for its value: a light without a shadow tile or cookie skips the lookup. */
    private static GpuTextureView empty(LayeredTexture.Shape shape)
    {
        return EMPTY.computeIfAbsent(shape, key ->
        {
            int layers = key == LayeredTexture.Shape.CUBE_ARRAY ? 6 : 1;

            return LayeredTexture.create("empty " + key, key, GpuFormat.RGBA8_UNORM, 1, 1, layers, 1, false).sampledView();
        });
    }
}
