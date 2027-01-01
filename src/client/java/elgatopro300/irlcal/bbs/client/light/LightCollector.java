package elgatopro300.irlcal.bbs.client.light;

import elgatopro300.irlcal.bbs.client.adapter.cml.CmlFilmAccess;

import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.renderers.FormRenderType;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.ui.film.controller.FilmEditorController;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

/** Shared collection coordinator; scene sources do not own traversal or GPU policy. */
public final class LightCollector
{
    public static final double MAX_DIST = 256D;
    public static final boolean VL_BILATERAL = !Boolean.getBoolean("irlite.vlNoBilateral");
    private static final ThreadLocal<TraversalScratch> SCRATCH = ThreadLocal.withInitial(TraversalScratch::new);

    static final class TraversalScratch
    {
        private final List<ScratchFrame> frames = new ArrayList<>();
        private int depth;

        int mark() { return depth; }
        ScratchFrame push()
        {
            if (depth == frames.size()) frames.add(new ScratchFrame());
            return frames.get(depth++);
        }
        void rewind(int mark) { depth = mark; }
    }

    static final class ScratchFrame
    {
        final Matrix4f local = new Matrix4f();
        final Matrix4f transform = new Matrix4f();
        final Matrix4f child = new Matrix4f();
        final Vector4f origin = new Vector4f();
        final Vector4f forward = new Vector4f();
    }

    private LightCollector()
    {}

    public static boolean isHandledByScanner(FormRenderingContext context)
    {
        if (context == null)
        {
            return false;
        }
        if (context.type == FormRenderType.MODEL_BLOCK)
        {
            return true;
        }
        if (context.type == FormRenderType.ENTITY)
        {
            IEntity entity = context.entity;
            if (entity == null)
            {
                return false;
            }
            FilmEditorController editor = CmlFilmAccess.activeEditor(true);
            if (editor == null)
            {
                return false;
            }
            try
            {
                for (IEntity rosterEntity : editor.getEntities().values())
                {
                    if (rosterEntity == entity)
                    {
                        return true;
                    }
                }
            }
            catch (Throwable t)
            {
                return false;
            }
        }
        return false;
    }

    /**
     * Whether the form hangs from a bone, by its own body part or by the one of a form it is inside of. The scanner has no
     * pose, so its walk stops at such a part and everything below it is left to the render path.
     */
    public static boolean hangsFromBone(Form form)
    {
        for (Form current = form; current != null; current = current.getParentForm())
        {
            if (current.getParent() instanceof BodyPart part && !part.bone.get().isEmpty())
            {
                return true;
            }
        }

        return false;
    }

    public static FilmEditorController getActiveEditorController()
    {
        return CmlFilmAccess.activeEditor(true);
    }

    public static void collect(ClientLevel world, Vec3 camera, float tickDelta)
    {
        if (world == null || camera == null)
        {
            return;
        }

        TraversalScratch scratch = SCRATCH.get();
        ModelBlockLightSource.collect(world, camera, tickDelta, scratch);
        FilmReplayLightSource.collect(camera, tickDelta, scratch);
    }
}
