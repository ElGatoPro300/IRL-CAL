package elgatopro300.irlcal.bbs.mixin.client.iris;

import elgatopro300.irlcal.bbs.client.diag.VlProfiler;

import net.irisshaders.iris.gl.framebuffer.ViewportData;
import net.irisshaders.iris.pipeline.CompositeRenderer;
import net.irisshaders.iris.pipeline.programs.CompositeProgram;
import net.irisshaders.iris.shaderpack.programs.ProgramSource;
import net.irisshaders.iris.targets.ColorAttachmentPlan;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mojang.renderpearl.api.textures.GpuTextureView;

import com.google.common.collect.ImmutableSet;

import java.util.List;
import java.util.function.Supplier;

/**
 * Dev VL profiler (-Dirlite.profileVl=true) for Iris 1.12+: GL_TIME_ELAPSED brackets
 * around every Iris fullscreen pass. All CompositeRenderer instances (begin, prepare,
 * deferred, composite, shadowcomp) share renderAll, and pass-name prefixes already
 * disambiguate the stage, so one mixin covers them all.
 *
 * <p>createProgram RETURN pairs source.getName() with the built CompositeProgram, and
 * the renderAll bracket looks it up by program identity. The bracket spans
 * CompositeProgram.draw — the pass's compute dispatches and mipmap regeneration (both
 * before draw) are excluded by design, while the first draw of a pass also includes
 * its lazy pipeline creation. ComputeOnlyPass never reaches draw, so brackets always
 * pair. Everything no-ops when the profiler flag is off.</p>
 *
 * <p>require = 0 on the redirect: it is the addon's only instruction-level anchor into
 * an Iris method body — if a future Iris reshapes renderAll it must degrade to an
 * inert profiler, not a mixin-apply crash in normal play.</p>
 */
@Mixin(value = CompositeRenderer.class, remap = false)
public class CompositeRendererTimerMixin
{
    @Inject(method = "createProgram", at = @At("RETURN"), remap = false)
    private void irlite$recordPassName(ProgramSource source, ImmutableSet<Integer> flipped,
                                       ImmutableSet<Integer> flippedAtLeastOnceSnapshot,
                                       Supplier<?> shadowTargetsSupplier,
                                       ColorAttachmentPlan.Program outputs,
                                       CallbackInfoReturnable<CompositeProgram> cir)
    {
        VlProfiler.registerPassName(cir.getReturnValue(), source.getName());

        if (cir.getReturnValue() != null)
        {
            VlProfiler.programSource(source);
        }
    }

    @Redirect(method = "renderAll",
              at = @At(value = "INVOKE",
                       target = "Lnet/irisshaders/iris/pipeline/programs/CompositeProgram;draw(Ljava/util/List;Lnet/irisshaders/iris/gl/framebuffer/ViewportData;JJ)V"),
              require = 0, expect = 1,
              remap = false)
    private void irlite$timedPass(CompositeProgram program, List<GpuTextureView> targets, ViewportData viewport, long tick, long frame)
    {
        VlProfiler.beginPass(VlProfiler.irisPassName(program));
        program.draw(targets, viewport, tick, frame);
        VlProfiler.endPass();
    }
}
