package elgatopro300.irlcal.bbs.client.ui.forms.editors.forms;

import elgatopro300.irlcal.bbs.client.ui.IRLightsUIKeys;
import elgatopro300.irlcal.bbs.client.ui.forms.editors.panels.UIAreaLightFormPanel;
import elgatopro300.irlcal.bbs.client.ui.forms.editors.panels.UILightEffectsPanel;
import elgatopro300.irlcal.bbs.forms.AreaLightForm;

import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.utils.icons.Icons;

public class UIAreaLightForm extends UIForm<AreaLightForm>
{
    public UIAreaLightForm()
    {
        super();

        this.defaultPanel = new UIAreaLightFormPanel(this);

        this.registerPanel(this.defaultPanel, IRLightsUIKeys.FORM_AREA_LIGHT, Icons.BLOCK);
        this.registerPanel(new UILightEffectsPanel<>(this, true), IRLightsUIKeys.FORM_VOLUMETRIC_THIS, Icons.SUN);
        this.registerPanel(new UILightEffectsPanel<>(this, false), IRLightsUIKeys.FORM_OUTLINE_THIS, Icons.OUTLINE);
        this.registerDefaultPanels();
    }
}
