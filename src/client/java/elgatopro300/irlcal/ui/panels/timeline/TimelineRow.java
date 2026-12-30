package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.LightAnimationTrack;

/**
 * A line of the timeline.
 *
 * @param track null in the one that folds the group
 */
public record TimelineRow(TrackGroup group, LightAnimationTrack track)
{
    public static final int HEIGHT = 16;

    public boolean isGroup()
    {
        return this.track == null;
    }

    public String label()
    {
        return this.isGroup() ? this.group.label.get() : TimelineTrackCatalog.getPropertyLabel(this.track.property);
    }

    public int color()
    {
        return this.isGroup() ? this.group.color : TimelineTrackCatalog.getTrackColor(this.track.property);
    }
}
