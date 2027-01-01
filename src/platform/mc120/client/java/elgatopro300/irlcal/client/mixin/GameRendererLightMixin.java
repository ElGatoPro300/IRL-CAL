package elgatopro300.irlcal.client.mixin;

import elgatopro300.irlcal.light.LightFramePipeline;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;

@Mixin(value = GameRenderer.class, priority = 900)
public abstract class GameRendererLightMixin
{
    @Shadow
    private double getFov(Camera camera, float tickDelta, boolean changingFov)
    {
        return 0D;
    }

    @Shadow
    public abstract Matrix4f getProjectionMatrix(double fov);

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void irlite$collectLights(float tickDelta, long limitTime, PoseStack matrices, CallbackInfo ci)
    {
        LightFramePipeline.begin(tickDelta);
    }

    @Inject(
        method = "renderLevel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V",
            shift = At.Shift.AFTER,
            ordinal = 0
        ),
        require = 1
    )
    private void irlite$uploadLights(float tickDelta, long limitTime, PoseStack matrices, CallbackInfo ci)
    {
        LightFramePipeline.upload();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void cal$captureFallbackMatrices(float tickDelta, long limitTime, PoseStack matrices, CallbackInfo ci)
    {
        Camera cam = Minecraft.getInstance().gameRenderer.getMainCamera();
        Matrix4f modelView = new Matrix4f()
            .rotateX((float) Math.toRadians(cam.getXRot()))
            .rotateY((float) Math.toRadians(cam.getYRot() + 180F));
        Matrix4f projection = this.getProjectionMatrix(this.getFov(cam, tickDelta, true));
        LightFramePipeline.captureFallback(modelView, projection);
    }

    @Inject(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(FJLcom/mojang/blaze3d/vertex/PoseStack;)V",
            shift = At.Shift.AFTER
        ),
        require = 1
    )
    private void cal$flushLightGuides(float tickDelta, long startTime, boolean tick, CallbackInfo ci)
    {
        LightFramePipeline.afterWorld();
    }
}
