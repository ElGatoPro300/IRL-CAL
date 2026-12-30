package elgatopro300.irlcal.ui.elements.trackpad;

import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.animation.Easing;
import elgatopro300.irlcal.ui.animation.UIAnimation;

/**
 * Draws a trackpad: its body, how full its range is, the number and the two arrows.
 */
public final class TrackpadRenderer
{
    public static final int ARROW_W = 12;

    private static final int PADDING = 6;
    private static final int FONT_H = 8;
    private static final long BLINK_MS = 500L;

    private final UIAnimation bodyHover = new UIAnimation(120F, Easing.EASE_OUT_CUBIC);
    private final UIAnimation lessHover = new UIAnimation(120F, Easing.EASE_OUT_CUBIC);
    private final UIAnimation moreHover = new UIAnimation(120F, Easing.EASE_OUT_CUBIC);

    public void render(UIContext ctx, TrackpadLayout layout, TrackpadView view)
    {
        boolean hovered = layout.isBody(ctx.mouseX, ctx.mouseY);
        TrackpadEditor editor = view.editor();

        this.bodyHover.setForward(editor != null || view.dragging() || hovered);
        this.lessHover.setForward(!view.dragging() && layout.isLess(ctx.mouseX, ctx.mouseY));
        this.moreHover.setForward(!view.dragging() && layout.isMore(ctx.mouseX, ctx.mouseY));

        float hover = this.bodyHover.update();
        int activeFill = editor != null ? UITheme.surfaceRecessed() : (view.dragging() ? UITheme.surfaceLight() : UITheme.surfaceRaised());
        int activeBorder = editor != null || view.dragging() ? UITheme.primaryColor() : UITheme.outlineRaised();
        int right = layout.x() + layout.w();
        int bottom = layout.y() + layout.h();

        ctx.batcher.box(layout.x(), layout.y(), right, bottom, UITheme.surfaceDark());
        ctx.batcher.box(layout.bodyX(), layout.y(), layout.bodyX() + layout.bodyW(), bottom, UITheme.interpolateColor(UITheme.surfaceDark(), activeFill, hover));

        if (editor == null && view.fill() > 0F)
        {
            ctx.batcher.gradientH(
                layout.bodyX() + 1,
                bottom - 3,
                layout.bodyX() + 1 + (layout.bodyW() - 2) * view.fill(),
                bottom - 1,
                UITheme.withAlpha(UITheme.primaryColor(), 0.55F + 0.45F * hover),
                UITheme.withAlpha(UITheme.secondaryColor(), 0.55F + 0.45F * hover)
            );
        }

        this.renderArrow(ctx, layout.lessX(), layout, true, this.lessHover.update());
        this.renderArrow(ctx, layout.moreX(), layout, false, this.moreHover.update());
        ctx.batcher.outline(layout.x(), layout.y(), right, bottom, UITheme.interpolateColor(UITheme.outlineControl(), activeBorder, hover), 1);
        this.renderText(ctx, layout, view);
    }

    private void renderText(UIContext ctx, TrackpadLayout layout, TrackpadView view)
    {
        TrackpadEditor editor = view.editor();
        String number = editor == null ? fit(view.number(), layout.bodyW()) : editor.getText();
        int numberW = CalPlatform.textWidth(number);
        int textY = layout.y() + (layout.h() - FONT_H) / 2;
        int numberX;

        if (layout.compact())
        {
            numberX = layout.bodyX() + Math.max(2, (layout.bodyW() - numberW) / 2);
        }
        else
        {
            int space = layout.bodyW() - PADDING * 3 - numberW;

            ctx.batcher.text(UITheme.trimToWidth(view.label(), Math.max(0, space)), layout.bodyX() + PADDING, textY, UITheme.TEXT_SECONDARY);
            numberX = layout.bodyX() + layout.bodyW() - PADDING - numberW;
        }

        if (editor != null && editor.isSelected())
        {
            ctx.batcher.box(numberX - 1, textY - 1, numberX + numberW + 1, textY + FONT_H + 1, UITheme.withAlpha(UITheme.primaryColor(), 0.6F));
        }

        ctx.batcher.text(number, numberX, textY, view.color());

        if (editor != null && !editor.isSelected() && System.currentTimeMillis() / BLINK_MS % 2L == 0L)
        {
            int cursorX = numberX + CalPlatform.textWidth(number.substring(0, editor.getCursor()));

            ctx.batcher.box(cursorX, textY - 1, cursorX + 1, textY + FONT_H + 1, UITheme.TEXT_ACTIVE);
        }
    }

    /** Drops the last decimals of a number that is too wide. */
    private static String fit(String number, int width)
    {
        int point = number.indexOf('.');
        int end = number.length();

        while (point >= 0 && end > point && CalPlatform.textWidth(number.substring(0, end)) > width)
        {
            end--;
        }

        return number.substring(0, end == point + 1 ? point : end);
    }

    private void renderArrow(UIContext ctx, int arrowX, TrackpadLayout layout, boolean left, float hover)
    {
        int centerX = arrowX + ARROW_W / 2;
        int centerY = layout.y() + layout.h() / 2;
        int color = UITheme.interpolateColor(0x80FFFFFF, UITheme.TEXT_ACTIVE, hover);

        ctx.batcher.box(arrowX, layout.y() + 1, arrowX + ARROW_W, layout.y() + layout.h() - 1, UITheme.interpolateColor(UITheme.surfaceRaised(), UITheme.surfaceLight(), hover));

        for (int i = -2; i <= 2; i++)
        {
            int depth = left ? Math.abs(i) : -Math.abs(i);

            ctx.batcher.box(centerX - 1 + depth, centerY + i, centerX + 1 + depth, centerY + i + 1, color);
        }
    }

    /**
     * What a trackpad shows. The editor is null unless its number is being typed; a negative fill is not drawn.
     */
    public record TrackpadView(String label, String number, int color, float fill, boolean dragging, TrackpadEditor editor)
    {}
}
