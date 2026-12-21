package elgatopro300.irlcal.client.mixin.iris;

import elgatopro300.irlcal.core.light.iris.NativeSamplers;

import net.irisshaders.iris.gl.program.ProgramSamplers;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iris 1.7-1.11: registers every IRLite sampler on each program before Iris builds
 * its sampler table. Listed by this adapter's {@code IrisMixinSet}.
 */
@Mixin(value = ProgramSamplers.Builder.class, remap = false)
public class ProgramSamplersBuilderMixin
{
    @Inject(method = "build", at = @At("HEAD"))
    private void irlite$bindShadowSamplers(CallbackInfoReturnable<ProgramSamplers> cir)
    {
        NativeSamplers.register((ProgramSamplers.Builder) (Object) this);
    }
}
