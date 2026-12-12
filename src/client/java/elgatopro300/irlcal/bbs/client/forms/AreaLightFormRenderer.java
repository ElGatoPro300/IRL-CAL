package elgatopro300.irlcal.bbs.client.forms;

import elgatopro300.irlcal.bbs.client.light.IRLightPositionResolver;
import elgatopro300.irlcal.bbs.client.light.LightEffectsRegistration;
import elgatopro300.irlcal.bbs.client.light.cookie.CookieArray;
import elgatopro300.irlcal.bbs.forms.AreaLightForm;
import elgatopro300.irlcal.core.light.LightMath;
import elgatopro300.irlcal.core.light.LightRegistry;
import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.math.AreaLightMath;

import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.utils.colors.Color;

import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector4f;

public class AreaLightFormRenderer extends AbstractLightFormRenderer<AreaLightForm>
{
    public AreaLightFormRenderer(AreaLightForm form)
    {
        super(form);
    }

    @Override
    protected Color lightColor()
    {
        return this.form.color.get();
    }

    @Override
    protected Icon calIcon()
    {
        return Icons.AREA_LIGHT;
    }

    @Override
    protected void renderGuide(FormRenderingContext context, Color color, boolean world)
    {
        LightGuideRenderer.renderAreaLight(
            context.stack,
            color,
            this.form.range.get(),
            this.form.width.get(),
            this.form.height.get(),
            this.form.spread.get(),
            this.form.roll.get()
        );
    }

    @Override
    protected void registerLight(FormRenderingContext context)
    {
        Matrix4f matrix = new Matrix4f();
        Vector3d p = IRLightPositionResolver.resolve(context, matrix);

        Vector4f forward = new Vector4f(0F, 0F, 1F, 0F);
        matrix.transform(forward);
        LightMath.normalizeDir(forward.x, forward.y, forward.z, 0F, 0F, 1F, forward);
        float dx = forward.x;
        float dy = forward.y;
        float dz = forward.z;

        AreaLightMath.AreaSpot spot = AreaLightMath.resolve(
            p.x, p.y, p.z,
            dx, dy, dz,
            this.form.width.get(),
            this.form.height.get(),
            this.form.spread.get(),
            this.form.range.get()
        );

        int cookieLayer = CookieArray.resolve(this.form.cookie.get());
        float rollRad = (float) Math.toRadians(this.form.roll.get());
        float cookieRot = (float) Math.toRadians(this.form.roll.get() + this.form.cookieRotation.get());
        float cookieFlags = this.form.cookieInvert.get() ? 1F : 0F;

        Color c = this.form.color.get();
        LightRegistry.registerArea(
            spot.apexX(), spot.apexY(), spot.apexZ(),
            dx, dy, dz,
            c.r, c.g, c.b,
            this.form.intensity.get(), spot.range(), spot.cosOuter(), rollRad,
            this.form.entitiesOnly.get(), this.form.blocksOnly.get(),
            this.form.anisotropy.get(), this.form.vlDensity.get(), this.form.beamStrength.get(),
            this.form.bulbSize.get(), this.form.shadows.get(),
            (float) cookieLayer, cookieRot, this.form.cookieScale.get(), cookieFlags,
            spot.tanHalfW(), spot.tanHalfH(), spot.apexDist(), this.form.softness.get(),
            System.identityHashCode(this.form)
        );
        LightEffectsRegistration.apply(this.form);
    }
}
