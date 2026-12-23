package elgatopro300.irlcal.client.mixin;

import elgatopro300.irlcal.platform.GuiElements;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiElementsMixin implements GuiElements
{
    @Shadow
    @Final
    private GuiGraphicsExtractor.ScissorStack scissorStack;

    @Shadow
    @Final
    private GuiRenderState guiRenderState;

    @Override
    public ScreenRectangle irlite$clipArea()
    {
        return this.scissorStack.peek();
    }

    @Override
    public void irlite$addElement(GuiElementRenderState element)
    {
        this.guiRenderState.addGuiElement(element);
    }
}
