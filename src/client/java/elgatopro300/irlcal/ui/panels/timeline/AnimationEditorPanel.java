package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.KeyframeShape;
import elgatopro300.irlcal.animation.LightAnimation;
import elgatopro300.irlcal.animation.LightAnimationTrack;
import elgatopro300.irlcal.animation.LightKeyframe;
import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.ui.IKey;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIElement;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.elements.popup.PopupAction;
import elgatopro300.irlcal.ui.elements.popup.UIColorPopup;
import elgatopro300.irlcal.ui.elements.popup.UIPopup;
import elgatopro300.irlcal.ui.elements.popup.UIPopupMenu;
import elgatopro300.irlcal.ui.state.EditorSessionState;

import java.util.ArrayList;
import java.util.List;

/** The timeline of a light, as the keyframe editors of BBS CML. Only joins its parts and sends them the input. */
public class AnimationEditorPanel extends UIElement
{
    private static final int BUTTON_W = 20;
    private static final long DOUBLE_CLICK_MS = 350L;

    /** The buttons over the names. */
    private enum Button
    {
        PLAY, STOP, ENABLE, CURVES, FIT
    }

    private final TimelineModel model;
    private final TimelineView view;
    private final TimelineBounds bounds = new TimelineBounds();
    private final KeyframeActions actions;
    private final DopeSheet sheet;
    private final CurveGraph graph;
    private final TimelineInput input;
    private final TimelineKeys keys;
    private final KeyframeOptions options;

    private List<TimelineRow> rows = List.of();
    private UIPopup popup;
    private int screenW;
    private int screenH;
    private int mouseX;
    private int mouseY;
    private long lastLabelClick;
    private int lastLabelY;

    public AnimationEditorPanel(LightInstance light, EditorSessionState session)
    {
        this.view = session.timeline;
        this.model = new TimelineModel(light, this.view);
        this.actions = new KeyframeActions(this.model);
        this.sheet = new DopeSheet(this.bounds, this.model);
        this.graph = new CurveGraph(this.bounds, this.model);
        this.input = new TimelineInput(this.bounds, this.model, this.actions, this.sheet, this.graph, session);
        this.keys = new TimelineKeys(this.model, this.actions, this.input, this::openInterpolations, this::fit);
        this.options = new KeyframeOptions(this.model, this::openOption);
    }

    public boolean isTyping()
    {
        return this.options.isTyping() || this.popup != null && this.popup.isTyping();
    }

    /** Whether a menu is open, which gets the mouse before anything else. */
    public boolean hasPopup()
    {
        return this.popup != null;
    }

    @Override
    public void render(UIContext ctx)
    {
        this.screenW = ctx.screenW;
        this.screenH = ctx.screenH;
        this.mouseX = ctx.mouseX;
        this.mouseY = ctx.mouseY;
        this.model.refresh();
        this.rows = this.model.rows();

        /* The keyframes cannot move away from under what is being dragged */
        if (!this.input.isBusy() || this.bounds.w != this.w)
        {
            this.bounds.compute(this.x, this.y, this.w, this.h, !this.model.selection.isEmpty());
        }

        if (this.view.graphW != this.bounds.graphW)
        {
            this.view.xAxis.resize(this.view.graphW, this.bounds.graphW);
            this.view.graphW = this.bounds.graphW;
        }

        this.bounds.y = this.y;
        this.bounds.clampScroll(this.view, this.rows.size());
        this.input.update(ctx.mouseX);
        this.fitPending();

        LightAnimation animation = this.model.animation();
        LightAnimationTrack curves = this.model.curvesTrack();
        TimelineGhosts ghosts = this.input.ghosts(this.rows, ctx.mouseX, ctx.mouseY);

        UITheme.drawSurfacePanel(ctx, this.x, this.y, this.w, this.h);
        TimelineRuler.renderMarks(ctx, this.bounds, this.view, animation.getLength());

        if (curves != null)
        {
            this.graph.render(ctx, curves, ghosts);
            TimelineLabels.renderCurves(ctx, this.bounds, this.model, curves, curves.toLocalTime(animation.playbackTimeMs));
        }
        else
        {
            this.sheet.render(ctx, this.rows, ghosts);
            TimelineLabels.render(ctx, this.bounds, this.model, this.rows);
        }

        TimelineRuler.renderCursor(ctx, this.bounds, this.view, animation.getCursor());
        this.input.render(ctx);
        this.renderButtons(ctx, animation);

        if (this.bounds.optionsW > 0)
        {
            this.options.resize(this.bounds.optionsX, this.y, this.bounds.optionsW, this.h);
            this.options.render(ctx);
        }
    }

