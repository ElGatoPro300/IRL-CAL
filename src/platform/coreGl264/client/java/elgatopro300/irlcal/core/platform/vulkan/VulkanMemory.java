package elgatopro300.irlcal.core.platform.vulkan;

import net.irisshaders.iris.vulkan.VulkanCommandBridge;

import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.vma.Vma;
import org.lwjgl.util.vma.VmaBudget;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties;

/** Free video memory, as the allocator Minecraft uses sees it. */
final class VulkanMemory
{
    private VulkanMemory()
    {
    }

    /** Bytes left in the largest heap of the graphics card. Memory of other programs may not be counted. */
    static long free()
    {
        long allocator = VulkanCommandBridge.getDevice().vma();

        try (MemoryStack stack = MemoryStack.stackPush())
        {
            PointerBuffer pointer = stack.callocPointer(1);
            VmaBudget.Buffer budgets = VmaBudget.calloc(VK10.VK_MAX_MEMORY_HEAPS, stack);

            Vma.vmaGetMemoryProperties(allocator, pointer);
            Vma.vmaGetHeapBudgets(allocator, budgets);

            VkPhysicalDeviceMemoryProperties properties = VkPhysicalDeviceMemoryProperties.create(pointer.get(0));
            long largest = 0L;
            long free = -1L;

            for (int i = 0; i < properties.memoryHeapCount(); i++)
            {
                boolean local = (properties.memoryHeaps(i).flags() & VK10.VK_MEMORY_HEAP_DEVICE_LOCAL_BIT) != 0;

                if (local && properties.memoryHeaps(i).size() > largest)
                {
                    largest = properties.memoryHeaps(i).size();
                    free = Math.max(0L, budgets.get(i).budget() - budgets.get(i).usage());
                }
            }

            return free;
        }
    }
}
