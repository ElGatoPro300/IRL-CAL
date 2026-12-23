package elgatopro300.irlcal.bbs.client.light;

import elgatopro300.irlcal.bbs.client.light.LightCollector.ScratchFrame;
import elgatopro300.irlcal.bbs.client.light.LightCollector.TraversalScratch;
import elgatopro300.irlcal.bbs.forms.LightForm;
import elgatopro300.irlcal.core.light.LightRegistry;

import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.FramebufferForm;
import mchorse.bbs_mod.forms.renderers.utils.MatrixCache;
import mchorse.bbs_mod.utils.StringUtils;

import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Lights on a bone of a model block that the game did not draw.
 *
 * <p>Such a light registers when it is drawn, as {@link LightFormTraversal} has no pose, so it would go out when its block
 * leaves the screen. For those that did not register in the previous frame the host solves the pose without drawing it. It
 * costs as much as posing the model, so a block that is drawn, or whose lights are not visible, never gets that far.</p>
 */
final class UndrawnBoneLights
{
    /** A light to register and its path in the matrices of the host. */
    private record Pending(Form form, String path)
    {}

    private UndrawnBoneLights()
    {}

    static void collect(Form root, IEntity entity, Matrix4f parent, double baseX, double baseY, double baseZ, float transition, TraversalScratch scratch)
    {
        if (!hasUndrawn(root, false))
        {
            return;
        }

        List<Form> applied = new ArrayList<>();
        List<Pending> pending = new ArrayList<>();
        int mark = scratch.mark();

        try
        {
            /* The draw applies the states of each form on the way down; here the whole tree is solved at once */
            applyStates(root, transition, applied);
            findVisible(root, "", false, pending);

            if (pending.isEmpty())
            {
                return;
            }

            MatrixCache matrices = FormUtilsClient.collectMatrices(root, entity, transition);
            ScratchFrame frame = scratch.push();

            for (Pending light : pending)
            {
                Matrix4f matrix = matrices.get(light.path()).matrix();

                if (matrix != null)
                {
                    LightSubmission.emit(light.form(), frame.local.set(parent).mul(matrix), baseX, baseY, baseZ, frame);
                }
            }
        }
        finally
        {
            for (int i = applied.size() - 1; i >= 0; i--)
            {
                applied.get(i).unapplyStates();
            }

            scratch.rewind(mark);
        }
    }

    /** The cheap question asked for every block: visibility waits for the states, which can change it. */
    private static boolean hasUndrawn(Form form, boolean onBone)
    {
        if (onBone && isUndrawn(form))
        {
            return true;
        }

        if (isClosed(form))
        {
            return false;
        }

        List<BodyPart> parts = form.parts.getAllTyped();

        for (int i = 0; i < parts.size(); i++)
        {
            BodyPart part = parts.get(i);

            if (part.getForm() != null && hasUndrawn(part.getForm(), onBone || !part.bone.get().isEmpty()))
            {
                return true;
            }
        }

        return false;
    }

    private static void applyStates(Form form, float transition, List<Form> applied)
    {
        applied.add(form);
        form.applyStates(transition);

        for (BodyPart part : form.parts.getAllTyped())
        {
            if (part.getForm() != null)
            {
                applyStates(part.getForm(), transition, applied);
            }
        }
    }

    private static void findVisible(Form form, String path, boolean onBone, List<Pending> pending)
    {
        if (!form.visible.get())
        {
            return;
        }

        if (onBone && isUndrawn(form))
        {
            pending.add(new Pending(form, path));
        }

        if (isClosed(form))
        {
            return;
        }

        List<BodyPart> parts = form.parts.getAllTyped();

        /* The host names a part by its index in the list, counting the parts without a form */
        for (int i = 0; i < parts.size(); i++)
        {
            BodyPart part = parts.get(i);

            if (part.getForm() != null)
            {
                findVisible(part.getForm(), StringUtils.combinePaths(path, String.valueOf(i)), onBone || !part.bone.get().isEmpty(), pending);
            }
        }
    }

    private static boolean isUndrawn(Form form)
    {
        return form instanceof LightForm && !LightRegistry.isRegistered(System.identityHashCode(form));
    }

    /** The content of a framebuffer form is drawn off screen, where lights do not register. */
    private static boolean isClosed(Form form)
    {
        return form instanceof FramebufferForm;
    }
}
