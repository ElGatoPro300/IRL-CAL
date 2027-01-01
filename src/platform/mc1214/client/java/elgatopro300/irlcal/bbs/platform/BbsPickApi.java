package elgatopro300.irlcal.bbs.platform;

import elgatopro300.irlcal.graphics.Texture;

import mchorse.bbs_mod.client.BBSShaders;
import mchorse.bbs_mod.forms.CustomVertexConsumerProvider;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.graphics.Draw;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.utils.colors.Color;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.CoreShaders;

import org.joml.Matrix4f;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;

/** BBS-only picking and guide rendering helpers for Minecraft 1.21.4. */
public final class BbsPickApi
{
    private BbsPickApi()
    {}

    public static void colorShader()
    {
        RenderSystem.setShader(CoreShaders.POSITION_COLOR);
    }

    public static void textureShader()
    {
        RenderSystem.setShader(CoreShaders.POSITION_TEX_COLOR);
    }

    public static void pickerShader()
    {
        RenderSystem.setShader(BBSShaders.PICKER_MODELS_KEY);
    }

    public static void restoreShader(CompiledShaderProgram shader)
    {
        RenderSystem.setShader(shader);
    }

    public static void projection(Matrix4f matrix)
    {
        RenderSystem.setProjectionMatrix(matrix, ProjectionType.PERSPECTIVE);
    }

    public static final class ProjectionState implements AutoCloseable
    {
        private final Matrix4f matrix = new Matrix4f(RenderSystem.getProjectionMatrix());
        private final ProjectionType type = RenderSystem.getProjectionType();

        @Override
        public void close()
        {
            RenderSystem.setProjectionMatrix(this.matrix, this.type);
        }
    }

    public static Matrix4f projectionMatrix()
    {
        return RenderSystem.getProjectionMatrix();
    }

    public static void bindMain()
    {
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
    }

    public static void flushEntityBuffers()
    {
        Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
    }

    public static void drawColor(BufferBuilder builder, boolean stencil)
    {
        colorShader();
        BufferUploader.drawWithShader(builder.buildOrThrow());
    }

    public static void drawTextured(BufferBuilder builder, Texture texture)
    {
        texture.bind();
        textureShader();
        BufferUploader.drawWithShader(builder.buildOrThrow());
    }

    public static Matrix4f uiMatrix(UIContext context)
    {
        return context.batcher.getContext().pose().last().pose();
    }

    public static final class ColorState implements AutoCloseable
    {
        private final float[] color = RenderSystem.getShaderColor().clone();

        @Override
        public void close()
        {
            RenderSystem.setShaderColor(this.color[0], this.color[1], this.color[2], this.color[3]);
        }
    }

    public static void setShaderColor(float r, float g, float b, float a)
    {
        RenderSystem.setShaderColor(r, g, b, a);
    }

    public static void pickBox(FormRenderingContext context, Color color, Runnable configure)
    {
        CustomVertexConsumerProvider.hijackVertexFormat(layer ->
        {
            configure.run();
            pickerShader();
        });
        try
        {
            Draw.renderBox(context.stack, 0D, 0D, 0D, 0.5D, 0.5D, 0.5D, color.r, color.g, color.b);
        }
        finally
        {
            CustomVertexConsumerProvider.clearRunnables();
            RenderApi.enableDepthTest();
        }
    }
}
