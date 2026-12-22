package elgatopro300.irlcal.bbs.client.light;

import elgatopro300.irlcal.bbs.mixin.client.bbs.ModelBlockLookAccess;

import mchorse.bbs_mod.blocks.entities.ModelBlockEntity;
import mchorse.bbs_mod.blocks.entities.ModelProperties;
import mchorse.bbs_mod.client.renderer.ModelBlockEntityRenderer;
import mchorse.bbs_mod.utils.pose.Transform;

import net.minecraft.client.MinecraftClient;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * The transform a model block is drawn with. One that looks at the camera is turned by the host while it is drawn, so its
 * lights and its shadow, which are placed before that, have to ask for the same turn or they stay where the block was put.
 */
public final class ModelBlockPlacement
{
    /** The host method reads nothing of its renderer; the host itself calls it on one without a context. */
    private static final ModelBlockEntityRenderer RENDERER = new ModelBlockEntityRenderer(null);
    /** The turned transforms of this frame: every light that casts the shadow of a block asks again. */
    private static final Map<ModelBlockEntity, Transform> LOOKING = new IdentityHashMap<>();

    private ModelBlockPlacement()
    {}

    /** Once per frame, before any collector runs. */
    public static void beginFrame()
    {
        LOOKING.clear();
    }

    public static Transform of(ModelBlockEntity block, float tickDelta)
    {
        ModelProperties properties = block.getProperties();

        if (!properties.isLookAt() || properties.getForm() == null)
        {
            return properties.getTransform();
        }

        Transform transform = LOOKING.get(block);

        if (transform == null)
        {
            transform = ((ModelBlockLookAccess) RENDERER).irlite$applyLookingAnimation(MinecraftClient.getInstance(), block, properties, tickDelta);
            LOOKING.put(block, transform);
        }

        return transform;
    }
}
