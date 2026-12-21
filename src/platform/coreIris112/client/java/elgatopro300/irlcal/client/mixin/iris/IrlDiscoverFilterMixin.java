package elgatopro300.irlcal.client.mixin.iris;

import elgatopro300.irlcal.core.light.iris.IrlResourceFilter;

import net.irisshaders.iris.pipeline.transform.PatchedShader;
import net.irisshaders.iris.pipeline.transform.vulkan.VulkanShaderPatcher;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iris 1.12+: hides IRLite resources from the discovery layout every Iris program
 * builds its samplers and uniforms from, so unregistered array samplers and the VL
 * globals block do not abort program creation.
 */
@Mixin(value = VulkanShaderPatcher.class, remap = false)
public abstract class IrlDiscoverFilterMixin
{
    @Inject(method = "discover", at = @At("RETURN"), cancellable = true)
    private static void irlite$filterOwnedResources(CallbackInfoReturnable<PatchedShader> cir)
    {
        PatchedShader filtered = IrlResourceFilter.filter(cir.getReturnValue());

        if (filtered != cir.getReturnValue())
        {
            cir.setReturnValue(filtered);
        }
    }
}
