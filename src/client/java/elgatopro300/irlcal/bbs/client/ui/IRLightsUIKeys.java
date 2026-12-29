package elgatopro300.irlcal.bbs.client.ui;

import mchorse.bbs_mod.l10n.L10n;
import mchorse.bbs_mod.l10n.keys.IKey;

import java.util.List;

/** Centralized presentation keys, resolved by the host language system. */
public final class IRLightsUIKeys
{
    public static final IKey SELECT_BOTH = L10n.lang("irlights.ui.select_both");
    public static final IKey REFRESH = L10n.lang("irlights.ui.refresh");
    public static final IKey OPEN_PACKS = L10n.lang("irlights.ui.open_packs");
    public static final IKey OPEN_PATCHES = L10n.lang("irlights.ui.open_patches");
    public static final IKey PACKS = L10n.lang("irlights.ui.packs");
    public static final IKey PATCHES = L10n.lang("irlights.ui.patches");
    public static final IKey CREATE_NEW = L10n.lang("irlights.ui.create_new");
    public static final IKey VALIDATE = L10n.lang("irlights.ui.validate");
    public static final IKey PATCH = L10n.lang("irlights.ui.patch");
    public static final IKey VALIDATE_HELP = L10n.lang("irlights.ui.validate_help");
    public static final IKey READ_FAILED = L10n.lang("irlights.ui.read_failed");
    public static final IKey CHOOSE_PACK = L10n.lang("irlights.ui.choose_pack");
    public static final IKey CHOOSE_PATCH = L10n.lang("irlights.ui.choose_patch");
    public static final IKey VALID = L10n.lang("irlights.ui.valid");
    public static final IKey ALREADY_PATCHED = L10n.lang("irlights.ui.already_patched");
    public static final IKey CONTRACT_MISMATCH = L10n.lang("irlights.ui.contract_mismatch");
    public static final IKey BAD_SOURCE = L10n.lang("irlights.ui.bad_source");
    public static final IKey IO_ERROR = L10n.lang("irlights.ui.io_error");
    public static final IKey INCOMPATIBLE = L10n.lang("irlights.ui.incompatible");
    public static final IKey TARGET_CHOOSE = L10n.lang("irlights.ui.target_choose");
    public static final IKey TARGET_MISMATCH = L10n.lang("irlights.ui.target_mismatch");
    public static final IKey TARGET_MATCH = L10n.lang("irlights.ui.target_match");
    public static final IKey OUTDATED = L10n.lang("irlights.ui.outdated");
    public static final IKey OUTDATED_PACKS = L10n.lang("irlights.ui.outdated_packs");
    public static final IKey CREATED = L10n.lang("irlights.ui.created");
    public static final IKey PRESETS = L10n.lang("irlights.ui.presets");
    public static final IKey QUALITY = L10n.lang("irlights.ui.quality");
    public static final IKey QUALITY_HELP = L10n.lang("irlights.ui.quality_help");
    public static final IKey BEAM_STYLE = L10n.lang("irlights.ui.beam_style");
    public static final IKey BEAM_HELP = L10n.lang("irlights.ui.beam_help");
    public static final IKey DEBUG = L10n.lang("irlights.ui.debug");
    public static final IKey HIDE_PERFORMANCE = L10n.lang("irlights.ui.hide_performance");
    public static final IKey SHOW_PERFORMANCE = L10n.lang("irlights.ui.show_performance");
    public static final IKey PERFORMANCE_HELP = L10n.lang("irlights.ui.performance_help");
    public static final IKey PERFORMANCE = L10n.lang("irlights.ui.performance");
    public static final IKey BALANCED = L10n.lang("irlights.ui.balanced");
    public static final IKey ULTRA = L10n.lang("irlights.ui.ultra");
    public static final IKey CUSTOM = L10n.lang("irlights.ui.custom");
    public static final IKey CLEAN = L10n.lang("irlights.ui.clean");
    public static final IKey DUSTY = L10n.lang("irlights.ui.dusty");
    public static final IKey SMOKY = L10n.lang("irlights.ui.smoky");
    public static final IKey LOW = L10n.lang("irlights.ui.low");
    public static final IKey MEDIUM = L10n.lang("irlights.ui.medium");
    public static final IKey HIGH = L10n.lang("irlights.ui.high");
    public static final IKey ALL = L10n.lang("irlights.ui.all");
    public static final IKey ENTITIES = L10n.lang("irlights.ui.entities");
    public static final IKey BLOCKS = L10n.lang("irlights.ui.blocks");

