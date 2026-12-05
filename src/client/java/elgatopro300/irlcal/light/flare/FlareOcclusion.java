package elgatopro300.irlcal.light.flare;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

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
    public float sample(int id, Vec3d camera, double lx, double ly, double lz, double sourceRadius)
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

    private float raycastVisibility(Vec3d camera, double lx, double ly, double lz, double sourceRadius)
    {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientWorld world = client.world;

        if (world == null)
        {
            return 1F;
        }

        Vec3d toLight = new Vec3d(lx - camera.x, ly - camera.y, lz - camera.z);
        double length = toLight.length();

        if (length <= END_GAP * 2D)
        {
            return 1F;
        }

        Vec3d dir = toLight.multiply(1D / length);
        Vec3d up = Math.abs(dir.y) > 0.99D ? new Vec3d(0D, 0D, 1D) : new Vec3d(0D, 1D, 0D);
        Vec3d side = dir.crossProduct(up).normalize();
        Vec3d lift = side.crossProduct(dir).normalize();
        int clear = 0;

        for (double[] offset : OFFSETS)
        {
            Vec3d target = new Vec3d(lx, ly, lz)
                .add(side.multiply(offset[0] * sourceRadius))
                .add(lift.multiply(offset[1] * sourceRadius));
            Vec3d end = target.subtract(dir.multiply(END_GAP));
            BlockHitResult hit = world.raycast(new RaycastContext(
                camera,
                end,
                RaycastContext.ShapeType.OUTLINE,
                RaycastContext.FluidHandling.NONE,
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
