package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.LightAnimationTrack;
import elgatopro300.irlcal.animation.LightKeyframe;
import elgatopro300.irlcal.animation.LightProperties;
import elgatopro300.irlcal.animation.RotationSampler;
import elgatopro300.irlcal.animation.timeline.KeyframeOperations;
import elgatopro300.irlcal.manager.UndoManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** What can be done with the keyframes of the timeline. Each action is one step of the undo history. */
public final class KeyframeActions
{
    private final TimelineModel model;

    public KeyframeActions(TimelineModel model)
    {
        this.model = model;
    }

    /** Creates a keyframe with the value that the track has at that moment, and selects it. */
    public LightKeyframe insert(LightAnimationTrack track, float time)
    {
        float tick = Math.max(0F, Math.min(track.duration, time));

        for (LightKeyframe keyframe : track.keyframes)
        {
            if (Math.abs(keyframe.tick - tick) < 0.5F)
            {
                this.model.select(keyframe);

                return keyframe;
            }
        }

        UndoManager.pushState();

        LightKeyframe created = new LightKeyframe(tick, this.model.valueAt(track, tick));

        /* It goes on with the interpolation of the one it was put after */
        for (LightKeyframe keyframe : track.keyframes)
        {
            if (keyframe.tick < tick)
            {
                created.copyInterpolation(keyframe);
            }
        }

        track.keyframes.add(created);
        track.sort();
        this.model.enable();
        this.model.select(created);

        return created;
    }

    public void insertAtCursor()
    {
        LightAnimationTrack track = this.model.activeTrack();

        if (track != null)
        {
            this.insert(track, TimelineModel.round(track.toLocalTime(this.model.animation().playbackTimeMs)));
        }
    }

    public void remove(LightKeyframe keyframe)
    {
        LightAnimationTrack track = this.model.trackOf(keyframe);

        if (track != null)
        {
            UndoManager.pushState();
            track.keyframes.removeIf((other) -> other == keyframe);
            this.model.selection.remove(keyframe);
        }
    }

    public void removeSelected()
    {
        this.change((track) -> track.keyframes.removeIf(this.model.selection::contains));
        this.model.selection.clear();
    }

    public void copy()
    {
        if (this.model.selection.isEmpty())
        {
            return;
        }

        List<CopiedTrack> copied = this.model.view.copied;
        float start = this.selectionStart();

        copied.clear();

        for (LightAnimationTrack track : this.model.animation().tracks)
        {
            List<LightKeyframe> keyframes = new ArrayList<>();

            for (LightKeyframe keyframe : this.model.selectedOf(track))
            {
                LightKeyframe copy = keyframe.copy();

                copy.tick -= start;
                keyframes.add(copy);
            }

            if (!keyframes.isEmpty())
            {
                copied.add(new CopiedTrack(track.property, keyframes));
            }
        }
    }

    /** One copied track goes to the active one if it has the same kind of value; otherwise each goes to its own. */
    public void paste(float time)
    {
        List<CopiedTrack> copied = this.model.view.copied;

        if (copied.isEmpty())
        {
            return;
        }

        UndoManager.pushState();
        this.model.selection.clear();

        for (CopiedTrack source : copied)
        {
            LightAnimationTrack track = this.pasteTarget(source, copied.size() == 1);

            if (track == null)
            {
                continue;
            }

            for (LightKeyframe keyframe : source.keyframes())
            {
                if (time + keyframe.tick <= track.duration)
                {
                    this.model.selection.add(KeyframeOperations.insert(track.keyframes, keyframe, time + keyframe.tick));
                }
            }
        }

        if (this.model.selection.isEmpty())
        {
            UndoManager.dropState();
        }
        else
        {
            this.model.enable();
        }
    }

    private LightAnimationTrack pasteTarget(CopiedTrack source, boolean alone)
    {
        LightAnimationTrack active = this.model.activeTrack();
        boolean fits = alone && active != null && kind(active.property).equals(kind(source.property()));

        return fits ? active : this.model.animation().getTrack(source.property());
    }

    /** Between values that mean different things, only the plain numbers can go from one to another. */
    private static String kind(String property)
    {
        return LightProperties.isToggle(property) ? "toggle" : LightProperties.components(property) == 1 ? "number" : property;
    }

    /** Copies the selected keyframes so that the first one is at a time. */
    public void duplicate(float time)
    {
        float offset = time - this.selectionStart();
        List<LightKeyframe> created = new ArrayList<>();

        this.change((track) ->
        {
            for (LightKeyframe keyframe : this.model.selectedOf(track))
            {
                if (keyframe.tick + offset <= track.duration)
                {
                    created.add(KeyframeOperations.insert(track.keyframes, keyframe, keyframe.tick + offset));
                }
            }
        });
        this.replaceSelection(created);
    }

