package elgatopro300.irlcal.core.light.shadow;

import net.minecraft.client.renderer.GameRenderer;

import org.joml.Matrix4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;

/** Native buffer and matrix boundary for the immediate shadow backend. */
final class NativeLegacyRender
{
    private NativeLegacyRender()
    {
    }

    record Projection(Matrix4f matrix, VertexSorting type)
    {
    }

    static Projection saveProjection()
    {
        return new Projection(RenderSystem.getProjectionMatrix(), RenderSystem.getVertexSorting());
    }

    static void restoreProjection(Projection projection)
    {
        RenderSystem.setProjectionMatrix(projection.matrix(), projection.type());
    }

    static void projection(Matrix4f projection)
    {
        RenderSystem.setProjectionMatrix(projection, VertexSorting.DISTANCE_TO_ORIGIN);
    }

    static void positionShader()
    {
        RenderSystem.setShader(GameRenderer::getPositionShader);
    }

    static BufferBuilder begin(VertexFormat.Mode mode, VertexFormat format)
    {
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(mode, format);
        return buffer;
    }

    static VertexBuffer upload(BufferBuilder buffer)
    {
        BufferBuilder.RenderedBuffer built = buffer.endOrDiscardIfEmpty();
        if (built == null)
        {
            return null;
        }
        VertexBuffer result = new VertexBuffer(VertexBuffer.Usage.STATIC);
        result.bind();
        result.upload(built);
        VertexBuffer.unbind();
        return result;
    }

    static void vertex(BufferBuilder buffer, float x, float y, float z)
    {
        buffer.vertex(x, y, z).endVertex();
    }

    static void view(Matrix4f view, boolean push)
    {
        PoseStack stack = RenderSystem.getModelViewStack();
        if (push)
        {
            stack.pushPose();
        }
        stack.setIdentity();
        stack.mulPoseMatrix(view);
        RenderSystem.applyModelViewMatrix();
    }

    static void popView()
    {
        RenderSystem.getModelViewStack().popPose();
        RenderSystem.applyModelViewMatrix();
    }
}
