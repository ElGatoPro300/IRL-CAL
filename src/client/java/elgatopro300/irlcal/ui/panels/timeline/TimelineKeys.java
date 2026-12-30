package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.LightAnimationTrack;
import elgatopro300.irlcal.animation.LightInterpolation;
import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.platform.CalInputKeys;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.IKey;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.elements.popup.PopupAction;
import elgatopro300.irlcal.ui.keys.KeybindRegistry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The shortcuts of the timeline and its right click menu, which has the same actions. */
final class TimelineKeys
{
    private static final Map<String, LightInterpolation> INTERPOLATIONS = Map.of(
        KeybindRegistry.INTERP_LINEAR, LightInterpolation.LINEAR,
        KeybindRegistry.INTERP_STEP, LightInterpolation.STEP,
        KeybindRegistry.INTERP_CONSTANT, LightInterpolation.CONSTANT,
        KeybindRegistry.INTERP_CUBIC, LightInterpolation.CUBIC_INOUT,
        KeybindRegistry.INTERP_QUAD, LightInterpolation.QUAD_INOUT,
        KeybindRegistry.INTERP_SINE, LightInterpolation.SINE_INOUT,
        KeybindRegistry.INTERP_BOUNCE, LightInterpolation.BOUNCE_OUT
    );

    private final TimelineModel model;
    private final KeyframeActions actions;
    private final TimelineInput input;
    /** The ones that need keyframes to be selected. */
    private final Map<String, Runnable> forSelection = new LinkedHashMap<>();
    private final Map<String, Runnable> always = new LinkedHashMap<>();

    TimelineKeys(TimelineModel model, KeyframeActions actions, TimelineInput input, Runnable interpolations, Runnable fit)
    {
        this.model = model;
        this.actions = actions;
        this.input = input;

        this.forSelection.put(KeybindRegistry.PICK_INTERPOLATION, interpolations);
        this.forSelection.put(KeybindRegistry.SCALE_TIME, input::startScale);
        this.forSelection.put(KeybindRegistry.STACK_KEYFRAMES, input::startStack);
        this.forSelection.put(KeybindRegistry.SPREAD_KEYFRAMES, actions::spread);
        this.forSelection.put(KeybindRegistry.SELECT_SAME, actions::selectSame);
        this.forSelection.put(KeybindRegistry.SELECT_LEFT, () -> actions.selectSide(actions.selectionStart(), true));
        this.forSelection.put(KeybindRegistry.SELECT_RIGHT, () -> actions.selectSide(actions.selectionStart(), false));
        INTERPOLATIONS.forEach((id, interpolation) -> this.forSelection.put(id, () -> this.setInterpolation(interpolation)));

        this.always.put(KeybindRegistry.TOGGLE_CURVE_MODE, this::toggleCurves);
        this.always.put(KeybindRegistry.ADD_KEYFRAME, actions::insertAtCursor);
        this.always.put(KeybindRegistry.SELECT_ALL, actions::selectAll);
        this.always.put(KeybindRegistry.SELECT_PREVIOUS, () -> actions.selectNext(-1));
        this.always.put(KeybindRegistry.SELECT_NEXT, () -> actions.selectNext(1));
        this.always.put(KeybindRegistry.FIT_TIMELINE, fit);
    }

    static boolean isEscape(int keyCode)
    {
        return keyCode == CalInputKeys.KEY_ESCAPE;
    }

    /**
     * @param hovered whether the mouse is over the timeline; the keys that other parts of the editor also use only
     * work then, except when they are for the selected keyframes
     */
    boolean keyPressed(int keyCode, int modifiers, boolean hovered)
    {
        boolean selected = !this.model.selection.isEmpty();

        if (isEscape(keyCode))
        {
            return this.input.cancel() || this.leave(hovered);
        }

        if (this.input.isBusy())
        {
            return true;
        }

        if (matches(KeybindRegistry.PLAY_PAUSE, keyCode, modifiers))
        {
            /* Holding the key repeats it, which would play and pause again and again */
            if (!this.input.isRepeated(keyCode))
            {
                this.model.togglePlayback();
            }

            return true;
        }

        if (selected && matches(KeybindRegistry.DELETE_KEYFRAME, keyCode, modifiers))
        {
            this.actions.removeSelected();

            return true;
        }

        if (selected && matches(KeybindRegistry.COPY, keyCode, modifiers))
        {
            this.actions.copy();

            return true;
        }

        if (selected && CalPlatform.hasControlDown() && keyCode == CalInputKeys.KEY_X)
        {
            this.actions.copy();
            this.actions.removeSelected();

            return true;
        }

        if (!hovered)
        {
            return false;
        }

        if (matches(KeybindRegistry.PASTE, keyCode, modifiers) && !this.model.view.copied.isEmpty())
        {
            this.actions.paste(TimelineModel.round(this.model.animation().getCursor()));

            return true;
        }

        return selected && run(this.forSelection, keyCode, modifiers) || run(this.always, keyCode, modifiers);
    }

    private boolean leave(boolean hovered)
    {
        if (!hovered)
        {
            return false;
        }

        if (!this.model.selection.isEmpty())
        {
            this.model.selection.clear();

            return true;
        }

        boolean curves = this.model.curvesTrack() != null;

        this.model.view.openCurves(null);

        return curves;
    }

