package elgatopro300.irlcal.client.mixin.gl;

import net.minecraft.client.MouseHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 26.4 removed the public raw cursor getters; the window-space position is still stored. */
@Mixin(MouseHandler.class)
public interface CalMouseHandlerAccess
{
    @Accessor("ypos")
    double cal$ypos();
}
