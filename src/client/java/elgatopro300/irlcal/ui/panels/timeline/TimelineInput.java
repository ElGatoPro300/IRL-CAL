package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.KeyframeHandles;
import elgatopro300.irlcal.animation.KeyframeShape;
import elgatopro300.irlcal.animation.LightAnimationTrack;
import elgatopro300.irlcal.animation.LightKeyframe;
import elgatopro300.irlcal.animation.timeline.KeyframeOperations;
import elgatopro300.irlcal.manager.UndoManager;
import elgatopro300.irlcal.platform.CalInputKeys;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.state.EditorSessionState;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Turns the mouse over the keyframes into what the editors of BBS CML do with it. */
final class TimelineInput
{
    private static final int DEAD_ZONE = 2;

    private enum Gesture
    {
        NONE, CURSOR, BOX, KEYFRAMES, HANDLE, PAN
    }

    private final TimelineBounds bounds;
    private final TimelineModel model;
    private final KeyframeActions actions;
    private final DopeSheet sheet;
    private final CurveGraph graph;
    private final EditorSessionState session;

    private Gesture gesture = Gesture.NONE;
    private TimelineMode mode = TimelineMode.NONE;
    private double pressX;
    private double pressY;
    private double lastX;
    private double lastY;
    private boolean moved;
    /** The keyframe or handle that is dragged. */
    private CurveHit grabbed;
    private Map<LightKeyframe, Float> times = Map.of();
    private final Map<LightKeyframe, Float> values = new HashMap<>();
    /** Milliseconds between the keyframes and their copies while they are stacked. */
    private float gap = TimelineModel.TICK;

    TimelineInput(TimelineBounds bounds, TimelineModel model, KeyframeActions actions, DopeSheet sheet, CurveGraph graph, EditorSessionState session)
    {
        this.bounds = bounds;
        this.model = model;
        this.actions = actions;
        this.sheet = sheet;
        this.graph = graph;
        this.session = session;
    }

    /** Whether the key is still held since the shortcut that used it. */
    boolean isRepeated(int keyCode)
    {
        return this.session.isTakenByShortcut(keyCode);
    }

    boolean isBusy()
    {
        return this.gesture != Gesture.NONE || this.mode != TimelineMode.NONE;
    }

    boolean isInMode()
    {
        return this.mode != TimelineMode.NONE;
    }

    void startScale()
    {
        if (this.model.selection.size() > 1 && !this.isBusy())
        {
            this.mode = TimelineMode.SCALE;
            this.times = this.actions.selectionTimes();
            UndoManager.pushState();
        }
    }

    void startStack()
    {
        if (!this.model.selection.isEmpty() && !this.isBusy())
        {
            this.mode = TimelineMode.STACK;
            this.gap = TimelineModel.TICK;
        }
    }

    /** Esc leaves the mode, or the curves. */
    boolean cancel()
    {
        if (this.mode == TimelineMode.SCALE)
        {
            this.times.forEach((keyframe, time) -> keyframe.tick = time);
            UndoManager.dropState();
        }

        boolean cancelled = this.mode != TimelineMode.NONE;

        this.mode = TimelineMode.NONE;

        return cancelled;
    }

    private void acceptMode(double mx)
    {
        if (this.mode == TimelineMode.STACK)
        {
            this.actions.stack(this.gap, (float) this.bounds.toTime(this.model.view, mx));
        }
        else
        {
            this.actions.settle();
        }

        this.mode = TimelineMode.NONE;
    }

    /** The scale follows the mouse without any button. */
    void update(double mx)
    {
        if (this.mode != TimelineMode.SCALE)
        {
            return;
        }

        float start = Float.MAX_VALUE;
        float end = 0F;
        float limit = Float.MAX_VALUE;

        for (Map.Entry<LightKeyframe, Float> entry : this.times.entrySet())
        {
            LightAnimationTrack track = this.model.trackOf(entry.getKey());

            start = Math.min(start, entry.getValue());
            end = Math.max(end, entry.getValue());
            limit = track == null ? limit : Math.min(limit, track.duration);
        }

        if (end > start)
        {
            float ratio = (float) Math.max(0D, (this.bounds.toTime(this.model.view, mx) - start) / (end - start));

            KeyframeOperations.scaleTime(this.times, ratio, isFree() ? 0F : TimelineModel.TICK, limit);
        }
    }

