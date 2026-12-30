package elgatopro300.irlcal.ui.elements.popup;

import elgatopro300.irlcal.graphics.Batcher2D;
import elgatopro300.irlcal.platform.CalPlatform;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.animation.UIAnimationRegistry;

import java.util.List;

/** A list of actions, as the right click menus of BBS CML. */
public class UIPopupMenu extends UIPopup
{
    public static final int ROW_H = 16;

    private static final int ANIMATION_SLOT = 60;
    private static final int MIN_W = 100;
    private static final int TEXT_X = 22;
    private static final int PADDING = 8;
    private static final int SHORTCUT_GAP = 14;

    private final List<PopupAction> actions;
    private int scroll;

    public UIPopupMenu(List<PopupAction> actions, int px, int py, int screenW, int screenH)
    {
        this.actions = actions;

        int width = MIN_W;

        for (PopupAction action : actions)
        {
            int shortcut = action.shortcut().isEmpty() ? 0 : CalPlatform.textWidth(action.shortcut()) + SHORTCUT_GAP;

            width = Math.max(width, TEXT_X + CalPlatform.textWidth(action.label()) + shortcut + PADDING);
        }

        this.place(px, py, Math.min(screenW - 8, width), Math.min(screenH - 8, actions.size() * ROW_H), screenW, screenH);
    }

    @Override
    protected void renderContent(UIContext ctx)
    {
        Batcher2D batcher = ctx.batcher;

        batcher.clip(this.x, this.y, this.w, this.h);

        for (int i = 0; i < this.actions.size(); i++)
        {
            PopupAction action = this.actions.get(i);
            int top = this.y + i * ROW_H - this.scroll;
            boolean hover = this.indexAt(ctx.mouseX, ctx.mouseY) == i;
            float factor = UIAnimationRegistry.hover(this.x, this.y, this.w, this.h, ANIMATION_SLOT + i, hover);
            int color = action.color() == 0 ? UITheme.primaryColor() : action.color();
            float left = (action.color() == 0 ? 0F : 0.22F) + 0.38F * factor;

            if (left > 0.01F)
            {
                batcher.gradientH(this.x + 1, top, this.x + this.w - 1, top + ROW_H, UITheme.withAlpha(color, left), UITheme.withAlpha(color, 0.18F * factor));
            }

            if (action.color() != 0 || factor > 0.01F)
            {
                batcher.box(this.x, top, this.x + 2, top + ROW_H, UITheme.withAlpha(color, action.color() == 0 ? factor : 0.85F + 0.15F * factor));
            }

            batcher.icon(action.icon(), this.x + 4, top, UITheme.TEXT_ACTIVE);
            batcher.text(UITheme.trimToWidth(action.label(), this.w - TEXT_X - 2), this.x + TEXT_X, top + 4, UITheme.interpolateColor(UITheme.TEXT_PRIMARY, UITheme.TEXT_ACTIVE, factor));

            if (!action.shortcut().isEmpty())
            {
                batcher.text(action.shortcut(), this.x + this.w - PADDING + 2 - CalPlatform.textWidth(action.shortcut()), top + 4, UITheme.TEXT_MUTED);
            }
        }

        batcher.unclip();
    }

    @Override
    protected void clickContent(int mx, int my, int btn)
    {
        int index = this.indexAt(mx, my);

        if (index >= 0)
        {
            this.close();
            this.actions.get(index).action().run();
        }
    }

    @Override
    public boolean scroll(int mx, int my, double amount)
    {
        this.scroll = Math.max(0, Math.min(this.actions.size() * ROW_H - this.h, this.scroll - (int) Math.round(amount * ROW_H)));

        return true;
    }

    private int indexAt(int mx, int my)
    {
        int index = this.isHovered(mx, my) ? (my - this.y + this.scroll) / ROW_H : -1;

        return index < this.actions.size() ? index : -1;
    }
}
