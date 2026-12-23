package elgatopro300.irlcal.core.light.shadow;

import org.joml.FrustumIntersection;
import org.joml.Matrix4f;

/**
 * Rules out the casters that cannot reach the tile of a spot. The bounding sphere of a long or flat model covers a
 * lot of empty space, and every spot it touches draws the model again in every frame.
 */
final class SpotCasterCull
{
    private static final float NEAR = 0.05F;
    /** Wider cones have no usable projection, so nothing is ruled out. */
    private static final float MAX_ANGLE = (float) Math.toRadians(170D);
    private static final float MIN_ANGLE = (float) Math.toRadians(1D);

    private final float[] reachX;
    private final float[] reachY;
    private final float[] reachZ;
    private final Matrix4f matrix = new Matrix4f();
    private final FrustumIntersection planes = new FrustumIntersection();
    private boolean bounded;

    SpotCasterCull(int capacity)
    {
        this.reachX = new float[capacity];
        this.reachY = new float[capacity];
        this.reachZ = new float[capacity];
    }

    /** Keeps the space the sphere of a caster covers. */
    void setSphere(int slot, float radius)
    {
        this.reachX[slot] = this.reachY[slot] = this.reachZ[slot] = radius;
    }

    /**
     * Keeps the space a caster covers around its center, whatever its pose.
     *
     * @param radius sphere that holds every pose, which no reach exceeds
     * @param poseReach how far a pose leaves the box at rest, in half heights
     */
    void setBox(int slot, float radius, float halfX, float halfHeight, float halfZ, float poseReach)
    {
        float slack = Math.max(ShadowCasterCollector.OVERLAP_MARGIN, poseReach * halfHeight);
        /* A model that falls over reaches as far as it is tall. */
        float fallen = halfHeight + slack;

        this.reachX[slot] = Math.min(radius, Math.max(halfX + slack, fallen));
        this.reachY[slot] = radius;
        this.reachZ[slot] = Math.min(radius, Math.max(halfZ + slack, fallen));
    }

    /**
     * Aims the test at a spot.
     *
     * @param coneTheta angle from the axis of the cone to its edge, in radians
     */
    void aim(float dirX, float dirY, float dirZ, float coneTheta, float range)
    {
        float angle = Math.max(coneTheta * 2F, MIN_ANGLE);

        this.bounded = angle < MAX_ANGLE;

        if (!this.bounded)
        {
            return;
        }

        boolean zUp = Math.abs(dirY) > 0.99F;

        this.matrix.identity()
            .perspective(angle, 1F, NEAR, Math.max(range, NEAR + 0.1F))
            .lookAt(0F, 0F, 0F, dirX, dirY, dirZ, 0F, zUp ? 0F : 1F, zUp ? 1F : 0F);
        this.planes.set(this.matrix, false);
    }

    /** Whether a caster may reach the tile. Its center is relative to the light. */
    boolean reaches(int slot, float x, float y, float z)
    {
        return !this.bounded || this.planes.testAab(
            x - this.reachX[slot], y - this.reachY[slot], z - this.reachZ[slot],
            x + this.reachX[slot], y + this.reachY[slot], z + this.reachZ[slot]
        );
    }
}
