package elgatopro300.irlcal.ui.panels.inspector;

import elgatopro300.irlcal.ui.UIContext;

/** Collapsible group of options of a light, stacked with others inside a tab. */
public interface InspectorSection
{
    /** Draws it from {@code y} and returns where the next one starts. */
    int render(UIContext ctx, int x, int y, int w);

    /**
     * @param relativeMy the cursor as if the tab was not scrolled, as {@code y} is
     */
    boolean mouseClicked(int mx, int my, int relativeMy, int btn, int x, int y, int w);

    /** Height with its header, also while it opens or closes. */
    float getOccupiedHeight();
}
