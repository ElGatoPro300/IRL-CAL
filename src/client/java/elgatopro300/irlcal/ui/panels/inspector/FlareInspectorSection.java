package elgatopro300.irlcal.ui.panels.inspector;

import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.FlareStyle;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.ui.IKey;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.elements.UITrackpad;

/**
 * Collapsible lens flare section (strength, style, size), shown for every light kind.
 * Left click on the style row picks the next style, right click the previous one.
 */
public class FlareInspectorSection
{
    private static final int ROWS = 3;
    private static final int BUTTON_RIGHT = 1;

    private final LightInstance light;
    private final Runnable onUpdate;
    private final UITrackpad trackStrength;
    private final UITrackpad trackScale;

    private boolean expanded;
    private float animHeight = -1F;

    public FlareInspectorSection(LightInstance light, Runnable onUpdate)
    {
        this.light = light;
        this.onUpdate = onUpdate;

        this.trackStrength = new UITrackpad(UIKeys.PROP_FLARE_STRENGTH, light.flareStrength, 0F, 2F, val ->
        {
            this.light.flareStrength = val;
            this.notifyUpdate();
        }).setArrowStep(0.05F);

        this.trackScale = new UITrackpad(UIKeys.PROP_FLARE_SCALE, light.flareScale, 0.25F, 4F, val ->
        {
            this.light.flareScale = val;
            this.notifyUpdate();
        }).setArrowStep(0.05F);
    }

    /**
     * Localized name of a flare style.
     */
    public static IKey styleKey(FlareStyle style)
    {
        return switch (style)
        {
            case ANAMORPHIC -> UIKeys.FLARE_STYLE_ANAMORPHIC;
            case SUN -> UIKeys.FLARE_STYLE_SUN;
            case CLEAN -> UIKeys.FLARE_STYLE_CLEAN;
            default -> UIKeys.FLARE_STYLE_STAR;
        };
    }

    public float getOccupiedHeight()
    {
        return InspectorUiHelper.HEADER_H + InspectorUiHelper.GAP + Math.max(0F, this.animHeight);
    }

    public int render(UIContext ctx, int x, int currentY, int w)
    {
        int rowStep = InspectorUiHelper.ELEMENT_H + InspectorUiHelper.GAP;
        float targetH = this.expanded ? rowStep * ROWS : 0F;

        this.animHeight = InspectorUiHelper.animateHeight(this.animHeight, targetH);

        InspectorUiHelper.drawAccordionHeader(
            ctx,
            x,
            currentY,
            w,
            this.expanded,
            Icons.SUN,
            0xFFFFFFFF,
            UIKeys.PANEL_FLARE.get(),
            0xFF4E342E,
            0xFF795548
        );
        currentY += InspectorUiHelper.HEADER_H + InspectorUiHelper.GAP;

        int animH = (int) this.animHeight;

        if (animH > 0)
        {
            ctx.batcher.clip(x + 2, currentY, w - 4, animH);
            this.renderBody(ctx, x, currentY, w, rowStep);
            ctx.batcher.unclip();
            currentY += animH;
        }

        return currentY;
    }

    public boolean mouseClicked(int mx, int my, int relativeMy, int btn, int x, int currentY, int w)
    {
        if (InspectorUiHelper.isHeaderHit(mx, relativeMy, x, currentY, w))
        {
            this.expanded = !this.expanded;
            return true;
        }

        if (!this.expanded)
        {
            return false;
        }

        int rowStep = InspectorUiHelper.ELEMENT_H + InspectorUiHelper.GAP;
        int styleY = currentY + InspectorUiHelper.HEADER_H + InspectorUiHelper.GAP + rowStep;

        if (InspectorUiHelper.isRowButtonHit(mx, relativeMy, x, styleY, w))
        {
            FlareStyle current = this.light.flareStyle == null ? FlareStyle.STAR : this.light.flareStyle;

            this.light.flareStyle = current.cycle(btn == BUTTON_RIGHT ? -1 : 1);
            this.notifyUpdate();

            return true;
        }

        return this.trackStrength.mouseClicked(mx, my, btn) || this.trackScale.mouseClicked(mx, my, btn);
    }

    public boolean mouseReleased(int mx, int my, int btn)
    {
        return this.trackStrength.mouseReleased(mx, my, btn) || this.trackScale.mouseReleased(mx, my, btn);
    }

    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy)
    {
        return this.trackStrength.mouseDragged(mx, my, btn, dx, dy) || this.trackScale.mouseDragged(mx, my, btn, dx, dy);
    }

    private void renderBody(UIContext ctx, int x, int currentY, int w, int rowStep)
    {
        int drawY = currentY;

        this.trackStrength.resize(x + 10, drawY, w - 20, InspectorUiHelper.ELEMENT_H);
        this.trackStrength.setValue(this.light.flareStrength);
        this.trackStrength.render(ctx);
        drawY += rowStep;

        FlareStyle style = this.light.flareStyle == null ? FlareStyle.STAR : this.light.flareStyle;
        boolean hover = InspectorUiHelper.isRowButtonHit(ctx.mouseX, ctx.mouseY, x, drawY, w);

        ctx.batcher.box(x + 10, drawY, x + w - 10, drawY + InspectorUiHelper.ELEMENT_H, hover ? UITheme.SURFACE_LIGHT : UITheme.SURFACE_RAISED);
        ctx.batcher.outline(x + 10, drawY, x + w - 10, drawY + InspectorUiHelper.ELEMENT_H, UITheme.OUTLINE_CONTROL, 1);
        ctx.batcher.text(UIKeys.PROP_FLARE_STYLE.get() + ": " + styleKey(style).get(), x + 16, drawY + 4, hover ? UITheme.TEXT_ACTIVE : UITheme.TEXT_PRIMARY);
        ctx.batcher.icon(Icons.HORIZONTAL_ARROW, x + w - 26, drawY, UITheme.TEXT_SECONDARY);
        drawY += rowStep;

        this.trackScale.resize(x + 10, drawY, w - 20, InspectorUiHelper.ELEMENT_H);
        this.trackScale.setValue(this.light.flareScale);
        this.trackScale.render(ctx);
    }

    private void notifyUpdate()
    {
        if (this.onUpdate != null)
        {
            this.onUpdate.run();
        }
    }
}
