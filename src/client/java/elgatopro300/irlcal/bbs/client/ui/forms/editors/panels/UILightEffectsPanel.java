package elgatopro300.irlcal.bbs.client.ui.forms.editors.panels;

import elgatopro300.irlcal.bbs.IrliteConfig;
import elgatopro300.irlcal.bbs.client.light.LightEffectsRegistration;
import elgatopro300.irlcal.bbs.client.ui.IRLightsUIKeys;
import elgatopro300.irlcal.bbs.forms.LightEffects;
import elgatopro300.irlcal.bbs.forms.LightForm;

import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.settings.values.numeric.ValueBoolean;
import mchorse.bbs_mod.settings.values.numeric.ValueFloat;
import mchorse.bbs_mod.ui.forms.editors.forms.UIForm;
import mchorse.bbs_mod.ui.forms.editors.panels.UIFormPanel;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIButton;
import mchorse.bbs_mod.ui.framework.elements.buttons.UICirculate;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.utils.UI;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * A light's own volumetric settings (one tab) or its own outline settings plus the
 * outline replay list (the other tab). Shared by the point light and spotlight editors.
 *
     * <p>With the "own settings" switch off the light follows the global IRLights settings
     * unless numeric keyframes activate that section. "Copy global settings" seeds it from
 * the current globals and switches the light over, so tweaking from the global look is
 * one click. Every number here is also a track in the replay's Light tab.</p>
 */
public final class UILightEffectsPanel<T extends LightForm> extends UIFormPanel<T>
{
    private final List<Runnable> refresh = new ArrayList<>();
    private final List<UIElement> outlineControls = new ArrayList<>();
    private final LightReplayWidgets outlineReplays;

    /**
     * @param vl true = the volumetric tab, false = the outline tab
     */
    public UILightEffectsPanel(UIForm editor, boolean vl)
    {
        super(editor);

        if (vl)
        {
            this.outlineReplays = null;

            UIElement[] beam = {
                UI.label(IRLightsUIKeys.FORM_EFFECTS_VL_HINT),
                this.toggle(IRLightsUIKeys.FORM_EFFECTS_OWN_VL, (e) -> e.customVl),
                new UIButton(IRLightsUIKeys.FORM_EFFECTS_COPY_GLOBALS, (b) ->
                {
                    LightEffectsRegistration.copyGlobals(this.form.effects, true);
                    this.refreshAll();
                }),
                this.toggle(IRLightsUIKeys.FORM_EFFECTS_BEAM, (e) -> e.vlEnabled),
                UI.label(IRLightsUIKeys.FORM_EFFECTS_BEAM_INTENSITY), this.trackpad((e) -> e.vlIntensity, 0, 5),
                UI.label(IRLightsUIKeys.FORM_EFFECTS_MAX_DISTANCE), this.trackpad((e) -> e.vlMaxDist, 1, 256),
                this.toggle(IRLightsUIKeys.FORM_EFFECTS_BEAM_SHADOWS, (e) -> e.vlShadows),
                UI.label(IRLightsUIKeys.FORM_EFFECTS_TIP_GLOW), this.trackpad((e) -> e.vlTipBoost, 0, 4),
                UI.label(IRLightsUIKeys.FORM_EFFECTS_TIP_RADIUS), this.trackpad((e) -> e.vlTipRadius, 0.01, 4)
            };
            UIElement[] noise = {
                this.toggle(IRLightsUIKeys.FORM_EFFECTS_BEAM_NOISE, (e) -> e.vlNoise),
                UI.label(IRLightsUIKeys.FORM_EFFECTS_NOISE_AMOUNT), this.trackpad((e) -> e.vlNoiseAmount, 0, 1),
                UI.label(IRLightsUIKeys.FORM_EFFECTS_NOISE_SCALE), this.trackpad((e) -> e.vlNoiseScale, 0.01, 6),
                UI.label(IRLightsUIKeys.FORM_EFFECTS_DRIFT_SPEED), this.trackpad((e) -> e.vlNoiseSpeed, 0, 3),
                UI.label(IRLightsUIKeys.FORM_EFFECTS_NOISE_MORPH), this.trackpad((e) -> e.vlNoiseMorph, 0, 3)
            };

            this.layout(IRLightsUIKeys.FORM_VOLUMETRIC_THIS, beam, IRLightsUIKeys.FORM_SECTION_BEAM_NOISE, noise, null, null);
        }
        else
        {
            UICirculate target = new UICirculate((c) -> this.form.effects.outlineTarget.set(c.getValue()));

            target.addLabel(IRLightsUIKeys.FORM_EFFECTS_DRAW_ON_ALL);
            target.addLabel(IRLightsUIKeys.FORM_EFFECTS_DRAW_ON_ENTITIES);
            target.addLabel(IRLightsUIKeys.FORM_EFFECTS_DRAW_ON_BLOCKS);
            this.refresh.add(() -> target.setValue(this.form.effects.outlineTarget.get()));

            this.outlineReplays = new LightReplayWidgets(this,
                IRLightsUIKeys.FORM_REPLAYS_OUTLINE_ONLY, IRLightsUIKeys.FORM_REPLAYS_CHOOSE_OUTLINED,
                () -> this.form.effects.selectedReplays, () -> this.form.effects.outlineReplays);

            UIElement[] rim = {
                UI.label(() -> this.form.effects.customOutline.get()
                    ? IRLightsUIKeys.FORM_EFFECTS_OWN_OUTLINE_ACTIVE.get()
                    : (IrliteConfig.outline()
                        ? IRLightsUIKeys.FORM_EFFECTS_GLOBAL_OUTLINE_ON.get()
                        : IRLightsUIKeys.FORM_EFFECTS_GLOBAL_OUTLINE_OFF.get())),
                this.toggle(IRLightsUIKeys.FORM_EFFECTS_OWN_OUTLINE, (e) -> e.customOutline),
                new UIButton(IRLightsUIKeys.FORM_EFFECTS_COPY_GLOBALS, (b) ->
                {
                    LightEffectsRegistration.copyGlobals(this.form.effects, false);
                    this.refreshAll();
                }),
                this.toggle(IRLightsUIKeys.FORM_EFFECTS_OUTLINE, (e) -> e.outline),
                target,
                UI.label(IRLightsUIKeys.FORM_EFFECTS_STRENGTH), this.trackpad((e) -> e.outlineStrength, 0, 3),
                UI.label(IRLightsUIKeys.FORM_EFFECTS_THICKNESS), this.trackpad((e) -> e.outlinePixelSize, 0, 6),
                UI.label(IRLightsUIKeys.FORM_EFFECTS_FRESNEL_FALLOFF), this.trackpad((e) -> e.outlineFresnel, 1, 4),
                UI.label(IRLightsUIKeys.FORM_EFFECTS_BACKLIGHT_RIM), this.trackpad((e) -> e.outlineBack, 0, 2)
            };
            UIElement[] extras = {
                this.toggle(IRLightsUIKeys.FORM_EFFECTS_FRONT_CATCH_LIGHT, (e) -> e.outlineFront),
                UI.label(IRLightsUIKeys.FORM_EFFECTS_FRONT_STRENGTH), this.trackpad((e) -> e.outlineFrontStrength, 0, 1.5),
                this.toggle(IRLightsUIKeys.FORM_EFFECTS_INNER_GLOW, (e) -> e.outlineGlow),
                UI.label(IRLightsUIKeys.FORM_EFFECTS_GLOW_STRENGTH), this.trackpad((e) -> e.outlineGlowStrength, 0, 0.75)
            };

            /* Inherited values are inactive: don't present local controls as working overrides. */
            for (int i = 3; i < rim.length; i++)
            {
                this.ownOutlineOnly(rim[i]);
            }
            for (UIElement element : extras)
            {
                this.ownOutlineOnly(element);
            }

            this.layout(IRLightsUIKeys.FORM_OUTLINE_THIS, rim, IRLightsUIKeys.FORM_SECTION_FRONT_RIM_GLOW, extras, IRLightsUIKeys.FORM_SECTION_REPLAYS, this.outlineReplays.elements());
        }
    }

