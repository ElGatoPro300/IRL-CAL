package elgatopro300.irlcal.ui.panels.editor;

import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.dock.EditorTab;

import java.util.function.Consumer;

/**
 * Frame of the settings of the editor, as in the item and structure editors of BBS CML: a column
 * of icons that picks the tab, and its title above with what can be done with the selected light.
 */
public class EditorTabStrip
{
    public static final int STRIP_W = 22;
    public static final int HEADER_H = 28;

    private static final int BUTTON = 20;
    private static final int ACTIONS = 3;

    private final Consumer<EditorTab> onPick;
    private final Consumer<LightInstance> onFocus;

    public EditorTabStrip(Consumer<EditorTab> onPick, Consumer<LightInstance> onFocus)
    {
        this.onPick = onPick;
        this.onFocus = onFocus;
    }

    /** Returns the tooltip of what is under the cursor, or null. */
    public String render(UIContext ctx, EditorTab current, LightInstance selected, int x, int w, int h)
    {
        String tooltip = null;

        UITheme.drawSurfacePanel(ctx, x, 0, w, h);
        ctx.batcher.gradientH(x, 0, x + w, HEADER_H, UITheme.withAlpha(UITheme.primaryColor(), 0.14F), UITheme.withAlpha(UITheme.secondaryColor(), 0.03F));
        ctx.batcher.box(x, HEADER_H, x + STRIP_W, h, UITheme.withAlpha(0xFF000000, 0.25F));
        UITheme.drawDividerH(ctx, x, HEADER_H, w);

        int titleW = w - 16 - (selected == null ? 0 : ACTIONS * BUTTON);

        ctx.batcher.text(UITheme.trimToWidth(title(current), titleW), x + 8, 10, UITheme.TEXT_ACTIVE);

        for (EditorTab tab : EditorTab.values())
        {
            int y = tabY(tab);
            boolean hover = isOver(ctx.mouseX, ctx.mouseY, x + 1, y);
            boolean active = tab == current;
            int color = active || hover ? UITheme.TEXT_ACTIVE : tab.needsLight() && selected == null ? UITheme.TEXT_MUTED : UITheme.TEXT_SECONDARY;

            UITheme.drawIconButton(ctx, x + 1, y, BUTTON, BUTTON, icon(tab), color, active, hover);

            if (hover)
            {
                tooltip = title(tab);
            }
        }

        for (int i = 0; selected != null && i < ACTIONS; i++)
        {
            int buttonX = actionX(x, w, i);
            boolean hover = isOver(ctx.mouseX, ctx.mouseY, buttonX, 4);
            int color = hover ? (i == 2 ? UITheme.ACCENT_RED : UITheme.TEXT_ACTIVE) : UITheme.TEXT_SECONDARY;

            UITheme.drawIconButton(ctx, buttonX, 4, BUTTON, BUTTON, i == 0 ? Icons.CAMERA : i == 1 ? Icons.DUPE : Icons.TRASH, color, false, hover);

            if (hover)
            {
                tooltip = (i == 0 ? UIKeys.FOCUS_LIGHT : i == 1 ? UIKeys.DUPLICATE_LIGHT : UIKeys.DELETE_LIGHT).get();
            }
        }

        return tooltip;
    }

    public boolean mouseClicked(int mx, int my, int btn, LightInstance selected, int x, int w)
    {
        if (btn != 0)
        {
            return false;
        }

        for (EditorTab tab : EditorTab.values())
        {
            if (isOver(mx, my, x + 1, tabY(tab)))
            {
                this.onPick.accept(tab);

                return true;
            }
        }

        if (selected == null)
        {
            return false;
        }

        if (isOver(mx, my, actionX(x, w, 0), 4))
        {
            this.onFocus.accept(selected);

            return true;
        }

        if (isOver(mx, my, actionX(x, w, 1), 4))
        {
            EditorLightActions.duplicate(selected);

            return true;
        }

        if (isOver(mx, my, actionX(x, w, 2), 4))
        {
            EditorLightActions.delete(selected);

            return true;
        }

        return false;
    }

    private static int tabY(EditorTab tab)
    {
        return HEADER_H + 2 + tab.ordinal() * (BUTTON + 1);
    }

    private static int actionX(int x, int w, int index)
    {
        return x + w - 4 - (ACTIONS - index) * BUTTON;
    }

    private static boolean isOver(int mx, int my, int x, int y)
    {
        return mx >= x && mx < x + BUTTON && my >= y && my < y + BUTTON;
    }

    private static String title(EditorTab tab)
    {
        return (switch (tab)
        {
            case LIGHTS -> UIKeys.TAB_LIGHTS;
            case TRANSFORM -> UIKeys.TRANSFORM;
            case LIGHT -> UIKeys.LIGHT_SETTINGS;
            case FOG -> UIKeys.TAB_FOG;
            case TEXTURE -> UIKeys.TAB_TEXTURE;
            case ANIMATION -> UIKeys.ANIMATIONS;
            case TOOLS -> UIKeys.MENU_TOOLS;
        }).get();
    }

    private static Icon icon(EditorTab tab)
    {
        return switch (tab)
        {
            case LIGHTS -> Icons.LIST;
            case TRANSFORM -> Icons.ALL_DIRECTIONS;
            case LIGHT -> Icons.LIGHT;
            case FOG -> Icons.PARTICLE;
            case TEXTURE -> Icons.IMAGE;
            case ANIMATION -> Icons.FILM;
            case TOOLS -> Icons.GEAR;
        };
    }
}
