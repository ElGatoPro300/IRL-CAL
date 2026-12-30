package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.LightAnimation;
import elgatopro300.irlcal.animation.LightAnimationTrack;
import elgatopro300.irlcal.animation.LightKeyframe;
import elgatopro300.irlcal.animation.LightProperties;
import elgatopro300.irlcal.manager.LightInstance;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The animation of a light and the keyframes selected of it. */
public final class TimelineModel
{
    /** Milliseconds of a tick of the game, to which the keyframes are rounded. */
    public static final float TICK = 50F;

    public final LightInstance light;
    public final TimelineView view;
    public final Set<LightKeyframe> selection = new LinkedHashSet<>();

    public TimelineModel(LightInstance light, TimelineView view)
    {
        this.light = light;
        this.view = view;
    }

    public LightAnimation animation()
    {
        if (this.light.animation == null)
        {
            this.light.animation = new LightAnimation();
        }

        return this.light.animation;
    }

    /** Leaves the tracks that the light can have now, and forgets the ones that are gone. */
    public void refresh()
    {
        LightAnimation animation = this.animation();

        animation.synchronizeTracks(this.light.kind, this.light.getProfile());

        if (this.view.curves != null && animation.getTrack(this.view.curves) == null)
        {
            this.view.openCurves(null);
        }

        this.selection.removeIf((keyframe) -> this.trackOf(keyframe) == null);
    }

    public List<TimelineRow> rows()
    {
        List<TimelineRow> rows = new ArrayList<>();

        for (TrackGroup group : TrackGroup.values())
        {
            boolean empty = true;

            for (LightAnimationTrack track : this.animation().tracks)
            {
                if (TrackGroup.of(track.property) != group)
                {
                    continue;
                }

                if (empty)
                {
                    rows.add(new TimelineRow(group, null));
                    empty = false;
                }

                if (!this.view.folded.contains(group))
                {
                    rows.add(new TimelineRow(group, track));
                }
            }
        }

        return rows;
    }

    /** The tracks on screen: one, when it is open as curves. */
    public List<LightAnimationTrack> visibleTracks()
    {
        LightAnimationTrack curves = this.curvesTrack();

        if (curves != null)
        {
            return List.of(curves);
        }

        List<LightAnimationTrack> tracks = new ArrayList<>();

        for (TimelineRow row : this.rows())
        {
            if (!row.isGroup())
            {
                tracks.add(row.track());
            }
        }

        return tracks;
    }

    public LightAnimationTrack curvesTrack()
    {
        return this.view.curves == null ? null : this.animation().getTrack(this.view.curves);
    }

    public LightAnimationTrack activeTrack()
    {
        return this.view.active == null ? null : this.animation().getTrack(this.view.active);
    }

    public LightAnimationTrack trackOf(LightKeyframe keyframe)
    {
        for (LightAnimationTrack track : this.animation().tracks)
        {
            for (LightKeyframe other : track.keyframes)
            {
                if (other == keyframe)
                {
                    return track;
                }
            }
        }

        return null;
    }

    /** The keyframe whose options are shown: the first one that was selected. */
    public LightKeyframe selected()
    {
        return this.selection.isEmpty() ? null : this.selection.iterator().next();
    }

    public void select(LightKeyframe keyframe)
    {
        this.selection.clear();
        this.add(keyframe);
    }

    public void add(LightKeyframe keyframe)
    {
        LightAnimationTrack track = this.trackOf(keyframe);

        if (track != null)
        {
            this.selection.add(keyframe);
            this.view.active = track.property;
        }
    }

    /** The selected keyframes of the same kind of value as one of the tracks. */
    public List<LightKeyframe> selectedOf(LightAnimationTrack track)
    {
        return track.keyframes.stream().filter(this.selection::contains).toList();
    }

    public float[] valueAt(LightAnimationTrack track, float time)
    {
        return this.animation().currentValue(this.light, track, time);
    }

    public int components(LightAnimationTrack track)
    {
        return LightProperties.components(track.property);
    }

    /** The first keyframe makes the animation work, without having to turn it on somewhere else. */
    public void enable()
    {
        LightAnimation animation = this.animation();

        if (!animation.enabled)
        {
            animation.enabled = true;
            animation.resetBase();
        }
    }

    public void togglePlayback()
    {
        LightAnimation animation = this.animation();

        this.enable();
        animation.isPlaying = !animation.isPlaying;

        /* From the start, when it stopped at the end */
        if (animation.isPlaying && animation.getCursor() >= animation.getLength())
        {
            animation.playbackTimeMs = 0L;
        }
    }

    public void moveCursor(double time)
    {
        this.animation().playbackTimeMs = Math.round(Math.max(0D, Math.min(this.animation().getLength(), time)));
    }

    public static float round(double time)
    {
        return Math.round(time / TICK) * TICK;
    }
}
