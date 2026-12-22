package elgatopro300.irlcal.client.mixin.vulkan;

import elgatopro300.irlcal.core.platform.CalRenderBackend;
import elgatopro300.irlcal.core.platform.vulkan.VulkanBlocks;

import net.irisshaders.iris.gl.buffer.BuiltShaderStorageInfo;
import net.irisshaders.iris.shaderpack.ShaderPack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;

/** Makes Iris allocate and bind the light blocks as if the pack had declared them. */
@Mixin(value = ShaderPack.class, remap = false)
public abstract class VkPackBuffersMixin
{
    @ModifyReturnValue(method = "getBufferObjects", at = @At("RETURN"))
    private Int2ObjectArrayMap<BuiltShaderStorageInfo> cal$addLightBlocks(Int2ObjectArrayMap<BuiltShaderStorageInfo> buffers)
    {
        return CalRenderBackend.nativeBackend() == null ? buffers : VulkanBlocks.withLightBlocks(buffers);
    }
}
