package elgatopro300.irlcal.math;

import elgatopro300.irlcal.manager.LightKind;

import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Pure math of the lens flare pass: projecting a light into screen UV, the edge
 * flash as the source nears the frame border, how much a directional emitter
 * faces the camera, and the deterministic twinkle driven by world time (so
 * scrubbing and film export give the same flare every time).
 */
public final class FlareMath
{
    /** A flare still throws ghosts into frame from this far past the border (UV units). */
    public static final float OFFSCREEN_MARGIN = 0.35F;

    private static final float MIN_CLIP_W = 0.05F;
    private static final float EDGE_FLASH = 0.8F;

    private FlareMath()
    {}

    /**
     * Projects the camera-relative position {@code (rx, ry, rz)} through
     * {@code viewProj}; writes the screen UV into {@code outUv} and returns false
     * when the point is behind the camera or too far outside the frame.
     */
    public static boolean project(Matrix4f viewProj, float rx, float ry, float rz, float[] outUv)
    {
        Vector4f clip = new Vector4f(rx, ry, rz, 1F);

        viewProj.transform(clip);

        if (clip.w <= MIN_CLIP_W)
        {
            return false;
        }

        float u = clip.x / clip.w * 0.5F + 0.5F;
        float v = clip.y / clip.w * 0.5F + 0.5F;
        float lo = -OFFSCREEN_MARGIN;
        float hi = 1F + OFFSCREEN_MARGIN;

        if (u < lo || u > hi || v < lo || v > hi)
        {
            return false;
        }

        outUv[0] = u;
        outUv[1] = v;

        return true;
    }

    /**
     * Gain from the source's screen position: the flare blooms as it nears the
     * frame border and dies past the off-screen margin.
     */
    public static float edgeGain(float u, float v)
    {
        float edge = Math.max(Math.abs(u - 0.5F), Math.abs(v - 0.5F)) * 2F;
        float flash = 1F + smoothstep(0.55F, 1F, edge) * EDGE_FLASH;
        float fade = 1F - smoothstep(1F, 1F + OFFSCREEN_MARGIN * 2F, edge);

        return flash * fade;
    }

    /**
     * How much an emitter faces the camera, from 0 to 1. {@code (dx, dy, dz)} is the
     * emitter axis and {@code (tx, ty, tz)} points from the light to the camera.
     * Points always face; spots fade out just past their cone; areas fade as the
     * camera moves behind the rectangle's plane.
     */
    public static float facing(LightKind kind, float dx, float dy, float dz, float tx, float ty, float tz, float angleDeg, float softDeg)
    {
        if (kind == LightKind.POINT)
        {
            return 1F;
        }

        float dLen = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float tLen = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);

        if (dLen < 1.0E-4F || tLen < 1.0E-4F)
        {
            return 1F;
        }

        float cos = (dx * tx + dy * ty + dz * tz) / (dLen * tLen);

        if (kind == LightKind.AREA)
        {
            return smoothstep(0F, 0.35F, cos);
        }

        float outerHalf = Math.max(0.5F, angleDeg * 0.5F);
        float innerHalf = Math.max(0.25F, outerHalf - Math.max(0F, softDeg));
        float lo = (float) Math.cos(Math.toRadians(Math.min(89.9F, outerHalf * 1.25F + 5F)));
        float hi = (float) Math.cos(Math.toRadians(Math.min(innerHalf, outerHalf)));

        return hi <= lo ? (cos >= lo ? 1F : 0F) : smoothstep(lo, hi, cos);
    }

    /**
     * Subtle brightness shimmer from two incommensurate sines, so it never loops
     * visibly; {@code seed} gives each light its own phase.
     */
    public static float twinkle(double seconds, int seed)
    {
        double phase = seed * 1.618D;
        double wave = Math.sin(seconds * 9.7D + phase) * Math.sin(seconds * 13.3D + 1.7D + phase);

        return (float) (0.94D + 0.06D * wave);
    }

    private static float smoothstep(float edge0, float edge1, float x)
    {
        float t = Math.max(0F, Math.min(1F, (x - edge0) / (edge1 - edge0)));

        return t * t * (3F - 2F * t);
    }
}
