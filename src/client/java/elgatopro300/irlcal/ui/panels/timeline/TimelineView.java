package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.LightKeyframe;
import elgatopro300.irlcal.animation.timeline.AxisScale;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** What of the timeline stays when it is opened for another light. */
public final class TimelineView
{
    /** Milliseconds. */
    public final AxisScale xAxis = new AxisScale(0.1D, 0.002D, 4D);
    /** Values of the curves, from the bottom. */
    public final AxisScale yAxis = new AxisScale(1D, 0.005D, 20000D);
    public final Set<TrackGroup> folded = EnumSet.noneOf(TrackGroup.class);
    public final List<CopiedTrack> copied = new ArrayList<>();

    /** Property of the track whose options are shown, or null. */
    public String active;
    /** Property of the track open as curves, or null. */
    public String curves;
    /** Whether the axes have to be moved to show everything. */
    public boolean fitX = true;
    public boolean fitY = true;
    public int scrollY;
    /** Pixels of the time axis the last time it was drawn. */
    public int graphW;
    /** Only its interpolation is used. */
    public LightKeyframe copiedInterpolation;

    private final boolean[] hiddenCurves = new boolean[3];

    public boolean isCurveVisible(int component)
    {
        return !this.hiddenCurves[component];
    }

    public void toggleCurve(int component)
    {
        this.hiddenCurves[component] = !this.hiddenCurves[component];
    }

    public void openCurves(String property)
    {
        this.curves = property;
        this.active = property == null ? this.active : property;
        this.fitY = true;

        for (int i = 0; i < this.hiddenCurves.length; i++)
        {
            this.hiddenCurves[i] = false;
        }
    }
}