    private void ownOutlineOnly(UIElement element)
    {
        this.outlineControls.add(element);
    }

    private void layout(IKey first, UIElement[] a, IKey second, UIElement[] b, IKey third, UIElement[] c)
    {
        // Collapsible sections need BBS's UISection (newer builds only); see IrliteBbsCompat.
        if (IrliteBbsCompat.SECTIONS)
        {
            this.options.add(IrliteFormSections.section(first, a), IrliteFormSections.spaced(second, b));

            if (c != null)
            {
                this.options.add(IrliteFormSections.spaced(third, c));
            }
        }
        else
        {
            this.options.add(a);
            this.options.add(b);

            if (c != null)
            {
                this.options.add(c);
            }
        }
    }

    private UIToggle toggle(IKey label, Function<LightEffects, ValueBoolean> value)
    {
        UIToggle toggle = new UIToggle(label, (b) -> value.apply(this.form.effects).set(b.getValue()));

        this.refresh.add(() -> toggle.setValue(value.apply(this.form.effects).get()));

        return toggle;
    }

    private UITrackpad trackpad(Function<LightEffects, ValueFloat> value, double min, double max)
    {
        UITrackpad trackpad = IrliteTrackpads.create((v) -> value.apply(this.form.effects).set(v.floatValue()), min, max);

        this.refresh.add(() -> trackpad.setValue(value.apply(this.form.effects).get()));

        return trackpad;
    }

    private void refreshAll()
    {
        for (Runnable runnable : this.refresh)
        {
            runnable.run();
        }

        if (this.outlineReplays != null)
        {
            this.outlineReplays.refresh();
        }
    }

    @Override
    public void render(UIContext context)
    {
        if (this.form != null)
        {
            for (UIElement element : this.outlineControls)
            {
                element.setEnabled(this.form.effects.customOutline.get());
            }
        }

        super.render(context);
    }

    @Override
    public void startEdit(T form)
    {
        super.startEdit(form);

        this.refreshAll();
    }
}
