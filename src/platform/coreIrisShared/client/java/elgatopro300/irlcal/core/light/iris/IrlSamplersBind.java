package elgatopro300.irlcal.core.light.iris;

import elgatopro300.irlcal.core.light.IrlSamplers;

import net.irisshaders.iris.gl.IrisRenderSystem;

import org.lwjgl.opengl.GL11;

/**
 * Iris glue for {@link IrlSamplers} shared by every Iris line: rebinds the
 * array-backed IRLite textures to their real GL target on a given unit.
 *
 * <p>Kept separate from the registry so {@code IrlSamplers} stays free of Iris
 * types. Sampler registration differs per Iris line and lives in each
 * {@code coreIris*} adapter ({@code NativeSamplers} on Iris 1.7-1.11,
 * {@code IrlProgramResources} on Iris 1.12+).</p>
 */
public final class IrlSamplersBind
{
    private IrlSamplersBind()
    {
    }

    /**
     * If {@code boundId} is one of our array-backed samplers, rebind it to its real
     * GL target on {@code textureUnit} and return true (the caller should then cancel
     * the default 2D bind). Plain 2D samplers and unknown ids return false, leaving
     * Iris's own bind in place.
     */
    public static boolean tryRebind(int boundId, int textureUnit)
    {
        int glTarget = IrlSamplers.glTargetForTexture(boundId);
        if (glTarget == GL11.GL_TEXTURE_2D)
        {
            return false;
        }
        IrisRenderSystem.bindTextureToUnit(glTarget, textureUnit, boundId);
        return true;
    }
}
