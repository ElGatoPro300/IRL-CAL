package elgatopro300.irlcal.ui.elements.popup;

import elgatopro300.irlcal.graphics.Icon;

/**
 * A line of a menu.
 *
 * @param color of its mark, or 0 for the one of the theme
 * @param shortcut the keys that do the same, or empty
 */
public record PopupAction(Icon icon, String label, int color, String shortcut, Runnable action)
{
    public PopupAction(Icon icon, String label, Runnable action)
    {
        this(icon, label, 0, "", action);
    }

    public PopupAction(Icon icon, String label, int color, Runnable action)
    {
        this(icon, label, color, "", action);
    }
}
