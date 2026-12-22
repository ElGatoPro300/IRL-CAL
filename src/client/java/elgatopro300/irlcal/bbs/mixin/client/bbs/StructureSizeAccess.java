package elgatopro300.irlcal.bbs.mixin.client.bbs;

import mchorse.bbs_mod.forms.renderers.StructureFormRenderer;
import mchorse.bbs_mod.modifiers.color.mask.ColorBounds;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The size of a structure form, which CML only exposes publicly from 1.21.11 on. */
@Mixin(value = StructureFormRenderer.class, remap = false)
public interface StructureSizeAccess
{
    /** From the origin of the structure to its size; throws while the structure is not loaded. */
    @Invoker("surfaceBounds")
    ColorBounds irlite$surfaceBounds();
}
