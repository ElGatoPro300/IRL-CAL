package elgatopro300.irlcal.platform;

import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;

/** Adds elements of our own to the interface of the frame. The game's drawing context implements it through a mixin. */
public interface GuiElements
{
    /** The clip area in effect, or null without one. */
    ScreenRect irlite$clipArea();

    void irlite$addElement(SimpleGuiElementRenderState element);
}
