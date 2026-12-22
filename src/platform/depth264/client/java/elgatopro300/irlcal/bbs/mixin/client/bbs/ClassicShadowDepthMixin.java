package elgatopro300.irlcal.bbs.mixin.client.bbs;

import elgatopro300.irlcal.core.light.shadow.ShadowBakeState;
import elgatopro300.irlcal.core.platform.GlStates;

import mchorse.bbs_mod.graphics.ImmediateDraw;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.renderpearl.backend.opengl.GlStateManager;

import org.lwjgl.opengl.GL11;

/** Core atlases retain classic depth while CML's world pipelines use reverse-Z. */
@Mixin(value = ImmediateDraw.class, remap = false)
public class ClassicShadowDepthMixin
{
    @Inject(method = "applyDepthStencil", at = @At("TAIL"), require = 0)
    private static void irlite$classicCasterDepth(CallbackInfo callback)
    {
        GlStateManager state = GlStates.current();

        if (state != null && ShadowBakeState.isBaking())
        {
            state._enableDepthTest();
            state._depthMask(true);
            state._depthFunc(GL11.GL_LEQUAL);
        }
    }
}
