package elgatopro300.irlcal.ui.panels.editor;

import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.UndoManager;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.IKey;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.state.EditorSessionState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Tab with what is not about one light: saving, undoing, the layout, the settings and the shader patcher. */
public class EditorToolsPanel
{
    private static final int ROW_H = 18;
    private static final int GAP = 3;
    private static final int GROUP_GAP = 8;
    private static final BooleanSupplier NEVER = () -> false;

    private final List<Row> rows = new ArrayList<>();

    private int scrollY;

    public EditorToolsPanel(EditorSessionState session, Runnable onSettings, Runnable onKeybinds, Runnable onPatcher)
    {
        this.rows.add(new Row(Icons.SAVE, UIKeys.SAVE, "Ctrl+S", NEVER, EditorLightActions::save, false));
        this.rows.add(new Row(Icons.UNDO, UIKeys.KEY_UNDO, "Ctrl+Z", NEVER, UndoManager::undo, false));
        this.rows.add(new Row(Icons.REDO, UIKeys.KEY_REDO, "Ctrl+Y", NEVER, UndoManager::redo, false));
        this.rows.add(new Row(Icons.GEAR, UIKeys.SETTINGS, "", NEVER, onSettings, true));
        this.rows.add(new Row(Icons.KEY_CAP, UIKeys.KEYBINDS, "", NEVER, onKeybinds, false));
        this.rows.add(new Row(Icons.WRENCH, UIKeys.PATCH_MENU, "", NEVER, onPatcher, false));
        this.rows.add(new Row(Icons.EXCHANGE, UIKeys.LAYOUT_SWAP_SIDES, "", () -> session.layout.swappedSides, () ->
        {
            session.layout.swappedSides = !session.layout.swappedSides;
            session.saveLayout();
        }, true));
        this.rows.add(new Row(Icons.REFRESH, UIKeys.LAYOUT_RESET, "", NEVER, () ->
        {
            session.layout.reset();
            session.saveLayout();
        }, false));
        this.rows.add(new Row(Icons.CLOSE, UIKeys.EXIT, "Esc", NEVER, CalPlatform::closeCurrentScreen, true));
    }

    public void render(UIContext ctx, int x, int y, int w, int h)
    {
        this.scroll(0D, h);
        ctx.batcher.clip(x, y, w, h);

        int rowY = y + GAP + this.scrollY;

        for (Row row : this.rows)
        {
            rowY += row.group ? GROUP_GAP : 0;

            boolean active = row.active.getAsBoolean();
            boolean hover = ctx.mouseY >= y && ctx.mouseY < y + h && isOver(ctx.mouseX, ctx.mouseY, x, rowY, w);
            int color = active || hover ? UITheme.TEXT_ACTIVE : UITheme.TEXT_PRIMARY;
            int shortcutW = CalPlatform.textWidth(row.shortcut);

            UITheme.drawSurfaceButton(ctx, x + 6, rowY, w - 12, ROW_H, UITheme.ACCENT_PRIMARY, active, hover);
            ctx.batcher.icon(row.icon, x + 9, rowY + 1, color);
            ctx.batcher.text(UITheme.trimToWidth(row.label.get(), w - 48 - shortcutW), x + 29, rowY + 5, color);
            ctx.batcher.text(row.shortcut, x + w - 12 - shortcutW, rowY + 5, UITheme.TEXT_MUTED);
            rowY += ROW_H + GAP;
        }

        ctx.batcher.unclip();
    }

    public boolean mouseClicked(int mx, int my, int btn, int x, int y, int w)
    {
        int rowY = y + GAP + this.scrollY;

        for (Row row : this.rows)
        {
            rowY += row.group ? GROUP_GAP : 0;

            if (btn == 0 && my >= y && isOver(mx, my, x, rowY, w))
            {
                row.action.run();

                return true;
            }

            rowY += ROW_H + GAP;
        }

        return false;
    }

    public void scroll(double amount, int h)
    {
        int contentH = GAP;

        for (Row row : this.rows)
        {
            contentH += ROW_H + GAP + (row.group ? GROUP_GAP : 0);
        }

        this.scrollY = Math.max(Math.min(0, h - contentH), Math.min(0, this.scrollY + (int) (amount * 16D)));
    }

    private static boolean isOver(int mx, int my, int x, int rowY, int w)
    {
        return mx >= x + 6 && mx < x + w - 6 && my >= rowY && my < rowY + ROW_H;
    }

    /** {@code group} leaves a space above. */
    private record Row(Icon icon, IKey label, String shortcut, BooleanSupplier active, Runnable action, boolean group)
    {}
}
