package elgatopro300.irlcal.bbs.client.ui.forms.editors.forms;

import elgatopro300.irlcal.bbs.client.ui.IRLightsUIKeys;
import elgatopro300.irlcal.bbs.client.ui.forms.editors.panels.UILightEffectsPanel;
import elgatopro300.irlcal.bbs.client.ui.forms.editors.panels.UIPointLightFormPanel;
import elgatopro300.irlcal.bbs.forms.PointLightForm;

import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.utils.icons.Icons;

public class UIPointLightForm extends UIForm<PointLightForm>
{
    public UIPointLightForm()
    {
        super();

        this.defaultPanel = new UIPointLightFormPanel(this);

        this.registerPanel(this.defaultPanel, IRLightsUIKeys.FORM_POINT_LIGHT, Icons.LIGHT);
        this.registerPanel(new UILightEffectsPanel<>(this, true), IRLightsUIKeys.FORM_VOLUMETRIC_THIS, Icons.SUN);
        this.registerPanel(new UILightEffectsPanel<>(this, false), IRLightsUIKeys.FORM_OUTLINE_THIS, Icons.OUTLINE);
        this.registerDefaultPanels();
    }
}
