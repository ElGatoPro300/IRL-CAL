package elgatopro300.irlcal.client.mixin;

import elgatopro300.irlcal.core.light.shadow.BlockShadowCache;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Invalidates cached block shadows when a client-visible block state changes.
 *
 * Targets {@code ClientLevel.sendBlockUpdated} instead of {@code Level.setBlock}
 * so the target method is unambiguous across mappings (e.g. Sinytra Connector) and
 * directly provides both {@code oldState} and {@code newState}. Defers to {@code irlite}
 * when loaded so shadow invalidation is not triggered twice.
 */
@Mixin(ClientLevel.class)
public class WorldBlockChangeMixin
{
    @Inject(
        method = "sendBlockUpdated(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;I)V",
        at = @At("HEAD")
    )
    private void irlite$invalidateBlockShadows(
        BlockPos pos, BlockState oldState, BlockState newState, int flags,
        CallbackInfo ci)
    {
        if (oldState == newState)
        {
            return;
        }
        BlockShadowCache.invalidateChange((ClientLevel) (Object) this, pos, oldState, newState);
    }
}
