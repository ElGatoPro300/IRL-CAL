package elgatopro300.irlcal.ui.panels.inspector;

import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.manager.LightTransform;
import elgatopro300.irlcal.manager.UndoManager;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.IKey;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UIKeys;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.state.EditorSessionState;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu of the transform of a light: copy, paste, reset and invert.
 */
public class TransformMenu
{
    private static final int ITEM_H = 18;
    private static final int TEXT_X = 22;

    private final LightInstance light;
    private final EditorSessionState session;
    private final Runnable onUpdate;
    private final List<Item> items = new ArrayList<>();
    private int x;
    private int y;
    private int w;

    public TransformMenu(LightInstance light, EditorSessionState session, Runnable onUpdate)
    {
        this.light = light;
        this.session = session;
        this.onUpdate = onUpdate;
    }

    /**
     * Opens the menu at the cursor, inside of the {@code left} to {@code right} and up to {@code bottom}.
     */
    public void open(int mx, int my, int left, int right, int bottom)
    {
        LightTransform copied = this.session.copiedTransform;

        this.items.clear();
        this.items.add(new Item(Icons.COPY, UIKeys.TRANSFORM_COPY, () -> this.session.copiedTransform = LightTransform.of(this.light)));

        if (copied != null)
        {
            this.items.add(new Item(Icons.PASTE, UIKeys.TRANSFORM_PASTE, () -> this.edit(() ->
            {
                copied.applyPosition(this.light);

                if (this.light.isDirectional())
                {
                    copied.applyRotation(this.light);
                }
            })));
        }

        if (this.light.isDirectional())
        {
            if (copied != null)
            {
                this.items.add(new Item(Icons.ALL_DIRECTIONS, UIKeys.TRANSFORM_PASTE_POSITION, () -> this.edit(() -> copied.applyPosition(this.light))));
                this.items.add(new Item(Icons.ORBIT, UIKeys.TRANSFORM_PASTE_ROTATION, () -> this.edit(() -> copied.applyRotation(this.light))));
            }

            this.items.add(new Item(Icons.REFRESH, UIKeys.TRANSFORM_RESET_ROTATION, () -> this.edit(() -> LightTransform.resetRotation(this.light))));
            this.items.add(new Item(Icons.EXCHANGE, UIKeys.TRANSFORM_INVERT_DIRECTION, () -> this.edit(() -> LightTransform.invertDirection(this.light))));
        }

        this.w = 0;

        for (Item item : this.items)
        {
            this.w = Math.max(this.w, CalPlatform.textWidth(item.label().get()) + TEXT_X + 8);
        }

        this.x = Math.max(left, Math.min(right - this.w, mx));
        this.y = Math.min(bottom - ITEM_H * this.items.size(), my);
    }

    public void render(UIContext ctx)
    {
        if (this.items.isEmpty())
        {
            return;
        }

        UITheme.drawContextMenuPanel(ctx, this.x, this.y, this.w, ITEM_H * this.items.size());

        int hovered = this.itemAt(ctx.mouseX, ctx.mouseY);

        for (int i = 0; i < this.items.size(); i++)
        {
            Item item = this.items.get(i);
            int itemY = this.y + ITEM_H * i;

            if (i == hovered)
            {
                ctx.batcher.box(this.x + 1, itemY + 1, this.x + this.w - 1, itemY + ITEM_H - 1, UITheme.isSurfaceBlur() ? 0x38000000 : UITheme.surfaceLight());
                ctx.batcher.box(this.x + 1, itemY + 2, this.x + 3, itemY + ITEM_H - 2, UITheme.primaryColor());
            }

            ctx.batcher.icon(item.icon(), this.x + 4, itemY + 1, i == hovered ? UITheme.TEXT_ACTIVE : UITheme.TEXT_SECONDARY);
            ctx.batcher.text(item.label().get(), this.x + TEXT_X, itemY + 5, i == hovered ? UITheme.TEXT_ACTIVE : UITheme.TEXT_PRIMARY);
        }
    }

    /** Any click closes the menu; true when it was on one of its items. */
    public boolean mouseClicked(int mx, int my)
    {
        int index = this.itemAt(mx, my);
        Item clicked = index < 0 ? null : this.items.get(index);

        this.items.clear();

        if (clicked == null)
        {
            return false;
        }

        clicked.action().run();

        return true;
    }

    private int itemAt(int mx, int my)
    {
        if (mx < this.x || mx >= this.x + this.w || my < this.y)
        {
            return -1;
        }

        int index = (my - this.y) / ITEM_H;

        return index < this.items.size() ? index : -1;
    }

    private void edit(Runnable change)
    {
        UndoManager.pushState();
        change.run();
        this.onUpdate.run();
    }

    private record Item(Icon icon, IKey label, Runnable action)
    {}
}