    boolean mouseClicked(List<TimelineRow> rows, int mx, int my, int btn)
    {
        if (this.mode != TimelineMode.NONE)
        {
            if (btn == 0)
            {
                this.acceptMode(mx);
            }
            else
            {
                this.cancel();
            }

            return true;
        }

        this.pressX = mx;
        this.pressY = my;
        this.lastX = mx;
        this.lastY = my;
        this.moved = false;

        if (btn == 2)
        {
            this.gesture = Gesture.PAN;
        }
        else if (btn == 0 && this.bounds.isInRuler(mx, my))
        {
            this.moveCursor(mx);
        }
        else if (btn == 0 && this.bounds.isInGraph(mx, my))
        {
            this.pressGraph(rows, mx, my);
        }

        return true;
    }

    private void pressGraph(List<TimelineRow> rows, int mx, int my)
    {
        LightAnimationTrack curves = this.model.curvesTrack();
        CurveHit hit = this.hit(rows, mx, my);
        TimelineRow row = curves == null ? this.bounds.rowAt(this.model.view, rows, my) : null;
        LightAnimationTrack track = curves != null ? curves : row == null ? null : row.track();

        if (CalPlatform.hasControlDown())
        {
            if (hit != null && hit.part() == CurveHit.Part.POINT)
            {
                this.actions.remove(hit.keyframe());
            }
            else if (track != null && this.isInside(track, mx))
            {
                this.actions.insert(track, this.pointedTime(mx));
            }

            return;
        }

        if (this.isAltDown())
        {
            this.pressWithAlt(mx);

            return;
        }

        if (hit != null)
        {
            this.pressKeyframe(hit);
        }
        else if (CalPlatform.hasShiftDown())
        {
            this.gesture = Gesture.BOX;
        }
        else
        {
            this.model.selection.clear();
            this.model.view.active = track == null ? this.model.view.active : track.property;
            this.moveCursor(mx);
        }
    }

    private void pressWithAlt(int mx)
    {
        if (this.model.selection.isEmpty() || CalPlatform.hasShiftDown())
        {
            this.model.selection.clear();
            this.actions.selectColumn((float) this.bounds.toTime(this.model.view, mx), (float) (DopeSheet.RADIUS / this.model.view.xAxis.getZoom()));
        }
        else
        {
            this.actions.duplicate(this.pointedTime(mx));
        }
    }

    private void pressKeyframe(CurveHit hit)
    {
        LightKeyframe keyframe = hit.keyframe();

        if (hit.part() == CurveHit.Part.POINT && CalPlatform.hasShiftDown() && this.model.selection.contains(keyframe))
        {
            this.model.selection.remove(keyframe);

            return;
        }

        if (CalPlatform.hasShiftDown() && hit.part() == CurveHit.Part.POINT)
        {
            this.model.add(keyframe);
        }
        else if (!this.model.selection.contains(keyframe))
        {
            this.model.select(keyframe);
        }

        this.grabbed = hit;
        this.gesture = hit.part() == CurveHit.Part.POINT ? Gesture.KEYFRAMES : Gesture.HANDLE;
        this.times = this.actions.selectionTimes();
        this.values.clear();

        for (LightKeyframe selected : this.model.selection)
        {
            this.values.put(selected, selected.get(hit.component(), 0F));
        }
    }

    void mouseDragged(double mx, double my)
    {
        if (this.gesture == Gesture.NONE)
        {
            return;
        }

        if (!this.moved && this.gesture != Gesture.CURSOR && Math.abs(mx - this.pressX) < DEAD_ZONE && Math.abs(my - this.pressY) < DEAD_ZONE)
        {
            return;
        }

        if (!this.moved && (this.gesture == Gesture.KEYFRAMES || this.gesture == Gesture.HANDLE))
        {
            UndoManager.pushState();
        }

        this.moved = true;

        switch (this.gesture)
        {
            case CURSOR -> this.moveCursor(mx);
            case PAN -> this.pan(mx - this.lastX, my - this.lastY);
            case KEYFRAMES -> this.dragKeyframes(mx, my);
            case HANDLE -> this.dragHandle(mx, my);
            default ->
            {
            }
        }

        this.lastX = mx;
        this.lastY = my;
    }

