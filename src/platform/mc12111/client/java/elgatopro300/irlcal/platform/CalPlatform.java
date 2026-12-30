package elgatopro300.irlcal.platform;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RedstoneWireBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.texture.GlTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;

import org.joml.Matrix3x2f;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Minecraft 1.21.11 client UI, texture, input, and lifecycle adapter for CAL.
 */
public final class CalPlatform
{
    private static final AtomicInteger TEXTURE_SEQ = new AtomicInteger();
    private static final Map<String, KeyBinding.Category> CATEGORIES = new HashMap<>();

    private CalPlatform()
    {}

    public static KeyBinding registerKeyBinding(String translationKey, int glfwKey, String legacyCategory, String modernCatPath)
    {
        KeyBinding.Category category = CATEGORIES.computeIfAbsent(modernCatPath, path ->
            KeyBinding.Category.create(Identifier.of("cal", path)));
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(translationKey, InputUtil.Type.KEYSYM, glfwKey, category));
    }

    public static boolean isOpaqueFullCube(BlockState state, ClientWorld world, BlockPos pos)
    {
        return state.isOpaqueFullCube();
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
        return state.isOf(Blocks.REDSTONE_WIRE) ? state.get(RedstoneWireBlock.POWER) : -1;
    }

    public static String localizedKeyName(int key)
    {
        try
        {
            String name = InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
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
        return MinecraftClient.getInstance().getRenderTickCounter().getDynamicDeltaTicks();
    }

    public static boolean hasControlDown()
    {
        return MinecraftClient.getInstance().isCtrlPressed();
    }

    public static boolean hasShiftDown()
    {
        return MinecraftClient.getInstance().isShiftPressed();
    }

    public static int scaledWidth()
    {
        return MinecraftClient.getInstance().getWindow().getScaledWidth();
    }

    public static int scaledHeight()
    {
        return MinecraftClient.getInstance().getWindow().getScaledHeight();
    }

    public static double scaleFactor()
    {
        return MinecraftClient.getInstance().getWindow().getScaleFactor();
    }

    public static long windowHandle()
    {
        return MinecraftClient.getInstance().getWindow().getHandle();
    }

    public static double mouseY()
    {
        return MinecraftClient.getInstance().mouse.getY();
    }

    public static void setCursorPos(double x, double y)
    {
        GLFW.glfwSetCursorPos(windowHandle(), x, y);
    }

    public static int textWidth(String s)
    {
        return MinecraftClient.getInstance().textRenderer.getWidth(s);
    }

    public static int fontHeight()
    {
        return MinecraftClient.getInstance().textRenderer.fontHeight;
    }

    public static void openFile(File file)
    {
        Util.getOperatingSystem().open(file);
    }

    public static void setScreen(Screen screen)
    {
        MinecraftClient.getInstance().setScreen(screen);
    }

    public static void closeCurrentScreen()
    {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.currentScreen != null)
        {
            mc.currentScreen.close();
        }
    }

    public static void clearScreen()
    {
        MinecraftClient.getInstance().setScreen(null);
    }

    public static void applyGuiScale(int scale)
    {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.options.getGuiScale().setValue(scale);
        mc.onResolutionChanged();
    }

    public static void actionBarTranslatable(String key, Object... args)
    {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null)
        {
            mc.player.sendMessage(Text.translatable(key, args), true);
        }
    }

    /** Creates an engine-backed UI/billboard texture: [handle, glId, width, height, key]. */
    public static Object[] createTexture(InputStream png, boolean nearest)
    {
        RenderSystem.assertOnRenderThread();
        try
        {
            NativeImage image = NativeImage.read(png);

            return registerTexture(new NativeImageBackedTexture(() -> "cal_dynamic", image), image.getWidth(), image.getHeight());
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

        return registerTexture(new SmoothTexture(new NativeImage(width, height, true)), width, height);
    }

    private static Object[] registerTexture(NativeImageBackedTexture tex, int w, int h)
    {
        Identifier id = Identifier.of("cal", "dyn_" + TEXTURE_SEQ.incrementAndGet());
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, tex);
        int glId = ((GlTexture) tex.getGlTexture()).getGlId();

        return new Object[] { tex, glId, w, h, id };
    }

    public static void bindTextureId(int id, boolean nearest)
    {
        GlStateManager._activeTexture(GL13.GL_TEXTURE0);
        /* Through the game: it skips rebinding what it believes is bound, and would upload glyphs into this texture */
        GlStateManager._bindTexture(id);
        int filter = nearest ? GL11.GL_NEAREST : GL11.GL_LINEAR;
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
    }

    public static void deleteTexture(Object handle, Object key)
    {
        RenderSystem.assertOnRenderThread();
        if (key instanceof Identifier id)
        {
            MinecraftClient.getInstance().getTextureManager().destroyTexture(id);
        }
        else if (handle instanceof NativeImageBackedTexture tex)
        {
            tex.close();
        }
    }

    public static void box(Object ctxObj, float x, float y, float w, float h, int color1, int color2, int color3, int color4)
    {
        DrawContext ctx = (DrawContext) ctxObj;
        int x1 = Math.round(x);
        int y1 = Math.round(y);
        int x2 = Math.round(x + w);
        int y2 = Math.round(y + h);
        if (x2 <= x1 || y2 <= y1)
        {
            return;
        }
        if (color1 == color2 && color2 == color3 && color3 == color4)
        {
            ctx.fill(x1, y1, x2, y2, color1);
            return;
        }
        if (color1 == color2 && color3 == color4)
        {
            ctx.fillGradient(x1, y1, x2, y2, color1, color3);
            return;
        }
        GuiElements elements = (GuiElements) ctx;
        elements.irlite$addElement(new GradientQuad(new Matrix3x2f(ctx.getMatrices()), elements.irlite$clipArea(), x1, y1, x2, y2, color1, color2, color3, color4)
        {
            @Override
            public RenderPipeline pipeline()
            {
                return RenderPipelines.GUI;
            }
        });
    }

    /** Draws quads of one color together, each one of 4 points (x, y) in the order of {@link #box}. */
    public static void quads(Object ctxObj, float[] points, int color)
    {
        DrawContext ctx = (DrawContext) ctxObj;
        GuiElements elements = (GuiElements) ctx;

        elements.irlite$addElement(new QuadMesh(new Matrix3x2f(ctx.getMatrices()), elements.irlite$clipArea(), points, color)
        {
            @Override
            public RenderPipeline pipeline()
            {
                return RenderPipelines.GUI;
            }
        });
    }

    public static void texturedRect(Object ctxObj, Object texHandle, Object texKey, int glId, int texWidth, int texHeight, boolean nearest, int texX, int texY, int texW, int texH, float x, float y, int color)
    {
        if (!(texKey instanceof Identifier id))
        {
            return;
        }
        bindTextureId(glId, nearest);
        DrawContext ctx = (DrawContext) ctxObj;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, id, Math.round(x), Math.round(y), (float) texX, (float) texY, texW, texH, texWidth, texHeight, color);
    }

    public static void text(Object ctxObj, String s, float x, float y, int color, boolean shadow)
    {
        DrawContext ctx = (DrawContext) ctxObj;
        ctx.drawText(MinecraftClient.getInstance().textRenderer, s, (int) x, (int) y, color, shadow);
    }

    public static void clip(Object ctxObj, int x, int y, int w, int h)
    {
        ((DrawContext) ctxObj).enableScissor(x, y, x + w, y + h);
    }

    public static void unclip(Object ctxObj)
    {
        ((DrawContext) ctxObj).disableScissor();
    }

    public static void pushScaleCentered(Object ctxObj, float cx, float cy, float scale)
    {
        DrawContext ctx = (DrawContext) ctxObj;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(cx, cy);
        ctx.getMatrices().scale(scale, scale);
        ctx.getMatrices().translate(-cx, -cy);
    }

    public static void popTransform(Object ctxObj)
    {
        ((DrawContext) ctxObj).getMatrices().popMatrix();
    }

    /** Captures and restores editor camera/player/HUD options cleanly across MC versions. */
    public static EditorSessionBackup enterEditorSession(int configuredGuiScale)
    {
        MinecraftClient mc = MinecraftClient.getInstance();
        EditorSessionBackup backup = new EditorSessionBackup();

        if (mc.player != null)
        {
            backup.noClip = mc.player.noClip;
            backup.x = mc.player.getX();
            backup.y = mc.player.getY();
            backup.z = mc.player.getZ();
            backup.yaw = mc.player.getYaw();
            backup.pitch = mc.player.getPitch();
        }

        backup.perspective = mc.options.getPerspective();
        mc.options.setPerspective(Perspective.FIRST_PERSON);
        backup.hudHidden = mc.options.hudHidden;
        mc.options.hudHidden = true;
        backup.guiScale = mc.options.getGuiScale().getValue();

        if (backup.guiScale != configuredGuiScale)
        {
            mc.options.getGuiScale().setValue(configuredGuiScale);
            mc.onResolutionChanged();
        }
        return backup;
    }

    public static int leaveEditorSession(EditorSessionBackup backup)
    {
        MinecraftClient mc = MinecraftClient.getInstance();

        if (mc.player != null)
        {
            mc.player.noClip = backup.noClip;
            mc.player.setYaw(backup.yaw);
            mc.player.setPitch(backup.pitch);
            mc.player.headYaw = backup.yaw;
            mc.player.bodyYaw = backup.yaw;
            mc.player.setPosition(backup.x, backup.y, backup.z);
            mc.player.setVelocity(0D, 0D, 0D);
        }

        mc.options.hudHidden = backup.hudHidden;

        if (backup.perspective != null)
        {
            mc.options.setPerspective((Perspective) backup.perspective);
        }

        int currentGuiScale = mc.options.getGuiScale().getValue();

        if (currentGuiScale != backup.guiScale)
        {
            mc.options.getGuiScale().setValue(backup.guiScale);
            mc.onResolutionChanged();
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

    /** Smooths what is drawn at another size, such as the world inside the editor. */
    private static final class SmoothTexture extends NativeImageBackedTexture
    {
        private SmoothTexture(NativeImage image)
        {
            super(() -> "cal_view", image);

            this.sampler = RenderSystem.getSamplerCache().get(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
        }
    }
}
