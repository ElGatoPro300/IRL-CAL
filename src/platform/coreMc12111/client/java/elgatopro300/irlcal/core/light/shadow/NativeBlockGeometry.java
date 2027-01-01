package elgatopro300.irlcal.core.light.shadow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import it.unimi.dsi.fastutil.floats.FloatArrayList;

import java.util.List;

final class NativeBlockGeometry
{
    private static final float[] EMPTY_TRIS = new float[0];
    private static final Capture CUTOUT_CAPTURE = new Capture();

    private NativeBlockGeometry()
    {
    }

    static boolean available()
    {
        return Minecraft.getInstance().level != null;
    }

    static float[] triangles(BlockPos pos, RandomSource random, double x, double y, double z)
    {
        Minecraft mc = Minecraft.getInstance();
        BlockState state = mc.level.getBlockState(pos);
        if (state.isAir())
        {
            return EMPTY_TRIS;
        }
        return triangles(mc.level, mc.getBlockRenderer(), pos, state, random, x, y, z);
    }

    static float[] triangles(ClientLevel world, BlockRenderDispatcher brm,
                                                  BlockPos pos, BlockState state, RandomSource random, double originX, double originY, double originZ)
    {
        if (world == null || brm == null || state == null)
        {
            return EMPTY_TRIS;
        }
        try
        {
            BlockStateModel model = brm.getBlockModel(state);
            if (model == null)
            {
                return EMPTY_TRIS;
            }
            random.setSeed(state.getSeed(pos));
            List<BlockModelPart> parts = model.collectParts(random);
            if (parts == null || parts.isEmpty())
            {
                return EMPTY_TRIS;
            }

            PoseStack ms = new PoseStack();
            // Pre-translate to the anchor-relative block origin (world - A): the block
            // renderer only applies the block's model offset, never its world position.
            // (int pos) - (double anchor A) -> PoseStack.translate(double), narrowed
            // to float inside MC. Same list-instance cache lockstep as the opaque path.
            ms.translate(pos.getX() - originX, pos.getY() - originY, pos.getZ() - originZ);

            CUTOUT_CAPTURE.reset();
            brm.renderBatched(state, pos, world, ms, CUTOUT_CAPTURE, true, parts);
            return CUTOUT_CAPTURE.toTris();
        }
        catch (Throwable t)
        {
            return EMPTY_TRIS;
        }
    }

    private static final class Capture implements VertexConsumer
    {
        private final FloatArrayList verts = new FloatArrayList(2048);
        private float cx, cy, cz, cu, cv;
        private boolean pending;

        void reset()
        {
            verts.clear();
            pending = false;
        }

        private void commit()
        {
            if (pending)
            {
                verts.add(cx);
                verts.add(cy);
                verts.add(cz);
                verts.add(cu);
                verts.add(cv);
                pending = false;
            }
        }

        /** Flush the last pending vertex and triangulate to POSITION+UV (stride 5). */
        float[] toTris()
        {
            commit();
            int n = verts.size() / 5;       // committed vertices
            int quads = n / 4;              // 4 verts per quad
            if (quads == 0)
            {
                return EMPTY_TRIS;
            }
            float[] out = new float[quads * 6 * 5];
            float[] v = verts.elements();
            int w = 0;
            for (int q = 0; q < quads; q++)
            {
                int b = q * 4 * 5; // base float index of this quad's first vertex
                // triangle (0,1,2) then (0,2,3)
                w = put(out, w, v, b, 0);
                w = put(out, w, v, b, 1);
                w = put(out, w, v, b, 2);
                w = put(out, w, v, b, 0);
                w = put(out, w, v, b, 2);
                w = put(out, w, v, b, 3);
            }
            return out;
        }

        private static int put(float[] out, int w, float[] v, int quadBase, int corner)
        {
            int s = quadBase + corner * 5;
            out[w++] = v[s];
            out[w++] = v[s + 1];
            out[w++] = v[s + 2];
            out[w++] = v[s + 3];
            out[w++] = v[s + 4];
            return w;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z)
        {
            commit();
            cx = x; cy = y; cz = z; cu = 0F; cv = 0F;
            pending = true;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v)
        {
            cu = u; cv = v;
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha)
        {
            return this;
        }

        @Override
        public VertexConsumer setColor(int argb)
        {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v)
        {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v)
        {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z)
        {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width)
        {
            return this;
        }
    }
}
