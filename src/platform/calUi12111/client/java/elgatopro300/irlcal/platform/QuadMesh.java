package elgatopro300.irlcal.platform;

import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;

import org.joml.Matrix3x2f;

/**
 * Quads of one color that go to the interface as a single element, such as the pieces of a curve: the interface
 * compares every element with the ones before it, so one for each piece would cost far more.
 */
abstract class QuadMesh implements SimpleGuiElementRenderState
{
    private final Matrix3x2f pose;
    private final float[] points;
    private final int color;
    private final ScreenRect clip;
    private final ScreenRect bounds;

    QuadMesh(Matrix3x2f pose, ScreenRect clip, float[] points, int color)
    {
        ScreenRect area = area(points).transformEachVertex(pose);

        this.pose = pose;
        this.points = points;
        this.color = color;
        this.clip = clip;
        this.bounds = clip == null ? area : clip.intersection(area);
    }

    private static ScreenRect area(float[] points)
    {
        float x1 = Float.POSITIVE_INFINITY;
        float y1 = Float.POSITIVE_INFINITY;
        float x2 = Float.NEGATIVE_INFINITY;
        float y2 = Float.NEGATIVE_INFINITY;

        for (int i = 0; i < points.length; i += 2)
        {
            x1 = Math.min(x1, points[i]);
            y1 = Math.min(y1, points[i + 1]);
            x2 = Math.max(x2, points[i]);
            y2 = Math.max(y2, points[i + 1]);
        }

        int x = (int) Math.floor(x1);
        int y = (int) Math.floor(y1);

        return new ScreenRect(x, y, (int) Math.ceil(x2) - x, (int) Math.ceil(y2) - y);
    }

    @Override
    public void setupVertices(VertexConsumer vertices)
    {
        for (int i = 0; i < this.points.length; i += 2)
        {
            vertices.vertex(this.pose, this.points[i], this.points[i + 1]).color(this.color);
        }
    }

    @Override
    public TextureSetup textureSetup()
    {
        return TextureSetup.empty();
    }

    @Override
    public ScreenRect scissorArea()
    {
        return this.clip;
    }

    @Override
    public ScreenRect bounds()
    {
        return this.bounds;
    }
}
