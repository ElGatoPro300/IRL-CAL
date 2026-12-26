package elgatopro300.irlcal.bbs.client.ui.replays;

import elgatopro300.irlcal.bbs.forms.AreaLightForm;
import elgatopro300.irlcal.bbs.forms.LightForm;
import elgatopro300.irlcal.bbs.forms.SpotlightForm;

import mchorse.bbs_mod.api.client.events.RegisterTrackPresentationEvent;
import mchorse.bbs_mod.api.replays.TrackPresentation;
import mchorse.bbs_mod.forms.FormUtils;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframeSheet;
import mchorse.bbs_mod.ui.utils.icons.Icon;
import mchorse.bbs_mod.ui.utils.icons.Icons;

import java.util.Map;

/**
 * Light-only keyframe track decoration and BBS timeline category/hierarchy registration.
 */
public final class LightTrackLayout
{
    private static final String GROUP_LIGHT = "irlite:light";
    private static final String GROUP_VOLUMETRIC = "irlite:volumetric";
    private static final String GROUP_SHADOWS = "irlite:shadows";
    private static final String GROUP_OUTLINE = "irlite:outline";
    private static final String GROUP_COOKIE = "irlite:cookie";
    private static final String GROUP_AFFECTS = "irlite:affects";

    private record Style(int color, Icon icon, String labelKey)
    {}

    private static final Map<String, Style> COMMON = Map.ofEntries(
        Map.entry("color", new Style(0xffd27f, Icons.COLOR, "irlights.form.color")),
        Map.entry("intensity", new Style(0xffb347, Icons.SUN, "irlights.form.intensity")),
        Map.entry("beam_strength", new Style(0x44ddee, Icons.FADING, "irlights.form.beam_strength")),
        Map.entry("anisotropy", new Style(0x66ccff, Icons.ARC, "irlights.form.anisotropy")),
        Map.entry("vl_density", new Style(0x33ccaa, Icons.DROP, "irlights.form.vl_density")),
        Map.entry("shadows", new Style(0x9b6dff, Icons.OUTLINE_SPHERE, "irlights.form.shadows")),
        Map.entry("bulb_size", new Style(0xb48cff, Icons.CIRCLE, "irlights.form.bulb_size")),
        Map.entry("entities_only", new Style(0xff5fa2, Icons.PLAYER, "irlights.form.entities_only")),
        Map.entry("blocks_only", new Style(0xffaa33, Icons.BLOCK, "irlights.form.blocks_only")),
        Map.entry("custom_outline", new Style(0x9b6dff, Icons.OUTLINE, "irlights.form.effects.own_outline")),
        Map.entry("outline", new Style(0xb58cff, Icons.OUTLINE, "irlights.form.effects.outline")),
        Map.entry("outline_target", new Style(0xa77dff, Icons.POINTER, "irlights.config.outline.outline_target")),
        Map.entry("outline_strength", new Style(0xc29aff, Icons.GRAPH, "irlights.form.effects.strength")),
        Map.entry("outline_pixel_size", new Style(0xb58cff, Icons.OUTLINE, "irlights.form.effects.thickness")),
        Map.entry("outline_fresnel", new Style(0x8f6be8, Icons.ARC, "irlights.form.effects.fresnel_falloff")),
        Map.entry("outline_back", new Style(0x7d5bd1, Icons.ARROW_LEFT, "irlights.form.effects.backlight_rim")),
        Map.entry("outline_front", new Style(0xc7a6ff, Icons.ARROW_RIGHT, "irlights.form.effects.front_catch_light")),
        Map.entry("outline_front_strength", new Style(0xd0b3ff, Icons.ARROW_RIGHT, "irlights.form.effects.front_strength")),
        Map.entry("outline_glow", new Style(0xd9c2ff, Icons.SUN, "irlights.form.effects.inner_glow")),
        Map.entry("outline_glow_strength", new Style(0xe1d0ff, Icons.SUN, "irlights.form.effects.glow_strength")),
        Map.entry("custom_vl", new Style(0x22bbdd, Icons.SUN, "irlights.form.effects.own_vl")),
        Map.entry("vl_enabled", new Style(0x22bbdd, Icons.SUN, "irlights.form.effects.beam")),
        Map.entry("vl_intensity", new Style(0x33c4ee, Icons.SUN, "irlights.form.effects.beam_intensity")),
        Map.entry("vl_max_dist", new Style(0x44ccee, Icons.LINE, "irlights.form.effects.max_distance")),
        Map.entry("vl_tip_boost", new Style(0x55ddee, Icons.SUN, "irlights.form.effects.tip_glow")),
        Map.entry("vl_tip_radius", new Style(0x55ddee, Icons.CIRCLE, "irlights.form.effects.tip_radius")),
        Map.entry("vl_noise", new Style(0x33ccaa, Icons.PARTICLE, "irlights.form.effects.beam_noise")),
        Map.entry("vl_noise_amount", new Style(0x33ccaa, Icons.PARTICLE, "irlights.form.effects.noise_amount")),
        Map.entry("vl_noise_scale", new Style(0x3fd6b8, Icons.SCALE, "irlights.form.effects.noise_scale")),
        Map.entry("vl_noise_speed", new Style(0x4be0c4, Icons.ARROW_RIGHT, "irlights.form.effects.drift_speed")),
        Map.entry("vl_noise_morph", new Style(0x57e8cc, Icons.REFRESH, "irlights.form.effects.noise_morph")),
        Map.entry("vl_shadows", new Style(0x66aadd, Icons.OUTLINE_SPHERE, "irlights.form.effects.beam_shadows")),
        Map.entry("selected_light_replays", new Style(0xffaa33, Icons.PLAYER, "irlights.form.replays.light_only")),
        Map.entry("light_replays", new Style(0xffc266, Icons.PLAYER, "irlights.form.section.replays")),
        Map.entry("selected_replays", new Style(0xff5fa2, Icons.OUTLINE, "irlights.form.replays.outline_only")),
        Map.entry("outline_replays", new Style(0xff8fbd, Icons.OUTLINE, "irlights.form.section.replays"))
    );

