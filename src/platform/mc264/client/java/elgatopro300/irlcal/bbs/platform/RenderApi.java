package elgatopro300.irlcal.bbs.platform;

import elgatopro300.irlcal.bbs.client.diag.VlProfiler;
import elgatopro300.irlcal.core.platform.GlStates;
import elgatopro300.irlcal.graphics.MainColor;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.joml.Quaternionf;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.backend.opengl.GlStateManager;

import org.lwjgl.opengl.GL11;

/** Mapping-sensitive standalone-safe drawing operations for Minecraft 26.4. On a non-OpenGL backend the GL state calls are no-ops. */
public final class RenderApi
{
    private static final ByteBufferBuilder BUFFER = new ByteBufferBuilder(65536);

    private RenderApi()
    {}

    public static Identifier identifier(String namespace, String path)
    {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }

    public static BufferBuilder begin(VertexFormat format)
    {
        BUFFER.clear();
        return new BufferBuilder(BUFFER, PrimitiveTopology.TRIANGLES, format);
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

    public static void classicDepth()
    {
        GlStateManager state = GlStates.current();

        if (state != null)
        {
            state._enableDepthTest();
            state._depthFunc(GL11.GL_LEQUAL);
        }
    }

    public static void enableBlend()
    {
        GlStateManager state = GlStates.current();

        if (state != null)
        {
            state._enableBlend(0);
        }
    }

    public static void disableBlend()
    {
        GlStateManager state = GlStates.current();

        if (state != null)
        {
            state._disableBlend(0);
        }
    }

    public static void defaultBlendFunc()
    {
        GlStateManager state = GlStates.current();

        if (state != null)
        {
            state._blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        }
    }

    public static void enableDepthTest()
    {
        GlStateManager state = GlStates.current();

        if (state != null)
        {
            state._enableDepthTest();
        }
    }

    public static void disableDepthTest()
    {
        GlStateManager state = GlStates.current();

        if (state != null)
        {
            state._disableDepthTest();
        }
    }

    public static void enableCull()
    {
        GlStateManager state = GlStates.current();

        if (state != null)
        {
            state._enableCull();
        }
    }

    public static void disableCull()
    {
        GlStateManager state = GlStates.current();

        if (state != null)
        {
            state._disableCull();
        }
    }

    public static void depthMask(boolean value)
    {
        GlStateManager state = GlStates.current();

        if (state != null)
        {
            state._depthMask(value);
        }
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
        return Minecraft.getInstance().gameRenderer.mainCamera();
    }

    /** Where raw OpenGL overlays must draw after the world, or null to use the bound framebuffer. */
    public static MainColor mainColor()
    {
        RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        int texture = GlStates.textureId(target.getColorTexture());

        return texture == 0 ? null : new MainColor(texture, target.width, target.height);
    }

    public static Screen screen()
    {
        return Minecraft.getInstance().gui.screen();
    }

    public static Matrix4f modelViewMatrix()
    {
        return new Matrix4f(RenderSystem.getModelViewMatrixCopy());
    }

    public static void rotateYaw(PoseStack stack, float yaw)
    {
        stack.rotate(Axis.YP.rotationDegrees(yaw));
    }

    public static int fullLight()
    {
        return 0x00F000F0;
    }

    public static void registerProfilerHud()
    {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("irlite", "vl_profiler"), graphics ->
            VlProfiler.renderHud((message, x, y, color) ->
                graphics.text(Minecraft.getInstance().font, message, x, y, color, true)));
    }

    public static void chat(String message)
    {
        Minecraft.getInstance().gui.chatListener().handleSystemMessage(Component.literal(message), false);
    }
}