    void mouseReleased(List<TimelineRow> rows)
    {
        if (this.gesture == Gesture.BOX && this.moved)
        {
            LightAnimationTrack curves = this.model.curvesTrack();

            if (curves != null)
            {
                this.graph.selectBox(curves, this.pressX, this.pressY, this.lastX, this.lastY);
            }
            else
            {
                this.sheet.selectBox(rows, this.pressX, this.pressY, this.lastX, this.lastY);
            }
        }
        else if (this.gesture == Gesture.KEYFRAMES && this.moved)
        {
            this.actions.settle();
        }

        this.gesture = Gesture.NONE;
        this.grabbed = null;
    }

    void scroll(int mx, int my, double amount)
    {
        if (this.mode == TimelineMode.STACK)
        {
            this.gap = Math.max(TimelineModel.TICK, this.gap + (amount > 0D ? TimelineModel.TICK : -TimelineModel.TICK));

            return;
        }

        boolean curves = this.model.curvesTrack() != null;

        if (this.bounds.isInLabels(mx, my) && !curves || CalPlatform.hasShiftDown() && !curves)
        {
            this.model.view.scrollY -= (int) Math.round(amount * TimelineRow.HEIGHT);
        }
        else if (curves && CalPlatform.hasShiftDown())
        {
            this.model.view.yAxis.zoomAt(this.bounds.bottom() - my, amount);
        }
        else
        {
            this.model.view.xAxis.zoomAt(mx - this.bounds.graphX, amount);
        }
    }

    void render(UIContext ctx)
    {
        if (this.gesture != Gesture.BOX || !this.moved)
        {
            return;
        }

        float x1 = (float) Math.max(this.bounds.graphX, Math.min(this.pressX, this.lastX));
        float y1 = (float) Math.max(this.bounds.bodyY, Math.min(this.pressY, this.lastY));
        float x2 = (float) Math.min(this.bounds.graphRight(), Math.max(this.pressX, this.lastX));
        float y2 = (float) Math.min(this.bounds.bottom(), Math.max(this.pressY, this.lastY));

        ctx.batcher.box(x1, y1, x2, y2, UITheme.withAlpha(UITheme.primaryColor(), 0.25F));
        ctx.batcher.outline(x1, y1, x2, y2, UITheme.primaryColor(), 1);
    }

    /** What a click would create with the keys that are held. */
    TimelineGhosts ghosts(List<TimelineRow> rows, int mx, int my)
    {
        if (this.mode != TimelineMode.STACK && (this.isBusy() || !this.bounds.isInGraph(mx, my)))
        {
            return TimelineGhosts.NONE;
        }

        Map<LightAnimationTrack, List<Float>> ghosts = new LinkedHashMap<>();
        LightKeyframe selected = this.model.selected();

        if (this.mode == TimelineMode.STACK || this.isAltDown() && !CalPlatform.hasShiftDown() && selected != null)
        {
            float time = (float) this.bounds.toTime(this.model.view, mx);
            float offset = this.pointedTime(mx) - this.actions.selectionStart();

            for (LightAnimationTrack track : this.model.animation().tracks)
            {
                List<LightKeyframe> keyframes = this.model.selectedOf(track);

                ghosts.put(track, this.mode == TimelineMode.STACK
                    ? KeyframeOperations.stackTimes(keyframes, this.gap, time, track.duration)
                    : keyframes.stream().map((keyframe) -> keyframe.tick + offset).filter((tick) -> tick <= track.duration).toList());
            }

            return new TimelineGhosts(ghosts, selected == null ? KeyframeShape.SQUARE : selected.getShape(), true);
        }

        LightAnimationTrack curves = this.model.curvesTrack();
        TimelineRow row = this.bounds.rowAt(this.model.view, rows, my);
        LightAnimationTrack track = curves != null ? curves : row == null ? null : row.track();

        if (!CalPlatform.hasControlDown() || track == null || !this.isInside(track, mx) || this.hit(rows, mx, my) != null)
        {
            return TimelineGhosts.NONE;
        }

        ghosts.put(track, List.of(this.pointedTime(mx)));

        return new TimelineGhosts(ghosts, KeyframeShape.SQUARE, false);
    }

