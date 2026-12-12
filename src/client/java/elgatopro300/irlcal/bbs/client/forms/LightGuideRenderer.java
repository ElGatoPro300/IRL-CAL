package elgatopro300.irlcal.bbs.client.forms;

import elgatopro300.irlcal.bbs.domain.guide.SpotGuideMath;
import elgatopro300.irlcal.bbs.platform.BbsPickApi;
import elgatopro300.irlcal.bbs.platform.RenderApi;
import elgatopro300.irlcal.math.AreaLightMath;

import mchorse.bbs_mod.graphics.Draw;
import mchorse.bbs_mod.utils.Axis;
import mchorse.bbs_mod.utils.colors.Color;

import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;

import org.joml.Matrix4f;

import java.util.function.Consumer;

final class LightGuideRenderer
{
    private static final int CIRCLE_SEGMENTS = 48;
    private static final float WIRE_ALPHA = 0.92F;
    private static final float AXIS_ALPHA = 0.75F;

    private LightGuideRenderer()
    {}

    public static void renderPointLight(MatrixStack stack, Color color, float radius)
    {
        float r = Math.max(radius, 0.05F);
        float t = clamp(r * 0.0025F, 0.002F, 0.009F);

        renderTriangles((builder) ->
        {
            renderCircle(builder, stack, Axis.X, r, t, color, WIRE_ALPHA);
            renderCircle(builder, stack, Axis.Y, r, t, color, WIRE_ALPHA);
            renderCircle(builder, stack, Axis.Z, r, t, color, WIRE_ALPHA);

            line(builder, stack, -r, 0, 0, r, 0, 0, t, color, AXIS_ALPHA);
            line(builder, stack, 0, -r, 0, 0, r, 0, t, color, AXIS_ALPHA);
            line(builder, stack, 0, 0, -r, 0, 0, r, t, color, AXIS_ALPHA);
        });
    }

    /**
     * Z of the spotlight cap plane — the single source of truth shared by the
     * visible rings ({@link #renderSpotlight}), the pick handles and the drag
     * math in {@link SpotGuideDrag}. Flip the sign here and everything follows.
     */
    static float spotRingZ(float range)
    {
        return SpotGuideMath.capZ(range);
    }

    public static void renderSpotlight(MatrixStack stack, Color color, float range, float outerAngle, float innerAngle)
    {
        float r = spotRingZ(range);
        float outer = Math.max(outerAngle, 1F);
        float inner = clamp(innerAngle, 1F, outer);
        float outerR = coneRadius(r, outer);
        float t = clamp(r * 0.0020F, 0.002F, 0.009F);

        renderTriangles((builder) ->
        {
            line(builder, stack, 0, 0, 0, 0, 0, -r, t, color, AXIS_ALPHA);
            coneWire(builder, stack, -r, outerR, t, color, WIRE_ALPHA);
            ringAtZ(builder, stack, r, outerR, t, color, WIRE_ALPHA);

            if (inner < outer)
            {
                float innerR = coneRadius(r, inner);
                ringAtZ(builder, stack, r, innerR, t, color, AXIS_ALPHA * 0.7F);
            }
        });
    }

