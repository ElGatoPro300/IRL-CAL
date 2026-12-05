package elgatopro300.irlcal.light.flare;

import elgatopro300.irlcal.bbs.platform.RenderApi;
import elgatopro300.irlcal.gizmo.LightGizmo;
import elgatopro300.irlcal.gizmo.LightGizmoState;
import elgatopro300.irlcal.light.LightConfig;
import elgatopro300.irlcal.manager.FlareStyle;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.manager.LightKind;
import elgatopro300.irlcal.manager.LightManager;
import elgatopro300.irlcal.math.FlareMath;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;

import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Orchestrates the lens flares each frame, after the world is composited: picks
 * the lights with a flare, folds facing, edge flash, twinkle and occlusion into
 * one strength per light, and hands the strongest few to {@link FlarePass}.
 */
public final class FlareRenderer
{
    public static final FlareRenderer INSTANCE = new FlareRenderer();

    private static final int MAX_FLARES = 8;
    private static final float MIN_STRENGTH = 0.002F;
    private static final double POINT_SOURCE_RADIUS = 0.15D;
    private static final double AREA_SOURCE_FRACTION = 0.35D;

    private final FlarePass pass = new FlarePass();
    private final FlareOcclusion occlusion = new FlareOcclusion();
    private final List<Candidate> candidates = new ArrayList<>();
    private final float[] uv = new float[2];

    private FlareRenderer()
    {}

    /**
     * Draws this frame's flares into the bound framebuffer; {@code tickDelta}
     * drives the world-time twinkle.
     */
    public void render(float tickDelta)
    {
        if (!LightConfig.lensFlares)
        {
            return;
        }

        LightGizmoState state = LightGizmo.INSTANCE.getState();
        Camera camera = RenderApi.camera();
        MinecraftClient client = MinecraftClient.getInstance();

        if (!state.captured || camera == null || client.world == null)
        {
            return;
        }

        Vec3d eye = RenderApi.cameraPosition(camera);
        Matrix4f viewProj = new Matrix4f(state.lastProjectionMatrix).mul(state.capturedModelView);
        double seconds = (client.world.getTime() + tickDelta) / 20D;

        this.candidates.clear();

        for (LightKind kind : LightKind.values())
        {
            for (LightInstance light : LightManager.INSTANCE.getLights(kind))
            {
                this.collect(light, eye, viewProj, seconds);
            }
        }

        this.occlusion.endFrame();

        if (this.candidates.isEmpty() || !this.pass.begin())
        {
            return;
        }

        try
        {
            this.candidates.sort(Comparator.comparingDouble((Candidate c) -> c.strength).reversed());

            int count = Math.min(MAX_FLARES, this.candidates.size());

            for (int i = 0; i < count; i++)
            {
                Candidate c = this.candidates.get(i);
                LightInstance l = c.light;
                FlareStyle style = l.flareStyle == null ? FlareStyle.STAR : l.flareStyle;

                this.pass.draw(c.u, c.v, c.strength, style.ordinal(), l.flareScale, l.r, l.g, l.b);
            }
        }
        finally
        {
            this.pass.end();
        }
    }

    private void collect(LightInstance light, Vec3d eye, Matrix4f viewProj, double seconds)
    {
        if (light == null || !light.visible || light.flareStrength <= MIN_STRENGTH)
        {
            return;
        }

        double lx = light.getShaderX();
        double ly = light.getShaderY();
        double lz = light.getShaderZ();

        if (!FlareMath.project(viewProj, (float) (lx - eye.x), (float) (ly - eye.y), (float) (lz - eye.z), this.uv))
        {
            return;
        }

        float facing = FlareMath.facing(
            light.kind,
            light.getShaderDx(),
            light.getShaderDy(),
            light.getShaderDz(),
            (float) (eye.x - lx),
            (float) (eye.y - ly),
            (float) (eye.z - lz),
            light.angle,
            light.soft
        );
        float strength = light.flareStrength * facing * FlareMath.edgeGain(this.uv[0], this.uv[1]);

        if (strength <= MIN_STRENGTH)
        {
            return;
        }

        float visible = this.occlusion.sample(light.id, eye, lx, ly, lz, this.sourceRadius(light));

        strength *= visible * FlareMath.twinkle(seconds, light.id);

        if (strength > MIN_STRENGTH)
        {
            this.candidates.add(new Candidate(light, this.uv[0], this.uv[1], strength));
        }
    }

    private double sourceRadius(LightInstance light)
    {
        if (light.isArea())
        {
            return Math.max(POINT_SOURCE_RADIUS, Math.min(light.areaWidth, light.areaHeight) * AREA_SOURCE_FRACTION);
        }

        return POINT_SOURCE_RADIUS;
    }

    private record Candidate(LightInstance light, float u, float v, float strength)
    {}
}
