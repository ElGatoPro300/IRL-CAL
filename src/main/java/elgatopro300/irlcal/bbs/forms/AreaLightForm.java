package elgatopro300.irlcal.bbs.forms;

import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.settings.values.core.ValueLink;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;

/**
 * Rectangular area light form (windows, softboxes, LED panels).
 * Rendered through the contract v2 virtual-apex spot representation in {@code AreaLightMath}.
 */
public class AreaLightForm extends LightForm
{
    public static final Link FORM_ID = new Link("irlite", "area_light");

    public final ValueFloat range = new ValueFloat("range", 12F, 0.1F, 128F);
    public final ValueFloat width = new ValueFloat("width", 2F, 0.05F, 64F);
    public final ValueFloat height = new ValueFloat("height", 2F, 0.05F, 64F);
    public final ValueFloat spread = new ValueFloat("spread", 45F, 2F, 60F);
    public final ValueFloat softness = new ValueFloat("softness", 0.15F, 0.01F, 1F);
    public final ValueFloat roll = new ValueFloat("roll", 0F, -180F, 180F);

    public final ValueLink cookie = new ValueLink("cookie", null);
    public final ValueFloat cookieRotation = new ValueFloat("cookie_rotation", 0F, 0F, 360F);
    public final ValueFloat cookieScale = new ValueFloat("cookie_scale", 1F, 0.1F, 4F);
    public final ValueBoolean cookieInvert = new ValueBoolean("cookie_invert", false);

    public AreaLightForm()
    {
        this.addLightValue(this.range);
        this.addLightValue(this.width);
        this.addLightValue(this.height);
        this.addLightValue(this.spread);
        this.addLightValue(this.softness);
        this.addLightValue(this.roll);
        this.addCommonLightValues();
        this.addLightValue(this.cookie);
        this.addLightValue(this.cookieRotation);
        this.addLightValue(this.cookieScale);
        this.addLightValue(this.cookieInvert);
    }

    @Override
    protected String getDefaultDisplayName()
    {
        return "Area light";
    }
}