    public static void renderAreaLight(MatrixStack stack, Color color, float range, float width, float height, float spreadDeg, float rollDeg)
    {
        float farZ = Math.abs(spotRingZ(range));
        float hw = Math.max(width, 0.1F) * 0.5F;
        float hh = Math.max(height, 0.1F) * 0.5F;
        float apexDist = AreaLightMath.apexDistance(width, height, spreadDeg);
        float farScale = (apexDist + farZ) / Math.max(apexDist, 0.01F);
        float fhw = hw * farScale;
        float fhh = hh * farScale;
        float t = clamp(farZ * 0.0020F, 0.002F, 0.009F);
        float rad = (float) Math.toRadians(rollDeg);
        float cr = (float) Math.cos(rad);
        float sr = (float) Math.sin(rad);

        float[][] signs = {{-1F, -1F}, {1F, -1F}, {1F, 1F}, {-1F, 1F}};
        float[] nx = new float[4];
        float[] ny = new float[4];
        float[] fx = new float[4];
        float[] fy = new float[4];

        for (int i = 0; i < 4; i++)
        {
            float lx = signs[i][0] * hw;
            float ly = signs[i][1] * hh;
            nx[i] = lx * cr - ly * sr;
            ny[i] = lx * sr + ly * cr;

            float flx = signs[i][0] * fhw;
            float fly = signs[i][1] * fhh;
            fx[i] = flx * cr - fly * sr;
            fy[i] = flx * sr + fly * cr;
        }

        Matrix4f m = stack.peek().getPositionMatrix();

        renderTriangles((builder) ->
        {
            segment(builder, m, 0F, 0F, 0F, 0F, 0F, farZ, t, color, AXIS_ALPHA);

            for (int i = 0; i < 4; i++)
            {
                int next = (i + 1) & 3;
                segment(builder, m, nx[i], ny[i], 0F, nx[next], ny[next], 0F, t * 1.25F, color, WIRE_ALPHA);
                segment(builder, m, fx[i], fy[i], farZ, fx[next], fy[next], farZ, t, color, AXIS_ALPHA * 0.85F);
                segment(builder, m, nx[i], ny[i], 0F, fx[i], fy[i], farZ, t, color, AXIS_ALPHA * 0.75F);
            }
        });
    }

    private static void renderTriangles(Consumer<BufferBuilder> consumer)
    {
        RenderApi.enableBlend();
        RenderApi.defaultBlendFunc();
        RenderApi.disableCull();
        RenderApi.depthMask(false);
        RenderApi.disableDepthTest();

        BufferBuilder builder = RenderApi.begin(VertexFormats.POSITION_COLOR);
        consumer.accept(builder);

        BbsPickApi.drawColor(builder, false);

        RenderApi.enableDepthTest();
        RenderApi.depthMask(true);
        RenderApi.enableCull();
    }

    private static void coneWire(BufferBuilder builder, MatrixStack stack, float capZ, float radius, float t, Color color, float alpha)
    {
        line(builder, stack, 0, 0, 0,  radius, 0, capZ, t, color, alpha);
        line(builder, stack, 0, 0, 0, -radius, 0, capZ, t, color, alpha);
        line(builder, stack, 0, 0, 0, 0,  radius, capZ, t, color, alpha);
        line(builder, stack, 0, 0, 0, 0, -radius, capZ, t, color, alpha);
    }

    private static void ringAtZ(BufferBuilder builder, MatrixStack stack, float z, float radius, float t, Color color, float alpha)
    {
        stack.push();
        stack.translate(0, 0, z);
        renderCircle(builder, stack, Axis.Z, radius, t, color, alpha);
        stack.pop();
    }

