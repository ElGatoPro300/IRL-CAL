package elgatopro300.irlcal.client.mixin.vulkan;

import elgatopro300.irlcal.core.platform.CalRenderBackend;
import elgatopro300.irlcal.core.platform.vulkan.VulkanSamplers;

import net.irisshaders.iris.samplers.ProgramSamplers;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Registers the light samplers right before Iris rejects programs with unknown ones. */
@Mixin(value = ProgramSamplers.class, remap = false)
public abstract class VkSamplersMixin
{
    @Inject(method = "finish", at = @At("HEAD"))
    private void cal$registerLightSamplers(CallbackInfo ci)
    {
        if (CalRenderBackend.nativeBackend() != null)
        {
            VulkanSamplers.register((ProgramSamplers) (Object) this);
        }
    }
}
