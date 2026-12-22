package elgatopro300.irlcal.core.light.shadow;

import elgatopro300.irlcal.bbs.client.adapter.cml.CmlFilmAccess;
import elgatopro300.irlcal.bbs.client.light.BbsModelSilhouette;
import elgatopro300.irlcal.bbs.client.light.LightCollector;
import elgatopro300.irlcal.bbs.client.light.ModelBlockPlacement;
import elgatopro300.irlcal.bbs.client.light.ModelBlockScan;
import elgatopro300.irlcal.bbs.forms.LightForm;

import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.blocks.entities.ModelBlockEntity;
import mchorse.bbs_mod.blocks.entities.ModelProperties;
import mchorse.bbs_mod.film.BaseFilmController;
import mchorse.bbs_mod.film.Films;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.morphing.Morph;
import mchorse.bbs_mod.selectors.ISelectorOwnerProvider;
import mchorse.bbs_mod.selectors.SelectorOwner;
import mchorse.bbs_mod.ui.film.controller.FilmEditorController;
import mchorse.bbs_mod.utils.pose.Transform;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import io.netty.util.collection.IntObjectMap;

import java.util.List;

/** Enumerates entity, model-block and replay candidates in the original stable order. */
final class CasterCollector
{
    private static final double COLLECT_DIST_SQ = LightCollector.MAX_DIST * LightCollector.MAX_DIST;
    private final CasterBounds bounds = new CasterBounds();
    private int lastModelBlocks = -1;

    public void collect(ClientWorld world, Vec3d camPos, float tickDelta, OccluderSink sink)
    {
        double camX = camPos.x, camY = camPos.y, camZ = camPos.z;

        // --- Arm 1: world entities (vanilla / BBS-morph render path) ---
        for (Entity entity : world.getEntities())
        {
            if (!(entity instanceof LivingEntity) && !(entity instanceof ItemEntity))
            {
                continue;
            }

            double ex = MathHelper.lerp(tickDelta, entity.lastRenderX, entity.getX());
            double ey = MathHelper.lerp(tickDelta, entity.lastRenderY, entity.getY());
            double ez = MathHelper.lerp(tickDelta, entity.lastRenderZ, entity.getZ());
            double dx = ex - camX, dy = ey - camY, dz = ez - camZ;
            if (dx * dx + dy * dy + dz * dz > COLLECT_DIST_SQ)
            {
                continue;
            }

            /* Entities are always dynamic -> isStatic false, staticHash 0 (INVARIANT 2). A morphed
             * player or actor draws its BBS form, whose size and transforms the vanilla box ignores. */
            Form morphForm = entityMorphForm(entity);
            Box box = entity.getBoundingBox();

            if (morphForm == null)
            {
                sink.emitFromBox(entity, CasterType.ENTITY, false, ex, ey, ez, box, 1F, 0L);
            }
            else
            {
                this.bounds.emitStanding(sink, entity, CasterType.ENTITY, morphForm, FormExtents.of(morphForm).include(box), ex, ey, ez);
            }
        }

        // --- Arm 2: BBS model blocks (BlockEntity, not in world.getEntities()) ---
        collectModelBlocks(world, camX, camY, camZ, tickDelta, sink);

        // --- Arm 3: BBS film replays (non-actor stubs; actors come via Arm 1) ---
        collectFilmReplays(camX, camY, camZ, tickDelta, sink);
    }

    private void collectModelBlocks(ClientWorld world, double camX, double camY, double camZ, float tickDelta, OccluderSink sink)
    {
        // INVARIANT 4 scoping: all BBS reflection/accessor try/catch stays INSIDE
        // this collect arm (the shared scan swallows its own failures). A throwing
        // collect for one caster degrades to "absent", never aborts the bake.
        // The ticker walk is shared with the light scan: one pass per frame.
        List<ModelBlockEntity> blocks = ModelBlockScan.get(world, camX, camY, camZ);

        int collected = 0;
        for (int idx = 0, n = blocks.size(); idx < n; idx++)
        {
            ModelBlockEntity mbe = blocks.get(idx);

            ModelProperties props;
            try { props = mbe.getProperties(); }
            catch (Throwable t) { continue; }
            if (props == null || !props.isEnabled())
            {
                continue;
            }
            Form form = props.getForm();
            if (!hasShadowGeometry(form))
            {
                continue;
            }
            Transform t = ModelBlockPlacement.of(mbe, tickDelta);
            this.bounds.emitModelBlock(sink, mbe, form, t);
            collected++;
        }
        if (BbsModelSilhouette.DEBUG && collected != this.lastModelBlocks)
        {
            // -Dirlite.debugCasterRevisions: a caster that stops being collected
            // is invisible to the per-caster UNKNOWN trace, so report set changes.
            System.out.println("[irlite] caster-collect: model blocks " + collected + " (was " + this.lastModelBlocks + ")");
            lastModelBlocks = collected;
        }
    }

