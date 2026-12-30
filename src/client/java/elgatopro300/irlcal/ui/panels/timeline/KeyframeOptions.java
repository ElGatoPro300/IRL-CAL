package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.LightAnimationTrack;
import elgatopro300.irlcal.animation.LightKeyframe;
import elgatopro300.irlcal.animation.LightProperties;
import elgatopro300.irlcal.animation.TimelineTimeFormatter;
import elgatopro300.irlcal.graphics.Batcher2D;
import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.UndoManager;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIElement;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.elements.UIColorPicker;
import elgatopro300.irlcal.ui.elements.UISwitch;
import elgatopro300.irlcal.ui.elements.UITrackpad;

import java.util.List;
import java.util.function.Consumer;

/** On the right of the timeline: the options of the selected keyframes, or the ones of the track without them. */
final class KeyframeOptions extends UIElement
{
    private static final int PADDING = 6;
    private static final int ROW_H = 16;
    private static final int ROW_GAP = 3;
    private static final int PICKER_H = 72;
    private static final float MAX_TIME = 600000F;
    private static final float MIN_LENGTH = 50F;
    private static final float MAX_POSITION = 30000000F;
    private static final float MAX_ANGLE = 36000F;

    private final TimelineModel model;
    /** Opens the menu of an option under its button. */
    private final Consumer<KeyframeOption> open;
    private final UITrackpad tick = new UITrackpad(UIKeys.KEYFRAME_TICK, 0F, 0F, MAX_TIME, this::setTick);
    private final UITrackpad duration = new UITrackpad(UIKeys.DURATION_LABEL, 0F, 0F, MAX_TIME, this::setDuration);
    private final UITrackpad[] values = new UITrackpad[3];
    private final UITrackpad length = new UITrackpad(UIKeys.DURATION_LABEL, 0F, 0F, MAX_TIME, this::setLength);
    private final UISwitch toggle = new UISwitch(UIKeys.KEYFRAME_VALUE, false, (value) -> this.setValue(0, value ? 1F : 0F));
    private final UISwitch loop = new UISwitch(UIKeys.LOOP, true, this::setLooping);
    private final UIColorPicker picker = new UIColorPicker(1F, 1F, 1F, this::pickColor);

    private int scroll;
    private int contentH;
    private int rowY;

    KeyframeOptions(TimelineModel model, Consumer<KeyframeOption> open)
    {
        this.model = model;
        this.open = open;

        for (int i = 0; i < this.values.length; i++)
        {
            int component = i;

            this.values[i] = new UITrackpad("", 0F, -MAX_POSITION, MAX_POSITION, (value) -> this.setValue(component, value));
        }
    }

    boolean isTyping()
    {
        return this.picker.isTyping() && this.isColor();
    }

    @Override
    public void render(UIContext ctx)
    {
        Batcher2D batcher = ctx.batcher;
        LightKeyframe keyframe = this.model.selected();
        LightAnimationTrack track = keyframe == null ? this.model.activeTrack() : this.model.trackOf(keyframe);

        batcher.box(this.x, this.y, this.x + this.w, this.y + this.h, UITheme.isSurfaceBlur() ? 0x2A000000 : UITheme.surfaceDark());
        batcher.box(this.x, this.y, this.x + 1, this.y + this.h, UITheme.OUTLINE_SUBTLE);
        this.renderHeader(ctx, track);

        int top = this.y + TimelineBounds.HEADER_H;

        this.scroll = Math.max(0, Math.min(this.contentH - (this.h - TimelineBounds.HEADER_H), this.scroll));
        this.rowY = top + 4 - this.scroll;
        batcher.clip(this.x, top, this.w, this.h - TimelineBounds.HEADER_H);

        if (keyframe != null && track != null)
        {
            this.renderKeyframe(ctx, keyframe, track);
        }
        else if (track != null)
        {
            this.renderTrack(ctx, track);
        }

        batcher.unclip();
        this.contentH = this.rowY + this.scroll - top;
    }