    private static final Map<String, Style> POINT = Map.ofEntries(
        Map.entry("radius", new Style(0xff9a3c, Icons.SPHERE, "irlights.form.radius")),
        Map.entry("fade", new Style(0xffb070, Icons.FADING, "irlights.form.fade"))
    );

    private static final Map<String, Style> SPOT = Map.ofEntries(
        Map.entry("range", new Style(0xff9a3c, Icons.LINE, "irlights.form.range")),
        Map.entry("radius", new Style(0xffc06a, Icons.FRUSTUM, "irlights.form.radius")),
        Map.entry("inner_radius", new Style(0xffcf8a, Icons.FRUSTUM, "irlights.form.inner_radius")),
        Map.entry("fade", new Style(0xffb070, Icons.FADING, "irlights.form.fade")),
        Map.entry("soft_cone", new Style(0xffd9a0, Icons.FRUSTUM, "irlights.form.soft_cone")),
        Map.entry("cookie", new Style(0x7ddc5a, Icons.IMAGE, "irlights.form.cookie_texture")),
        Map.entry("cookie_rotation", new Style(0x9be877, Icons.ORBIT, "irlights.form.cookie_rotation")),
        Map.entry("cookie_scale", new Style(0x8fe066, Icons.SCALE, "irlights.form.cookie_scale")),
        Map.entry("cookie_invert", new Style(0xa8f08a, Icons.EXCHANGE, "irlights.form.cookie_invert"))
    );

    private static final Map<String, Style> AREA = Map.ofEntries(
        Map.entry("range", new Style(0xff9a3c, Icons.LINE, "irlights.form.range")),
        Map.entry("width", new Style(0xffc06a, Icons.SCALE, "irlights.form.width")),
        Map.entry("height", new Style(0xffcf8a, Icons.SCALE, "irlights.form.height")),
        Map.entry("spread", new Style(0xffb85c, Icons.FRUSTUM, "irlights.form.spread")),
        Map.entry("softness", new Style(0xffd699, Icons.FADING, "irlights.form.softness")),
        Map.entry("roll", new Style(0xffe0b3, Icons.ORBIT, "irlights.form.roll")),
        Map.entry("cookie", new Style(0x7ddc5a, Icons.IMAGE, "irlights.form.cookie_texture")),
        Map.entry("cookie_rotation", new Style(0x9be877, Icons.ORBIT, "irlights.form.cookie_rotation")),
        Map.entry("cookie_scale", new Style(0x8fe066, Icons.SCALE, "irlights.form.cookie_scale")),
        Map.entry("cookie_invert", new Style(0xa8f08a, Icons.EXCHANGE, "irlights.form.cookie_invert"))
    );

    private LightTrackLayout()
    {}

