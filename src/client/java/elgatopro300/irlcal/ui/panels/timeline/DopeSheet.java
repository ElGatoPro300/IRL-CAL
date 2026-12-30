package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.LightAnimationTrack;
import elgatopro300.irlcal.animation.LightKeyframe;
import elgatopro300.irlcal.animation.timeline.KeyframeOperations;
import elgatopro300.irlcal.graphics.Batcher2D;
import elgatopro300.irlcal.graphics.QuadBuilder;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UITheme;

import java.util.List;

/** The keyframes of all the tracks, a line for each one. */
final class DopeSheet
{
    static final int RADIUS = 5;

    private static final int LANE = 0x05FFFFFF;
    private static final int DIVIDER = 0x0CFFFFFF;
    private static final int AFTER_END = 0x40000000;
    private static final int INNER = 0xFF000000;
    private static final int ADDED = 0xFFFFFFFF;
    private static final int COPIED = 0xFFFFDD44;

    private final TimelineBounds bounds;
    private final TimelineModel model;
    private final KeyframePainter painter = new KeyframePainter();
    private final QuadBuilder marks = new QuadBuilder();

    DopeSheet(TimelineBounds bounds, TimelineModel model)
    {
        this.bounds = bounds;
        this.model = model;
    }

    /** The keyframe under a point, the closest one, or null. */
    LightKeyframe keyframeAt(List<TimelineRow> rows, double mx, double my)
    {
        TimelineRow row = this.bounds.isInGraph(mx, my) ? this.bounds.rowAt(this.model.view, rows, my) : null;
        LightKeyframe closest = null;
        double distance = RADIUS + 0.5D;

        if (row != null && !row.isGroup())
        {
            for (LightKeyframe keyframe : row.track().keyframes)
            {
                double other = Math.abs(this.bounds.toX(this.model.view, keyframe.tick) - mx);

                if (other < distance)
                {
                    closest = keyframe;
                    distance = other;
                }
            }
        }

        return closest;
    }

    /** Selects the ones inside of a box of the screen. */
    void selectBox(List<TimelineRow> rows, double x1, double y1, double x2, double y2)
    {
        for (int i = 0; i < rows.size(); i++)
        {
            int center = this.bounds.rowY(this.model.view, i) + TimelineRow.HEIGHT / 2;

            if (rows.get(i).isGroup() || center < Math.min(y1, y2) || center > Math.max(y1, y2))
            {
                continue;
            }

            for (LightKeyframe keyframe : rows.get(i).track().keyframes)
            {
                float x = this.bounds.toX(this.model.view, keyframe.tick);

                if (x >= Math.min(x1, x2) && x <= Math.max(x1, x2))
                {
                    this.model.add(keyframe);
                }
            }
        }
    }

    void render(UIContext ctx, List<TimelineRow> rows, TimelineGhosts ghosts)
    {
        Batcher2D batcher = ctx.batcher;
        LightKeyframe hovered = this.keyframeAt(rows, ctx.mouseX, ctx.mouseY);

        batcher.clip(this.bounds.graphX, this.bounds.bodyY, this.bounds.graphW, this.bounds.bodyH);

        for (int i = 0; i < rows.size(); i++)
        {
            int y = this.bounds.rowY(this.model.view, i);

            if (y + TimelineRow.HEIGHT > this.bounds.bodyY && y < this.bounds.bottom())
            {
                this.renderLane(ctx, rows.get(i), y, i % 2 == 1);
                this.renderKeyframes(batcher, rows.get(i), y + TimelineRow.HEIGHT / 2, hovered, ghosts);
            }
        }

        batcher.unclip();
    }