    private static void renderCircle(BufferBuilder builder, MatrixStack stack, Axis axis, float radius, float thickness, Color color, float alpha)
    {
        if (radius <= 0.0001F)
        {
            return;
        }

        Matrix4f m = stack.peek().getPositionMatrix();
        float r = color.r, g = color.g, b = color.b;
        float halfT = thickness * 0.5F;
        float rIn = Math.max(radius - halfT, 0F);
        float rOut = radius + halfT;

        for (int i = 0; i < CIRCLE_SEGMENTS; i++)
        {
            double a1 = Math.PI * 2D * i / CIRCLE_SEGMENTS;
            double a2 = Math.PI * 2D * (i + 1) / CIRCLE_SEGMENTS;
            float c1 = (float) Math.cos(a1);
            float s1 = (float) Math.sin(a1);
            float c2 = (float) Math.cos(a2);
            float s2 = (float) Math.sin(a2);

            float ix1, iy1, iz1, ox1, oy1, oz1;
            float ix2, iy2, iz2, ox2, oy2, oz2;

            if (axis == Axis.X)
            {
                ix1 = 0; iy1 = s1 * rIn;  iz1 = c1 * rIn;
                ox1 = 0; oy1 = s1 * rOut; oz1 = c1 * rOut;
                ix2 = 0; iy2 = s2 * rIn;  iz2 = c2 * rIn;
                ox2 = 0; oy2 = s2 * rOut; oz2 = c2 * rOut;
            }
            else if (axis == Axis.Y)
            {
                ix1 = s1 * rIn;  iy1 = 0; iz1 = c1 * rIn;
                ox1 = s1 * rOut; oy1 = 0; oz1 = c1 * rOut;
                ix2 = s2 * rIn;  iy2 = 0; iz2 = c2 * rIn;
                ox2 = s2 * rOut; oy2 = 0; oz2 = c2 * rOut;
            }
            else
            {
                ix1 = s1 * rIn;  iy1 = c1 * rIn;  iz1 = 0;
                ox1 = s1 * rOut; oy1 = c1 * rOut; oz1 = 0;
                ix2 = s2 * rIn;  iy2 = c2 * rIn;  iz2 = 0;
                ox2 = s2 * rOut; oy2 = c2 * rOut; oz2 = 0;
            }

            vertex(builder, m, ix1, iy1, iz1, r, g, b, alpha);
            vertex(builder, m, ox1, oy1, oz1, r, g, b, alpha);
            vertex(builder, m, ox2, oy2, oz2, r, g, b, alpha);

            vertex(builder, m, ix1, iy1, iz1, r, g, b, alpha);
            vertex(builder, m, ox2, oy2, oz2, r, g, b, alpha);
            vertex(builder, m, ix2, iy2, iz2, r, g, b, alpha);
        }
    }

    private static void vertex(BufferBuilder builder, Matrix4f m, float x, float y, float z, float r, float g, float b, float a)
    {
        RenderApi.colorVertex(builder, m, x, y, z, r, g, b, a);
    }

    private static void line(BufferBuilder builder, MatrixStack stack, float x1, float y1, float z1, float x2, float y2, float z2, float t, Color color, float alpha)
    {
        Draw.fillBoxTo(builder, stack, x1, y1, z1, x2, y2, z2, t, color.r, color.g, color.b, alpha);
    }

    /** Exact 3D line segment rendered as two orthogonal crossed quads from (x1,y1,z1) to (x2,y2,z2). */
    private static void segment(BufferBuilder builder, Matrix4f m, float x1, float y1, float z1, float x2, float y2, float z2, float thickness, Color color, float alpha)
    {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dz = z2 - z1;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (len < 1e-5F)
        {
            return;
        }

        dx /= len;
        dy /= len;
        dz /= len;

        /* Pick an axis not parallel to d, build orthonormal (u, v) perpendicular to d. */
        float ax = Math.abs(dy) < 0.9F ? 0F : 1F;
        float ay = Math.abs(dy) < 0.9F ? 1F : 0F;
        float ux = dy * 0F - dz * ay;
        float uy = dz * ax - dx * 0F;
        float uz = dx * ay - dy * ax;
        float uLen = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        float halfT = thickness * 0.5F;

        ux = ux / uLen * halfT;
        uy = uy / uLen * halfT;
        uz = uz / uLen * halfT;

        float vx = (dy * uz - dz * uy);
        float vy = (dz * ux - dx * uz);
        float vz = (dx * uy - dy * ux);

        emitQuad(builder, m, x1, y1, z1, x2, y2, z2, ux, uy, uz, color, alpha);
        emitQuad(builder, m, x1, y1, z1, x2, y2, z2, vx, vy, vz, color, alpha);
    }