    private void collectFilmReplays(double camX, double camY, double camZ, float tickDelta, OccluderSink sink)
    {
        // INVARIANT 4 scoping: all BBS reflection/accessor try/catch stays INSIDE.
        Films films;
        try { films = BBSModClient.getFilms(); }
        catch (Throwable t) { return; }
        if (films == null)
        {
            return;
        }

        List<BaseFilmController> ctrls;
        try { ctrls = films.getControllers(); }
        catch (Throwable t) { ctrls = null; }

        FilmEditorController editor = CmlFilmAccess.activeEditor(false);
        int worldN = ctrls == null ? 0 : ctrls.size();
        int total = worldN + (editor != null ? 1 : 0);

        for (int ci = 0; ci < total; ci++)
        {
            BaseFilmController ctrl = ci < worldN ? ctrls.get(ci) : editor;
            if (ctrl == null || ctrl.film == null || ctrl.film.replays == null)
            {
                continue;
            }

            List<Replay> replays;
            try { replays = ctrl.film.replays.getList(); }
            catch (Throwable t) { continue; }
            if (replays == null || replays.isEmpty())
            {
                continue;
            }

            // BBS 2.6 keys the film's entities by the replay's stable id, not its list index.
            IntObjectMap<IEntity> entities = ctrl.getEntities();
            for (int rid = 0; rid < replays.size(); rid++)
            {
                Replay replay = replays.get(rid);
                if (replay == null || replay.actor.get())
                {
                    // Skip actor replays — real actors come via the entity arm.
                    continue;
                }
                IEntity ent = entities.get(rid);
                if (ent == null)
                {
                    continue;
                }
                Form form = ent.getForm();
                if (!hasShadowGeometry(form))
                {
                    continue;
                }

                double wx = MathHelper.lerp(tickDelta, ent.getPrevX(), ent.getX());
                double wy = MathHelper.lerp(tickDelta, ent.getPrevY(), ent.getY());
                double wz = MathHelper.lerp(tickDelta, ent.getPrevZ(), ent.getZ());

                double dx = wx - camX, dy = wy - camY, dz = wz - camZ;
                if (dx * dx + dy * dy + dz * dz > COLLECT_DIST_SQ)
                {
                    continue;
                }

                /* Replays are always dynamic -> isStatic false, staticHash 0 (INVARIANT 2). */
                this.bounds.emitStanding(sink, ent, CasterType.REPLAY, form, FormExtents.of(form), wx, wy, wz);
            }
        }
    }

    private boolean hasShadowGeometry(Form form)
    {
        if (form == null)
        {
            return false;
        }
        if (!(form instanceof LightForm))
        {
            return true;
        }

        List<BodyPart> parts = form.parts.getAllTyped();
        if (parts == null)
        {
            return false;
        }
        for (int i = 0, n = parts.size(); i < n; i++)
        {
            BodyPart part = parts.get(i);
            if (part != null && hasShadowGeometry(part.getForm()))
            {
                return true;
            }
        }
        return false;
    }

    private Form entityMorphForm(Entity entity)
    {
        try
        {
            if (entity instanceof AbstractClientPlayerEntity player)
            {
                Morph morph = Morph.getMorph(player);
                return morph == null ? null : morph.getForm();
            }
            if (entity instanceof ISelectorOwnerProvider provider)
            {
                SelectorOwner owner = provider.getOwner();
                return owner == null ? null : owner.getForm();
            }
            return null;
        }
        catch (Throwable t)
        {
            return null;
        }
    }
}
