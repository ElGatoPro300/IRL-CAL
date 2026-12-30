package elgatopro300.irlcal.ui.elements.popup;

import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.manager.UndoManager;
import elgatopro300.irlcal.ui.IKey;
import elgatopro300.irlcal.ui.UIContext;
import elgatopro300.irlcal.ui.UITheme;
import elgatopro300.irlcal.ui.elements.UIColorPicker;

import java.util.function.IntConsumer;

/** Picks a color, or goes back to having none. */
public class UIColorPopup extends UIPopup
{
    private static final int WIDTH = 140;
    private static final int PICKER_H = 90;
    private static final int PADDING = 6;
    private static final int BUTTON_H = 16;

    private final UIColorPicker picker;
    private final IKey resetLabel;
    private final Runnable reset;

    public UIColorPopup(int color, IntConsumer change, IKey resetLabel, Runnable reset, int px, int py, int screenW, int screenH)
    {
        this.picker = new UIColorPicker(channel(color, 16), channel(color, 8), channel(color, 0), () -> change.accept(this.getColor()));
        this.resetLabel = resetLabel;
        this.reset = reset;
        this.place(px, py, WIDTH, PICKER_H + BUTTON_H + PADDING * 3, screenW, screenH);
        this.picker.resize(this.x + PADDING, this.y + PADDING, WIDTH - PADDING * 2, PICKER_H);
    }

    private static float channel(int color, int shift)
    {
        return (color >> shift & 0xFF) / 255F;
    }

    private int getColor()
    {
        return Math.round(this.picker.getR() * 255F) << 16 | Math.round(this.picker.getG() * 255F) << 8 | Math.round(this.picker.getB() * 255F);
    }

    @Override
    protected void renderContent(UIContext ctx)
    {
        int top = this.y + PICKER_H + PADDING * 2;
        boolean hover = this.isOverReset(ctx.mouseX, ctx.mouseY);

        this.picker.render(ctx);
        UITheme.drawSurfaceButton(ctx, this.x + PADDING, top, WIDTH - PADDING * 2, BUTTON_H, UITheme.ACCENT_PRIMARY, false, hover);
        ctx.batcher.icon(Icons.REFRESH, this.x + PADDING + 2, top, UITheme.TEXT_SECONDARY);
        ctx.batcher.text(UITheme.trimToWidth(this.resetLabel.get(), WIDTH - PADDING * 2 - 24), this.x + PADDING + 20, top + 4, UITheme.TEXT_PRIMARY);
    }

    @Override
    protected void clickContent(int mx, int my, int btn)
    {
        if (this.isOverReset(mx, my))
        {
            UndoManager.pushState();
            this.reset.run();
            this.close();
        }
        else
        {
            this.picker.mouseClicked(mx, my, btn);
        }
    }

    @Override
    public boolean mouseReleased(int mx, int my, int btn)
    {
        return this.picker.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy)
    {
        return this.picker.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int action)
    {
        return this.picker.keyPressed(key, scan, action);
    }

    @Override
    public boolean charTyped(char chr, int modifiers)
    {
        return this.picker.charTyped(chr, modifiers);
    }

    @Override
    public boolean isTyping()
    {
        return this.picker.isTyping();
    }

    private boolean isOverReset(int mx, int my)
    {
        int top = this.y + PICKER_H + PADDING * 2;

        return mx >= this.x + PADDING && mx < this.x + WIDTH - PADDING && my >= top && my < top + BUTTON_H;
    }
}
