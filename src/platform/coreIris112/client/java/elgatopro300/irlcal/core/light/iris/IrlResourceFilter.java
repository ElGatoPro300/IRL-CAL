package elgatopro300.irlcal.core.light.iris;

import elgatopro300.irlcal.core.light.IrlBlocks;
import elgatopro300.irlcal.core.light.IrlSamplers;

import net.irisshaders.iris.pipeline.GraphicsBackend;
import net.irisshaders.iris.pipeline.transform.PatchedShader;
import net.irisshaders.iris.pipeline.transform.ShaderResourceLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Iris 1.12+: removes the IRLite samplers and interface blocks from a shader's
 * resource layout so Iris neither rejects them (unregistered sampler, missing
 * block) nor reassigns their bindings. The GLSL keeps the declarations;
 * {@link IrlProgramResources} restores their bindings and binds the live
 * resources after Iris has bound its own.
 *
 * <p>Only resources IRL CAL owns are touched, so this coexists with BBS CML's
 * generic external-resource layer: whichever runs second finds nothing left to
 * remove. OpenGL only; Vulkan is not supported by IRL CAL.</p>
 */
public final class IrlResourceFilter
{
    private IrlResourceFilter()
    {
    }

    /** The shader with every IRLite descriptor removed, or the same instance when it has none. */
    public static PatchedShader filter(PatchedShader shader)
    {
        if (shader == null || !GraphicsBackend.isOpenGL())
        {
            return shader;
        }

        ShaderResourceLayout layout = shader.layout();
        List<ShaderResourceLayout.Descriptor> original = layout.descriptors();
        List<ShaderResourceLayout.Descriptor> kept = null;

        for (int i = 0; i < original.size(); i++)
        {
            ShaderResourceLayout.Descriptor descriptor = original.get(i);

            if (owned(descriptor))
            {
                if (kept == null)
                {
                    kept = new ArrayList<>(original.subList(0, i));
                }
            }
            else if (kept != null)
            {
                kept.add(descriptor);
            }
        }

        if (kept == null)
        {
            return shader;
        }

        ShaderResourceLayout updated = new ShaderResourceLayout(layout.uniformBufferSize(), layout.uniforms(), kept, layout.pushUniforms());

        return new PatchedShader(shader.sources(), updated, shader.samplers(), shader.writtenAttachments());
    }

    private static boolean owned(ShaderResourceLayout.Descriptor descriptor)
    {
        return switch (descriptor.kind())
        {
            case SAMPLER -> IrlSamplers.isRegistered(descriptor.name());
            case UNIFORM_BUFFER, STORAGE_BUFFER -> IrlBlocks.find(descriptor.name()) != null;
            default -> false;
        };
    }
}
