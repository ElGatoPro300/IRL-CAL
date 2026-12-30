package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.TimelineTimeFormatter;
import elgatopro300.irlcal.graphics.Batcher2D;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.EditorSettings;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UITheme;

/** The time over the keyframes: its marks, the lines that go down from them, and the cursor. */
final class TimelineRuler
{
    private static final int HEADER = 0xFF10151E;
    private static final int HEADER_LINE = 0xFF202731;
    private static final int GRID_LINE = 0x0AFFFFFF;
    private static final double SECOND = 1000D;
    private static final double MIN_MARK = 8D;

    private TimelineRuler()
    {
    }

    static boolean isTicksMode()
    {
        return EditorSettings.INSTANCE.durationMode == null || EditorSettings.INSTANCE.durationMode.equals("ticks");
    }

    static void renderMarks(UIContext ctx, TimelineBounds bounds, TimelineView view, float length)
    {
        Batcher2D batcher = ctx.batcher;
        boolean ticks = isTicksMode();
        double unit = ticks ? TimelineModel.TICK : SECOND / 10D;
        double step = view.xAxis.gridStep(unit, MIN_MARK);
        double labelStep = view.xAxis.gridStep(unit, CalPlatform.textWidth(TimelineTimeFormatter.formatMark(length, ticks)) + 14D);
        int top = bounds.bodyY;

        batcher.box(bounds.graphX, bounds.y, bounds.graphRight(), top, HEADER);
        batcher.box(bounds.graphX, top - 1, bounds.graphRight(), top, HEADER_LINE);
        batcher.clip(bounds.graphX, bounds.y, bounds.graphW, bounds.h);

        for (long i = firstMark(bounds, view, step); i * step <= length + 0.5D; i++)
        {
            int x = Math.round(bounds.toX(view, i * step));

            if (x >= bounds.graphRight())
            {
                break;
            }

            batcher.box(x, top - 4, x + 1, top, 0x55FFFFFF);
        }

        for (long i = firstMark(bounds, view, labelStep); i * labelStep <= length + 0.5D; i++)
        {
            int x = Math.round(bounds.toX(view, i * labelStep));

            if (x >= bounds.graphRight())
            {
                break;
            }

            batcher.box(x, top - 7, x + 1, top, 0xAAFFFFFF);
            batcher.box(x, top, x + 1, bounds.bottom(), GRID_LINE);
            batcher.text(TimelineTimeFormatter.formatMark((float) (i * labelStep), ticks), x + 3, bounds.y + 4, UITheme.TEXT_SECONDARY);
        }

        batcher.unclip();
    }

    static void renderCursor(UIContext ctx, TimelineBounds bounds, TimelineView view, float cursor)
    {
        Batcher2D batcher = ctx.batcher;
        int x = Math.round(bounds.toX(view, cursor));
        String label = TimelineTimeFormatter.formatMark(cursor, isTicksMode());
        int color = UITheme.primaryColor();
        int labelW = CalPlatform.textWidth(label) + 6;

        batcher.clip(bounds.graphX, bounds.y, bounds.graphW, bounds.h);
        batcher.box(x, bounds.y, x + 1, bounds.bottom(), color);

        /* On the side with room for it */
        int labelX = x + labelW > bounds.graphRight() ? x - labelW + 1 : x;

        batcher.box(labelX, bounds.y + 1, labelX + labelW, bounds.y + 13, color);
        batcher.text(label, labelX + 3, bounds.y + 3, UITheme.TEXT_ACTIVE);
        batcher.unclip();
    }

    private static long firstMark(TimelineBounds bounds, TimelineView view, double step)
    {
        return Math.max(0L, (long) Math.floor(bounds.toTime(view, bounds.graphX) / step));
    }
}
