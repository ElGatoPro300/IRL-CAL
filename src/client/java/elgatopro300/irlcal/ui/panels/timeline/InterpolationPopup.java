package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.InterpolationParameter;
import elgatopro300.irlcal.animation.LightInterpolation;
import elgatopro300.irlcal.animation.LightKeyframe;
import elgatopro300.irlcal.animation.interp.KeyframeSegment;
import elgatopro300.irlcal.graphics.Batcher2D;
import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.graphics.QuadBuilder;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.animation.UIAnimationRegistry;
import elgatopro300.irlcal.ui.elements.UITrackpad;
import elgatopro300.irlcal.ui.elements.popup.UIPopup;

import java.util.ArrayList;
import java.util.List;

/** Picks the interpolation of the selected keyframes, with a drawing of the one under the cursor. */
final class InterpolationPopup extends UIPopup
{
    private static final int COLUMNS = 10;
    private static final int CELL_W = 22;
    private static final int CELL_H = 20;
    private static final int GAP = 2;
    private static final int PADDING = 8;
    private static final int HEADER_H = 18;
    private static final int GRAPH_H = 64;
    private static final int GRAPH_MARGIN = 12;
    private static final int GAUGE_W = 10;
    private static final int PARAMETERS_H = 16;
    private static final int ROWS = (LightInterpolation.values().length + COLUMNS - 1) / COLUMNS;
    private static final int WIDTH = PADDING * 2 + COLUMNS * (CELL_W + GAP) - GAP;
    private static final int HEIGHT = HEADER_H + GRAPH_H + PARAMETERS_H + ROWS * (CELL_H + GAP) + PADDING * 2 + 8;
    private static final int PREVIEW = 0xFFFFDD44;
    private static final int ANIMATION_SLOT = 120;
    private static final long PREVIEW_MS = 1800L;
    private static final float SEGMENT = 1000F;

    private final TimelineModel model;
    private final KeyframeActions actions;
    private final List<UITrackpad> parameters = new ArrayList<>();
    private final QuadBuilder quads = new QuadBuilder();

    InterpolationPopup(TimelineModel model, KeyframeActions actions, int px, int py, int screenW, int screenH)
    {
        this.model = model;
        this.actions = actions;
        this.place(px, py, WIDTH, HEIGHT, screenW, screenH);
        this.updateParameters();
    }

    @Override
    protected void renderContent(UIContext ctx)
    {
        LightKeyframe keyframe = this.model.selected();

        if (keyframe == null)
        {
            this.close();

            return;
        }

        LightInterpolation hovered = this.interpolationAt(ctx.mouseX, ctx.mouseY);
        LightKeyframe shown = keyframe;

        if (hovered != null && hovered != keyframe.getInterpolation())
        {
            shown = new LightKeyframe();
            shown.interp = hovered;
        }

        int accent = shown == keyframe ? UITheme.primaryColor() : PREVIEW;

        this.renderHeader(ctx, shown);
        this.renderGraph(ctx.batcher, shown, accent);

        for (int i = 0; i < this.parameters.size(); i++)
        {
            this.parameters.get(i).setValue(keyframe.getArgument(i));
            this.parameters.get(i).render(ctx);
        }

        for (LightInterpolation interpolation : LightInterpolation.values())
        {
            this.renderCell(ctx, interpolation, interpolation == keyframe.getInterpolation(), interpolation == hovered);
        }
    }

    private void renderHeader(UIContext ctx, LightKeyframe shown)
    {
        ctx.batcher.text(InterpolationCatalog.label(shown.getInterpolation()), this.x + PADDING, this.y + 6, UITheme.TEXT_ACTIVE);
        this.renderButton(ctx, 0, Icons.PASTE, this.model.view.copiedInterpolation != null);
        this.renderButton(ctx, 1, Icons.COPY, true);
        this.renderButton(ctx, 2, Icons.REFRESH, !this.parameters.isEmpty());
    }

    private void renderButton(UIContext ctx, int index, Icon icon, boolean enabled)
    {
        int left = this.buttonX(index);
        boolean hover = enabled && this.buttonAt(ctx.mouseX, ctx.mouseY) == index;

        UITheme.drawIconButton(ctx, left, this.y + 2, 16, 16, icon, enabled ? hover ? UITheme.TEXT_ACTIVE : UITheme.TEXT_SECONDARY : UITheme.TEXT_MUTED, false, hover);
    }

