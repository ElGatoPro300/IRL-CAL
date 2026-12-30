package elgatopro300.irlcal.ui.panels.inspector;

import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.LightKind;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.elements.UITrackpad;

/**
 * Shared drawing and layout helpers for collapsible Light Inspector sections.
 */
public final class InspectorUiHelper
{
    public static final int HEADER_H = 16;
    public static final int ELEMENT_H = 16;
    public static final int GAP = 3;

    private InspectorUiHelper()
    {
    }

    /** A row with the number of a property. */
    public static void renderTrack(UIContext ctx, UITrackpad track, float value, int x, int y, int w)
    {
        track.resize(x + 10, y, w - 20, ELEMENT_H);
        track.setValue(value);
        track.render(ctx);
    }

    /** A row that opens a list, or goes to the next of a few options. */
    public static void renderPicker(UIContext ctx, int x, int y, int w, String label, String value, boolean open)
    {
        boolean hover = isRowButtonHit(ctx.mouseX, ctx.mouseY, x, y, w);
        int color = open || hover ? UITheme.TEXT_ACTIVE : UITheme.TEXT_PRIMARY;
        int labelW = Math.min((w - 48) / 2, CalPlatform.textWidth(label));
        String shown = UITheme.trimToWidth(value, w - 52 - labelW);

        UITheme.drawSurfaceButton(ctx, x + 10, y, w - 20, ELEMENT_H, UITheme.ACCENT_PRIMARY, open, hover);
        ctx.batcher.text(UITheme.trimToWidth(label, labelW), x + 16, y + 4, UITheme.TEXT_SECONDARY);
        ctx.batcher.text(shown, x + w - 28 - CalPlatform.textWidth(shown), y + 4, color);
        ctx.batcher.icon(open ? Icons.VERTICAL_ARROW : Icons.HORIZONTAL_ARROW, x + w - 27, y, color);
    }

    public static String kindLabel(LightKind kind)
    {
        return (switch (kind)
        {
            case POINT -> UIKeys.TYPE_POINT;
            case SPOT -> UIKeys.TYPE_SPOT;
            case AREA -> UIKeys.TYPE_AREA;
        }).get();
    }

    public static void drawCenteredButton(UIContext ctx, int x, int y, int w, String label)
    {
        boolean hover = isRowButtonHit(ctx.mouseX, ctx.mouseY, x, y, w);
        int bx = x + 10;
        int bw = w - 20;

        UITheme.drawSurfaceButton(ctx, bx, y, bw, ELEMENT_H, UITheme.ACCENT_PRIMARY, false, hover);

        int textW = CalPlatform.textWidth(label);

        ctx.batcher.text(label, bx + (bw - textW) / 2, y + 4, hover ? UITheme.TEXT_ACTIVE : UITheme.TEXT_PRIMARY);
    }

    public static boolean isRowButtonHit(int mx, int my, int x, int y, int w)
    {
        return mx >= x + 10 && mx < x + w - 10 && my >= y && my < y + ELEMENT_H;
    }
}
