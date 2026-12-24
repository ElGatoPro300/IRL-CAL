package elgatopro300.irlcal.bbs.platform;

import elgatopro300.irlcal.core.gpu.NativeLightBackend;
import elgatopro300.irlcal.core.platform.CalRenderBackend;
import elgatopro300.irlcal.core.platform.pearl.CasterTarget;
import elgatopro300.irlcal.core.platform.pearl.PearlShadows;
import elgatopro300.irlcal.graphics.Texture;

import mchorse.bbs_mod.client.BBSRendering;
import mchorse.bbs_mod.forms.CustomVertexConsumerProvider;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.graphics.DepthConvention;
import mchorse.bbs_mod.graphics.Draw;
import mchorse.bbs_mod.graphics.Framebuffer;
import mchorse.bbs_mod.graphics.GlState;
import mchorse.bbs_mod.graphics.ImmediateDraw;
import mchorse.bbs_mod.graphics.OffscreenTarget;
import mchorse.bbs_mod.graphics.RenderPipelineUtils;
import mchorse.bbs_mod.graphics.ShaderDrawScope;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.utils.colors.Color;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

import org.joml.Matrix3x2f;
import org.joml.Matrix4f;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;

/** BBS-only picking and guide rendering helpers for Minecraft 26.4. */
public final class BbsPickApi
{
    private BbsPickApi()
    {}

    public static void projection(Matrix4f matrix)
    {
        BBSRendering.setProjectionMatrix(matrix, ProjectionType.PERSPECTIVE);
    }

    /**
     * Points CML's draws at the shadow tile that is open. Vulkan gives them a target
     * of their own, with Minecraft's reversed depth, that is merged into the tile later.
     */
    public static void beginCasters(Matrix4f projection)
    {
        CasterTarget target = casterTarget();

        if (target == null)
        {
            projection(projection);
            RenderApi.classicDepth();

            return;
        }

        Framebuffer.unbindCurrent();
        GlState._disableScissorTest();
        GlState.setDepthTestOverride(null);
        GlState.setDepthFuncOverride(null);
        OffscreenTarget.push(new OffscreenTarget(target.color().texture(), target.color(), target.depth().texture(), target.depth()));
        projection(DepthConvention.fromClassic(projection));
    }

    public static void endCasters()
    {
        if (casterTarget() != null)
        {
            OffscreenTarget.pop();
        }
    }

    private static CasterTarget casterTarget()
    {
        NativeLightBackend backend = CalRenderBackend.nativeBackend();

        return backend != null && backend.shadows() instanceof PearlShadows shadows ? shadows.casters() : null;
    }

    public static final class ProjectionState implements AutoCloseable
    {
        private final GpuBufferSlice slice = RenderSystem.getProjectionMatrixBuffer();
        private final ProjectionType type = RenderSystem.getProjectionType();

        @Override
        public void close()
        {
            RenderSystem.setProjectionMatrix(this.slice, this.type);
        }
    }

    public static Matrix4f projectionMatrix()
    {
        return BBSRendering.getProjectionMatrix();
    }

    public static void bindMain()
    {
        Framebuffer.bindMinecraft(Minecraft.getInstance().gameRenderer.mainRenderTarget());
    }

    public static void flushEntityBuffers()
    {
        FormUtilsClient.getProvider().endBatch();
    }

    public static void drawColor(BufferBuilder builder, boolean stencil)
    {
        ImmediateDraw.draw(builder.buildOrThrow(), RenderPipelineUtils.pipeline(stencil ? Draw.getPositionColorNoDepthLayer() : Draw.getPositionColorLayer()));
    }

    public static void drawTextured(BufferBuilder builder, Texture texture)
    {
        /* CML samples the handle bound in its own scope here, not the texture bound in OpenGL */
        ShaderDrawScope.setShaderTexture(0, (Identifier) texture.key);
        ImmediateDraw.draw(builder.buildOrThrow(), GuiPipeline.TEXTURED.pipeline());
    }

    public static Matrix4f uiMatrix(UIContext context)
    {
        Matrix3x2f m = context.batcher.getContext().pose();

        return new Matrix4f(
            m.m00, m.m01, 0F, 0F,
            m.m10, m.m11, 0F, 0F,
            0F, 0F, 1F, 0F,
            m.m20, m.m21, 0F, 1F
        );
    }

    public static final class ColorState implements AutoCloseable
    {
        private final float[] color = ShaderDrawScope.getColorArray();

        @Override
        public void close()
        {
            ShaderDrawScope.setColor(this.color[0], this.color[1], this.color[2], this.color[3]);
        }
    }

    public static void setShaderColor(float r, float g, float b, float a)
    {
        ShaderDrawScope.setColor(r, g, b, a);
    }

    public static void pickBox(FormRenderingContext context, Color color, Runnable configure)
    {
        CustomVertexConsumerProvider.hijackVertexFormat(layer -> configure.run());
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
