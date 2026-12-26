package elgatopro300.irlcal.bbs.forms;

import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;

public class PointLightForm extends LightForm
{
    public static final Link FORM_ID = new Link("irlite", "point_light");

    public final ValueFloat radius = new ValueFloat("radius", 6F, 0.1F, 128F);
    /** The part of the radius, at its end, in which the light fades in a straight line. 0 is the usual curve. */
    public final ValueFloat fade = new ValueFloat("fade", 0F, 0F, 1F);

    public PointLightForm()
    {
        this.addLightValue(this.radius);
        this.addLightValue(this.fade);
        this.addCommonLightValues();
    }

    @Override
    protected String getDefaultDisplayName()
    {
        return "Point light";
    }
}