    private void renderHeader(UIContext ctx, LightAnimationTrack track)
    {
        int bottom = this.y + TimelineBounds.HEADER_H;
        int color = track == null ? UITheme.primaryColor() : TimelineTrackCatalog.getTrackColor(track.property);
        String title = track == null ? UIKeys.ANIMATIONS.get() : TimelineTrackCatalog.getPropertyLabel(track.property);
        String count = this.model.selection.size() > 1 ? " (" + this.model.selection.size() + ")" : "";

        ctx.batcher.gradientH(this.x, this.y, this.x + this.w, bottom, UITheme.withAlpha(color, 0.30F), UITheme.withAlpha(color, 0.06F));
        ctx.batcher.box(this.x, this.y, this.x + 2, bottom, color);
        ctx.batcher.icon(track == null ? Icons.FILM : TimelineTrackCatalog.getTrackIcon(track.property), this.x + 5, this.y + 2, color);
        ctx.batcher.text(UITheme.trimToWidth(title, this.w - 50) + count, this.x + 24, this.y + 6, UITheme.TEXT_ACTIVE);
    }

    private void renderKeyframe(UIContext ctx, LightKeyframe keyframe, LightAnimationTrack track)
    {
        boolean ticks = TimelineRuler.isTicksMode();
        int left = this.x + PADDING;
        int width = this.w - PADDING * 2;

        this.tick.updateConfig(UIKeys.KEYFRAME_TICK, 0F, TimelineTimeFormatter.msToVisual(track.duration, ticks));
        this.tick.setTimeSteps(ticks);
        this.tick.setValue(TimelineTimeFormatter.msToVisual(keyframe.tick, ticks));
        this.duration.setTimeSteps(ticks);
        this.duration.setValue(TimelineTimeFormatter.msToVisual(keyframe.duration, ticks));
        this.renderRow(ctx, this.tick, left, width);
        this.nextRow(ROW_H);
        this.renderRow(ctx, this.duration, left, width);
        this.nextRow(ROW_H);

        for (KeyframeOption option : KeyframeOption.values())
        {
            this.renderOption(ctx, option, keyframe, track);
        }

        this.nextRow(ROW_H);

        if (track.property.equals(LightProperties.COLOR))
        {
            this.picker.resize(left, this.rowY, width, PICKER_H);
            this.picker.setColors(keyframe.get(0, 1F), keyframe.get(1, 1F), keyframe.get(2, 1F));
            this.picker.render(ctx);
            this.nextRow(PICKER_H);
        }
        else if (LightProperties.isToggle(track.property))
        {
            this.toggle.setValue(keyframe.value >= 0.5F);
            this.renderRow(ctx, this.toggle, left - 8, width);
            this.nextRow(ROW_H);
        }
        else
        {
            this.renderValues(ctx, keyframe, track, left, width);
        }
    }

    private void renderValues(UIContext ctx, LightKeyframe keyframe, LightAnimationTrack track, int left, int width)
    {
        boolean rotation = track.property.equals(LightProperties.ROTATION);

        for (int i = 0; i < this.model.components(track); i++)
        {
            UITrackpad trackpad = this.values[i];

            if (this.model.components(track) > 1)
            {
                float limit = rotation ? MAX_ANGLE : MAX_POSITION;

                trackpad.updateConfig((rotation ? "R" : "") + "XYZ".charAt(i), -limit, limit);
            }
            else
            {
                float[] limits = TimelineTrackCatalog.getScalarBounds(track.property);

                trackpad.updateConfig(UIKeys.KEYFRAME_VALUE, limits[0], limits[1]);
                trackpad.setArrowStep(TimelineTrackCatalog.getScalarStep(track.property));
            }

            trackpad.setValue(keyframe.get(i, 0F));
            this.renderRow(ctx, trackpad, left, width);
            this.nextRow(ROW_H);
        }
    }

