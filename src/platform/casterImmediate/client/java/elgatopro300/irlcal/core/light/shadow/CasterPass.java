package elgatopro300.irlcal.core.light.shadow;

import elgatopro300.irlcal.bbs.platform.RenderApi;

import mchorse.bbs_mod.client.renderer.MorphRenderer;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import com.mojang.blaze3d.vertex.PoseStack;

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

    public PoseStack matrices()
    {
        return this.batch.matrices();
    }

    public MultiBufferSource.BufferSource buffers()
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
        PoseStack stack = this.matrices();
        boolean rendered = false;
        stack.pushPose();
        try
        {
            stack.translate(x, y, z);
            if (entity instanceof AbstractClientPlayer player)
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
            stack.popPose();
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
