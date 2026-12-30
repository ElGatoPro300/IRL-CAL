package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.timeline.AxisScale;

import java.util.List;

/** Where each part of the timeline is: names on the left, keyframes under the ruler, and options on the right. */
public final class TimelineBounds
{
    public static final int HEADER_H = 20;

    private static final int LABELS_W = 120;
    private static final int LABELS_NARROW_W = 100;
    private static final int OPTIONS_W = 160;
    private static final int OPTIONS_NARROW_W = 140;
    private static final int MIN_GRAPH_W = 220;
    private static final int MIN_NARROW_GRAPH_W = 100;
    private static final int FIT_MARGIN = 30;

    public int x;
    public int y;
    public int w;
    public int h;
    public int labelsW;
    public int graphX;
    public int graphW;
    public int bodyY;
    public int bodyH;
    public int optionsX;
    public int optionsW;
    /** The options do not fit at all, and have to be shown somewhere else. */
    public boolean detachedOptions;

    /**
     * @param needsOptions without room for everything, the options only take their place while there are some
     */
    public void compute(int x, int y, int w, int h, boolean needsOptions)
    {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;

        boolean narrow = w < LABELS_W + OPTIONS_W + MIN_GRAPH_W;

        this.labelsW = narrow ? LABELS_NARROW_W : LABELS_W;
        this.detachedOptions = w < LABELS_NARROW_W + OPTIONS_NARROW_W + MIN_NARROW_GRAPH_W;
        this.optionsW = !narrow ? OPTIONS_W : needsOptions && !this.detachedOptions ? OPTIONS_NARROW_W : 0;
        this.optionsX = x + w - this.optionsW;
        this.graphX = x + this.labelsW;
        this.graphW = Math.max(1, this.optionsX - this.graphX);
        this.bodyY = y + HEADER_H;
        this.bodyH = Math.max(1, h - HEADER_H);
    }

    public int graphRight()
    {
        return this.graphX + this.graphW;
    }

    public int bottom()
    {
        return this.bodyY + this.bodyH;
    }

    public boolean isInGraph(double mx, double my)
    {
        return mx >= this.graphX && mx < this.graphRight() && my >= this.bodyY && my < this.bottom();
    }

    public boolean isInRuler(double mx, double my)
    {
        return mx >= this.graphX && mx < this.graphRight() && my >= this.y && my < this.bodyY;
    }

    public boolean isInLabels(double mx, double my)
    {
        return mx >= this.x && mx < this.graphX && my >= this.bodyY && my < this.bottom();
    }

    public float toX(TimelineView view, double time)
    {
        return (float) (this.graphX + view.xAxis.toPixels(time));
    }

    public double toTime(TimelineView view, double x)
    {
        return view.xAxis.fromPixels(x - this.graphX);
    }

    public float toY(TimelineView view, double value)
    {
        return (float) (this.bottom() - view.yAxis.toPixels(value));
    }

    public double toValue(TimelineView view, double y)
    {
        return view.yAxis.fromPixels(this.bottom() - y);
    }

    public int rowY(TimelineView view, int index)
    {
        return this.bodyY + index * TimelineRow.HEIGHT - view.scrollY;
    }

    /** The row under a height, or null. */
    public TimelineRow rowAt(TimelineView view, List<TimelineRow> rows, double my)
    {
        int index = (int) Math.floor((my - this.bodyY + view.scrollY) / TimelineRow.HEIGHT);

        return my < this.bodyY || my >= this.bottom() || index < 0 || index >= rows.size() ? null : rows.get(index);
    }

    public void clampScroll(TimelineView view, int rows)
    {
        view.scrollY = Math.max(0, Math.min(rows * TimelineRow.HEIGHT - this.bodyH, view.scrollY));
    }

    public void fitTime(TimelineView view, double from, double to)
    {
        view.xAxis.fit(from, to, this.graphW, Math.min(FIT_MARGIN, this.graphW / 8));
    }

    public void fitValues(AxisScale axis, double min, double max)
    {
        axis.fit(min, max, this.bodyH, Math.min(FIT_MARGIN, this.bodyH / 5));
    }
}
