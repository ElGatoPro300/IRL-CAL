package elgatopro300.irlcal.core.light.shadow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

final class NativeShadowBlocks
{
    private NativeShadowBlocks()
    {
    }

    static boolean isCutout(BlockState state, BlockPos pos)
    {
        return ItemBlockRenderTypes.getChunkRenderType(state) == RenderType.cutout() || ItemBlockRenderTypes.getChunkRenderType(state) == RenderType.cutoutMipped();
    }

    static VoxelShape shape(BlockState state, BlockGetter world, BlockPos pos)
    {
        return state.getOcclusionShape(world, pos);
    }

    static boolean sameModel(BlockState left, BlockState right)
    {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(left) == Minecraft.getInstance().getBlockRenderer().getBlockModel(right);
    }
}
