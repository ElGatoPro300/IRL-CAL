package elgatopro300.irlcal.bbs.mixin.client.bbs;

import mchorse.bbs_mod.blocks.entities.ModelBlockEntity;
import mchorse.bbs_mod.blocks.entities.ModelProperties;
import mchorse.bbs_mod.client.renderer.ModelBlockEntityRenderer;
import mchorse.bbs_mod.utils.pose.Transform;

import net.minecraft.client.MinecraftClient;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The transform of a model block that looks at the camera, which CML only works out while it draws the block. */
@Mixin(value = ModelBlockEntityRenderer.class, remap = false)
public interface ModelBlockLookAccess
{
    /** Also turns the head of the entity of the block, which its form is posed with. */
    @Invoker("applyLookingAnimation")
    Transform irlite$applyLookingAnimation(MinecraftClient client, ModelBlockEntity block, ModelProperties properties, float tickDelta);
}
