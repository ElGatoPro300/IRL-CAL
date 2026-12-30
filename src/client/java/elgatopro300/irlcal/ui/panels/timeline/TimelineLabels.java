package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.LightAnimationTrack;
import elgatopro300.irlcal.graphics.Batcher2D;
import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UITheme;

import java.util.List;

/** The names of the tracks, or the curves of the open one. */
final class TimelineLabels
{
    static final int ICON_W = 18;

    private static final int INDENT = 10;
    private static final int LANE = 0x05FFFFFF;
    private static final int DIVIDER = 0x0CFFFFFF;

    private TimelineLabels()
    {
    }

    static void render(UIContext ctx, TimelineBounds bounds, TimelineModel model, List<TimelineRow> rows)
    {
        Batcher2D batcher = ctx.batcher;

        batcher.clip(bounds.x, bounds.bodyY, bounds.labelsW, bounds.bodyH);

        for (int i = 0; i < rows.size(); i++)
        {
            int y = bounds.rowY(model.view, i);

            if (y + TimelineRow.HEIGHT > bounds.bodyY && y < bounds.bottom())
            {
                renderRow(ctx, bounds, model, rows.get(i), y, i % 2 == 1);
            }
        }

        batcher.unclip();
        batcher.box(bounds.graphX - 1, bounds.bodyY, bounds.graphX, bounds.bottom(), DIVIDER);
    }

    private static void renderRow(UIContext ctx, TimelineBounds bounds, TimelineModel model, TimelineRow row, int y, boolean odd)
    {
        Batcher2D batcher = ctx.batcher;
        int right = bounds.graphX;
        int bottom = y + TimelineRow.HEIGHT;
        boolean hover = bounds.isInLabels(ctx.mouseX, ctx.mouseY) && ctx.mouseY >= y && ctx.mouseY < bottom;
        boolean active = !row.isGroup() && row.track() == model.activeTrack();
        int x = bounds.x + (row.isGroup() ? 0 : INDENT);
        int color = row.color();

        if (odd)
        {
            batcher.box(bounds.x, y, right, bottom, LANE);
        }

        if (row.isGroup())
        {
            batcher.gradientH(x, y, right, bottom, UITheme.withAlpha(color, hover ? 0.35F : 0.16F), UITheme.withAlpha(color, hover ? 0.08F : 0.03F));
        }
        else
        {
            batcher.gradientH(x, y, right, bottom, UITheme.withAlpha(color, active ? 0.30F : hover ? 0.22F : 0.08F), UITheme.withAlpha(color, active ? 0.12F : hover ? 0.05F : 0.015F));
        }

        batcher.box(x, y, x + 2, bottom, UITheme.withAlpha(color, row.isGroup() || active ? 1F : 0.5F));
        batcher.box(bounds.x, bottom - 1, right, bottom, DIVIDER);

        Icon icon;

        if (row.isGroup())
        {
            icon = model.view.folded.contains(row.group()) ? Icons.HORIZONTAL_ARROW : Icons.VERTICAL_ARROW;
            batcher.icon(row.group().icon(), x + 4, y, color);
        }
        else
        {
            boolean overIcon = hover && ctx.mouseX >= right - ICON_W;

            icon = hover ? Icons.CURVES : TimelineTrackCatalog.getTrackIcon(row.track().property);
            color = overIcon ? UITheme.TEXT_ACTIVE : color;
        }

        int textX = x + (row.isGroup() ? 22 : 7);

        batcher.text(
            UITheme.trimToWidth(row.label(), right - ICON_W - textX - 2),
            textX,
            y + 4,
            hover || active ? UITheme.TEXT_ACTIVE : row.isGroup() || row.track().hasKeyframes() ? UITheme.TEXT_PRIMARY : UITheme.TEXT_SECONDARY
        );
        batcher.icon(icon, right - ICON_W + 1 + (16 - icon.w) / 2, y + (TimelineRow.HEIGHT - icon.h) / 2, row.isGroup() ? UITheme.TEXT_SECONDARY : color);
    }