    CurveHit hit(List<TimelineRow> rows, int mx, int my)
    {
        LightAnimationTrack curves = this.model.curvesTrack();

        if (curves != null)
        {
            return this.graph.hit(curves, mx, my);
        }

        LightKeyframe keyframe = this.sheet.keyframeAt(rows, mx, my);

        return keyframe == null ? null : new CurveHit(keyframe, 0, CurveHit.Part.POINT);
    }

    private void moveCursor(double mx)
    {
        double time = this.bounds.toTime(this.model.view, mx);

        this.gesture = Gesture.CURSOR;
        this.model.moveCursor(isFree() ? time : TimelineModel.round(time));
    }

    private void pan(double dx, double dy)
    {
        this.model.view.xAxis.move(dx);

        if (this.model.curvesTrack() != null)
        {
            this.model.view.yAxis.move(-dy);
        }
        else
        {
            this.model.view.scrollY -= (int) Math.round(dy);
        }
    }

    private void dragKeyframes(double mx, double my)
    {
        float original = this.times.getOrDefault(this.grabbed.keyframe(), 0F);
        double pointed = original + (mx - this.pressX) / this.model.view.xAxis.getZoom();
        float offset = (float) (isFree() ? pointed : TimelineModel.round(pointed)) - original;

        for (Map.Entry<LightKeyframe, Float> entry : this.times.entrySet())
        {
            LightAnimationTrack track = this.model.trackOf(entry.getKey());

            offset = track == null ? offset : Math.min(offset, track.duration - entry.getValue());
        }

        KeyframeOperations.move(this.times, offset, Float.MAX_VALUE);
        this.model.animation().tracks.forEach(LightAnimationTrack::sort);

        LightAnimationTrack curves = this.model.curvesTrack();

        if (curves == null)
        {
            return;
        }

        float change = (float) (-(my - this.pressY) / this.model.view.yAxis.getZoom());

        this.values.forEach((keyframe, value) ->
        {
            if (this.model.trackOf(keyframe) == curves)
            {
                keyframe.set(this.grabbed.component(), TimelineTrackCatalog.clamp(curves.property, value + change));
            }
        });
    }

    /** Both handles stay in a line, unless Shift is held. */
    private void dragHandle(double mx, double my)
    {
        LightKeyframe keyframe = this.grabbed.keyframe();
        KeyframeHandles handles = keyframe.editHandles(this.grabbed.component());
        boolean left = this.grabbed.part() == CurveHit.Part.LEFT;
        double time = this.bounds.toTime(this.model.view, mx) - keyframe.tick;
        float length = (float) Math.max(0D, left ? -time : time);
        float height = (float) this.bounds.toValue(this.model.view, my) - keyframe.get(this.grabbed.component(), 0F);
        boolean alone = CalPlatform.hasShiftDown();

        if (left || !alone)
        {
            handles.lx = length;
            handles.ly = left ? height : -height;
        }

        if (!left || !alone)
        {
            handles.rx = length;
            handles.ry = left ? -height : height;
        }
    }

    private float pointedTime(double mx)
    {
        double time = Math.max(0D, this.bounds.toTime(this.model.view, mx));

        return isFree() ? (float) time : TimelineModel.round(time);
    }

    private boolean isInside(LightAnimationTrack track, double mx)
    {
        float time = this.pointedTime(mx);

        return time <= track.duration;
    }

    private boolean isAltDown()
    {
        return this.session.isKeyPressed(CalInputKeys.KEY_LEFT_ALT) || this.session.isKeyPressed(CalInputKeys.KEY_RIGHT_ALT);
    }

    /** Between ticks. */
    private static boolean isFree()
    {
        return CalPlatform.hasShiftDown();
    }
}
