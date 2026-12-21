package elgatopro300.irlcal.core.light.shadow;

import elgatopro300.irlcal.core.platform.GlStates;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureHandle;

final class NativeBlockAtlas
{
    private NativeBlockAtlas()
    {
    }

    static int glId()
    {
        try
        {
            Minecraft mc = Minecraft.getInstance();

            if (mc == null)
            {
                return 0;
            }

            TextureHandle handle = mc.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS);

            return handle == null ? 0 : GlStates.textureId(handle.textureView().texture());
        }
        catch (Throwable t)
        {
            return 0;
        }
    }
}
