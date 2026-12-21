package elgatopro300.irlcal.client.mixin.iris;

import elgatopro300.irlcal.core.light.iris.IrlProgramResources;

import net.irisshaders.iris.opengl.GlShaderBindings;
import net.irisshaders.iris.pipeline.transform.PatchedShader;
import net.irisshaders.iris.samplers.ProgramSamplers;
import net.irisshaders.iris.uniforms.buffer.DrawUniforms;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import it.unimi.dsi.fastutil.objects.Object2IntMap;

/**
 * Iris 1.12+ OpenGL: wires the IRLite blocks and samplers once a program is linked,
 * and binds the live resources after Iris bound its own for each draw. Runs ahead of
 * other external-resource layers (BBS CML) so they see the IRLite samplers as managed.
 */
@Mixin(value = GlShaderBindings.class, remap = false, priority = 900)
public abstract class IrlShaderBindingsMixin
{
    @Shadow
    @Final
    public int program;

    @Shadow
    @Final
    public PatchedShader source;

    @Shadow
    @Final
    private Object2IntMap<String> bindings;

    @Unique
    private IrlProgramResources irlite$resources = IrlProgramResources.EMPTY;

    @Inject(method = "assignBindings", at = @At("TAIL"))
    private void irlite$wireResources(CallbackInfo ci)
    {
        this.irlite$resources = IrlProgramResources.configure(this.program, this.bindings, this.source.layout().descriptors());
    }

    @Inject(method = "bind", at = @At("TAIL"))
    private void irlite$bindResources(ProgramSamplers samplers, DrawUniforms uniforms, CallbackInfo ci)
    {
        this.irlite$resources.bind();
    }
}