    private static void emitQuad(BufferBuilder builder, Matrix4f m, float x1, float y1, float z1, float x2, float y2, float z2, float ox, float oy, float oz, Color color, float alpha)
    {
        float r = color.r;
        float g = color.g;
        float b = color.b;

        vertex(builder, m, x1 - ox, y1 - oy, z1 - oz, r, g, b, alpha);
        vertex(builder, m, x1 + ox, y1 + oy, z1 + oz, r, g, b, alpha);
        vertex(builder, m, x2 + ox, y2 + oy, z2 + oz, r, g, b, alpha);

        vertex(builder, m, x1 - ox, y1 - oy, z1 - oz, r, g, b, alpha);
        vertex(builder, m, x2 + ox, y2 + oy, z2 + oz, r, g, b, alpha);
        vertex(builder, m, x2 - ox, y2 - oy, z2 - oz, r, g, b, alpha);
    }

    private static float coneRadius(float range, float angle)
    {
        return (float) (Math.tan(Math.toRadians(angle * 0.5F)) * range);
    }

    /* ------------------------------------------------------------------ */
    /* Pick handles: fat grab zones drawn into BBS's stencil picking pass. */
    /* The stencil framebuffer stores IDs as plain vertex COLOR            */
    /* (r | g<<8 | b<<16, alpha = 1) rendered with the ordinary            */
    /* position-color program — the exact pattern Gizmo.renderStencil      */
    /* uses for its own handles. Geometry mirrors the visible wires above  */
    /* so hover/click zones match the drawn guide pixel-for-pixel.         */
    /* ------------------------------------------------------------------ */

    /** Ring band around the cap circle of the given cone angle — grab zone for radius/inner radius. */
    static void renderSpotlightGrabRing(MatrixStack stack, float range, float angleDeg, int stencilIndex)
    {
        float r = spotRingZ(range);
        float ringR = coneRadius(r, Math.max(angleDeg, 1F));

        renderStencilTriangles((builder) ->
        {
            stack.push();
            stack.translate(0, 0, r);
            renderCircle(builder, stack, Axis.Z, ringR, grabThickness(r), stencilColor(stencilIndex), 1F);
            stack.pop();
        });
    }

    /** Filled disc at the cap center — grab zone for range (slides along the axis). */
    static void renderSpotlightGrabCap(MatrixStack stack, float range, int stencilIndex)
    {
        float r = spotRingZ(range);
        float discR = Math.max(r * 0.10F, 0.05F);

        renderStencilTriangles((builder) ->
        {
            stack.push();
            stack.translate(0, 0, r);
            /* renderCircle with thickness == diameter degenerates into a full disc (rIn = 0). */
            renderCircle(builder, stack, Axis.Z, discR * 0.5F, discR, stencilColor(stencilIndex), 1F);
            stack.pop();
        });
    }

    private static float grabThickness(float r)
    {
        return Math.max(clamp(r * 0.0020F, 0.002F, 0.009F) * 6F, r * 0.015F);
    }

    /** Stencil ID encoded the way StencilFormFramebuffer.pick() decodes it: r | g<<8 | b<<16. */
    private static Color stencilColor(int index)
    {
        return new Color(
            (index & 0xFF) / 255F,
            ((index >> 8) & 0xFF) / 255F,
            ((index >> 16) & 0xFF) / 255F
        );
    }

    /**
     * Like {@link #renderTriangles} but without blending (the fragment color IS
     * the stencil ID) and with depth off so the zones stay grabbable over the
     * model, mirroring the visible guide which also draws through geometry.
     * The gizmo's own stencil renders after us and keeps priority on overlap.
     */
    private static void renderStencilTriangles(Consumer<BufferBuilder> consumer)
    {
        RenderApi.disableBlend();
        RenderApi.disableCull();
        RenderApi.depthMask(false);
        RenderApi.disableDepthTest();

        BufferBuilder builder = RenderApi.begin(VertexFormats.POSITION_COLOR);
        consumer.accept(builder);

        BbsPickApi.drawColor(builder, true);

        RenderApi.enableDepthTest();
        RenderApi.depthMask(true);
        RenderApi.enableCull();
        RenderApi.enableBlend();
    }

    private static float clamp(float value, float min, float max)
    {
        return Math.max(min, Math.min(max, value));
    }
}
