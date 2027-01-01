package elgatopro300.irlcal.light.flare;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * How visible each flare source is from the camera, by block raycasts toward a
 * few points spread over the source. It does not read the shaderpack's depth,
 * so it behaves the same with any pack and without one. Entities and BBS models
 * do not occlude. The result eases over a couple of frames so the flare does
 * not pop when a block edge crosses the source.
 */
public final class FlareOcclusion
{
    /** Rays stop this far before the light so the block the lamp sits on does not hide it. */
    private static final double END_GAP = 0.35D;
    private static final float EASE = 0.5F;
    private static final double[][] OFFSETS = { { 0D, 0D }, { 1D, 0D }, { -1D, 0D }, { 0D, 1D }, { 0D, -1D } };

    private final Map<Integer, Float> visibility = new HashMap<>();
    private final Set<Integer> seen = new HashSet<>();

    /**
     * Returns the eased visibility (0..1) of the light {@code id} centered on
     * {@code (lx, ly, lz)} with the given source radius, seen from {@code camera}.
     */
    public float sample(int id, Vec3 camera, double lx, double ly, double lz, double sourceRadius)
    {
        float target = this.raycastVisibility(camera, lx, ly, lz, sourceRadius);
        Float previous = this.visibility.get(id);
        float eased = previous == null ? target : previous + (target - previous) * EASE;

        this.visibility.put(id, eased);
        this.seen.add(id);

        return eased;
    }

    /**
     * Forgets the lights not sampled since the last call; run once per frame.
     */
    public void endFrame()
    {
        this.visibility.keySet().retainAll(this.seen);
        this.seen.clear();
    }

    private float raycastVisibility(Vec3 camera, double lx, double ly, double lz, double sourceRadius)
    {
        Minecraft client = Minecraft.getInstance();
        ClientLevel world = client.level;

        if (world == null)
        {
            return 1F;
        }

        Vec3 toLight = new Vec3(lx - camera.x, ly - camera.y, lz - camera.z);
        double length = toLight.length();

        if (length <= END_GAP * 2D)
        {
            return 1F;
        }

        Vec3 dir = toLight.scale(1D / length);
        Vec3 up = Math.abs(dir.y) > 0.99D ? new Vec3(0D, 0D, 1D) : new Vec3(0D, 1D, 0D);
        Vec3 side = dir.cross(up).normalize();
        Vec3 lift = side.cross(dir).normalize();
        int clear = 0;

        for (double[] offset : OFFSETS)
        {
            Vec3 target = new Vec3(lx, ly, lz)
                .add(side.scale(offset[0] * sourceRadius))
                .add(lift.scale(offset[1] * sourceRadius));
            Vec3 end = target.subtract(dir.scale(END_GAP));
            BlockHitResult hit = world.clip(new ClipContext(
                camera,
                end,
                ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE,
                client.player
            ));

            if (hit == null || hit.getType() == HitResult.Type.MISS)
            {
                clear++;
            }
        }

        return clear / (float) OFFSETS.length;
    }
}
