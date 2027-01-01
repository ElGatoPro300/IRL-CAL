package elgatopro300.irlcal.core.light.shadow;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Standalone entity shadow caster source for CAL across both immediate and raw shadow backends.
 */
public final class RedactorEntityCasterSource implements ShadowCasterSource
{
    private static final double COLLECT_DIST = 72D;
    private static final double COLLECT_DIST_SQ = COLLECT_DIST * COLLECT_DIST;

    @Override
    public void collect(ClientLevel world, Vec3 camPos, float tickDelta, OccluderSink sink)
    {
        double camX = camPos.x;
        double camY = camPos.y;
        double camZ = camPos.z;

        for (Entity entity : world.entitiesForRendering())
        {
            if (!(entity instanceof LivingEntity) && !(entity instanceof ItemEntity))
            {
                continue;
            }

            double ex = Mth.lerp(tickDelta, entity.xOld, entity.getX());
            double ey = Mth.lerp(tickDelta, entity.yOld, entity.getY());
            double ez = Mth.lerp(tickDelta, entity.zOld, entity.getZ());
            double dx = ex - camX;
            double dy = ey - camY;
            double dz = ez - camZ;

            if (dx * dx + dy * dy + dz * dz > COLLECT_DIST_SQ)
            {
                continue;
            }

            sink.emitFromBox(entity, CasterType.ENTITY, false, ex, ey, ez, entity.getBoundingBox(), 1F, 0L);
        }
    }

    @Override
    public void emitOccluder(Object caster, int type, float tickDelta, OccluderBatch batch)
    {
        CalEntityCasterHelper.emitEntity((Entity) caster, tickDelta, batch);
    }
}
