package elgatopro300.irlcal.bbs.client.light;

import elgatopro300.irlcal.bbs.platform.RenderApi;
import elgatopro300.irlcal.light.LightFramePipeline;

import mchorse.bbs_mod.forms.renderers.FormRenderingContext;

import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;

import org.joml.Matrix4f;
import org.joml.Vector3d;

/**
 * Resolves a light form's absolute world position on the render path.
 *
 * <p>The view of the camera is either in the stack of the form or in the model view of
 * the game, depending on the Minecraft version and on who draws the form: on 1.21.1 a
 * film drawn under a shader pack has it in the stack, while a model block and an actor
 * have it in the model view. The product of both always has it exactly once, so the view
 * is taken out of the product. It is the captured view of the pass and not
 * {@code Camera.getRotation()}, as Iris also puts the roll and the bobbing in it.</p>
 *
 * <p>{@code context.world} cannot be used instead: it has no bone transforms, so a light
 * attached to a bone would stay at the origin of its model.</p>
 */
public final class IRLightPositionResolver
{
    private IRLightPositionResolver()
    {}

    public static Vector3d resolve(FormRenderingContext context)
    {
        return resolve(context, new Matrix4f());
    }

    /** Also fills a caller-owned camera-relative world matrix so a spotlight can
     *  transform its direction without rebuilding the same product. The matrix
     *  must not be the context stack's own position matrix. */
    public static Vector3d resolve(FormRenderingContext context, Matrix4f matrix)
    {
        Camera camera = RenderApi.camera();

        matrix.set(LightFramePipeline.worldView()).invert();
        matrix.mul(RenderApi.modelViewMatrix());
        matrix.mul(context.stack.peek().getPositionMatrix());

        Vec3d cam = RenderApi.cameraPosition(camera);

        return new Vector3d(cam.x + matrix.m30(), cam.y + matrix.m31(), cam.z + matrix.m32());
    }
}
