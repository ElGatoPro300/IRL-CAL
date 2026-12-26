package elgatopro300.irlcal.bbs;

import elgatopro300.irlcal.bbs.forms.LightForm;
import elgatopro300.irlcal.bbs.forms.PointLightForm;
import elgatopro300.irlcal.bbs.forms.SpotlightForm;

import mchorse.bbs_mod.api.film.ImportedLight;
import mchorse.bbs_mod.api.film.ImportedLightForm;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.utils.colors.Color;

import java.util.function.ToDoubleFunction;

/** Makes the lights of the projects of other programs that BBS imports, such as Mine-imator. */
final class ImportedLightForms
{
    /** The shaders light a surface with five times the intensity; a light of strength 1 there shows its plain colors. */
    private static final double INTENSITY = 0.2D;
    /**
     * The shaders add a light to the light that is there before they make both linear, which washes its color out: this power gives the floor
     * the color it has there (measured in game).
     */
    private static final double DEPTH = 2D;
    /** 0 would be the usual curve and the usual size of the lamp, and there it is a hard edge. */
    private static final double HARD = 0.01D;
    private static final double SMALL = 0.005D;
    private static final double DISTANCE = 0.05D;
    private static final double ANGLE = 0.1D;

    private ImportedLightForms()
    {}

    static ImportedLightForm create(ImportedLight light)
    {
        if (light.kind() == ImportedLight.Kind.POINT)
        {
            PointLightForm form = new PointLightForm();
            ImportedLightForm imported = createCommon(form);

            amount(imported, form.radius, ImportedLight::range, DISTANCE);
            amount(imported, form.fade, ImportedLightForms::getFade, SMALL);

            return imported;
        }

        SpotlightForm form = new SpotlightForm();
        ImportedLightForm imported = createCommon(form);

        form.softCone.set(true);
        amount(imported, form.range, ImportedLight::range, DISTANCE);
        amount(imported, form.fade, ImportedLightForms::getFade, SMALL);
        amount(imported, form.radius, ImportedLight::angle, ANGLE);
        amount(imported, form.innerRadius, ImportedLightForms::getInnerAngle, ANGLE);

        return imported.choice(form.cookie, ImportedLight::mask);
    }

    private static ImportedLightForm createCommon(LightForm form)
    {
        ImportedLightForm imported = new ImportedLightForm(form).color(form.color, ImportedLightForms::getColor).choice(form.shadows, ImportedLight::shadows);

        amount(imported, form.intensity, (light) -> light.strength() * INTENSITY, SMALL);
        amount(imported, form.beamStrength, ImportedLight::volume, SMALL);
        amount(imported, form.bulbSize, (light) -> Math.max(HARD, light.size()), SMALL);

        return imported;
    }

    /** Keyframes do not stop at the limits of a property, so the amount does. */
    private static void amount(ImportedLightForm imported, ValueFloat property, ToDoubleFunction<ImportedLight> source, double tolerance)
    {
        imported.amount(property, (light) -> Math.max(property.getMin(), Math.min(property.getMax(), source.applyAsDouble(light))), tolerance);
    }

    private static Color getColor(ImportedLight light)
    {
        Color color = light.color();

        return new Color(deepen(color.r), deepen(color.g), deepen(color.b), color.a);
    }

    private static float deepen(float channel)
    {
        return (float) Math.pow(channel, DEPTH);
    }

    private static double getFade(ImportedLight light)
    {
        return Math.max(HARD, light.fade());
    }

    /** The sharpness is a part of the radius of the lit disc, and here it is an angle. */
    private static double getInnerAngle(ImportedLight light)
    {
        return Math.toDegrees(2D * Math.atan(light.sharpness() * Math.tan(Math.toRadians(light.angle() / 2D))));
    }
}
