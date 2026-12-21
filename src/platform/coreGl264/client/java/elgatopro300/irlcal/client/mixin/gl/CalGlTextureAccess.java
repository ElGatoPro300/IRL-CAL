package elgatopro300.irlcal.client.mixin.gl;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** GlTexture is package-private in 26.4; this reads its GL name. */
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlTexture")
public interface CalGlTextureAccess
{
    @Invoker("glId")
    int cal$glId();
}
