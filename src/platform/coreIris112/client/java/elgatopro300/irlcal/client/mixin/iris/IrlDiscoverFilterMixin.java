package elgatopro300.irlcal.client.mixin.iris;

import elgatopro300.irlcal.core.light.iris.IrlResourceFilter;

import net.irisshaders.iris.pipeline.transform.PatchedShader;
import net.irisshaders.iris.pipeline.transform.vulkan.VulkanShaderPatcher;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

/**
 * Iris 1.12+: hides IRLite resources from the discovery layout every Iris program
 * builds its samplers and uniforms from, so unregistered array samplers and the VL
 * globals block do not abort program creation.
 */
@Mixin(value = VulkanShaderPatcher.class, remap = false, priority = 900)
public abstract class IrlDiscoverFilterMixin
{
    /* A return-value modifier, not a cancellable callback: BBS CML filters the same
     * return with a cancellable inject, and cancelling skips every later handler.
     * Priority 900 applies this first, so CML receives the already filtered shader. */
    @ModifyReturnValue(method = "discover", at = @At("RETURN"))
    private static PatchedShader irlite$filterOwnedResources(PatchedShader shader)
    {
        return IrlResourceFilter.filter(shader);
    }
}
