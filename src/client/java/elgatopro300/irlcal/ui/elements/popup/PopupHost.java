package elgatopro300.irlcal.ui.elements.popup;

import elgatopro300.irlcal.platform.CalInputKeys;
import elgatopro300.irlcal.ui.UIContext;

/** Holds the menu or small window that is over the editor, which gets the input before anything under it. */
public class PopupHost
{
    private static final int BUTTON_RIGHT = 1;

    private UIPopup popup;

    /** Takes the place of the one that was open. */
    public void open(UIPopup popup)
    {
        this.popup = popup;
    }

    public void close()
    {
        this.popup = null;
    }

    public boolean isOpen()
    {
        return this.popup != null;
    }

    public boolean isTyping()
    {
        return this.popup != null && this.popup.isTyping();
    }

    public void render(UIContext ctx)
    {
        if (this.popup != null)
        {
            this.popup.render(ctx);
            this.forgetClosed(this.popup);
        }
    }

    /** A click outside only closes it, but one of the right button may open the menu of what is there. */
    public boolean mouseClicked(int mx, int my, int btn)
    {
        UIPopup clicked = this.popup;

        if (clicked == null)
        {
            return false;
        }

        boolean inside = clicked.isHovered(mx, my);

        clicked.mouseClicked(mx, my, btn);
        this.forgetClosed(clicked);

        return inside || btn != BUTTON_RIGHT;
    }

    public boolean mouseReleased(int mx, int my, int btn)
    {
        return this.popup != null && this.popup.mouseReleased(mx, my, btn);
    }

    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy)
    {
        return this.popup != null && this.popup.mouseDragged(mx, my, btn, dx, dy);
    }

    public void scroll(int mx, int my, double amount)
    {
        if (this.popup != null)
        {
            this.popup.scroll(mx, my, amount);
        }
    }

    public void keyPressed(int keyCode, int scanCode, int modifiers)
    {
        if (this.popup != null && !this.popup.keyPressed(keyCode, scanCode, modifiers) && keyCode == CalInputKeys.KEY_ESCAPE)
        {
            this.popup = null;
        }
    }

    public void charTyped(char character, int modifiers)
    {
        if (this.popup != null)
        {
            this.popup.charTyped(character, modifiers);
        }
    }

    /** What was clicked may have opened another one. */
    private void forgetClosed(UIPopup shown)
    {
        if (this.popup == shown && shown.isClosed())
        {
            this.popup = null;
        }
    }
}
