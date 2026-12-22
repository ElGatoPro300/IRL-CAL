package elgatopro300.irlcal.core.platform.pearl;

import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.resources.Identifier;

import net.irisshaders.iris.vertices.ImmediateState;

import com.mojang.blaze3d.pipeline.PipelineBuilder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.ShaderSource;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.pipeline.ShaderType;

import java.util.function.Supplier;

/** Compiles IRL CAL's own GLSL into pipelines and opens passes that Iris does not redirect to its targets. */
public final class PearlPipelines
{
    private static final boolean IRIS = FabricLoader.getInstance().isModLoaded("iris");

    private static PipelineBuilder builder;

    private PearlPipelines()
    {
    }

    /** Starts a pipeline whose sources are handed over in {@link #compile}. */
    public static RenderPipeline.Builder start(String name)
    {
        Identifier id = Identifier.fromNamespaceAndPath("cal", name);

        return RenderPipeline.builder().withLocation(id).withVertexShader(id).withFragmentShader(id);
    }

    public static CompiledRenderPipeline compile(RenderPipeline pipeline, RenderPassLayout layout, String vertex, String fragment)
    {
        if (builder == null)
        {
            builder = new PipelineBuilder(RenderSystem.getDevice());
        }

        CompiledRenderPipeline compiled = builder.compilePipeline(pipeline, layout.subpass(0), new Sources(vertex, fragment)).finishCompile();

        if (compiled == null)
        {
            throw new IllegalStateException("IRL CAL could not compile the pipeline " + pipeline.getLocation());
        }

        return compiled;
    }

    public static RenderPass open(CommandEncoder encoder, RenderPassDescriptor descriptor)
    {
        return IRIS ? IrisBypass.run(() -> encoder.createRenderPass(descriptor)) : encoder.createRenderPass(descriptor);
    }

    private record Sources(String vertex, String fragment) implements ShaderSource
    {
        @Override
        public String getShader(Identifier id, ShaderType type)
        {
            return type == ShaderType.VERTEX ? this.vertex : this.fragment;
        }

        @Override
        public CachedIncludeSource getInclude(Identifier id)
        {
            return null;
        }

        @Override
        public void close()
        {
        }
    }

    /** Only loaded when Iris is present. */
    private static final class IrisBypass
    {
        static <T> T run(Supplier<T> action)
        {
            boolean previous = ImmediateState.bypass;

            ImmediateState.bypass = true;

            try
            {
                return action.get();
            }
            finally
            {
                ImmediateState.bypass = previous;
            }
        }
    }
}
