package elgatopro300.irlcal.client.mixin.gl;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.mojang.renderpearl.backend.api.GpuDeviceBackend;
import com.mojang.renderpearl.frontend.FrontendGpuDevice;

/** Exposes the backend (OpenGL or Vulkan) behind Minecraft's frontend device. */
@Mixin(FrontendGpuDevice.class)
public interface CalGpuDeviceAccess
{
    @Accessor("backend")
    GpuDeviceBackend cal$backend();
}
