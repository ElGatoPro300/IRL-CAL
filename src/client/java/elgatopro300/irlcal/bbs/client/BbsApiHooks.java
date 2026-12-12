package elgatopro300.irlcal.bbs.client;

import elgatopro300.irlcal.bbs.client.light.BbsSoftTransparency;
import elgatopro300.irlcal.bbs.client.light.ReplayOutlineContext;
import elgatopro300.irlcal.bbs.client.light.ReplaySelectionPlayback;
import elgatopro300.irlcal.bbs.client.runtime.ClientRuntime;
import elgatopro300.irlcal.bbs.client.ui.IrliteSettingsPanel;
import elgatopro300.irlcal.bbs.client.ui.replays.LightTrackLayout;
import elgatopro300.irlcal.bbs.platform.BbsPickApi;
import elgatopro300.irlcal.core.light.shadow.ShadowBakeState;

import mchorse.bbs_mod.api.FormPropertyInterceptors;
import mchorse.bbs_mod.api.client.events.EditorViewportEvents;
import mchorse.bbs_mod.api.client.events.FilmEvents;
import mchorse.bbs_mod.api.client.events.FormRenderEvents;
import mchorse.bbs_mod.api.client.events.KeyframeSheetEvents;
import mchorse.bbs_mod.api.client.events.SettingsPanelEvents;
import mchorse.bbs_mod.api.client.events.SoftTransparencyEvents;
import mchorse.bbs_mod.client.BBSRendering;

/**
 * Where IRLights plugs into BBS. Every hook here is one of BBS's addon API events (API 3),
 * so IRLights carries no mixin into BBS's own classes.
 */
public final class BbsApiHooks
{
    private static boolean registered;

    private BbsApiHooks()
    {}

    /** Registers every hook once; later calls do nothing. */
    public static void register()
    {
        if (registered)
        {
            return;
        }

        registered = true;

        registerRendering();
        registerEditors();

        SettingsPanelEvents.BEFORE_OPTIONS.register(IrliteSettingsPanel::beforeOptions);
        SettingsPanelEvents.AFTER_OPTIONS.register(IrliteSettingsPanel::afterOptions);
    }

    private static void registerRendering()
    {
        /* Tag every form draw with the replay it belongs to, see ReplayOutlineContext */
        FormRenderEvents.BEFORE.register(ReplayOutlineContext::beforeRender);
        FormRenderEvents.AFTER.register(ReplayOutlineContext::afterRender);

        /* Under Iris, BBS renders replays with camera rotation baked into MatrixStack while
         * RenderSystem's ModelView is identity; flush queued replay shadows before returning
         * to WorldRenderer so they are not double-rotated by WorldRenderer's ModelView later. */
        FilmEvents.RENDER_AFTER.register((controller, context) ->
        {
            if (BBSRendering.isIrisShadersEnabled() && !BBSRendering.isIrisShadowPass())
            {
                BbsPickApi.flushEntityBuffers();
            }
        });

        /* Shadow casters must draw while the bake runs, not later in the soft-transparency pass */
        SoftTransparencyEvents.DEFER.register(() -> !ShadowBakeState.isBaking());
        /* A postponed draw keeps the replay tag it was queued under */
        SoftTransparencyEvents.SUBMIT.register(ReplayOutlineContext::captureDeferred);
        SoftTransparencyEvents.ENTRY_DRAW.register((spec) -> BbsSoftTransparency.applySurfaceBlend());

        /* A replay selection track has no value before its first keyframe */
        FormPropertyInterceptors.register((root, channel, tick, blend) ->
            ReplaySelectionPlayback.resetBeforeFirst(root, channel.getId(), channel, tick, blend));
    }

    private static void registerEditors()
    {
        EditorViewportEvents.FILM_MOUSE_CLICKED.register((viewport, context) -> ClientRuntime.get().spotGuide().tryStartFilm(viewport, context));
        EditorViewportEvents.FILM_MOUSE_RELEASED.register((viewport, context) -> ClientRuntime.get().spotGuide().mouseReleased());
        EditorViewportEvents.FILM_FRAME.register((viewport, context) -> ClientRuntime.get().spotGuide().update(viewport, context));

        EditorViewportEvents.FORM_MOUSE_CLICKED.register((viewport, context) -> ClientRuntime.get().spotGuide().tryStart(viewport, context));
        EditorViewportEvents.FORM_MOUSE_RELEASED.register((viewport, context) -> ClientRuntime.get().spotGuide().mouseReleased());
        EditorViewportEvents.FORM_FRAME.register((viewport, context) -> ClientRuntime.get().spotGuide().update(viewport, context));

        KeyframeSheetEvents.CREATED.register(LightTrackLayout::decorate);
    }
}
