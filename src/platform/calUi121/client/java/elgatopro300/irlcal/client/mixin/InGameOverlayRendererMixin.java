package elgatopro300.irlcal.client.mixin;

import elgatopro300.irlcal.ui.EditorScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public class InGameOverlayRendererMixin
{
    @Inject(method = "renderTex", at = @At("HEAD"), cancellable = true)
    private static void cal_cancelInWallOverlay(CallbackInfo ci)
    {
        if (Minecraft.getInstance().screen instanceof EditorScreen)
        {
            ci.cancel();
        }
    }
}
