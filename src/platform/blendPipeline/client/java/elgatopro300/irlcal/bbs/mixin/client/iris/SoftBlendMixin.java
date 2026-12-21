package elgatopro300.irlcal.bbs.mixin.client.iris;

import elgatopro300.irlcal.bbs.client.light.BbsSoftTransparency;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Iris 1.12+: Iris applies attachment blend state again every time a graphics
 * pipeline binds, so soft surface blending is reapplied right after it.
 */
@Mixin(targets = "net.irisshaders.iris.opengl.GlGraphicsShader$Pipeline", remap = false)
public class SoftBlendMixin
{
    @Inject(method = "bind", at = @At("TAIL"))
    private void irlite$blendSoftSurface(CallbackInfo ci)
    {
        BbsSoftTransparency.applySurfaceBlend();
    }
}
