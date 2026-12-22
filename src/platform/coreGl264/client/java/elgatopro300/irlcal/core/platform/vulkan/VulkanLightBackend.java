package elgatopro300.irlcal.core.platform.vulkan;

import elgatopro300.irlcal.core.gpu.NativeLightBackend;
import elgatopro300.irlcal.core.gpu.NativeMask;
import elgatopro300.irlcal.core.gpu.NativeShadows;
import elgatopro300.irlcal.core.platform.pearl.PearlShadows;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.ByteBuffer;

/** Lighting on Minecraft's Vulkan backend. Light data only exists while Iris runs a shaderpack. */
public final class VulkanLightBackend implements NativeLightBackend
{
    private static final boolean IRIS = FabricLoader.getInstance().isModLoaded("iris");

    private final NativeShadows shadows = new PearlShadows();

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
    public NativeMask createMask(String sampler, int size, int layers, boolean tiled)
    {
        return new VulkanMask(sampler, size, layers, tiled);
    }

    @Override
    public NativeShadows shadows()
    {
        return this.shadows;
    }
}
