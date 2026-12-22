package elgatopro300.irlcal.core.platform.vulkan;

import net.irisshaders.iris.vulkan.VulkanCommandBridge;

import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuSampler;
import com.mojang.renderpearl.backend.vulkan.VulkanUtils;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkSamplerCreateInfo;

import java.nio.LongBuffer;
import java.util.OptionalDouble;

/** Linear sampler that reads black outside the image. Neither Minecraft nor Iris offers a border mode. */
final class BorderSampler extends VulkanGpuSampler
{
    private final VulkanDevice device;
    private final long sampler;

    BorderSampler()
    {
        this(VulkanCommandBridge.getDevice());
    }

    private BorderSampler(VulkanDevice device)
    {
        super(device, AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, 1, OptionalDouble.of(0D));

        this.device = device;

        try (MemoryStack stack = MemoryStack.stackPush())
        {
            VkSamplerCreateInfo info = VkSamplerCreateInfo.calloc(stack).sType$Default();

            info.magFilter(VK10.VK_FILTER_LINEAR);
            info.minFilter(VK10.VK_FILTER_LINEAR);
            info.mipmapMode(VK10.VK_SAMPLER_MIPMAP_MODE_NEAREST);
            info.addressModeU(VK10.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_BORDER);
            info.addressModeV(VK10.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_BORDER);
            info.addressModeW(VK10.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE);
            info.borderColor(VK10.VK_BORDER_COLOR_FLOAT_OPAQUE_BLACK);

            LongBuffer handle = stack.callocLong(1);

            VulkanUtils.crashIfFailure(device, VK10.vkCreateSampler(device.vkDevice(), info, null, handle), "Failed to create the IRL CAL border sampler");

            this.sampler = handle.get(0);
        }
    }

    @Override
    public long vkSampler()
    {
        return this.sampler;
    }

    @Override
    public void destroy()
    {
        VK10.vkDestroySampler(this.device.vkDevice(), this.sampler, null);
        super.destroy();
    }
}