    private void renderLane(UIContext ctx, TimelineRow row, int y, boolean odd)
    {
        Batcher2D batcher = ctx.batcher;
        int left = this.bounds.graphX;
        int right = this.bounds.graphRight();
        int bottom = y + TimelineRow.HEIGHT;
        boolean hover = this.bounds.isInGraph(ctx.mouseX, ctx.mouseY) && ctx.mouseY >= y && ctx.mouseY < bottom;

        if (odd)
        {
            batcher.box(left, y, right, bottom, LANE);
        }

        if (row.isGroup())
        {
            batcher.box(left, y, right, bottom, UITheme.withAlpha(row.color(), 0.05F));
        }
        else if (hover || row.track() == this.model.activeTrack())
        {
            batcher.box(left, y, right, bottom, UITheme.withAlpha(row.color(), hover ? 0.14F : 0.08F));
        }

        batcher.box(left, bottom - 1, right, bottom, DIVIDER);

        if (row.isGroup())
        {
            return;
        }

        LightAnimationTrack track = row.track();
        int end = Math.max(left, Math.round(this.bounds.toX(this.model.view, track.duration)));

        if (end < right)
        {
            batcher.box(end, y, right, bottom, AFTER_END);
            batcher.box(end, y, end + 1, bottom, UITheme.withAlpha(row.color(), 0.35F));
        }

        /* A shorter loop is somewhere else than the cursor of the whole animation */
        float local = track.toLocalTime(this.model.animation().playbackTimeMs);

        if (track.hasKeyframes() && Math.abs(local - this.model.animation().getCursor()) > 1F)
        {
            int x = Math.round(this.bounds.toX(this.model.view, local));

            batcher.box(x, y + 1, x + 1, bottom - 2, UITheme.withAlpha(UITheme.primaryColor(), 0.6F));
        }
    }

    private void renderKeyframes(Batcher2D batcher, TimelineRow row, int center, LightKeyframe hovered, TimelineGhosts ghosts)
    {
        if (row.isGroup())
        {
            if (this.model.view.folded.contains(row.group()))
            {
                this.renderFolded(batcher, row, center);
            }

            return;
        }

        LightAnimationTrack track = row.track();
        boolean removing = CalPlatform.hasControlDown();
        int components = this.model.components(track);

        for (int i = 0; i < track.keyframes.size(); i++)
        {
            LightKeyframe keyframe = track.keyframes.get(i);
            LightKeyframe next = i + 1 < track.keyframes.size() ? track.keyframes.get(i + 1) : null;
            float x = this.bounds.toX(this.model.view, keyframe.tick);

            if (next != null && KeyframeOperations.hasSameValue(keyframe, next, components))
            {
                this.marks.box(x, center - 1, this.bounds.toX(this.model.view, next.tick), center + 1);
            }

            if (keyframe.duration > 0F)
            {
                float end = this.bounds.toX(this.model.view, keyframe.tick + keyframe.duration);
                float top = center - 6;

                this.marks.box(x, top, end, top + 1);
                this.marks.box(x, top - 1, x + 1, top + 2);
                this.marks.box(end - 1, top - 1, end, top + 2);
            }
        }

        this.marks.flush(batcher, UITheme.withAlpha(row.color(), 0.45F));

        for (LightKeyframe keyframe : track.keyframes)
        {
            boolean selected = this.model.selection.contains(keyframe);
            boolean hover = keyframe == hovered;
            int color = keyframe.color == null ? row.color() : 0xFF000000 | keyframe.color;
            int outer = hover && removing ? UITheme.ACCENT_RED : selected || hover ? UITheme.TEXT_ACTIVE : color;

            this.painter.add(
                keyframe.getShape(),
                this.bounds.toX(this.model.view, keyframe.tick),
                center,
                outer,
                selected ? UITheme.primaryColor() : INNER,
                hover && removing
            );
        }

        float pulse = 0.45F + 0.25F * (float) Math.sin(System.currentTimeMillis() / 150D);

        for (float time : ghosts.of(track))
        {
            this.painter.add(ghosts.shape(), this.bounds.toX(this.model.view, time), center, UITheme.withAlpha(ghosts.isCopy() ? COPIED : ADDED, pulse), UITheme.withAlpha(INNER, pulse), false);
        }

        this.painter.flush(batcher);
    }

    /** Where the hidden tracks of a folded group have keyframes. */
    private void renderFolded(Batcher2D batcher, TimelineRow row, int center)
    {
        for (LightAnimationTrack track : this.model.animation().tracks)
        {
            if (TrackGroup.of(track.property) == row.group())
            {
                for (LightKeyframe keyframe : track.keyframes)
                {
                    float x = this.bounds.toX(this.model.view, keyframe.tick);

                    this.marks.quad(x, center - 3, x - 3, center, x, center + 3, x + 3, center);
                }
            }
        }

        this.marks.flush(batcher, UITheme.withAlpha(row.color(), 0.6F));
    }
}
