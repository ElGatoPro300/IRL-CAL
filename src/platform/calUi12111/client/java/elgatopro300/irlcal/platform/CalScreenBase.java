package elgatopro300.irlcal.platform;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Screen lifecycle/input bridge for Minecraft 1.21.11.
 */
public abstract class CalScreenBase extends Screen
{
    protected CalScreenBase()
    {
        super(Component.empty());
    }

    protected void onScreenInit() {}
    protected void onScreenDisplayed() {}
    protected void onScreenRemoved() {}
    protected void onScreenCloseRequest() { super.onClose(); }
    protected final void closeNativeScreen() { super.onClose(); }
    protected void onScreenResize(int width, int height) {}
    protected void onScreenRender(Object ctx, int mouseX, int mouseY, float delta) {}
    protected void onScreenTick() {}
    protected boolean onScreenMouseClicked(double mouseX, double mouseY, int button) { return false; }
    protected boolean onScreenMouseReleased(double mouseX, double mouseY, int button) { return false; }
    protected boolean onScreenMouseDragged(double mouseX, double mouseY, int button, double dx, double dy) { return false; }
    protected void onScreenMouseMoved(double mouseX, double mouseY) {}
    protected boolean onScreenMouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) { return false; }
    protected boolean onScreenKeyPressed(int keyCode, int scanCode, int modifiers) { return false; }
    protected boolean onScreenKeyReleased(int keyCode, int scanCode, int modifiers) { return false; }
    protected boolean onScreenCharTyped(char chr, int modifiers) { return false; }

    @Override
    protected void init()
    {
        super.init();
        this.onScreenInit();
    }

    @Override
    public void added()
    {
        super.added();
        this.onScreenDisplayed();
    }

    @Override
    public void removed()
    {
        this.onScreenRemoved();
        super.removed();
    }

    @Override
    public void onClose()
    {
        this.onScreenCloseRequest();
    }

    @Override
    public void resize(int width, int height)
    {
        super.resize(width, height);
        this.onScreenResize(width, height);
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta)
    {
        super.render(context, mouseX, mouseY, delta);
        this.onScreenRender(context, mouseX, mouseY, delta);
    }

    @Override
    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta)
    {}

    @Override
    public void tick()
    {
        super.tick();
        this.onScreenTick();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled)
    {
        return this.onScreenMouseClicked(click.x(), click.y(), click.button()) || super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click)
    {
        return this.onScreenMouseReleased(click.x(), click.y(), click.button()) || super.mouseReleased(click);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY)
    {
        return this.onScreenMouseDragged(click.x(), click.y(), click.button(), deltaX, deltaY) || super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY)
    {
        this.onScreenMouseMoved(mouseX, mouseY);
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount)
    {
        return this.onScreenMouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)
            || super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyEvent input)
    {
        return this.onScreenKeyPressed(input.key(), input.scancode(), input.modifiers()) || super.keyPressed(input);
    }

    @Override
    public boolean keyReleased(KeyEvent input)
    {
        return this.onScreenKeyReleased(input.key(), input.scancode(), input.modifiers()) || super.keyReleased(input);
    }

    @Override
    public boolean charTyped(CharacterEvent input)
    {
        return this.onScreenCharTyped((char) input.codepoint(), input.modifiers()) || super.charTyped(input);
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }
}
