package elgatopro300.irlcal.client.mixin;

import elgatopro300.irlcal.platform.GuiElements;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(DrawContext.class)
public abstract class GuiElementsMixin implements GuiElements
{
    @Shadow
    @Final
    private DrawContext.ScissorStack scissorStack;

    @Shadow
    @Final
    private GuiRenderState state;

    @Override
    public ScreenRect irlite$clipArea()
    {
        return this.scissorStack.peekLast();
    }

    @Override
    public void irlite$addElement(SimpleGuiElementRenderState element)
    {
        this.state.addSimpleElement(element);
    }
}