    /** Over the whole editor. */
    public void renderPopup(UIContext ctx)
    {
        if (this.popup != null)
        {
            this.popup.render(ctx);
            this.forgetClosedPopup();
        }
    }

    /** What the button or option under the cursor does, or null. */
    public String getTooltip()
    {
        Button button = this.buttonAt(this.mouseX, this.mouseY);

        if (this.popup != null || this.input.isBusy())
        {
            return null;
        }

        if (button != null)
        {
            return this.tooltip(button).get();
        }

        KeyframeOption option = this.bounds.optionsW > 0 ? this.options.optionAt(this.mouseX, this.mouseY) : null;

        return option == null ? null : switch (option)
        {
            case INTERPOLATION -> UIKeys.KEYFRAME_INTERPOLATION.get();
            case SHAPE -> UIKeys.KEYFRAME_SHAPE.get();
            case COLOR -> UIKeys.KEYFRAME_COLOR.get();
        };
    }

    private IKey tooltip(Button button)
    {
        return switch (button)
        {
            case PLAY -> UIKeys.KEY_PLAY_PAUSE;
            case STOP -> UIKeys.TIMELINE_STOP;
            case ENABLE -> UIKeys.PANEL_FOG_ENABLED;
            case CURVES -> UIKeys.TIMELINE_CURVE_MODE;
            case FIT -> UIKeys.TIMELINE_FIT;
        };
    }

    private void renderButtons(UIContext ctx, LightAnimation animation)
    {
        ctx.batcher.box(this.x, this.y, this.bounds.graphX, this.bounds.bodyY, 0xFF10151E);
        ctx.batcher.box(this.x, this.bounds.bodyY - 1, this.bounds.graphX, this.bounds.bodyY, 0xFF202731);

        Button hovered = this.buttonAt(ctx.mouseX, ctx.mouseY);

        for (Button button : Button.values())
        {
            boolean active = button == Button.PLAY && animation.isPlaying || button == Button.CURVES && this.model.curvesTrack() != null;
            Icon icon = switch (button)
            {
                case PLAY -> animation.isPlaying ? Icons.PAUSE : Icons.PLAY;
                case STOP -> Icons.STOP;
                case ENABLE -> animation.enabled ? Icons.VISIBLE : Icons.INVISIBLE;
                case CURVES -> Icons.CURVES;
                case FIT -> Icons.MAXIMIZE;
            };
            int color = button == Button.PLAY && !active ? UITheme.ACCENT_GREEN : button == Button.ENABLE && !animation.enabled ? UITheme.ACCENT_AMBER : UITheme.TEXT_PRIMARY;

            UITheme.drawIconButton(ctx, this.x + button.ordinal() * BUTTON_W, this.y + 1, BUTTON_W - 1, 17, icon, color, active, button == hovered);
        }
    }

    private Button buttonAt(int mx, int my)
    {
        int index = mx < this.x ? -1 : (mx - this.x) / BUTTON_W;

        return my < this.y || my >= this.bounds.bodyY || index < 0 || index >= Button.values().length ? null : Button.values()[index];
    }

    private void press(Button button)
    {
        LightAnimation animation = this.model.animation();

        switch (button)
        {
            case PLAY -> this.model.togglePlayback();
            case STOP ->
            {
                animation.isPlaying = false;
                animation.playbackTimeMs = 0L;
            }
            case ENABLE ->
            {
                if (animation.enabled)
                {
                    animation.disable(this.model.light);
                }
                else
                {
                    this.model.enable();
                }
            }
            case CURVES -> this.keys.toggleCurves();
            case FIT -> this.fit();
        }
    }

    private void fit()
    {
        this.view.fitX = true;
        this.view.fitY = true;
    }

    private void fitPending()
    {
        LightAnimationTrack curves = this.model.curvesTrack();

        if (this.view.fitX)
        {
            this.view.fitX = false;
            this.bounds.fitTime(this.view, 0D, this.model.animation().getLength());
        }

        if (this.view.fitY && curves != null)
        {
            this.view.fitY = false;
            this.graph.fitValues(curves);
        }
    }

