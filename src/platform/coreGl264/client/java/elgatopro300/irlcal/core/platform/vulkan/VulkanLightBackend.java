package elgatopro300.irlcal.core.platform.vulkan;

import elgatopro300.irlcal.core.gpu.GpuTimer;
import elgatopro300.irlcal.core.gpu.NativeLightBackend;
import elgatopro300.irlcal.core.gpu.NativeMask;
import elgatopro300.irlcal.core.gpu.NativeShadows;
import elgatopro300.irlcal.core.platform.pearl.PearlShadows;
import elgatopro300.irlcal.core.platform.pearl.PearlTimer;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.ByteBuffer;

/** Lighting on Minecraft's Vulkan backend. Light data only exists while Iris runs a shaderpack. */
public final class VulkanLightBackend implements NativeLightBackend
{
    private static final boolean IRIS = FabricLoader.getInstance().isModLoaded("iris");

    private final NativeShadows shadows = new PearlShadows();
    private final GpuTimer timer = new PearlTimer();

    @Override
    public long blockCapacity(String block)
    {
        return IRIS ? VulkanBlocks.capacity(block) : Long.MAX_VALUE;
    }

    @Override
    public void writeBlock(String block, long offset, ByteBuffer data)
    {
        if (IRIS)
        {
            VulkanBlocks.write(block, offset, data);
        }
    }

    @Override
    public NativeMask createMask(String sampler, int size, int layers)
    {
        return new VulkanMask(sampler, size, layers);
    }

    @Override
    public NativeShadows shadows()
    {
        return this.shadows;
    }

    @Override
    public GpuTimer timer()
    {
        return this.timer;
    }

    @Override
    public long freeVideoMemory()
    {
        return IRIS ? VulkanMemory.free() : -1L;
    }
}
