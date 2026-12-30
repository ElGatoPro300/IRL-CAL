package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.KeyframeHandles;
import elgatopro300.irlcal.animation.LightAnimationTrack;
import elgatopro300.irlcal.animation.LightInterpolation;
import elgatopro300.irlcal.animation.LightKeyframe;
import elgatopro300.irlcal.animation.LightProperties;
import elgatopro300.irlcal.graphics.Batcher2D;
import elgatopro300.irlcal.graphics.QuadBuilder;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;

import java.util.Arrays;
import java.util.Locale;

/** One track as curves of its value over time, one for each number, with the handles of the Bezier ones. */
final class CurveGraph
{
    private static final float LINE = 1.1F;
    private static final float SAMPLE = 1.5F;
    private static final int GRID = 0x0CFFFFFF;
    private static final int GRID_ZERO = 0x22FFFFFF;
    private static final int AFTER_END = 0x40000000;
    private static final int INNER = 0xFF000000;
    private static final float MIN_RANGE = 1E-3F;

    private final TimelineBounds bounds;
    private final TimelineModel model;
    private final KeyframePainter painter = new KeyframePainter();
    private final QuadBuilder quads = new QuadBuilder();

    CurveGraph(TimelineBounds bounds, TimelineModel model)
    {
        this.bounds = bounds;
        this.model = model;
    }

    static int curveColor(LightAnimationTrack track, int component)
    {
        if (LightProperties.components(track.property) == 1)
        {
            return TimelineTrackCatalog.getTrackColor(track.property);
        }

        return component == 0 ? UITheme.AXIS_X : component == 1 ? UITheme.AXIS_Y : UITheme.AXIS_Z;
    }

    static String curveName(LightAnimationTrack track, int component)
    {
        if (LightProperties.components(track.property) == 1)
        {
            return UIKeys.KEYFRAME_VALUE.get();
        }

        return String.valueOf((track.property.equals(LightProperties.COLOR) ? "RGB" : "XYZ").charAt(component));
    }

