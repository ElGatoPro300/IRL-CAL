package elgatopro300.irlcal.core.light.shadow;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

/** Modern raw-GL entity shadow caster emitter for Minecraft 1.21.11 through 26.3. */
public final class CalEntityCasterHelper
{
    private CalEntityCasterHelper()
    {}

    /** Emits a world-space bounding-box occluder triangle mesh offset relative to pass origin. */
    public static void emitEntity(Entity entity, float tickDelta, OccluderBatch batch)
    {
        if (!(batch instanceof RawOccluderBatch raw))
        {
            return;
        }

        double lerpX = Mth.lerp(tickDelta, entity.xOld, entity.getX()) - entity.getX();
        double lerpY = Mth.lerp(tickDelta, entity.yOld, entity.getY()) - entity.getY();
        double lerpZ = Mth.lerp(tickDelta, entity.zOld, entity.getZ()) - entity.getZ();
        double ox = ShadowRenderer.currentOriginX();
        double oy = ShadowRenderer.currentOriginY();
        double oz = ShadowRenderer.currentOriginZ();

        AABB box = entity.getBoundingBox();
        float x1 = (float) (box.minX + lerpX - ox);
        float y1 = (float) (box.minY + lerpY - oy);
        float z1 = (float) (box.minZ + lerpZ - oz);
        float x2 = (float) (box.maxX + lerpX - ox);
        float y2 = (float) (box.maxY + lerpY - oy);
        float z2 = (float) (box.maxZ + lerpZ - oz);

        float[] tris = new float[] {
            x1, y1, z2, x1, y2, z2, x1, y2, z1, x1, y1, z2, x1, y2, z1, x1, y1, z1,
            x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z1, x2, y2, z2, x2, y1, z2,
            x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z1, x2, y1, z2, x1, y1, z2,
            x2, y2, z1, x1, y2, z1, x1, y2, z2, x2, y2, z1, x1, y2, z2, x2, y2, z2,
            x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y1, z1, x1, y2, z1, x2, y2, z1,
            x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y1, z2, x2, y2, z2, x1, y2, z2
        };

        raw.append(tris);
    }
}
