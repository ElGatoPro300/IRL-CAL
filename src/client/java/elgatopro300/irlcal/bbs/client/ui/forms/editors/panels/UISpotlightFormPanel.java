package elgatopro300.irlcal.bbs.client.ui.forms.editors.panels;

import elgatopro300.irlcal.bbs.client.runtime.ClientRuntime;
import elgatopro300.irlcal.bbs.client.ui.IRLightsUIKeys;
import elgatopro300.irlcal.bbs.forms.SpotlightForm;

import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.input.UIColor;
import mchorse.bbs_mod.ui.framework.elements.input.UITexturePicker;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.utils.UI;
import mchorse.bbs_mod.utils.colors.Color;

public class UISpotlightFormPanel extends UIFormPanel<SpotlightForm>
{
    public UIColor color;
    public UITrackpad intensity;
    public UITrackpad range;
    public UITrackpad radius;
    public UITrackpad innerRadius;
    public UITrackpad fade;
    public UIToggle softCone;
    public UITrackpad beamStrength;
    public UITrackpad anisotropy;
    public UITrackpad vlDensity;
    public UITrackpad bulbSize;
    public UIToggle entitiesOnly;
    public UIToggle blocksOnly;
    public UIToggle shadows;
    public LightReplayWidgets lightReplays;

    public UIButton cookiePick;
    public UITrackpad cookieRotation;
    public UITrackpad cookieScale;
    public UIToggle cookieInvert;

    public UISpotlightFormPanel(UIForm editor)
    {
        super(editor);

        this.color = new UIColor((c) -> this.form.color.set(Color.rgba(c))).withAlpha();
        this.intensity = IrliteTrackpads.create((v) -> this.form.intensity.set(v.floatValue()), 0, 20);
        this.range = IrliteTrackpads.create((v) -> this.form.range.set(v.floatValue()), 0.1, 128);
        this.radius = IrliteTrackpads.create((v) -> this.form.radius.set(v.floatValue()), 1, 179);
        this.innerRadius = IrliteTrackpads.create((v) -> this.form.innerRadius.set(v.floatValue()), 1, 179);
        this.fade = IrliteTrackpads.create((v) -> this.form.fade.set(v.floatValue()), 0, 1);
        this.fade.tooltip(IRLightsUIKeys.FORM_FADE_TOOLTIP);
        this.softCone = new UIToggle(IRLightsUIKeys.FORM_SOFT_CONE, (b) -> this.form.softCone.set(b.getValue()));
        this.softCone.tooltip(IRLightsUIKeys.FORM_SOFT_CONE_TOOLTIP);
        this.beamStrength = IrliteTrackpads.create((v) -> this.form.beamStrength.set(v.floatValue()), 0, 50);
        this.anisotropy = IrliteTrackpads.create((v) -> this.form.anisotropy.set(v.floatValue()), -0.95, 0.95);
        this.vlDensity = IrliteTrackpads.create((v) -> this.form.vlDensity.set(v.floatValue()), 0.005, 0.5);
        this.bulbSize = IrliteTrackpads.create((v) -> this.form.bulbSize.set(v.floatValue()), 0, 2);
        // "Entities only" and "Blocks only" are mutually exclusive (both on = light lights nothing).
        this.entitiesOnly = new UIToggle(IRLightsUIKeys.FORM_ENTITIES_ONLY, (b) -> {
            this.form.entitiesOnly.set(b.getValue());
            if (b.getValue())
            {
                this.form.blocksOnly.set(false);
                this.blocksOnly.setValue(false);
            }
        });
        this.blocksOnly = new UIToggle(IRLightsUIKeys.FORM_BLOCKS_ONLY, (b) -> {
            this.form.blocksOnly.set(b.getValue());
            if (b.getValue())
            {
                this.form.entitiesOnly.set(false);
                this.entitiesOnly.setValue(false);
            }
        });
        this.shadows = new UIToggle(IRLightsUIKeys.FORM_SHADOWS, (b) -> this.form.shadows.set(b.getValue()));
        // Light linking restricts diffuse and specular; Outline has its own independent list.
        this.lightReplays = new LightReplayWidgets(this, IRLightsUIKeys.FORM_REPLAYS_LIGHT_ONLY, IRLightsUIKeys.FORM_REPLAYS_CHOOSE_LIT,
            () -> this.form.effects.selectedLightReplays, () -> this.form.effects.lightReplays);

        // Gobo / cookie: a projected grayscale mask (white = pass, black = block).
        // OFF until a texture is picked. All four fields keyframe in the film editor.
        this.cookiePick = new UIButton(IRLightsUIKeys.FORM_COOKIE_TEXTURE, (b) ->
            UITexturePicker.open(this.getContext(), this.form.cookie.get(), (l) -> this.form.cookie.set(l)));
        this.cookieRotation = IrliteTrackpads.create((v) -> this.form.cookieRotation.set(v.floatValue()), 0, 360);
        this.cookieScale = IrliteTrackpads.create((v) -> this.form.cookieScale.set(v.floatValue()), 0.1, 4);
        this.cookieInvert = new UIToggle(IRLightsUIKeys.FORM_COOKIE_INVERT, (b) -> this.form.cookieInvert.set(b.getValue()));

        // Collapsible sections need BBS's UISection (newer 2.3.x builds only). On older
        // BBS the class is absent, so fall back to a flat option list — see IrliteBbsCompat.
        if (IrliteBbsCompat.SECTIONS)
        {
            this.options.add(
                IrliteFormSections.section(IRLightsUIKeys.FORM_SECTION_LIGHT,
                    UI.label(IRLightsUIKeys.FORM_COLOR), this.color,
                    UI.label(IRLightsUIKeys.FORM_INTENSITY), this.intensity,
                    UI.label(IRLightsUIKeys.FORM_RANGE), this.range,
                    UI.label(IRLightsUIKeys.FORM_RADIUS), this.radius,
                    UI.label(IRLightsUIKeys.FORM_INNER_RADIUS), this.innerRadius,
                    UI.label(IRLightsUIKeys.FORM_FADE), this.fade,
                    this.softCone
                ),
                IrliteFormSections.spaced(IRLightsUIKeys.FORM_SECTION_VOLUMETRIC,
                    UI.label(IRLightsUIKeys.FORM_BEAM_STRENGTH), this.beamStrength,
                    UI.label(IRLightsUIKeys.FORM_ANISOTROPY), this.anisotropy,
                    UI.label(IRLightsUIKeys.FORM_VL_DENSITY), this.vlDensity
                ),
                IrliteFormSections.spaced(IRLightsUIKeys.FORM_SECTION_SHADOWS,
                    this.shadows,
                    UI.label(IRLightsUIKeys.FORM_BULB_SIZE), this.bulbSize
                ),
                IrliteFormSections.spaced(IRLightsUIKeys.FORM_SECTION_AFFECTS, this.entitiesOnly, this.blocksOnly,
                    this.lightReplays.elements()[0], this.lightReplays.elements()[1], this.lightReplays.elements()[2]),
                IrliteFormSections.spaced(IRLightsUIKeys.FORM_SECTION_COOKIE,
                    this.cookiePick,
                    UI.label(IRLightsUIKeys.FORM_COOKIE_ROTATION), this.cookieRotation,
                    UI.label(IRLightsUIKeys.FORM_COOKIE_SCALE), this.cookieScale,
                    this.cookieInvert
                )
            );
        }
        else
        {
            this.options.add(UI.label(IRLightsUIKeys.FORM_COLOR), this.color);
            this.options.add(UI.label(IRLightsUIKeys.FORM_INTENSITY), this.intensity);
            this.options.add(UI.label(IRLightsUIKeys.FORM_RANGE), this.range);
            this.options.add(UI.label(IRLightsUIKeys.FORM_RADIUS), this.radius);
            this.options.add(UI.label(IRLightsUIKeys.FORM_INNER_RADIUS), this.innerRadius);
            this.options.add(UI.label(IRLightsUIKeys.FORM_FADE), this.fade);
            this.options.add(this.softCone);
            this.options.add(UI.label(IRLightsUIKeys.FORM_BEAM_STRENGTH), this.beamStrength);
            this.options.add(UI.label(IRLightsUIKeys.FORM_ANISOTROPY), this.anisotropy);
            this.options.add(UI.label(IRLightsUIKeys.FORM_VL_DENSITY), this.vlDensity);
            this.options.add(UI.label(IRLightsUIKeys.FORM_BULB_SIZE), this.bulbSize);
            this.options.add(this.entitiesOnly);
            this.options.add(this.blocksOnly);
            this.options.add(this.shadows);
            this.options.add(this.lightReplays.elements());
            this.options.add(UI.label(IRLightsUIKeys.FORM_SECTION_COOKIE), this.cookiePick);
            this.options.add(UI.label(IRLightsUIKeys.FORM_COOKIE_ROTATION), this.cookieRotation);
            this.options.add(UI.label(IRLightsUIKeys.FORM_COOKIE_SCALE), this.cookieScale);
            this.options.add(this.cookieInvert);
        }
    }

