package elgatopro300.irlcal.core.platform.vulkan;

import elgatopro300.irlcal.core.light.IrlSamplers;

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
 * The images behind the {@code irl_*} samplers. Iris resolves each binding every
 * time it uses it, so images may appear, change or go away while a pack is loaded.
 */
public final class VulkanSamplers
{
    private record Source(GpuTextureView view, GlSampler filter, GpuSampler custom)
    {
    }

    private static final Map<String, Source> SOURCES = new HashMap<>();
    private static final Map<LayeredTexture.Shape, GpuTextureView> EMPTY = new EnumMap<>(LayeredTexture.Shape.class);

    private VulkanSamplers()
    {
    }

    /** Shows {@code view} through the sampler; {@code custom} wins over {@code filter} when present. */
    public static void set(String name, GpuTextureView view, GlSampler filter, GpuSampler custom)
    {
        SOURCES.put(name, new Source(view, filter, custom));
    }

    /** Goes back to an empty image, unless the sampler already shows something newer. */
    public static void clear(String name, GpuTextureView view)
    {
        Source source = SOURCES.get(name);

        if (source != null && source.view == view)
        {
            SOURCES.remove(name);
        }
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
        Supplier<GpuTextureView> view = () ->
        {
            Source source = SOURCES.get(name);

            return source == null || source.view.isClosed() ? empty(shape) : source.view;
        };
        Supplier<GlSampler> filter = () ->
        {
            Source source = SOURCES.get(name);

            return source == null ? GlSampler.NEAREST : source.filter;
        };
        Supplier<GpuSampler> custom = () ->
        {
            Source source = SOURCES.get(name);

            return source == null ? null : source.custom;
        };

        return new SamplerHolder.TextureBinding("cal/" + name, view, filter, custom);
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
