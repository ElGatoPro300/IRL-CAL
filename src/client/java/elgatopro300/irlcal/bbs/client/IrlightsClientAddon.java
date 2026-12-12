package elgatopro300.irlcal.bbs.client;

import elgatopro300.irlcal.bbs.client.forms.AreaLightFormRenderer;
import elgatopro300.irlcal.bbs.client.forms.PointLightFormRenderer;
import elgatopro300.irlcal.bbs.client.forms.SpotlightFormRenderer;
import elgatopro300.irlcal.bbs.client.ui.forms.editors.forms.UIAreaLightForm;
import elgatopro300.irlcal.bbs.client.ui.forms.editors.forms.UIPointLightForm;
import elgatopro300.irlcal.bbs.client.ui.forms.editors.forms.UISpotlightForm;
import elgatopro300.irlcal.bbs.client.ui.replays.LightKeyframeRanges;
import elgatopro300.irlcal.bbs.client.ui.replays.LightTrackLayout;
import elgatopro300.irlcal.bbs.client.ui.replays.UILightFloatKeyframeFactory;
import elgatopro300.irlcal.bbs.client.ui.replays.UIReplaySelectionKeyframeFactory;
import elgatopro300.irlcal.bbs.forms.AreaLightForm;
import elgatopro300.irlcal.bbs.forms.PointLightForm;
import elgatopro300.irlcal.bbs.forms.SpotlightForm;

import mchorse.bbs_mod.api.AddonContext;
import mchorse.bbs_mod.api.BBSAddonMod;
import mchorse.bbs_mod.api.Subscribe;
import mchorse.bbs_mod.api.client.events.RegisterFormEditorsEvent;
import mchorse.bbs_mod.api.client.events.RegisterFormRenderersEvent;
import mchorse.bbs_mod.api.client.events.RegisterFormSectionsEvent;
import mchorse.bbs_mod.api.client.events.RegisterKeyframeEditorsEvent;
import mchorse.bbs_mod.api.client.events.RegisterL10nEvent;
import mchorse.bbs_mod.api.client.events.RegisterTrackPresentationEvent;
import mchorse.bbs_mod.resources.Link;

public class IrlightsClientAddon implements BBSAddonMod
{
    /* CML 3.0-beta-12 renumbered BBSApi.VERSION back to 1; asking for 3 makes AddonLoader reject this addon,
     * so no renderer or editor is registered and forms of this addon crash CML with a null renderer */
    @Override
    public int requiredApiVersion()
    {
        return 1;
    }

    @Override
    public void initialize(AddonContext context)
    {
        BbsApiHooks.register();
    }

    @Subscribe
    public void registerFormSections(RegisterFormSectionsEvent event)
    {
        event.registerExtraForm(PointLightForm::new);
        event.registerExtraForm(SpotlightForm::new);
        event.registerExtraForm(AreaLightForm::new);
    }

    @Subscribe
    public void registerLanguages(RegisterL10nEvent event)
    {
        event.l10n.registerOne(language -> new Link("irlite", "strings/" + language + ".json"));
    }

    @Subscribe
    public void registerTrackPresentations(RegisterTrackPresentationEvent event)
    {
        LightTrackLayout.registerPresentations(event);
    }

    @Subscribe
    public void registerKeyframeEditors(RegisterKeyframeEditorsEvent event)
    {
        event.registerProperty("outline_replays", UIReplaySelectionKeyframeFactory::new);
        event.registerProperty("light_replays", UIReplaySelectionKeyframeFactory::new);

        for (String name : LightKeyframeRanges.names())
        {
            event.registerProperty(name, UILightFloatKeyframeFactory::create);
        }
    }

    @Subscribe
    public void registerRenderers(RegisterFormRenderersEvent event)
    {
        event.register(PointLightForm.class, PointLightFormRenderer::new);
        event.register(SpotlightForm.class, SpotlightFormRenderer::new);
        event.register(AreaLightForm.class, AreaLightFormRenderer::new);
    }

    @Subscribe
    public void registerEditors(RegisterFormEditorsEvent event)
    {
        event.register(PointLightForm.class, UIPointLightForm::new);
        event.register(SpotlightForm.class, UISpotlightForm::new);
        event.register(AreaLightForm.class, UIAreaLightForm::new);
    }
}