    private void renderTrack(UIContext ctx, LightAnimationTrack track)
    {
        boolean ticks = TimelineRuler.isTicksMode();
        int left = this.x + PADDING;
        int width = this.w - PADDING * 2;

        this.length.updateConfig(UIKeys.DURATION_LABEL, TimelineTimeFormatter.msToVisual(MIN_LENGTH, ticks), TimelineTimeFormatter.msToVisual(MAX_TIME, ticks));
        this.length.setTimeSteps(ticks);
        this.length.setValue(TimelineTimeFormatter.msToVisual(track.duration, ticks));
        this.renderRow(ctx, this.length, left, width);
        this.nextRow(ROW_H);
        this.loop.setValue(track.looping);
        this.renderRow(ctx, this.loop, left - 8, width);
        this.nextRow(ROW_H);

        UITheme.drawSurfaceButton(ctx, left, this.rowY, width, ROW_H, UITheme.ACCENT_PRIMARY, false, this.isOverApply(ctx.mouseX, ctx.mouseY));
        ctx.batcher.icon(Icons.COPY, left + 2, this.rowY, UITheme.TEXT_SECONDARY);
        ctx.batcher.text(UITheme.trimToWidth(UIKeys.TRACK_APPLY_ALL.get(), width - 24), left + 20, this.rowY + 4, UITheme.TEXT_PRIMARY);
        this.nextRow(ROW_H);
    }

    private void renderRow(UIContext ctx, UIElement element, int left, int width)
    {
        element.resize(left, this.rowY, width, ROW_H);
        element.render(ctx);
    }

    private void nextRow(int height)
    {
        this.rowY += height + ROW_GAP;
    }

    private void renderOption(UIContext ctx, KeyframeOption option, LightKeyframe keyframe, LightAnimationTrack track)
    {
        int left = this.optionX(option);
        int width = this.optionW(option);
        boolean hover = this.optionAt(ctx.mouseX, ctx.mouseY) == option;
        int color = keyframe.color == null ? TimelineTrackCatalog.getTrackColor(track.property) : 0xFF000000 | keyframe.color;

        UITheme.drawSurfaceButton(ctx, left, this.rowY, width, ROW_H, UITheme.ACCENT_PRIMARY, false, hover);

        if (option == KeyframeOption.COLOR)
        {
            ctx.batcher.box(left + 4, this.rowY + 4, left + width - 4, this.rowY + ROW_H - 4, color);

            return;
        }

        Icon icon = option == KeyframeOption.SHAPE ? InterpolationCatalog.icon(keyframe.getShape()) : InterpolationCatalog.icon(keyframe.getInterpolation());

        ctx.batcher.icon(icon, left + 2 + (16 - icon.w) / 2, this.rowY + (ROW_H - icon.h) / 2, UITheme.TEXT_ACTIVE);

        if (option == KeyframeOption.INTERPOLATION)
        {
            ctx.batcher.text(UITheme.trimToWidth(InterpolationCatalog.label(keyframe.getInterpolation()), width - 24), left + 21, this.rowY + 4, UITheme.TEXT_PRIMARY);
        }
    }

    /** What the button under a point opens, or null. */
    KeyframeOption optionAt(int mx, int my)
    {
        int top = this.optionsY();

        if (this.model.selected() == null || my < Math.max(top, this.y + TimelineBounds.HEADER_H) || my >= top + ROW_H)
        {
            return null;
        }

        for (KeyframeOption option : KeyframeOption.values())
        {
            if (mx >= this.optionX(option) && mx < this.optionX(option) + this.optionW(option))
            {
                return option;
            }
        }

        return null;
    }

    int optionsY()
    {
        return this.y + TimelineBounds.HEADER_H + 4 - this.scroll + (ROW_H + ROW_GAP) * 2;
    }

    int optionX(KeyframeOption option)
    {
        int right = this.x + this.w - PADDING;

        return switch (option)
        {
            case INTERPOLATION -> this.x + PADDING;
            case SHAPE -> right - 20 * 2 - ROW_GAP;
            case COLOR -> right - 20;
        };
    }

    private int optionW(KeyframeOption option)
    {
        return option == KeyframeOption.INTERPOLATION ? this.w - PADDING * 2 - (20 + ROW_GAP) * 2 : 20;
    }

    private boolean isOverApply(int mx, int my)
    {
        int top = this.y + TimelineBounds.HEADER_H + 4 - this.scroll + (ROW_H + ROW_GAP) * 2;

        return mx >= this.x + PADDING && mx < this.x + this.w - PADDING && my >= top && my < top + ROW_H;
    }