    /* Form editors */
    public static final IKey FORM_POINT_LIGHT = L10n.lang("irlights.form.point_light");
    public static final IKey FORM_SPOTLIGHT = L10n.lang("irlights.form.spotlight");
    public static final IKey FORM_AREA_LIGHT = L10n.lang("irlights.form.area_light");
    public static final IKey FORM_VOLUMETRIC_THIS = L10n.lang("irlights.form.volumetric_this");
    public static final IKey FORM_OUTLINE_THIS = L10n.lang("irlights.form.outline_this");

    public static final IKey FORM_SECTION_LIGHT = L10n.lang("irlights.form.section.light");
    public static final IKey FORM_SECTION_VOLUMETRIC = L10n.lang("irlights.form.section.volumetric");
    public static final IKey FORM_SECTION_SHADOWS = L10n.lang("irlights.form.section.shadows");
    public static final IKey FORM_SECTION_AFFECTS = L10n.lang("irlights.form.section.affects");
    public static final IKey FORM_SECTION_COOKIE = L10n.lang("irlights.form.section.cookie");
    public static final IKey FORM_SECTION_BEAM_NOISE = L10n.lang("irlights.form.section.beam_noise");
    public static final IKey FORM_SECTION_FRONT_RIM_GLOW = L10n.lang("irlights.form.section.front_rim_glow");
    public static final IKey FORM_SECTION_REPLAYS = L10n.lang("irlights.form.section.replays");

    public static final IKey FORM_COLOR = L10n.lang("irlights.form.color");
    public static final IKey FORM_INTENSITY = L10n.lang("irlights.form.intensity");
    public static final IKey FORM_RANGE = L10n.lang("irlights.form.range");
    public static final IKey FORM_RADIUS = L10n.lang("irlights.form.radius");
    public static final IKey FORM_INNER_RADIUS = L10n.lang("irlights.form.inner_radius");
    public static final IKey FORM_FADE = L10n.lang("irlights.form.fade");
    public static final IKey FORM_FADE_TOOLTIP = L10n.lang("irlights.form.fade_tooltip");
    public static final IKey FORM_SOFT_CONE = L10n.lang("irlights.form.soft_cone");
    public static final IKey FORM_SOFT_CONE_TOOLTIP = L10n.lang("irlights.form.soft_cone_tooltip");
    public static final IKey FORM_WIDTH = L10n.lang("irlights.form.width");
    public static final IKey FORM_HEIGHT = L10n.lang("irlights.form.height");
    public static final IKey FORM_SPREAD = L10n.lang("irlights.form.spread");
    public static final IKey FORM_SOFTNESS = L10n.lang("irlights.form.softness");
    public static final IKey FORM_ROLL = L10n.lang("irlights.form.roll");
    public static final IKey FORM_BEAM_STRENGTH = L10n.lang("irlights.form.beam_strength");
    public static final IKey FORM_ANISOTROPY = L10n.lang("irlights.form.anisotropy");
    public static final IKey FORM_VL_DENSITY = L10n.lang("irlights.form.vl_density");
    public static final IKey FORM_BULB_SIZE = L10n.lang("irlights.form.bulb_size");
    public static final IKey FORM_ENTITIES_ONLY = L10n.lang("irlights.form.entities_only");
    public static final IKey FORM_BLOCKS_ONLY = L10n.lang("irlights.form.blocks_only");
    public static final IKey FORM_SHADOWS = L10n.lang("irlights.form.shadows");
    public static final IKey FORM_COOKIE_TEXTURE = L10n.lang("irlights.form.cookie_texture");
    public static final IKey FORM_COOKIE_ROTATION = L10n.lang("irlights.form.cookie_rotation");
    public static final IKey FORM_COOKIE_SCALE = L10n.lang("irlights.form.cookie_scale");
    public static final IKey FORM_COOKIE_INVERT = L10n.lang("irlights.form.cookie_invert");

