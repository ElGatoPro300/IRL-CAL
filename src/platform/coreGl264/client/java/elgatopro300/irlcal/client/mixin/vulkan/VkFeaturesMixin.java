package elgatopro300.irlcal.client.mixin.vulkan;

import net.irisshaders.iris.vulkan.VulkanShaderFeatures;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import com.mojang.renderpearl.backend.vulkan.VulkanFeatureSets;
import com.mojang.renderpearl.backend.vulkan.init.FeatureSet;
import com.mojang.renderpearl.backend.vulkan.init.VulkanFeature;

import org.lwjgl.vulkan.VkPhysicalDevice;

import java.util.HashSet;
import java.util.Set;

/** Enables cube array sampling, which the point shadow filters need and nobody else requests. */
@Mixin(value = VulkanShaderFeatures.class, remap = false)
public abstract class VkFeaturesMixin
{
    @ModifyReturnValue(method = "getOptionalFeatures", at = @At("RETURN"))
    private static FeatureSet cal$addCubeArrays(FeatureSet optional, VkPhysicalDevice device)
    {
        Set<VulkanFeature> wanted = Set.of(new VulkanFeature(VulkanFeatureSets.VK10_FEATURES_STRUCT, "imageCubeArray"));
        Set<VulkanFeature> features = new HashSet<>(optional.features());

        features.addAll(new FeatureSet("IRL CAL cube arrays", Set.of(), wanted).supportedFeatures(device));

        return new FeatureSet(optional.name(), optional.extensions(), features);
    }
}