    @Override
    public boolean mouseClicked(int mx, int my, int btn)
    {
        LightKeyframe keyframe = this.model.selected();
        LightAnimationTrack track = keyframe == null ? this.model.activeTrack() : this.model.trackOf(keyframe);

        if (track == null || my < this.y + TimelineBounds.HEADER_H)
        {
            return true;
        }

        if (keyframe == null)
        {
            if (!this.length.mouseClicked(mx, my, btn) && !this.loop.mouseClicked(mx, my, btn) && btn == 0 && this.isOverApply(mx, my))
            {
                this.applyToAll(track);
            }

            return true;
        }

        KeyframeOption option = this.optionAt(mx, my);

        if (option != null)
        {
            this.open.accept(option);
        }
        else if (!this.tick.mouseClicked(mx, my, btn) && !this.duration.mouseClicked(mx, my, btn))
        {
            this.clickValue(track, mx, my, btn);
        }

        return true;
    }

    private void clickValue(LightAnimationTrack track, int mx, int my, int btn)
    {
        if (track.property.equals(LightProperties.COLOR))
        {
            this.picker.mouseClicked(mx, my, btn);
        }
        else if (LightProperties.isToggle(track.property))
        {
            this.toggle.mouseClicked(mx, my, btn);
        }
        else
        {
            for (int i = 0; i < this.model.components(track); i++)
            {
                if (this.values[i].mouseClicked(mx, my, btn))
                {
                    return;
                }
            }
        }
    }

    @Override
    public boolean mouseReleased(int mx, int my, int btn)
    {
        return this.picker.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy)
    {
        return this.isColor() && this.picker.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int action)
    {
        return this.isTyping() && this.picker.keyPressed(key, scan, action);
    }

    @Override
    public boolean charTyped(char chr, int modifiers)
    {
        return this.isTyping() && this.picker.charTyped(chr, modifiers);
    }

    @Override
    public boolean scroll(int mx, int my, double amount)
    {
        this.scroll -= (int) Math.round(amount * ROW_H);

        return true;
    }

    private boolean isColor()
    {
        LightAnimationTrack track = this.model.selected() == null ? null : this.model.trackOf(this.model.selected());

        return track != null && track.property.equals(LightProperties.COLOR);
    }

    /** All the selected ones move the same time. */
    private void setTick(float value)
    {
        LightKeyframe first = this.model.selected();

        if (first == null)
        {
            return;
        }

        float offset = TimelineTimeFormatter.parseTimeToMs(value, TimelineRuler.isTicksMode()) - first.tick;

        for (LightAnimationTrack track : this.model.animation().tracks)
        {
            for (LightKeyframe keyframe : this.model.selectedOf(track))
            {
                keyframe.tick = Math.max(0F, Math.min(track.duration, keyframe.tick + offset));
            }

            track.sort();
        }
    }

    private void setDuration(float value)
    {
        float time = TimelineTimeFormatter.parseTimeToMs(value, TimelineRuler.isTicksMode());

        this.model.selection.forEach((keyframe) -> keyframe.duration = time);
    }

    private void setValue(int component, float value)
    {
        for (LightKeyframe keyframe : this.editedTogether())
        {
            keyframe.set(component, value);
        }
    }

    private void pickColor()
    {
        for (LightKeyframe keyframe : this.editedTogether())
        {
            keyframe.setValues(new float[] { this.picker.getR(), this.picker.getG(), this.picker.getB() });
        }
    }

    /** Only the ones of the same track have the same value. */
    private List<LightKeyframe> editedTogether()
    {
        LightAnimationTrack track = this.model.selected() == null ? null : this.model.trackOf(this.model.selected());

        return track == null ? List.of() : this.model.selectedOf(track);
    }

    private void setLength(float value)
    {
        LightAnimationTrack track = this.model.activeTrack();

        if (track != null)
        {
            track.duration = TimelineTimeFormatter.parseTimeToMs(value, TimelineRuler.isTicksMode());
        }
    }

    private void setLooping(boolean looping)
    {
        LightAnimationTrack track = this.model.activeTrack();

        if (track != null)
        {
            track.looping = looping;
        }
    }

    private void applyToAll(LightAnimationTrack source)
    {
        UndoManager.pushState();

        for (LightAnimationTrack track : this.model.animation().tracks)
        {
            track.duration = source.duration;
            track.looping = source.looping;
        }
    }
}
