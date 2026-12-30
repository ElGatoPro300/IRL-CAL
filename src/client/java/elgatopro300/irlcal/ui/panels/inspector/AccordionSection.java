package elgatopro300.irlcal.ui.panels.inspector;

import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.ui.IKey;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.animation.Easing;
import elgatopro300.irlcal.ui.animation.UIAnimation;
import elgatopro300.irlcal.ui.animation.UIAnimations;
import elgatopro300.irlcal.ui.state.EditorSessionState;

/**
 * Section with a header that folds it, as the ones of BBS CML. Whether it is folded is the same for
 * every light, and is saved with the layout of the editor.
 */
public abstract class AccordionSection implements InspectorSection
{
    protected static final int ROW_STEP = InspectorUiHelper.ELEMENT_H + InspectorUiHelper.GAP;

    private static final int MARGIN = 6;
    private static final int SPACING = 4;

    private final EditorSessionState session;
    private final String id;
    private final int accent;
    private final UIAnimation animation;

    private int occupied;

    /**
     * @param id under which it is saved, never shown
     */
    protected AccordionSection(EditorSessionState session, String id, int accent)
    {
        this.session = session;
        this.id = id;
        this.accent = accent;
        this.animation = new UIAnimation(UIAnimations.DURATION, Easing.HERMITE, this.isExpanded() ? 1F : 0F);
    }

    protected abstract Icon getIcon();

    protected abstract IKey getTitle();

    protected abstract int getBodyHeight();

    protected abstract void renderBody(UIContext ctx, int x, int y, int w);

    /**
     * @param relativeMy the cursor as if the tab was not scrolled, as {@code y} is
     */
    protected abstract boolean clickBody(int mx, int my, int relativeMy, int btn, int x, int y, int w);

    /** Whether the light has these options at all. */
    protected boolean isAvailable()
    {
        return true;
    }

    protected boolean isExpanded()
    {
        return !this.session.layout.foldedSections.contains(this.id);
    }

    @Override
    public int render(UIContext ctx, int x, int y, int w)
    {
        if (!this.isAvailable())
        {
            this.occupied = 0;

            return y;
        }

        boolean expanded = this.isExpanded();

        this.animation.setForward(expanded);

        int left = x + MARGIN;
        int width = w - MARGIN * 2;
        int bodyY = y + InspectorUiHelper.HEADER_H;
        int bodyH = Math.round((InspectorUiHelper.GAP + this.getBodyHeight()) * this.animation.update());

        UITheme.drawSectionBody(ctx, left, y, width, InspectorUiHelper.HEADER_H + bodyH);

        if (bodyH > 0)
        {
            ctx.batcher.clip(left, bodyY, width, bodyH);
            this.renderBody(ctx, x, bodyY + InspectorUiHelper.GAP, w);
            ctx.batcher.unclip();
        }

        UITheme.drawSectionHeader(ctx, left, y, width, InspectorUiHelper.HEADER_H, this.getIcon(), this.getTitle().get(), 0, expanded, this.accent, this.isHeader(ctx.mouseX, ctx.mouseY, x, y, w));
        this.occupied = InspectorUiHelper.HEADER_H + bodyH + SPACING;

        return y + this.occupied;
    }

    @Override
    public boolean mouseClicked(int mx, int my, int relativeMy, int btn, int x, int y, int w)
    {
        if (!this.isAvailable())
        {
            return false;
        }

        if (this.isHeader(mx, relativeMy, x, y, w))
        {
            this.session.layout.toggleSection(this.id);
            this.session.saveLayout();

            return true;
        }

        return this.isExpanded() && relativeMy < y + this.occupied - SPACING
            && this.clickBody(mx, my, relativeMy, btn, x, y + InspectorUiHelper.HEADER_H + InspectorUiHelper.GAP, w);
    }

    @Override
    public float getOccupiedHeight()
    {
        return this.occupied;
    }

    private boolean isHeader(int mx, int my, int x, int y, int w)
    {
        return mx >= x + MARGIN && mx < x + w - MARGIN && my >= y && my < y + InspectorUiHelper.HEADER_H;
    }
}