    static String format(float value)
    {
        String number = String.format(Locale.ROOT, Math.abs(value) >= 100F ? "%.1f" : "%.3f", value);

        return number.replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    /** Leaves all the visible curves inside of the graph. */
    void fitValues(LightAnimationTrack track)
    {
        float min = Float.POSITIVE_INFINITY;
        float max = Float.NEGATIVE_INFINITY;

        for (int component = 0; component < this.model.components(track); component++)
        {
            if (!this.model.view.isCurveVisible(component))
            {
                continue;
            }

            if (!track.hasKeyframes())
            {
                float value = this.model.valueAt(track, 0F)[component];

                min = Math.min(min, value);
                max = Math.max(max, value);
            }

            for (LightKeyframe keyframe : track.keyframes)
            {
                float value = keyframe.get(component, 0F);

                min = Math.min(min, value);
                max = Math.max(max, value);
            }
        }

        if (min > max)
        {
            return;
        }

        if (max - min < MIN_RANGE)
        {
            float around = Math.max(0.5F, Math.abs(max) * 0.25F);

            min -= around;
            max += around;
        }

        this.bounds.fitValues(this.model.view.yAxis, min, max);
    }

    /** The point or handle under the cursor, or null. The handles go first, as a short one is over its point. */
    CurveHit hit(LightAnimationTrack track, double mx, double my)
    {
        CurveHit closest = null;
        double distance = DopeSheet.RADIUS * DopeSheet.RADIUS + 1D;

        if (!this.bounds.isInGraph(mx, my))
        {
            return null;
        }

        for (int component = 0; component < this.model.components(track); component++)
        {
            if (!this.model.view.isCurveVisible(component))
            {
                continue;
            }

            for (int i = 0; i < track.keyframes.size(); i++)
            {
                LightKeyframe keyframe = track.keyframes.get(i);

                for (CurveHit.Part part : CurveHit.Part.values())
                {
                    if (!this.hasPart(track, i, part))
                    {
                        continue;
                    }

                    double dx = this.partX(keyframe, component, part) - mx;
                    double dy = this.partY(keyframe, component, part) - my;
                    double other = dx * dx + dy * dy;

                    if (other < distance)
                    {
                        closest = new CurveHit(keyframe, component, part);
                        distance = other;
                    }
                }
            }
        }

        return closest;
    }

    void selectBox(LightAnimationTrack track, double x1, double y1, double x2, double y2)
    {
        for (LightKeyframe keyframe : track.keyframes)
        {
            for (int component = 0; component < this.model.components(track); component++)
            {
                float x = this.partX(keyframe, component, CurveHit.Part.POINT);
                float y = this.partY(keyframe, component, CurveHit.Part.POINT);

                if (this.model.view.isCurveVisible(component) && x >= Math.min(x1, x2) && x <= Math.max(x1, x2) && y >= Math.min(y1, y2) && y <= Math.max(y1, y2))
                {
                    this.model.add(keyframe);
                }
            }
        }
    }

    void render(UIContext ctx, LightAnimationTrack track, TimelineGhosts ghosts)
    {
        Batcher2D batcher = ctx.batcher;

        batcher.clip(this.bounds.graphX, this.bounds.bodyY, this.bounds.graphW, this.bounds.bodyH);
        this.renderGrid(batcher, track);
        this.renderCurves(batcher, track);
        this.renderHandles(batcher, track);
        this.renderPoints(ctx, track, ghosts);
        batcher.unclip();
    }

    private void renderGrid(Batcher2D batcher, LightAnimationTrack track)
    {
        double step = this.model.view.yAxis.gridStep(0.001D, 22D);
        double bottom = this.bounds.toValue(this.model.view, this.bounds.bottom());
        double top = this.bounds.toValue(this.model.view, this.bounds.bodyY);
        int end = Math.round(this.bounds.toX(this.model.view, track.duration));

        for (long i = (long) Math.ceil(bottom / step); i * step <= top; i++)
        {
            int y = Math.round(this.bounds.toY(this.model.view, i * step));

            batcher.box(this.bounds.graphX, y, this.bounds.graphRight(), y + 1, i == 0L ? GRID_ZERO : GRID);
            batcher.text(format((float) (i * step)), this.bounds.graphX + 3, y - 9, UITheme.TEXT_MUTED);
        }

        if (end < this.bounds.graphRight())
        {
            batcher.box(Math.max(this.bounds.graphX, end), this.bounds.bodyY, this.bounds.graphRight(), this.bounds.bottom(), AFTER_END);
        }
    }

    private void renderCurves(Batcher2D batcher, LightAnimationTrack track)
    {
        float[] times = this.sampleTimes(track);
        float[][] values = new float[times.length][];

        for (int i = 0; i < times.length; i++)
        {
            values[i] = this.model.valueAt(track, times[i]);
        }

        for (int component = 0; component < this.model.components(track); component++)
        {
            if (!this.model.view.isCurveVisible(component))
            {
                continue;
            }

            for (int i = 1; i < times.length; i++)
            {
                this.quads.line(
                    this.bounds.toX(this.model.view, times[i - 1]),
                    this.bounds.toY(this.model.view, values[i - 1][component]),
                    this.bounds.toX(this.model.view, times[i]),
                    this.bounds.toY(this.model.view, values[i][component]),
                    LINE
                );
            }

            this.quads.flush(batcher, UITheme.withAlpha(curveColor(track, component), track.hasKeyframes() ? 1F : 0.4F));
        }
    }

    /** Every few pixels, and on both sides of each keyframe, so that the corners and the jumps are where they are. */
    private float[] sampleTimes(LightAnimationTrack track)
    {
        float from = (float) Math.max(0D, this.bounds.toTime(this.model.view, this.bounds.graphX));
        float to = (float) Math.min(track.duration, this.bounds.toTime(this.model.view, this.bounds.graphRight()));

        if (to <= from)
        {
            return new float[0];
        }

        int steps = Math.max(1, (int) Math.ceil((to - from) * this.model.view.xAxis.getZoom() / SAMPLE));
        float[] times = new float[steps + 1 + track.keyframes.size() * 2];
        int count = 0;

        for (int i = 0; i <= steps; i++)
        {
            times[count++] = from + (to - from) * i / steps;
        }

        for (LightKeyframe keyframe : track.keyframes)
        {
            if (keyframe.tick > from && keyframe.tick < to)
            {
                times[count++] = keyframe.tick - 0.01F;
                times[count++] = keyframe.tick;
            }
        }

        times = Arrays.copyOf(times, count);
        Arrays.sort(times);

        return times;
    }

    private void renderHandles(Batcher2D batcher, LightAnimationTrack track)
    {
        for (int component = 0; component < this.model.components(track); component++)
        {
            if (!this.model.view.isCurveVisible(component))
            {
                continue;
            }

            int color = curveColor(track, component);

            for (int i = 0; i < track.keyframes.size(); i++)
            {
                LightKeyframe keyframe = track.keyframes.get(i);

                for (CurveHit.Part part : CurveHit.Part.values())
                {
                    if (part != CurveHit.Part.POINT && this.hasPart(track, i, part))
                    {
                        float x = this.partX(keyframe, component, part);
                        float y = this.partY(keyframe, component, part);

                        this.quads.line(this.partX(keyframe, component, CurveHit.Part.POINT), this.partY(keyframe, component, CurveHit.Part.POINT), x, y, 1F);
                        this.quads.box(x - 2F, y - 2F, x + 2F, y + 2F);
                    }
                }
            }

            this.quads.flush(batcher, UITheme.interpolateColor(color, UITheme.TEXT_ACTIVE, 0.5F));
        }
    }

    private void renderPoints(UIContext ctx, LightAnimationTrack track, TimelineGhosts ghosts)
    {
        CurveHit hovered = this.hit(track, ctx.mouseX, ctx.mouseY);
        boolean removing = CalPlatform.hasControlDown();
        float pulse = 0.45F + 0.25F * (float) Math.sin(System.currentTimeMillis() / 150D);

        for (int component = 0; component < this.model.components(track); component++)
        {
            if (!this.model.view.isCurveVisible(component))
            {
                continue;
            }

            for (LightKeyframe keyframe : track.keyframes)
            {
                boolean selected = this.model.selection.contains(keyframe);
                boolean hover = hovered != null && hovered.part() == CurveHit.Part.POINT && hovered.keyframe() == keyframe && hovered.component() == component;

                this.painter.add(
                    keyframe.getShape(),
                    this.partX(keyframe, component, CurveHit.Part.POINT),
                    this.partY(keyframe, component, CurveHit.Part.POINT),
                    hover && removing ? UITheme.ACCENT_RED : selected || hover ? UITheme.TEXT_ACTIVE : curveColor(track, component),
                    selected ? UITheme.primaryColor() : INNER,
                    hover && removing
                );
            }

            for (float time : ghosts.of(track))
            {
                float y = this.bounds.toY(this.model.view, this.model.valueAt(track, time)[component]);

                this.painter.add(ghosts.shape(), this.bounds.toX(this.model.view, time), y, UITheme.withAlpha(UITheme.TEXT_ACTIVE, pulse), UITheme.withAlpha(INNER, pulse), false);
            }
        }

        this.painter.flush(ctx.batcher);
    }

    /** The handles are only there when the curve on their side is a Bezier one. */
    private boolean hasPart(LightAnimationTrack track, int index, CurveHit.Part part)
    {
        int count = track.keyframes.size();

        if (part == CurveHit.Part.POINT)
        {
            return true;
        }

        if (count < 2)
        {
            return false;
        }

        if (part == CurveHit.Part.RIGHT)
        {
            return (index < count - 1 || track.looping) && track.keyframes.get(index).getInterpolation() == LightInterpolation.BEZIER;
        }

        return (index > 0 || track.looping) && track.keyframes.get(Math.floorMod(index - 1, count)).getInterpolation() == LightInterpolation.BEZIER;
    }

    private float partX(LightKeyframe keyframe, int component, CurveHit.Part part)
    {
        KeyframeHandles handles = keyframe.getHandles(component);

        return this.bounds.toX(this.model.view, keyframe.tick + switch (part)
        {
            case POINT -> 0F;
            case LEFT -> -handles.lx;
            case RIGHT -> handles.rx;
        });
    }

    private float partY(LightKeyframe keyframe, int component, CurveHit.Part part)
    {
        KeyframeHandles handles = keyframe.getHandles(component);

        return this.bounds.toY(this.model.view, keyframe.get(component, 0F) + switch (part)
        {
            case POINT -> 0F;
            case LEFT -> handles.ly;
            case RIGHT -> handles.ry;
        });
    }
}