    /** How to leave the curves, and the name and the value of each one; a click hides it. */
    static void renderCurves(UIContext ctx, TimelineBounds bounds, TimelineModel model, LightAnimationTrack track, float time)
    {
        Batcher2D batcher = ctx.batcher;
        int color = TimelineTrackCatalog.getTrackColor(track.property);
        int row = curveRow(bounds, ctx.mouseX, ctx.mouseY);
        int right = bounds.graphX;
        int y = bounds.bodyY;
        float[] values = model.valueAt(track, time);

        batcher.clip(bounds.x, bounds.bodyY, bounds.labelsW, bounds.bodyH);
        batcher.gradientH(bounds.x, y, right, y + TimelineRow.HEIGHT, UITheme.withAlpha(color, row == 0 ? 0.35F : 0.16F), UITheme.withAlpha(color, row == 0 ? 0.08F : 0.03F));
        batcher.box(bounds.x, y, bounds.x + 2, y + TimelineRow.HEIGHT, color);
        batcher.icon(Icons.ARROW_LEFT, bounds.x + 4, y, UITheme.TEXT_SECONDARY);
        batcher.text(UITheme.trimToWidth(TimelineTrackCatalog.getPropertyLabel(track.property), right - bounds.x - 26), bounds.x + 22, y + 4, UITheme.TEXT_ACTIVE);

        for (int i = 0; i < values.length; i++)
        {
            boolean visible = model.view.isCurveVisible(i);
            int curve = CurveGraph.curveColor(track, i);
            int rowY = y + (i + 1) * TimelineRow.HEIGHT;
            boolean hover = row == i + 1;

            batcher.gradientH(bounds.x, rowY, right, rowY + TimelineRow.HEIGHT, UITheme.withAlpha(curve, hover ? 0.22F : 0.08F), UITheme.withAlpha(curve, hover ? 0.05F : 0.015F));
            batcher.box(bounds.x, rowY, bounds.x + 2, rowY + TimelineRow.HEIGHT, UITheme.withAlpha(curve, visible ? 1F : 0.3F));
            batcher.box(bounds.x, rowY + TimelineRow.HEIGHT - 1, right, rowY + TimelineRow.HEIGHT, DIVIDER);
            batcher.icon(visible ? Icons.VISIBLE : Icons.INVISIBLE, bounds.x + 4, rowY, visible ? curve : UITheme.TEXT_MUTED);
            batcher.text(CurveGraph.curveName(track, i), bounds.x + 22, rowY + 4, visible ? UITheme.TEXT_PRIMARY : UITheme.TEXT_MUTED);

            String value = CurveGraph.format(values[i]);

            batcher.text(value, right - 5 - CalPlatform.textWidth(value), rowY + 4, UITheme.TEXT_SECONDARY);
        }

        batcher.unclip();
        batcher.box(right - 1, bounds.bodyY, right, bounds.bottom(), DIVIDER);
    }

    /** 0 to leave the curves, and then the number of each one starting at 1. */
    static int curveRow(TimelineBounds bounds, int mx, int my)
    {
        return bounds.isInLabels(mx, my) ? (my - bounds.bodyY) / TimelineRow.HEIGHT : -1;
    }

    /** Sends a click on the names to what it does. */
    static void click(TimelineBounds bounds, TimelineModel model, List<TimelineRow> rows, int mx, int my, boolean twice)
    {
        LightAnimationTrack curves = model.curvesTrack();

        if (curves != null)
        {
            int row = curveRow(bounds, mx, my);

            if (row == 0)
            {
                model.view.openCurves(null);
            }
            else if (row <= model.components(curves))
            {
                model.view.toggleCurve(row - 1);
                model.view.fitY = true;
            }

            return;
        }

        TimelineRow row = bounds.rowAt(model.view, rows, my);

        if (row == null)
        {
            return;
        }

        if (row.isGroup())
        {
            if (!model.view.folded.remove(row.group()))
            {
                model.view.folded.add(row.group());
            }

            return;
        }

        model.selection.clear();
        model.view.active = row.track().property;

        if (twice || mx >= bounds.graphX - ICON_W)
        {
            model.view.openCurves(row.track().property);
        }
    }
}