    void toggleCurves()
    {
        LightAnimationTrack active = this.model.activeTrack();

        if (this.model.curvesTrack() != null)
        {
            this.model.view.openCurves(null);
        }
        else
        {
            this.model.view.openCurves(active != null ? active.property : this.model.animation().tracks.get(0).property);
        }
    }

    private void setInterpolation(LightInterpolation interpolation)
    {
        this.actions.edit((keyframe) ->
        {
            keyframe.interp = interpolation;
            keyframe.args = null;
        });
    }

    private static boolean run(Map<String, Runnable> shortcuts, int keyCode, int modifiers)
    {
        for (Map.Entry<String, Runnable> shortcut : shortcuts.entrySet())
        {
            if (matches(shortcut.getKey(), keyCode, modifiers))
            {
                shortcut.getValue().run();

                return true;
            }
        }

        return false;
    }

    private static boolean matches(String id, int keyCode, int modifiers)
    {
        return KeybindRegistry.matches(id, keyCode, CalPlatform.hasControlDown(), CalPlatform.hasShiftDown(), (modifiers & CalInputKeys.MOD_ALT) != 0);
    }

    /**
     * @param track the one under the mouse, or null
     * @param time where the mouse is
     */
    List<PopupAction> menu(LightAnimationTrack track, float time)
    {
        List<PopupAction> menu = new ArrayList<>();
        boolean selected = !this.model.selection.isEmpty();
        boolean several = this.model.selection.size() > 1;

        if (this.model.curvesTrack() != null)
        {
            menu.add(new PopupAction(Icons.CLOSE, UIKeys.TIMELINE_EXIT_TRACK.get(), () -> this.model.view.openCurves(null)));
        }
        else if (track != null)
        {
            menu.add(new PopupAction(
                Icons.CURVES,
                UIKeys.TIMELINE_EDIT_TRACK.get(TimelineTrackCatalog.getPropertyLabel(track.property)),
                TimelineTrackCatalog.getTrackColor(track.property),
                () -> this.model.view.openCurves(track.property)
            ));
        }

        menu.add(this.action(Icons.MAXIMIZE, UIKeys.TIMELINE_FIT, KeybindRegistry.FIT_TIMELINE));
        menu.add(this.action(Icons.OUTLINE, UIKeys.KEY_SELECT_ALL, KeybindRegistry.SELECT_ALL));

        if (!this.model.view.copied.isEmpty())
        {
            menu.add(new PopupAction(Icons.PASTE, UIKeys.KEYFRAMES_PASTE.get(), 0, shortcut(KeybindRegistry.PASTE), () -> this.actions.paste(time)));
        }

        if (!selected)
        {
            return menu;
        }

        menu.add(new PopupAction(Icons.COPY, UIKeys.KEYFRAMES_COPY.get(), 0, shortcut(KeybindRegistry.COPY), this.actions::copy));
        menu.add(this.action(Icons.ARROW_LEFT, UIKeys.KEYFRAMES_SELECT_LEFT, KeybindRegistry.SELECT_LEFT));
        menu.add(this.action(Icons.ARROW_RIGHT, UIKeys.KEYFRAMES_SELECT_RIGHT, KeybindRegistry.SELECT_RIGHT));
        menu.add(this.action(Icons.SEARCH, UIKeys.KEYFRAMES_SELECT_SAME, KeybindRegistry.SELECT_SAME));
        menu.add(this.action(Icons.CURVES, UIKeys.KEYFRAME_INTERPOLATION, KeybindRegistry.PICK_INTERPOLATION));
        menu.add(new PopupAction(Icons.TIME, UIKeys.KEYFRAMES_ROUND.get(), this.actions::round));
        menu.add(this.action(Icons.ADD, UIKeys.KEYFRAMES_STACK, KeybindRegistry.STACK_KEYFRAMES));

        if (several)
        {
            menu.add(this.action(Icons.STOPWATCH, UIKeys.KEYFRAMES_SCALE_TIME, KeybindRegistry.SCALE_TIME));
            menu.add(this.action(Icons.MORE, UIKeys.KEYFRAMES_SPREAD, KeybindRegistry.SPREAD_KEYFRAMES));
            menu.add(new PopupAction(Icons.ARROW_LEFT, UIKeys.KEYFRAMES_ADJUST_LEFT.get(), () -> this.actions.adjustValues(true)));
            menu.add(new PopupAction(Icons.ARROW_RIGHT, UIKeys.KEYFRAMES_ADJUST_RIGHT.get(), () -> this.actions.adjustValues(false)));
        }

        if (this.actions.hasSelectedRotations())
        {
            menu.add(new PopupAction(Icons.REFRESH, UIKeys.KEYFRAMES_SHORTEN_ROTATIONS.get(), this.actions::shortenRotations));
        }

        menu.add(new PopupAction(Icons.REMOVE, UIKeys.KEYFRAMES_REMOVE.get(), UITheme.ACCENT_RED, shortcut(KeybindRegistry.DELETE_KEYFRAME), this.actions::removeSelected));

        return menu;
    }

    private PopupAction action(Icon icon, IKey label, String id)
    {
        Runnable action = this.forSelection.getOrDefault(id, this.always.get(id));

        return new PopupAction(icon, label.get(), 0, shortcut(id), action);
    }

    private static String shortcut(String id)
    {
        return KeybindRegistry.get(id).format(CalPlatform::localizedKeyName);
    }
}
