package elgatopro300.irlcal.client.mixin.gl;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import com.mojang.renderpearl.backend.opengl.GlStateManager;

/** GlDevice is package-private in 26.4; this reaches its state cache without an access widener. */
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlDevice")
public interface CalGlDeviceAccess
{
    @Invoker("stateManager")
    GlStateManager cal$stateManager();
}