    /** Live-sync of the shape trackpads while a guide handle is dragged in the viewport. */
    public void syncLightShape(SpotlightForm form)
    {
        if (this.form != form)
        {
            return;
        }

        this.range.setValue(form.range.get());
        this.radius.setValue(form.radius.get());
        this.innerRadius.setValue(form.innerRadius.get());
    }

    @Override
    public void startEdit(SpotlightForm form)
    {
        super.startEdit(form);

        ClientRuntime.get().spotGuide().bindPanel(this);

        this.color.setColor(form.color.get().getARGBColor());
        this.intensity.setValue(form.intensity.get());
        this.range.setValue(form.range.get());
        this.radius.setValue(form.radius.get());
        this.innerRadius.setValue(form.innerRadius.get());
        this.fade.setValue(form.fade.get());
        this.softCone.setValue(form.softCone.get());
        this.beamStrength.setValue(form.beamStrength.get());
        this.anisotropy.setValue(form.anisotropy.get());
        this.vlDensity.setValue(form.vlDensity.get());
        this.bulbSize.setValue(form.bulbSize.get());
        this.entitiesOnly.setValue(form.entitiesOnly.get());
        this.blocksOnly.setValue(form.blocksOnly.get());
        this.shadows.setValue(form.shadows.get());
        this.lightReplays.refresh();
        this.cookieRotation.setValue(form.cookieRotation.get());
        this.cookieScale.setValue(form.cookieScale.get());
        this.cookieInvert.setValue(form.cookieInvert.get());
    }
}