    @Override
    public boolean mouseClicked(int mx, int my, int btn)
    {
        if (this.popup != null)
        {
            this.popup.mouseClicked(mx, my, btn);
            this.forgetClosedPopup();

            return true;
        }

        if (this.input.isInMode())
        {
            return this.input.mouseClicked(this.rows, mx, my, btn);
        }

        if (this.bounds.isInOptions(mx, my))
        {
            return this.options.mouseClicked(mx, my, btn);
        }

        Button button = btn == 0 ? this.buttonAt(mx, my) : null;

        if (button != null)
        {
            this.press(button);
        }
        else if (btn == 1)
        {
            this.openMenu(mx, my);
        }
        else if (btn == 0 && this.bounds.isInLabels(mx, my))
        {
            long now = System.currentTimeMillis();
            boolean twice = now - this.lastLabelClick < DOUBLE_CLICK_MS && Math.abs(my - this.lastLabelY) < 4;

            this.lastLabelClick = twice ? 0L : now;
            this.lastLabelY = my;
            TimelineLabels.click(this.bounds, this.model, this.rows, mx, my, twice);
        }
        else
        {
            this.input.mouseClicked(this.rows, mx, my, btn);
        }

        return true;
    }

    @Override
    public boolean mouseReleased(int mx, int my, int btn)
    {
        if (this.popup != null)
        {
            this.popup.mouseReleased(mx, my, btn);
        }

        this.input.mouseReleased(this.rows);

        return this.options.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy)
    {
        if (this.popup != null)
        {
            return this.popup.mouseDragged(mx, my, btn, dx, dy);
        }

        this.input.mouseDragged(mx, my);

        return this.options.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean scroll(int mx, int my, double amount)
    {
        if (this.popup != null)
        {
            return this.popup.scroll(mx, my, amount);
        }

        if (this.bounds.isInOptions(mx, my))
        {
            return this.options.scroll(mx, my, amount);
        }

        this.input.scroll(mx, my, amount);

        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers)
    {
        if (this.popup != null)
        {
            if (!this.popup.keyPressed(keyCode, scanCode, modifiers) && TimelineKeys.isEscape(keyCode))
            {
                this.popup = null;
            }

            return true;
        }

        return this.options.keyPressed(keyCode, scanCode, modifiers)
            || this.keys.keyPressed(keyCode, modifiers, this.isHovered(this.mouseX, this.mouseY));
    }

    @Override
    public boolean charTyped(char chr, int modifiers)
    {
        return this.popup != null ? this.popup.charTyped(chr, modifiers) : this.options.charTyped(chr, modifiers);
    }

    private void forgetClosedPopup()
    {
        if (this.popup != null && this.popup.isClosed())
        {
            this.popup = null;
        }
    }

    private void openInterpolations()
    {
        if (this.model.selected() != null)
        {
            this.popup = new InterpolationPopup(this.model, this.actions, this.mouseX, this.mouseY, this.screenW, this.screenH);
        }
    }

    private void openOption(KeyframeOption option)
    {
        LightKeyframe keyframe = this.model.selected();
        int left = this.options.optionX(option);
        int top = this.options.optionsY() + 18;

        this.popup = switch (option)
        {
            case INTERPOLATION -> new InterpolationPopup(this.model, this.actions, left, top, this.screenW, this.screenH);
            case SHAPE -> new UIPopupMenu(this.shapeActions(), left, top, this.screenW, this.screenH);
            case COLOR -> new UIColorPopup(
                keyframe.color == null ? TimelineTrackCatalog.getTrackColor(this.model.trackOf(keyframe).property) : keyframe.color,
                (color) -> this.model.selection.forEach((selected) -> selected.color = color),
                UIKeys.KEYFRAME_RESET_COLOR,
                () -> this.model.selection.forEach((selected) -> selected.color = null),
                left,
                top,
                this.screenW,
                this.screenH
            );
        };
    }

    private List<PopupAction> shapeActions()
    {
        List<PopupAction> list = new ArrayList<>();

        for (KeyframeShape shape : KeyframeShape.values())
        {
            list.add(new PopupAction(InterpolationCatalog.icon(shape), InterpolationCatalog.label(shape), () -> this.actions.edit((keyframe) -> keyframe.shape = shape)));
        }

        return list;
    }

    /** A right click on a keyframe that is not selected selects it first. */
    private void openMenu(int mx, int my)
    {
        CurveHit hit = this.input.hit(this.rows, mx, my);

        if (hit != null && !this.model.selection.contains(hit.keyframe()))
        {
            this.model.select(hit.keyframe());
        }

        TimelineRow row = this.model.curvesTrack() == null && mx < this.bounds.graphRight() ? this.bounds.rowAt(this.view, this.rows, my) : null;
        LightAnimationTrack track = row == null ? null : row.track();
        float time = this.bounds.isInGraph(mx, my) ? Math.max(0F, TimelineModel.round(this.bounds.toTime(this.view, mx))) : this.model.animation().getCursor();

        if (track != null && this.model.selection.isEmpty())
        {
            this.view.active = track.property;
        }

        this.popup = new UIPopupMenu(this.keys.menu(track, time), mx, my, this.screenW, this.screenH);
    }
}