    private void renderCell(UIContext ctx, LightInterpolation interpolation, boolean selected, boolean hover)
    {
        Batcher2D batcher = ctx.batcher;
        int left = this.cellX(interpolation.ordinal());
        int top = this.cellY(interpolation.ordinal());
        float factor = UIAnimationRegistry.hover(left, top, CELL_W, CELL_H, ANIMATION_SLOT, hover);
        int primary = UITheme.primaryColor();

        batcher.box(left, top, left + CELL_W, top + CELL_H, UITheme.interpolateColor(0x22000000, 0x22FFFFFF, factor));

        if (selected)
        {
            batcher.gradientV(left, top, left + CELL_W, top + CELL_H, UITheme.withAlpha(primary, 0.55F), UITheme.withAlpha(UITheme.secondaryColor(), 0.30F));
        }

        batcher.outline(left, top, left + CELL_W, top + CELL_H, selected ? primary : UITheme.withAlpha(0xFFFFFF, 0.06F + 0.25F * factor), 1);

        Icon icon = InterpolationCatalog.icon(interpolation);

        batcher.icon(icon, left + (CELL_W - icon.w) / 2, top + (CELL_H - icon.h) / 2, selected ? UITheme.TEXT_ACTIVE : UITheme.interpolateColor(UITheme.TEXT_SECONDARY, UITheme.TEXT_ACTIVE, factor));
    }

    private void renderGraph(Batcher2D batcher, LightKeyframe keyframe, int accent)
    {
        int left = this.x + PADDING;
        int top = this.y + HEADER_H + 2;
        int right = this.x + WIDTH - PADDING - GAUGE_W - 6;
        int bottom = top + GRAPH_H;
        int width = right - left;
        int height = GRAPH_H - GRAPH_MARGIN * 2;

        batcher.box(left, top, right, bottom, 0x88090C12);
        batcher.outline(left, top, right, bottom, 0x24FFFFFF, 1);

        for (int i = 1; i < 4; i++)
        {
            batcher.box(left + width * i / 4, top + 1, left + width * i / 4 + 1, bottom - 1, 0x0FFFFFFF);
        }

        batcher.box(left + 1, top + GRAPH_MARGIN, right - 1, top + GRAPH_MARGIN + 1, 0x1AFFFFFF);
        batcher.box(left + 1, bottom - GRAPH_MARGIN, right - 1, bottom - GRAPH_MARGIN + 1, 0x1AFFFFFF);
        batcher.clip(left + 1, top + 1, width - 2, GRAPH_H - 2);
        this.quads.line(left, bottom - GRAPH_MARGIN, right, top + GRAPH_MARGIN, 0.6F);
        this.quads.flush(batcher, 0x28FFFFFF);

        List<LightKeyframe> example = example(keyframe);
        float lastY = 0F;

        for (int i = 0; i <= width; i++)
        {
            float y = bottom - GRAPH_MARGIN - height * sample(example, i / (float) width);

            if (i > 0)
            {
                this.quads.line(left + i - 1, lastY, left + i, y, 1.4F);
            }

            lastY = y;
        }

        this.quads.flush(batcher, accent);

        float moment = Math.min(1F, System.currentTimeMillis() % PREVIEW_MS / (PREVIEW_MS * 0.75F));
        float dotX = left + width * moment;
        float dotY = bottom - GRAPH_MARGIN - height * sample(example, moment);

        this.quads.box(dotX - 2F, dotY - 2F, dotX + 2F, dotY + 2F);
        this.quads.flush(batcher, UITheme.TEXT_ACTIVE);
        batcher.unclip();

        int gaugeX = right + 6;
        float gaugeY = Math.max(top + 3F, Math.min(bottom - 3F, dotY));

        batcher.box(gaugeX, top, gaugeX + GAUGE_W, bottom, 0x88090C12);
        batcher.outline(gaugeX, top, gaugeX + GAUGE_W, bottom, 0x24FFFFFF, 1);
        this.quads.box(gaugeX + 2F, gaugeY - 2F, gaugeX + GAUGE_W - 2F, gaugeY + 2F);
        this.quads.flush(batcher, accent);
    }

