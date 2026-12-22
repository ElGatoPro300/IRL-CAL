package elgatopro300.irlcal.core.platform.vulkan;

import com.mojang.renderpearl.backend.vulkan.VulkanConst;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView;
import com.mojang.renderpearl.backend.vulkan.VulkanUtils;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkImageSubresourceRange;
import org.lwjgl.vulkan.VkImageViewCreateInfo;

import java.nio.LongBuffer;

/** A view of chosen layers; the base class always looks at layer 0 only. */
public final class LayeredTextureView extends VulkanGpuTextureView
{
    private final VulkanDevice device;
    private final long view;

    LayeredTextureView(VulkanDevice device, LayeredTexture texture, int viewType, int baseMip, int mips, int baseLayer, int layers)
    {
        super(device, texture, baseMip, mips);

        this.device = device;

        try (MemoryStack stack = MemoryStack.stackPush())
        {
            VkImageViewCreateInfo info = VkImageViewCreateInfo.calloc(stack).sType$Default();

            info.image(texture.vkImage());
            info.viewType(viewType);
            info.format(VulkanConst.toVk(texture.getFormat()));

            VkImageSubresourceRange range = info.subresourceRange();

            range.aspectMask(VulkanConst.formatAspectMask(texture.getFormat()));
            range.baseMipLevel(baseMip);
            range.levelCount(mips);
            range.baseArrayLayer(baseLayer);
            range.layerCount(layers);

            LongBuffer handle = stack.callocLong(1);

            VulkanUtils.crashIfFailure(device, VK10.vkCreateImageView(device.vkDevice(), info, null, handle), "Failed to create an IRL CAL image view");

            this.view = handle.get(0);
        }
    }

    @Override
    public long vkImageView()
    {
        return this.view;
    }

    @Override
    public void destroy()
    {
        VK10.vkDestroyImageView(this.device.vkDevice(), this.view, null);
        super.destroy();
    }
}
