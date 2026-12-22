package elgatopro300.irlcal.bbs.client.light;

import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.graphics.texture.Texture;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.utils.resources.Pixels;

import java.util.HashMap;
import java.util.Map;

/** Whether a texture has pixels between invisible and opaque. The answer is kept until the texture is loaded again. */
final class TextureOpacity
{
    /* Below this CML discards the pixel, and above it a stray edge pixel is as good as opaque */
    private static final float MIN_ALPHA = 0.1F;
    private static final float MAX_ALPHA = 0.98F;
    private static final int MAX_ENTRIES = 512;
    private static final Map<Link, Entry> CACHE = new HashMap<>();

    private TextureOpacity()
    {}

    static boolean isTranslucent(Link link)
    {
        /* Only what is already on screen: a shadow must not make a texture load */
        Texture texture = link == null ? null : BBSModClient.getTextures().textures.get(link);

        if (texture == null)
        {
            return false;
        }

        Entry entry = CACHE.get(link);

        if (entry == null || entry.texture != texture)
        {
            if (CACHE.size() >= MAX_ENTRIES)
            {
                CACHE.clear();
            }

            entry = new Entry(texture, read(link));
            CACHE.put(link, entry);
        }

        return entry.translucent;
    }

    private static boolean read(Link link)
    {
        Pixels pixels = null;

        try
        {
            pixels = BBSModClient.getTextures().getPixels(link);

            if (pixels == null || pixels.bits < 4)
            {
                return false;
            }

            for (int i = 0, count = pixels.getCount(); i < count; i++)
            {
                float alpha = pixels.getColor(i).a;

                if (alpha >= MIN_ALPHA && alpha <= MAX_ALPHA)
                {
                    return true;
                }
            }

            return false;
        }
        catch (Exception unreadable)
        {
            return false;
        }
        finally
        {
            if (pixels != null)
            {
                pixels.delete();
            }
        }
    }

    private record Entry(Texture texture, boolean translucent)
    {}
}
