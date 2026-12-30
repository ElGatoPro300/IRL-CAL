package elgatopro300.irlcal.ui.elements.popup;

import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIElement;
import elgatopro300.irlcal.ui.UITheme;

/** A small window over the editor, which a click outside of it closes. */
public abstract class UIPopup extends UIElement
{
    private static final int SCREEN_MARGIN = 4;

    private boolean closed;

    public boolean isClosed()
    {
        return this.closed;
    }

    public void close()
    {
        this.closed = true;
    }

    /** Puts it at a point, or as close to it as it fits on the screen. */
    protected void place(int px, int py, int pw, int ph, int screenW, int screenH)
    {
        this.resize(
            Math.max(SCREEN_MARGIN, Math.min(screenW - pw - SCREEN_MARGIN, px)),
            Math.max(SCREEN_MARGIN, Math.min(screenH - ph - SCREEN_MARGIN, py)),
            pw,
            ph
        );
    }

    @Override
    public void render(UIContext ctx)
    {
        UITheme.drawContextMenuPanel(ctx, this.x, this.y, this.w, this.h);
        this.renderContent(ctx);
    }

    protected abstract void renderContent(UIContext ctx);

    @Override
    public boolean mouseClicked(int mx, int my, int btn)
    {
        if (this.isHovered(mx, my))
        {
            this.clickContent(mx, my, btn);
        }
        else
        {
            this.close();
        }

        return true;
    }

    protected abstract void clickContent(int mx, int my, int btn);

    /** True while something is being typed in it. */
    public boolean isTyping()
    {
        return false;
    }
}