    /** Registers categorized, ordered, and nested track presentations for BBS's replay timeline. */
    public static void registerPresentations(RegisterTrackPresentationEvent event)
    {
        /* Light & shape */
        reg(event, "intensity", "irlights.form.intensity", 0xffb347, GROUP_LIGHT, "irlights.form.section.light", "", 10);
        reg(event, "range", "irlights.form.range", 0xff9a3c, GROUP_LIGHT, "irlights.form.section.light", "", 20);
        reg(event, "radius", "irlights.form.radius", 0xffc06a, GROUP_LIGHT, "irlights.form.section.light", "", 30);
        reg(event, "inner_radius", "irlights.form.inner_radius", 0xffcf8a, GROUP_LIGHT, "irlights.form.section.light", "", 40);
        reg(event, "fade", "irlights.form.fade", 0xffb070, GROUP_LIGHT, "irlights.form.section.light", "", 42);
        reg(event, "soft_cone", "irlights.form.soft_cone", 0xffd9a0, GROUP_LIGHT, "irlights.form.section.light", "", 44);
        reg(event, "spread", "irlights.form.spread", 0xffb85c, GROUP_LIGHT, "irlights.form.section.light", "", 50);
        reg(event, "softness", "irlights.form.softness", 0xffd699, GROUP_LIGHT, "irlights.form.section.light", "", 60);
        reg(event, "roll", "irlights.form.roll", 0xffe0b3, GROUP_LIGHT, "irlights.form.section.light", "", 70);

        /* Volumetric & beam noise */
        reg(event, "beam_strength", "irlights.form.beam_strength", 0x44ddee, GROUP_VOLUMETRIC, "irlights.form.section.volumetric", "", 100);
        reg(event, "anisotropy", "irlights.form.anisotropy", 0x66ccff, GROUP_VOLUMETRIC, "irlights.form.section.volumetric", "", 110);
        reg(event, "vl_density", "irlights.form.vl_density", 0x33ccaa, GROUP_VOLUMETRIC, "irlights.form.section.volumetric", "", 120);
        reg(event, "custom_vl", "irlights.form.effects.own_vl", 0x22bbdd, GROUP_VOLUMETRIC, "irlights.form.section.volumetric", "", 130);
        reg(event, "vl_enabled", "irlights.form.effects.beam", 0x22bbdd, GROUP_VOLUMETRIC, "irlights.form.section.volumetric", "custom_vl", 131);
        reg(event, "vl_intensity", "irlights.form.effects.beam_intensity", 0x33c4ee, GROUP_VOLUMETRIC, "irlights.form.section.volumetric", "custom_vl", 132);
        reg(event, "vl_max_dist", "irlights.form.effects.max_distance", 0x44ccee, GROUP_VOLUMETRIC, "irlights.form.section.volumetric", "custom_vl", 133);
        reg(event, "vl_shadows", "irlights.form.effects.beam_shadows", 0x66aadd, GROUP_VOLUMETRIC, "irlights.form.section.volumetric", "custom_vl", 134);
        reg(event, "vl_tip_boost", "irlights.form.effects.tip_glow", 0x55ddee, GROUP_VOLUMETRIC, "irlights.form.section.volumetric", "custom_vl", 135);
        reg(event, "vl_tip_radius", "irlights.form.effects.tip_radius", 0x55ddee, GROUP_VOLUMETRIC, "irlights.form.section.volumetric", "custom_vl", 136);
        reg(event, "vl_noise", "irlights.form.effects.beam_noise", 0x33ccaa, GROUP_VOLUMETRIC, "irlights.form.section.volumetric", "custom_vl", 140);
        reg(event, "vl_noise_amount", "irlights.form.effects.noise_amount", 0x33ccaa, GROUP_VOLUMETRIC, "irlights.form.section.volumetric", "vl_noise", 141);
        reg(event, "vl_noise_scale", "irlights.form.effects.noise_scale", 0x3fd6b8, GROUP_VOLUMETRIC, "irlights.form.section.volumetric", "vl_noise", 142);
        reg(event, "vl_noise_speed", "irlights.form.effects.drift_speed", 0x4be0c4, GROUP_VOLUMETRIC, "irlights.form.section.volumetric", "vl_noise", 143);
        reg(event, "vl_noise_morph", "irlights.form.effects.noise_morph", 0x57e8cc, GROUP_VOLUMETRIC, "irlights.form.section.volumetric", "vl_noise", 144);

        /* Shadows */
        reg(event, "shadows", "irlights.form.shadows", 0x9b6dff, GROUP_SHADOWS, "irlights.form.section.shadows", "", 200);
        reg(event, "bulb_size", "irlights.form.bulb_size", 0xb48cff, GROUP_SHADOWS, "irlights.form.section.shadows", "shadows", 210);

        /* Outline */
        reg(event, "custom_outline", "irlights.form.effects.own_outline", 0x9b6dff, GROUP_OUTLINE, "irlights.form.effects.outline", "", 300);
        reg(event, "outline", "irlights.form.effects.outline", 0xb58cff, GROUP_OUTLINE, "irlights.form.effects.outline", "custom_outline", 310);
        reg(event, "outline_target", "irlights.config.outline.outline_target", 0xa77dff, GROUP_OUTLINE, "irlights.form.effects.outline", "custom_outline", 320);
        reg(event, "outline_strength", "irlights.form.effects.strength", 0xc29aff, GROUP_OUTLINE, "irlights.form.effects.outline", "custom_outline", 330);
        reg(event, "outline_pixel_size", "irlights.form.effects.thickness", 0xb58cff, GROUP_OUTLINE, "irlights.form.effects.outline", "custom_outline", 340);
        reg(event, "outline_fresnel", "irlights.form.effects.fresnel_falloff", 0x8f6be8, GROUP_OUTLINE, "irlights.form.effects.outline", "custom_outline", 350);
        reg(event, "outline_back", "irlights.form.effects.backlight_rim", 0x7d5bd1, GROUP_OUTLINE, "irlights.form.effects.outline", "custom_outline", 360);
        reg(event, "outline_front", "irlights.form.effects.front_catch_light", 0xc7a6ff, GROUP_OUTLINE, "irlights.form.effects.outline", "custom_outline", 370);
        reg(event, "outline_front_strength", "irlights.form.effects.front_strength", 0xd0b3ff, GROUP_OUTLINE, "irlights.form.effects.outline", "outline_front", 371);
        reg(event, "outline_glow", "irlights.form.effects.inner_glow", 0xd9c2ff, GROUP_OUTLINE, "irlights.form.effects.outline", "custom_outline", 380);
        reg(event, "outline_glow_strength", "irlights.form.effects.glow_strength", 0xe1d0ff, GROUP_OUTLINE, "irlights.form.effects.outline", "outline_glow", 381);
        reg(event, "selected_replays", "irlights.form.replays.outline_only", 0xff5fa2, GROUP_OUTLINE, "irlights.form.effects.outline", "custom_outline", 390);
        reg(event, "outline_replays", "irlights.form.section.replays", 0xff8fbd, GROUP_OUTLINE, "irlights.form.effects.outline", "selected_replays", 391);

        /* Cookie / Gobo */
        reg(event, "cookie", "irlights.form.cookie_texture", 0x7ddc5a, GROUP_COOKIE, "irlights.form.section.cookie", "", 400);
        reg(event, "cookie_rotation", "irlights.form.cookie_rotation", 0x9be877, GROUP_COOKIE, "irlights.form.section.cookie", "cookie", 410);
        reg(event, "cookie_scale", "irlights.form.cookie_scale", 0x8fe066, GROUP_COOKIE, "irlights.form.section.cookie", "cookie", 420);
        reg(event, "cookie_invert", "irlights.form.cookie_invert", 0xa8f08a, GROUP_COOKIE, "irlights.form.section.cookie", "cookie", 430);

        /* Affects & replay linking */
        reg(event, "entities_only", "irlights.form.entities_only", 0xff5fa2, GROUP_AFFECTS, "irlights.form.section.affects", "", 500);
        reg(event, "blocks_only", "irlights.form.blocks_only", 0xffaa33, GROUP_AFFECTS, "irlights.form.section.affects", "", 510);
        reg(event, "selected_light_replays", "irlights.form.replays.light_only", 0xffaa33, GROUP_AFFECTS, "irlights.form.section.affects", "", 520);
        reg(event, "light_replays", "irlights.form.section.replays", 0xffc266, GROUP_AFFECTS, "irlights.form.section.affects", "selected_light_replays", 521);
    }

    private static void reg(RegisterTrackPresentationEvent event, String id, String labelKey, int color,
                            String groupId, String groupLabelKey, String parentId, int order)
    {
        event.register(new TrackPresentation(id, labelKey, color, groupId, groupLabelKey, parentId, order));
    }

    public static void decorate(UIKeyframeSheet sheet)
    {
        if (sheet.property == null || sheet.isBoneTrack)
        {
            return;
        }

        Form owner = FormUtils.getForm(sheet.property);

        if (!(owner instanceof LightForm))
        {
            return;
        }

        Map<String, Style> own = owner instanceof AreaLightForm ? AREA : (owner instanceof SpotlightForm ? SPOT : POINT);
        Style style = own.get(sheet.property.getId());

        if (style == null)
        {
            style = COMMON.get(sheet.property.getId());
        }

        if (style != null)
        {
            sheet.color = style.color();
            sheet.icon(style.icon());
            sheet.title = L10n.lang(style.labelKey());
        }
    }
}
