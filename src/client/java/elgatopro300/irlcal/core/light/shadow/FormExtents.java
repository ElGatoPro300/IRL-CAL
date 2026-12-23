package elgatopro300.irlcal.core.light.shadow;

import elgatopro300.irlcal.bbs.forms.LightForm;
import elgatopro300.irlcal.bbs.mixin.client.bbs.StructureSizeAccess;

import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.cubic.ModelInstance;
import mchorse.bbs_mod.effects.color.render.ModelColorBounds;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.forms.forms.BodyPart;
import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.forms.forms.StructureForm;
import mchorse.bbs_mod.modifiers.color.mask.ColorBounds;
import mchorse.bbs_mod.utils.pose.Transform;

import net.minecraft.util.math.Box;

import java.util.List;

/**
 * Size of what a BBS form draws, in blocks, before the transforms of the form. The hitbox of a form is a
 * gameplay value (0.5 x 1.8 by default) that says nothing about its model, and a shadow cut to it blinks.
 *
 * @param halfX largest distance to the feet along X, to either side: a model may be drawn facing backwards
 * @param halfZ same along Z
 */
record FormExtents(float halfX, float halfZ, float minY, float maxY)
{
    private static final int MAX_PART_DEPTH = 4;
    private static final float MIN_HITBOX = 0.1F;

    static FormExtents of(Form form)
    {
        return of(form, 0);
    }

    /** These extents grown to hold a vanilla box that stands on the same feet. */
    FormExtents include(Box box)
    {
        float width = (float) Math.max(box.maxX - box.minX, box.maxZ - box.minZ) * 0.5F;

        return this.union(new FormExtents(width, width, 0F, (float) (box.maxY - box.minY)));
    }

    float centerY()
    {
        return (this.minY + this.maxY) * 0.5F;
    }

    float halfHeight()
    {
        return (this.maxY - this.minY) * 0.5F;
    }

    private static FormExtents of(Form form, int depth)
    {
        float width = Math.max(MIN_HITBOX, form.hitboxWidth.get()) * 0.5F;
        FormExtents extents = new FormExtents(width, width, 0F, Math.max(MIN_HITBOX, form.hitboxHeight.get()));

        try
        {
            extents = extents.union(geometry(form));
        }
        catch (RuntimeException | LinkageError unavailable)
        {
            /* The hitbox alone is still a usable size. */
        }

        float reach = depth < MAX_PART_DEPTH ? partsReach(form, depth) : 0F;

        /* A part hangs from any bone, so it can stick out of any side. */
        return new FormExtents(extents.halfX + reach, extents.halfZ + reach, extents.minY - reach, extents.maxY + reach);
    }

    /** What the form itself draws, without its body parts, or null when only its hitbox is known. */
    private static FormExtents geometry(Form form)
    {
        if (form instanceof ModelForm modelForm)
        {
            ModelInstance instance = BBSModClient.getModels().models.get(modelForm.model.get());

            if (instance == null || instance.model == null)
            {
                return null;
            }

            ColorBounds box = ModelColorBounds.of(instance.model);
            double halfX = Math.max(-box.minX(), box.maxX());
            double halfZ = Math.max(-box.minZ(), box.maxZ());

            return new FormExtents((float) halfX, (float) halfZ, (float) box.minY(), (float) box.maxY());
        }

        if (form instanceof StructureForm && FormUtilsClient.getRenderer(form) instanceof StructureSizeAccess structure)
        {
            /* A structure is drawn centered on its feet */
            ColorBounds box = structure.irlite$surfaceBounds();

            float width = (float) Math.max(box.maxX(), box.maxZ()) * 0.5F;

            return new FormExtents(width, width, 0F, (float) box.maxY());
        }

        return null;
    }

    private static float partsReach(Form form, int depth)
    {
        List<BodyPart> parts = form.parts.getAllTyped();
        float reach = 0F;

        for (int i = 0, n = parts == null ? 0 : parts.size(); i < n; i++)
        {
            BodyPart part = parts.get(i);
            Form child = part == null ? null : part.getForm();

            /* Lights cast no shadow of their own */
            if (child == null || child instanceof LightForm)
            {
                continue;
            }

            FormExtents extents = of(child, depth + 1);
            float height = Math.max(-extents.minY, extents.maxY);
            float radius = (float) Math.sqrt(extents.halfX * extents.halfX + extents.halfZ * extents.halfZ + height * height);

            reach = Math.max(reach, grow(part.transform.get(), grow(child.transform.get(), radius * modelScale(child))));
        }

        return reach;
    }

    /** Radius around the origin of a transform of a sphere that the transform moves and scales. */
    private static float grow(Transform transform, float radius)
    {
        if (transform == null)
        {
            return radius;
        }

        float scale = Math.max(Math.abs(transform.scale.x), Math.max(Math.abs(transform.scale.y), Math.abs(transform.scale.z)));

        return radius * scale + transform.translate.length();
    }

    private static float modelScale(Form form)
    {
        ModelInstance instance = form instanceof ModelForm modelForm ? BBSModClient.getModels().models.get(modelForm.model.get()) : null;

        return instance == null ? 1F : Math.max(Math.abs(instance.scale.x), Math.max(Math.abs(instance.scale.y), Math.abs(instance.scale.z)));
    }

    private FormExtents union(FormExtents other)
    {
        return other == null ? this : new FormExtents(
            Math.max(this.halfX, other.halfX), Math.max(this.halfZ, other.halfZ), Math.min(this.minY, other.minY), Math.max(this.maxY, other.maxY)
        );
    }
}
