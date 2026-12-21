package elgatopro300.irlcal.client.mixin.iris;

import elgatopro300.irlcal.core.light.iris.IrlResourceFilter;

import net.irisshaders.iris.pipeline.transform.PatchedShader;
import net.irisshaders.iris.pipeline.transform.TransformPatcher;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iris 1.12+: hides IRLite resources from the final program layout so Iris does not
 * look for sampler registrations or buffers it never had for them.
 */
@Mixin(value = TransformPatcher.class, remap = false)
public abstract class IrlPatchFilterMixin
{
    @Inject(method = "patchProgram", at = @At("RETURN"), cancellable = true)
    private static void irlite$filterOwnedResources(CallbackInfoReturnable<PatchedShader> cir)
    {
        PatchedShader filtered = IrlResourceFilter.filter(cir.getReturnValue());

        if (filtered != cir.getReturnValue())
        {
            cir.setReturnValue(filtered);
        }
    }
}
