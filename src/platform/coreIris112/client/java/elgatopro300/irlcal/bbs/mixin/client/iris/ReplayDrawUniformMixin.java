package elgatopro300.irlcal.bbs.mixin.client.iris;

import elgatopro300.irlcal.bbs.client.light.ReplayOutlineContext;

import net.irisshaders.iris.gl.uniform.UniformType;
import net.irisshaders.iris.uniforms.CommonUniforms;
import net.irisshaders.iris.uniforms.buffer.DrawUniforms;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Iris 1.12+: {@code uniform int irlite_replayId}, the tag of the replay being drawn
 * (0 = none). Iris writes draw uniforms before every draw, so the value follows tag
 * changes mid-pass without a change notifier. Replaces {@code ReplayUniformMixin}.
 */
@Mixin(value = CommonUniforms.class, remap = false)
public class ReplayDrawUniformMixin
{
    private static final String REPLAY_ID = "irlite_replayId";

    @Inject(method = "addDrawUniforms", at = @At("TAIL"))
    private static void irlite$registerReplayId(DrawUniforms uniforms, CallbackInfo ci)
    {
        uniforms.drawUniform(REPLAY_ID, UniformType.INT);
    }

    @Inject(method = "writeDrawUniforms", at = @At("TAIL"))
    private static void irlite$writeReplayId(DrawUniforms uniforms, CallbackInfo ci)
    {
        uniforms.set1i(REPLAY_ID, ReplayOutlineContext.currentId());
    }
}
