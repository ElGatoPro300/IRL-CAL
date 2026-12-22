package elgatopro300.irlcal.bbs.client.light;

import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.effects.color.render.ColorModifierPlans;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.settings.values.core.ValueColor;
import mchorse.bbs_mod.settings.values.core.ValueLink;
import mchorse.bbs_mod.settings.values.core.ValuePose;
import mchorse.bbs_mod.utils.pose.Pose;
import mchorse.bbs_mod.utils.pose.PoseTransform;

import java.util.List;

/**
 * Whether a form may let light through. A wrong yes only costs speed, because the opacity of every pixel is
 * read from what the form draws; a wrong no gives it the solid shadow of an opaque form.
 */
public final class FormOpacity
{
    private static final float OPAQUE = 0.999F;
    private static final int MAX_PART_DEPTH = 4;

    private FormOpacity()
    {}

    public static boolean isTranslucent(Form form)
    {
        try
        {
            return form != null && isTranslucent(form, 0);
        }
        catch (RuntimeException | LinkageError unavailable)
        {
            return false;
        }
    }

    private static boolean isTranslucent(Form form, int depth)
    {
        if (form.get("color") instanceof ValueColor color && color.get().a < OPAQUE)
        {
            return true;
        }

        if (!ColorModifierPlans.planOf(form).isEmpty())
        {
            return true;
        }

        if (form.get("texture") instanceof ValueLink texture && TextureOpacity.isTranslucent(texture.get()))
        {
            return true;
        }

        if (form instanceof ModelForm model && isTranslucentModel(model))
        {
            return true;
        }

        List<BodyPart> parts = form.parts.getAllTyped();

        for (int i = 0, n = parts == null || depth >= MAX_PART_DEPTH ? 0 : parts.size(); i < n; i++)
        {
            Form child = parts.get(i).getForm();

            if (child != null && isTranslucent(child, depth + 1))
            {
                return true;
            }
        }

        return false;
    }

    private static boolean isTranslucentModel(ModelForm form)
    {
        ModelInstance instance = BBSModClient.getModels().models.get(form.model.get());
        Link own = form.texture.get();

        if (own == null && instance != null && TextureOpacity.isTranslucent(instance.texture))
        {
            return true;
        }

        if (isTranslucent(form.pose.get()) || isTranslucent(form.poseOverlay.get()))
        {
            return true;
        }

        for (ValuePose overlay : form.additionalOverlays)
        {
            if (isTranslucent(overlay.get()))
            {
                return true;
            }
        }

        return false;
    }

    private static boolean isTranslucent(Pose pose)
    {
        if (pose == null)
        {
            return false;
        }

        for (PoseTransform bone : pose.transforms.values())
        {
            if (bone.color.a < OPAQUE || TextureOpacity.isTranslucent(bone.texture))
            {
                return true;
            }
        }

        return false;
    }
}
