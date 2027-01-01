package elgatopro300.irlcal.client.mixin;

import elgatopro300.irlcal.bbs.platform.RenderApi;
import elgatopro300.irlcal.ui.EditorScreen;

import net.minecraft.client.player.LocalPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public class ClientPlayerEntityMixin {
    @Inject(method = "sendPosition", at = @At("HEAD"), cancellable = true)
    private void cal_cancelSendMovementPackets(CallbackInfo ci) {
        if (RenderApi.screen() instanceof EditorScreen) {
            ci.cancel();
        }
    }
}
