package elgatopro300.irlcal.platform;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.joml.Matrix4f;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Minecraft 1.20.1 / 1.20.4 client UI, texture, input, and lifecycle adapter for CAL.
 */
public final class CalPlatform
{
    private CalPlatform()
    {}

    public static KeyMapping registerKeyBinding(String translationKey, int glfwKey, String legacyCategory, String modernCatPath)
    {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(translationKey, InputConstants.Type.KEYSYM, glfwKey, legacyCategory));
    }

    public static boolean isOpaqueFullCube(BlockState state, ClientLevel world, BlockPos pos)
    {
        return state.isSolidRender(world, pos);
    }

    public static List<Block> dyedCandles()
    {
        return List.of(
            Blocks.WHITE_CANDLE, Blocks.ORANGE_CANDLE, Blocks.MAGENTA_CANDLE, Blocks.LIGHT_BLUE_CANDLE,
            Blocks.YELLOW_CANDLE, Blocks.LIME_CANDLE, Blocks.PINK_CANDLE, Blocks.GRAY_CANDLE,
            Blocks.LIGHT_GRAY_CANDLE, Blocks.CYAN_CANDLE, Blocks.PURPLE_CANDLE, Blocks.BLUE_CANDLE,
            Blocks.BROWN_CANDLE, Blocks.GREEN_CANDLE, Blocks.RED_CANDLE, Blocks.BLACK_CANDLE
        );
    }

    public static int redstonePower(BlockState state)
    {
        return state.is(Blocks.REDSTONE_WIRE) ? state.getValue(RedStoneWireBlock.POWER) : -1;
    }

    public static String localizedKeyName(int key)
    {
        try
        {
            String name = InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
            if (name != null && !name.isEmpty() && !name.contains("key.keyboard"))
            {
                return name;
            }
        }
        catch (Throwable ignored)
        {}
        try
        {
            String glfwName = GLFW.glfwGetKeyName(key, 0);
            if (glfwName != null && !glfwName.isEmpty())
            {
                return glfwName.toUpperCase();
            }
        }
        catch (Throwable ignored)
        {}
        return null;
    }

    public static float lastFrameDuration()
    {
        return Minecraft.getInstance().getDeltaFrameTime();
    }

    public static boolean hasControlDown()
    {
        return Screen.hasControlDown();
    }

    public static boolean hasShiftDown()
    {
        return Screen.hasShiftDown();
    }

    public static int scaledWidth()
    {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    public static int scaledHeight()
    {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }

    public static double scaleFactor()
    {
        return Minecraft.getInstance().getWindow().getGuiScale();
    }

    public static long windowHandle()
    {
        return Minecraft.getInstance().getWindow().getWindow();
    }

    public static double mouseY()
    {
        return Minecraft.getInstance().mouseHandler.ypos();
    }

    public static void setCursorPos(double x, double y)
    {
        GLFW.glfwSetCursorPos(windowHandle(), x, y);
    }

    public static int textWidth(String s)
    {
        return Minecraft.getInstance().font.width(s);
    }

    public static int fontHeight()
    {
        return Minecraft.getInstance().font.lineHeight;
    }

    public static void openFile(File file)
    {
        Util.getPlatform().openFile(file);
    }

    public static void setScreen(Screen screen)
    {
        Minecraft.getInstance().setScreen(screen);
    }

    public static void closeCurrentScreen()
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null)
        {
            mc.screen.onClose();
        }
    }

    public static void clearScreen()
    {
        Minecraft.getInstance().setScreen(null);
    }

    public static void applyGuiScale(int scale)
    {
        Minecraft mc = Minecraft.getInstance();
        mc.options.guiScale().set(scale);
        mc.resizeDisplay();
    }

    public static void actionBarTranslatable(String key, Object... args)
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null)
        {
            mc.player.displayClientMessage(Component.translatable(key, args), true);
        }
    }

    /** Creates an engine-backed UI/billboard texture: [handle, glId, width, height, key]. */
    public static Object[] createTexture(InputStream png, boolean nearest)
    {
        RenderSystem.assertOnRenderThread();
        try
        {
            return registerTexture(NativeImage.read(png));
        }
        catch (IOException e)
        {
            throw new RuntimeException("Failed to read texture stream", e);
        }
    }

    /** Same as {@link #createTexture} for an empty texture, which something is copied into later. */
    public static Object[] createBlankTexture(int width, int height)
    {
        RenderSystem.assertOnRenderThread();

        return registerTexture(new NativeImage(width, height, true));
    }

    private static Object[] registerTexture(NativeImage image)
    {
        int w = image.getWidth();
        int h = image.getHeight();
        DynamicTexture tex = new DynamicTexture(image);
        int id = tex.getId();

        return new Object[] { tex, id, w, h, null };
    }

    public static void bindTextureId(int id, boolean nearest)
    {
        RenderSystem.setShaderTexture(0, id);
        int filter = nearest ? GL11.GL_NEAREST : GL11.GL_LINEAR;
        RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
        RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
        RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
    }

    public static void deleteTexture(Object handle, Object key)
    {
        RenderSystem.assertOnRenderThread();
        if (handle instanceof DynamicTexture tex)
        {
            tex.close();
        }
    }

    public static void box(Object ctxObj, float x, float y, float w, float h, int color1, int color2, int color3, int color4)
    {
        GuiGraphics ctx = (GuiGraphics) ctxObj;
        Matrix4f matrix4f = ctx.pose().last().pose();
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        builder.vertex(matrix4f, x, y, 0).color(color1).endVertex();
        builder.vertex(matrix4f, x, y + h, 0).color(color3).endVertex();
        builder.vertex(matrix4f, x + w, y + h, 0).color(color4).endVertex();
        builder.vertex(matrix4f, x + w, y, 0).color(color2).endVertex();

        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(builder.end());
    }

    /** Draws quads of one color together, each one of 4 points (x, y) in the order of {@link #box}. */
    public static void quads(Object ctxObj, float[] points, int color)
    {
        GuiGraphics ctx = (GuiGraphics) ctxObj;
        Matrix4f matrix4f = ctx.pose().last().pose();
        BufferBuilder builder = Tesselator.getInstance().getBuilder();

        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        for (int i = 0; i < points.length; i += 2)
        {
            builder.vertex(matrix4f, points[i], points[i + 1], 0).color(color).endVertex();
        }

        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(builder.end());
    }

    public static void texturedRect(Object ctxObj, Object texHandle, Object texKey, int glId, int texWidth, int texHeight, boolean nearest, int texX, int texY, int texW, int texH, float x, float y, int color)
    {
        GuiGraphics ctx = (GuiGraphics) ctxObj;
        bindTextureId(glId, nearest);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        Matrix4f matrix = ctx.pose().last().pose();
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);

        float u1 = texX / (float) texWidth;
        float v1 = texY / (float) texHeight;
        float u2 = (texX + texW) / (float) texWidth;
        float v2 = (texY + texH) / (float) texHeight;
        float x2 = x + texW;
        float y2 = y + texH;

        builder.vertex(matrix, x, y2, 0).uv(u1, v2).color(color).endVertex();
        builder.vertex(matrix, x2, y2, 0).uv(u2, v2).color(color).endVertex();
        builder.vertex(matrix, x2, y, 0).uv(u2, v1).color(color).endVertex();
        builder.vertex(matrix, x, y2, 0).uv(u1, v2).color(color).endVertex();
        builder.vertex(matrix, x2, y, 0).uv(u2, v1).color(color).endVertex();
        builder.vertex(matrix, x, y, 0).uv(u1, v1).color(color).endVertex();

        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        BufferUploader.drawWithShader(builder.end());
    }

    public static void text(Object ctxObj, String s, float x, float y, int color, boolean shadow)
    {
        GuiGraphics ctx = (GuiGraphics) ctxObj;
        ctx.drawString(Minecraft.getInstance().font, s, (int) x, (int) y, color, shadow);
    }

    public static void clip(Object ctxObj, int x, int y, int w, int h)
    {
        ((GuiGraphics) ctxObj).enableScissor(x, y, x + w, y + h);
    }

    public static void unclip(Object ctxObj)
    {
        ((GuiGraphics) ctxObj).disableScissor();
    }

    public static void pushScaleCentered(Object ctxObj, float cx, float cy, float scale)
    {
        GuiGraphics ctx = (GuiGraphics) ctxObj;
        ctx.pose().pushPose();
        ctx.pose().translate(cx, cy, 0F);
        ctx.pose().scale(scale, scale, 1F);
        ctx.pose().translate(-cx, -cy, 0F);
    }

    public static void popTransform(Object ctxObj)
    {
        ((GuiGraphics) ctxObj).pose().popPose();
    }

    public static EditorSessionBackup enterEditorSession(int configuredGuiScale)
    {
        Minecraft mc = Minecraft.getInstance();
        EditorSessionBackup backup = new EditorSessionBackup();

        if (mc.player != null)
        {
            backup.noClip = mc.player.noPhysics;
            backup.x = mc.player.getX();
            backup.y = mc.player.getY();
            backup.z = mc.player.getZ();
            backup.yaw = mc.player.getYRot();
            backup.pitch = mc.player.getXRot();
        }

        backup.perspective = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        backup.hudHidden = mc.options.hideGui;
        mc.options.hideGui = true;
        backup.guiScale = mc.options.guiScale().get();

        if (backup.guiScale != configuredGuiScale)
        {
            mc.options.guiScale().set(configuredGuiScale);
            mc.resizeDisplay();
        }
        return backup;
    }

    public static int leaveEditorSession(EditorSessionBackup backup)
    {
        Minecraft mc = Minecraft.getInstance();

        if (mc.player != null)
        {
            mc.player.noPhysics = backup.noClip;
            mc.player.setYRot(backup.yaw);
            mc.player.setXRot(backup.pitch);
            mc.player.yHeadRot = backup.yaw;
            mc.player.yBodyRot = backup.yaw;
            mc.player.setPos(backup.x, backup.y, backup.z);
            mc.player.setDeltaMovement(0D, 0D, 0D);
        }

        mc.options.hideGui = backup.hudHidden;

        if (backup.perspective != null)
        {
            mc.options.setCameraType((CameraType) backup.perspective);
        }

        int currentGuiScale = mc.options.guiScale().get();

        if (currentGuiScale != backup.guiScale)
        {
            mc.options.guiScale().set(backup.guiScale);
            mc.resizeDisplay();
        }
        return currentGuiScale;
    }

    public static final class EditorSessionBackup
    {
        boolean noClip;
        boolean hudHidden;
        int guiScale;
        Object perspective;
        double x;
        double y;
        double z;
        float yaw;
        float pitch;
    }
}
