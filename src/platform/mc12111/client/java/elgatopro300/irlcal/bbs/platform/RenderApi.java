package elgatopro300.irlcal.bbs.platform;

import elgatopro300.irlcal.bbs.client.diag.VlProfiler;
import elgatopro300.irlcal.graphics.MainColor;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.joml.Quaternionf;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;

import org.lwjgl.opengl.GL11;

/** Mapping-sensitive standalone-safe drawing operations for Minecraft 1.21.11. */
public final class RenderApi
{
    private RenderApi()
    {}

    public static Identifier identifier(String namespace, String path)
    {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }

    public static BufferBuilder begin(VertexFormat format)
    {
        return Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, format);
    }

    public static void colorVertex(BufferBuilder builder, Matrix4f matrix, float x, float y, float z, float r, float g, float b, float a)
    {
        builder.addVertex(matrix, x, y, z).setColor(r, g, b, a);
    }

    public static void textureVertex(BufferBuilder builder, Matrix4f matrix, float x, float y, float z, float u, float v, float r, float g, float b)
    {
        builder.addVertex(matrix, x, y, z).setUv(u, v).setColor(r, g, b, 1F);
    }

    public static void pushModelView()
    {
        RenderSystem.getModelViewStack().pushMatrix();
    }

    public static void popModelView()
    {
        RenderSystem.getModelViewStack().popMatrix();
    }

    public static void modelView(Matrix4f matrix)
    {
        RenderSystem.getModelViewStack().set(matrix);
    }

    public static int overlay(LivingEntity entity, float tickDelta)
    {
        return OverlayTexture.pack(0F, entity.hurtTime > 0 || entity.deathTime > 0);
    }

    public static void classicDepth()
    {
        GlStateManager._enableDepthTest();
        GlStateManager._depthFunc(GL11.GL_LEQUAL);
    }

    public static void enableBlend()
    {
        GlStateManager._enableBlend();
    }

    public static void disableBlend()
    {
        GlStateManager._disableBlend();
    }

    public static void defaultBlendFunc()
    {
        GlStateManager._blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    public static void enableDepthTest()
    {
        GlStateManager._enableDepthTest();
    }

    public static void disableDepthTest()
    {
        GlStateManager._disableDepthTest();
    }

    public static void enableCull()
    {
        GlStateManager._enableCull();
    }

    public static void disableCull()
    {
        GlStateManager._disableCull();
    }

    public static void depthMask(boolean value)
    {
        GlStateManager._depthMask(value);
    }

    public static Vec3 cameraPosition(Camera camera)
    {
        return camera.position();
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
        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();

        return target.getColorTexture() instanceof GlTexture texture ? new MainColor(texture.glId(), target.width, target.height) : null;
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
