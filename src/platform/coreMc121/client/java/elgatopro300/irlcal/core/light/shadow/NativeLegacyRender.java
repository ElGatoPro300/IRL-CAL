package elgatopro300.irlcal.core.light.shadow;

import net.minecraft.client.renderer.GameRenderer;

import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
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
        return Tesselator.getInstance().begin(mode, format);
    }

    static VertexBuffer upload(BufferBuilder buffer)
    {
        MeshData built = buffer.build();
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
        buffer.addVertex(x, y, z);
    }

    static void view(Matrix4f view, boolean push)
    {
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        if (push)
        {
            stack.pushMatrix();
        }
        stack.identity();
        stack.mul(view);
        RenderSystem.applyModelViewMatrix();
    }

    static void popView()
    {
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
    }
}
