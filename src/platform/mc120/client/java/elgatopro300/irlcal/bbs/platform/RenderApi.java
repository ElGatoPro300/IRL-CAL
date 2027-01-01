package elgatopro300.irlcal.bbs.platform;

import elgatopro300.irlcal.bbs.client.diag.VlProfiler;
import elgatopro300.irlcal.graphics.MainColor;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.joml.Quaternionf;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;

/** Mapping-sensitive standalone drawing and engine access for Minecraft 1.20.1 / 1.20.4. */
public final class RenderApi
{
    private RenderApi()
    {}

    public static ResourceLocation identifier(String namespace, String path)
    {
        return new ResourceLocation(namespace, path);
    }

    public static BufferBuilder begin(VertexFormat format)
    {
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.TRIANGLES, format);
        return builder;
    }

    public static void colorVertex(BufferBuilder builder, Matrix4f matrix, float x, float y, float z, float r, float g, float b, float a)
    {
        builder.vertex(matrix, x, y, z).color(r, g, b, a).endVertex();
    }

    public static void textureVertex(BufferBuilder builder, Matrix4f matrix, float x, float y, float z, float u, float v, float r, float g, float b)
    {
        builder.vertex(matrix, x, y, z).uv(u, v).color(r, g, b, 1F).endVertex();
    }

    public static void pushModelView()
    {
        RenderSystem.getModelViewStack().pushPose();
    }

    public static void popModelView()
    {
        RenderSystem.getModelViewStack().popPose();
    }

    public static void modelView(Matrix4f matrix)
    {
        RenderSystem.getModelViewStack().last().pose().set(matrix);
        RenderSystem.applyModelViewMatrix();
    }

    public static int overlay(LivingEntity entity, float tickDelta)
    {
        return LivingEntityRenderer.getOverlayCoords(entity, 0F);
    }

    public static void renderEntity(Entity entity, double x, double y, double z, float yaw, float tickDelta, PoseStack stack, MultiBufferSource.BufferSource buffers, int light)
    {
        Minecraft.getInstance().getEntityRenderDispatcher().render(entity, x, y, z, yaw, tickDelta, stack, buffers, light);
    }

    public static void enableBlend()
    {
        RenderSystem.enableBlend();
    }

    public static void disableBlend()
    {
        RenderSystem.disableBlend();
    }

    public static void defaultBlendFunc()
    {
        RenderSystem.defaultBlendFunc();
    }

    public static void enableDepthTest()
    {
        RenderSystem.enableDepthTest();
    }

    public static void disableDepthTest()
    {
        RenderSystem.disableDepthTest();
    }

    public static void enableCull()
    {
        RenderSystem.enableCull();
    }

    public static void disableCull()
    {
        RenderSystem.disableCull();
    }

    public static void depthMask(boolean value)
    {
        RenderSystem.depthMask(value);
    }

    public static Vec3 cameraPosition(Camera camera)
    {
        return camera.getPosition();
    }

    public static Quaternionf cameraRotation(Camera camera)
    {
        return new Quaternionf(camera.rotation());
    }

    public static Camera camera()
    {
        return Minecraft.getInstance().gameRenderer.getMainCamera();
    }

    /** Where raw OpenGL overlays must draw after the world, or null to use the bound framebuffer. */
    public static MainColor mainColor()
    {
        return null;
    }

    public static Screen screen()
    {
        return Minecraft.getInstance().screen;
    }

    public static Matrix4f modelViewMatrix()
    {
        return new Matrix4f(RenderSystem.getModelViewMatrix());
    }

    public static void flushEntityBuffers()
    {
        Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
    }

    public static void rotateYaw(PoseStack stack, float yaw)
    {
        stack.mulPose(Axis.YP.rotationDegrees(yaw));
    }

    public static int fullLight()
    {
        return LightTexture.pack(15, 15);
    }

    public static void registerProfilerHud()
    {
        HudRenderCallback.EVENT.register((context, delta) ->
            VlProfiler.renderHud((message, x, y, color) ->
                context.drawString(Minecraft.getInstance().font, message, x, y, color, true)));
    }

    public static void chat(String message)
    {
        Minecraft.getInstance().gui.getChat().addMessage(Component.literal(message));
    }
}
