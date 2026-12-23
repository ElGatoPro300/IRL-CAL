package elgatopro300.irlcal.platform;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;

/** Adds elements of our own to the interface of the frame. The game's drawing context implements it through a mixin. */
public interface GuiElements
{
    /** The clip area in effect, or null without one. */
    ScreenRectangle irlite$clipArea();

    void irlite$addElement(GuiElementRenderState element);
}