    public void round()
    {
        this.change((track) ->
        {
            for (LightKeyframe keyframe : this.model.selectedOf(track))
            {
                keyframe.tick = TimelineModel.round(keyframe.tick);
            }

            KeyframeOperations.removeOverlapped(track.keyframes, this.model.selection);
        });
    }

    public void spread()
    {
        this.change((track) -> KeyframeOperations.spread(track.keyframes, this.model.selection));
    }

    public void adjustValues(boolean fromLast)
    {
        this.change((track) -> KeyframeOperations.adjustValues(track.keyframes, this.model.selection, this.model.components(track), fromLast));
    }

    /** Writes each rotation with the angles closest to the ones before, so no curve gives a full turn. */
    public void shortenRotations()
    {
        this.change((track) ->
        {
            if (!track.property.equals(LightProperties.ROTATION))
            {
                return;
            }

            float[] last = null;

            for (LightKeyframe keyframe : this.model.selectedOf(track))
            {
                float[] angles = { keyframe.get(0, 0F), keyframe.get(1, 0F), keyframe.get(2, 0F) };

                last = last == null ? angles : RotationSampler.nearest(angles, last);
                keyframe.setValues(last);
            }
        });
    }

    public void stack(float gap, float until)
    {
        List<LightKeyframe> created = new ArrayList<>();

        this.change((track) -> created.addAll(KeyframeOperations.stack(track.keyframes, this.model.selection, gap, until, track.duration)));
        this.replaceSelection(created);
    }

    public void selectAll()
    {
        this.model.selection.clear();
        this.selectWhere((keyframe) -> true);
    }

    /** All the ones on screen at the same time, for one keyframe or the place of the cursor. */
    public void selectColumn(float time, float tolerance)
    {
        this.selectWhere((keyframe) -> Math.abs(keyframe.tick - time) <= tolerance);
    }

    public void selectSide(float time, boolean left)
    {
        this.model.selection.clear();
        this.selectWhere((keyframe) -> left ? keyframe.tick <= time : keyframe.tick >= time);
    }

    /** The ones of the same track with the same value as a selected one. */
    public void selectSame()
    {
        for (LightAnimationTrack track : this.model.visibleTracks())
        {
            List<LightKeyframe> selected = this.model.selectedOf(track);

            for (LightKeyframe keyframe : track.keyframes)
            {
                if (selected.stream().anyMatch((other) -> KeyframeOperations.hasSameValue(keyframe, other, this.model.components(track))))
                {
                    this.model.selection.add(keyframe);
                }
            }
        }
    }

    /** Selects the keyframe of the track next to the selected one, or to the cursor, and goes to it. */
    public void selectNext(int direction)
    {
        LightKeyframe selected = this.model.selected();
        LightAnimationTrack track = selected == null ? this.model.activeTrack() : this.model.trackOf(selected);

        if (track == null || !track.hasKeyframes())
        {
            return;
        }

        int count = track.keyframes.size();
        int index = selected == null ? (direction > 0 ? 0 : count - 1) : Math.floorMod(track.keyframes.indexOf(selected) + direction, count);

        this.model.select(track.keyframes.get(index));
        this.model.moveCursor(track.keyframes.get(index).tick);
    }

    public boolean hasSelectedRotations()
    {
        LightAnimationTrack rotation = this.model.animation().getTrack(LightProperties.ROTATION);

        return rotation != null && this.model.selectedOf(rotation).size() > 1;
    }

    /** Changes something of all the selected keyframes. */
    public void edit(Consumer<LightKeyframe> change)
    {
        UndoManager.pushState();
        this.model.selection.forEach(change);
    }

    public float selectionStart()
    {
        float start = Float.MAX_VALUE;

        for (LightKeyframe keyframe : this.model.selection)
        {
            start = Math.min(start, keyframe.tick);
        }

        return start;
    }

    public Map<LightKeyframe, Float> selectionTimes()
    {
        Map<LightKeyframe, Float> times = new HashMap<>();

        for (LightKeyframe keyframe : this.model.selection)
        {
            times.put(keyframe, keyframe.tick);
        }

        return times;
    }

    /** After moving the selected ones freely. */
    public void settle()
    {
        for (LightAnimationTrack track : this.model.animation().tracks)
        {
            KeyframeOperations.removeOverlapped(track.keyframes, this.model.selection);
        }
    }

    private void selectWhere(Predicate<LightKeyframe> condition)
    {
        for (LightAnimationTrack track : this.model.visibleTracks())
        {
            track.keyframes.stream().filter(condition).forEach(this.model::add);
        }
    }

    private void change(Consumer<LightAnimationTrack> change)
    {
        if (this.model.selection.isEmpty())
        {
            return;
        }

        UndoManager.pushState();
        this.model.animation().tracks.forEach(change);
    }

    private void replaceSelection(List<LightKeyframe> keyframes)
    {
        if (!keyframes.isEmpty())
        {
            this.model.selection.clear();
            this.model.selection.addAll(keyframes);
        }
    }
}