    public static final IKey FORM_EFFECTS_VL_HINT = L10n.lang("irlights.form.effects.vl_hint");
    public static final IKey FORM_EFFECTS_OWN_VL = L10n.lang("irlights.form.effects.own_vl");
    public static final IKey FORM_EFFECTS_COPY_GLOBALS = L10n.lang("irlights.form.effects.copy_globals");
    public static final IKey FORM_EFFECTS_BEAM = L10n.lang("irlights.form.effects.beam");
    public static final IKey FORM_EFFECTS_BEAM_INTENSITY = L10n.lang("irlights.form.effects.beam_intensity");
    public static final IKey FORM_EFFECTS_MAX_DISTANCE = L10n.lang("irlights.form.effects.max_distance");
    public static final IKey FORM_EFFECTS_BEAM_SHADOWS = L10n.lang("irlights.form.effects.beam_shadows");
    public static final IKey FORM_EFFECTS_TIP_GLOW = L10n.lang("irlights.form.effects.tip_glow");
    public static final IKey FORM_EFFECTS_TIP_RADIUS = L10n.lang("irlights.form.effects.tip_radius");
    public static final IKey FORM_EFFECTS_BEAM_NOISE = L10n.lang("irlights.form.effects.beam_noise");
    public static final IKey FORM_EFFECTS_NOISE_AMOUNT = L10n.lang("irlights.form.effects.noise_amount");
    public static final IKey FORM_EFFECTS_NOISE_SCALE = L10n.lang("irlights.form.effects.noise_scale");
    public static final IKey FORM_EFFECTS_DRIFT_SPEED = L10n.lang("irlights.form.effects.drift_speed");
    public static final IKey FORM_EFFECTS_NOISE_MORPH = L10n.lang("irlights.form.effects.noise_morph");
    public static final IKey FORM_EFFECTS_DRAW_ON_ALL = L10n.lang("irlights.form.effects.draw_on_all");
    public static final IKey FORM_EFFECTS_DRAW_ON_ENTITIES = L10n.lang("irlights.form.effects.draw_on_entities");
    public static final IKey FORM_EFFECTS_DRAW_ON_BLOCKS = L10n.lang("irlights.form.effects.draw_on_blocks");
    public static final IKey FORM_EFFECTS_OWN_OUTLINE_ACTIVE = L10n.lang("irlights.form.effects.own_outline_active");
    public static final IKey FORM_EFFECTS_GLOBAL_OUTLINE_ON = L10n.lang("irlights.form.effects.global_outline_on");
    public static final IKey FORM_EFFECTS_GLOBAL_OUTLINE_OFF = L10n.lang("irlights.form.effects.global_outline_off");
    public static final IKey FORM_EFFECTS_OWN_OUTLINE = L10n.lang("irlights.form.effects.own_outline");
    public static final IKey FORM_EFFECTS_OUTLINE = L10n.lang("irlights.form.effects.outline");
    public static final IKey FORM_EFFECTS_STRENGTH = L10n.lang("irlights.form.effects.strength");
    public static final IKey FORM_EFFECTS_THICKNESS = L10n.lang("irlights.form.effects.thickness");
    public static final IKey FORM_EFFECTS_FRESNEL_FALLOFF = L10n.lang("irlights.form.effects.fresnel_falloff");
    public static final IKey FORM_EFFECTS_BACKLIGHT_RIM = L10n.lang("irlights.form.effects.backlight_rim");
    public static final IKey FORM_EFFECTS_FRONT_CATCH_LIGHT = L10n.lang("irlights.form.effects.front_catch_light");
    public static final IKey FORM_EFFECTS_FRONT_STRENGTH = L10n.lang("irlights.form.effects.front_strength");
    public static final IKey FORM_EFFECTS_INNER_GLOW = L10n.lang("irlights.form.effects.inner_glow");
    public static final IKey FORM_EFFECTS_GLOW_STRENGTH = L10n.lang("irlights.form.effects.glow_strength");

    public static final IKey FORM_REPLAYS_LIGHT_ONLY = L10n.lang("irlights.form.replays.light_only");
    public static final IKey FORM_REPLAYS_CHOOSE_LIT = L10n.lang("irlights.form.replays.choose_lit");
    public static final IKey FORM_REPLAYS_OUTLINE_ONLY = L10n.lang("irlights.form.replays.outline_only");
    public static final IKey FORM_REPLAYS_CHOOSE_OUTLINED = L10n.lang("irlights.form.replays.choose_outlined");
    public static final IKey FORM_REPLAYS_CHOOSE = L10n.lang("irlights.form.replays.choose");
    public static final IKey FORM_REPLAYS_CHOOSE_TOOLTIP = L10n.lang("irlights.form.replays.choose_tooltip");
    public static final IKey FORM_REPLAYS_DEFAULT_LIST = L10n.lang("irlights.form.replays.default_list");
    public static final IKey FORM_REPLAYS_FILTER_ON = L10n.lang("irlights.form.replays.filter_on");
    public static final IKey FORM_REPLAYS_FILTER_OFF = L10n.lang("irlights.form.replays.filter_off");

    public static final List<IKey> QUALITY_LABELS = List.of(PERFORMANCE, BALANCED, QUALITY, ULTRA, CUSTOM);
    public static final List<IKey> STYLE_LABELS = List.of(CLEAN, DUSTY, SMOKY, CUSTOM);

    private IRLightsUIKeys()
    {}
}
