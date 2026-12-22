package elgatopro300.irlcal.client.mixin.vulkan;

import elgatopro300.irlcal.core.platform.CalRenderBackend;
import elgatopro300.irlcal.core.platform.vulkan.VulkanBlocks;

import net.irisshaders.iris.pipeline.transform.PatchShaderType;
import net.irisshaders.iris.pipeline.transform.vulkan.VulkanShaderPatcher;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Map;

/** Resource discovery and final patching both go through this overload, so they always agree. */
@Mixin(value = VulkanShaderPatcher.class, remap = false)
public abstract class VkGlobalsMixin
{
    @ModifyVariable(
        method = "patch(Ljava/util/Map;Lnet/irisshaders/iris/samplers/SamplerBindingPlan;Lnet/irisshaders/iris/targets/ColorAttachmentPlan$Program;Ljava/util/function/Predicate;Lnet/irisshaders/iris/pipeline/transform/UniformPlan;ZLit/unimi/dsi/fastutil/ints/Int2IntMap;Ljava/util/Map;)Lnet/irisshaders/iris/pipeline/transform/PatchedShader;",
        at = @At("HEAD"),
        argsOnly = true,
        ordinal = 0
    )
    private static Map<PatchShaderType, String> cal$storeGlobals(Map<PatchShaderType, String> sources)
    {
        return CalRenderBackend.nativeBackend() == null ? sources : VulkanBlocks.rewriteGlobals(sources);
    }
}
