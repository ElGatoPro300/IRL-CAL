package elgatopro300.irlcal.core.light.iris;

import elgatopro300.irlcal.core.light.IrlSamplers;

import net.irisshaders.iris.gl.program.ProgramSamplers;
import net.irisshaders.iris.gl.texture.TextureType;

public final class NativeSamplers
{
    private NativeSamplers()
    {
    }

    public static void register(ProgramSamplers.Builder builder)
    {
        IrlSamplers.forEach((name, glId, glTarget) -> builder.addDynamicSampler(TextureType.TEXTURE_2D, glId, () -> null, name));
    }
}
