package elgatopro300.irlcal.core.light.shadow;

import elgatopro300.irlcal.bbs.platform.RenderApi;

import mchorse.bbs_mod.client.renderer.MorphRenderer;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

/** Native immediate backend; Core owns its buffers and pass matrices. */
public final class CasterPass implements AutoCloseable
{
    private final ImmediateOccluderBatch batch;
    private final boolean soft;

    /** @param soft whether the caster blocks only the share of light that its opacity takes */
    public CasterPass(OccluderBatch batch, boolean soft)
    {
        this.batch = (ImmediateOccluderBatch) batch;
        this.soft = soft;
    }

    public MatrixStack matrices()
    {
        return this.batch.matrices();
    }

    public VertexConsumerProvider.Immediate buffers()
    {
        return this.batch.immediate();
    }

    public void draw(Runnable render)
    {
        if (this.soft)
        {
            ShadowRenderer.drawSoftCaster(this.buffers(), render);
        }
        else
        {
            render.run();
        }
    }

    public void renderEntity(Entity entity, double x, double y, double z, float yaw, float delta, int light)
    {
        MatrixStack stack = this.matrices();
        boolean rendered = false;
        stack.push();
        try
        {
            stack.translate(x, y, z);
            if (entity instanceof AbstractClientPlayerEntity player)
            {
                rendered = MorphRenderer.renderPlayer(player, yaw, delta, stack, this.buffers(), light);
            }
            if (!rendered && entity instanceof LivingEntity living)
            {
                rendered = MorphRenderer.renderLivingEntity(living, yaw, delta, stack, this.buffers(), light, RenderApi.overlay(living, delta));
            }
        }
        finally
        {
            stack.pop();
        }
        if (!rendered)
        {
            RenderApi.renderEntity(entity, x, y, z, yaw, delta, stack, this.buffers(), light);
        }
    }

    @Override
    public void close()
    {}
}