    /** From 0 to 1 with the interpolation of a keyframe. */
    private static List<LightKeyframe> example(LightKeyframe keyframe)
    {
        LightKeyframe from = new LightKeyframe(0F, new float[] { 0F });

        from.copyInterpolation(keyframe);

        return List.of(from, new LightKeyframe(SEGMENT, new float[] { 1F }));
    }

    private static float sample(List<LightKeyframe> example, float moment)
    {
        return (float) KeyframeSegment.find(example, moment * SEGMENT, SEGMENT, false).sample(0, 0F);
    }

    @Override
    protected void clickContent(int mx, int my, int btn)
    {
        LightInterpolation interpolation = this.interpolationAt(mx, my);
        LightKeyframe keyframe = this.model.selected();

        if (keyframe == null)
        {
            return;
        }

        if (interpolation != null)
        {
            this.actions.edit((selected) ->
            {
                if (selected.getInterpolation() != interpolation)
                {
                    selected.interp = interpolation;
                    selected.args = null;
                }
            });
            this.updateParameters();

            return;
        }

        switch (this.buttonAt(mx, my))
        {
            case 0 -> this.paste();
            case 1 -> this.model.view.copiedInterpolation = keyframe.copy();
            case 2 -> this.actions.edit((selected) -> selected.args = null);
            default -> this.parameters.stream().anyMatch((trackpad) -> trackpad.mouseClicked(mx, my, btn));
        }
    }

    private void paste()
    {
        LightKeyframe copied = this.model.view.copiedInterpolation;

        if (copied != null)
        {
            this.actions.edit((selected) -> selected.copyInterpolation(copied));
            this.updateParameters();
        }
    }

    private void updateParameters()
    {
        this.parameters.clear();

        LightKeyframe keyframe = this.model.selected();
        List<InterpolationParameter> list = keyframe == null ? List.of() : keyframe.getInterpolation().getParameters();
        int width = WIDTH - PADDING * 2;

        for (int i = 0; i < list.size(); i++)
        {
            int index = i;
            float[] limits = InterpolationCatalog.limits(list.get(i));
            UITrackpad trackpad = new UITrackpad(InterpolationCatalog.label(list.get(i)), 0F, limits[0], limits[1], (value) -> this.setArgument(index, value));
            int left = this.x + PADDING + (width + GAP) * i / list.size();
            int right = this.x + PADDING + (width + GAP) * (i + 1) / list.size() - GAP;

            trackpad.setArrowStep(0.1F);
            trackpad.resize(left, this.y + HEADER_H + GRAPH_H + 6, right - left, PARAMETERS_H);
            this.parameters.add(trackpad);
        }
    }

    private void setArgument(int index, float value)
    {
        LightKeyframe first = this.model.selected();

        for (LightKeyframe keyframe : this.model.selection)
        {
            if (keyframe.getInterpolation() == first.getInterpolation())
            {
                keyframe.setArgument(index, value);
            }
        }
    }

    private int cellX(int index)
    {
        return this.x + PADDING + index % COLUMNS * (CELL_W + GAP);
    }

    private int cellY(int index)
    {
        return this.y + HEADER_H + GRAPH_H + PARAMETERS_H + 10 + index / COLUMNS * (CELL_H + GAP);
    }

    private LightInterpolation interpolationAt(int mx, int my)
    {
        for (LightInterpolation interpolation : LightInterpolation.values())
        {
            int left = this.cellX(interpolation.ordinal());
            int top = this.cellY(interpolation.ordinal());

            if (mx >= left && mx < left + CELL_W && my >= top && my < top + CELL_H)
            {
                return interpolation;
            }
        }

        return null;
    }

    private int buttonX(int index)
    {
        return this.x + WIDTH - PADDING - 16 - index * 18;
    }

    private int buttonAt(int mx, int my)
    {
        for (int i = 0; i < 3; i++)
        {
            if (mx >= this.buttonX(i) && mx < this.buttonX(i) + 16 && my >= this.y + 2 && my < this.y + HEADER_H)
            {
                return i;
            }
        }

        return -1;
    }
}
