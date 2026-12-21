package elgatopro300.irlcal.client.mixin.iris;

import elgatopro300.irlcal.core.light.iris.IrlSamplersBind;

import net.irisshaders.iris.gl.sampler.SamplerBinding;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.IntSupplier;

/**
 * Iris 1.7-1.11: Iris only knows 2D samplers, so the array-backed IRLite textures
 * are rebound to their real GL target on the same unit. Listed by this adapter's
 * {@code IrisMixinSet}.
 */
@Mixin(value = SamplerBinding.class, remap = false)
public abstract class SamplerBindingCubeArrayMixin
{
    @Shadow
    @Final
    private int textureUnit;

    @Shadow
    @Final
    private IntSupplier texture;

    @Inject(method = "updateSampler", at = @At("HEAD"), cancellable = true)
    private void irlite$bindCubeArrayInsteadOf2D(CallbackInfo ci)
    {
        if (IrlSamplersBind.tryRebind(this.texture.getAsInt(), this.textureUnit))
        {
            ci.cancel();
        }
    }
}
