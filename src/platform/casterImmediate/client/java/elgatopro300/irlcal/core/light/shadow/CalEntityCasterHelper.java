package elgatopro300.irlcal.core.light.shadow;

import elgatopro300.irlcal.bbs.platform.RenderApi;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Immediate entity shadow caster emitter for Minecraft 1.20.1 through 1.21.4. */
public final class CalEntityCasterHelper
{
    private static final int FULL_LIGHT = RenderApi.fullLight();

    private CalEntityCasterHelper()
    {}

    /** Emits an entity occluder using {@link RenderApi#renderEntity}. */
    public static void emitEntity(Entity entity, float tickDelta, OccluderBatch batch)
    {
        ImmediateOccluderBatch b = (ImmediateOccluderBatch) batch;
        double ox = ShadowRenderer.currentOriginX();
        double oy = ShadowRenderer.currentOriginY();
        double oz = ShadowRenderer.currentOriginZ();
        double cx = Mth.lerp(tickDelta, entity.xOld, entity.getX()) - ox;
        double cy = Mth.lerp(tickDelta, entity.yOld, entity.getY()) - oy;
        double cz = Mth.lerp(tickDelta, entity.zOld, entity.getZ()) - oz;
        float yaw = entity.getViewYRot(tickDelta);

        RenderApi.renderEntity(entity, cx, cy, cz, yaw, tickDelta, b.matrices(), b.immediate(), FULL_LIGHT);
    }
}
