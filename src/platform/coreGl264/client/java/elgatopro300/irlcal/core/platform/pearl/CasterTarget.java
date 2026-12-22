package elgatopro300.irlcal.core.platform.pearl;

import net.minecraft.client.Minecraft;

import org.joml.Vector4f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

/**
 * Color and depth images of one tile size, for models that other mods draw with
 * their own pipelines. Those need a color image and Minecraft's reversed depth,
 * so they cannot go straight into the atlas: only the depth is copied there.
 */
public final class CasterTarget
{
    private static final int USAGE = GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_COPY_SRC | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT;

    private final GpuTextureView color;
    private final GpuTextureView depth;

    CasterTarget(int size)
    {
        GpuFormat depthFormat = Minecraft.getInstance().gameRenderer.mainRenderTarget().getDepthTexture().getFormat();

        this.color = create("caster color", GpuFormat.RGBA8_UNORM, size);
        this.depth = create("caster depth", depthFormat, size);
    }

    private static GpuTextureView create(String label, GpuFormat format, int size)
    {
        return RenderSystem.getDevice().createTextureView(RenderSystem.getDevice().createTexture("IRL CAL " + label, USAGE, format, size, size, 1, 1));
    }

    public GpuTextureView color()
    {
        return this.color;
    }

    public GpuTextureView depth()
    {
        return this.depth;
    }

    void clear()
    {
        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(this.color.texture(), new Vector4f(0F), this.depth.texture(), 0D);
    }

    void close()
    {
        this.color.close();
        this.color.texture().close();
        this.depth.close();
        this.depth.texture().close();
    }
}
