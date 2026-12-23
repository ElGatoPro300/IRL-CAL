package elgatopro300.irlcal.platform;

import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;

import org.joml.Matrix3x2f;

/**
 * A rectangle with a color in each corner, which the game cannot draw by itself. The interface compares every
 * element with the ones before it, so splitting the gradient into strips costs far more than drawing it.
 */
abstract class GradientQuad implements SimpleGuiElementRenderState
{
    private final Matrix3x2f pose;
    private final int x1;
    private final int y1;
    private final int x2;
    private final int y2;
    private final int topLeft;
    private final int topRight;
    private final int bottomLeft;
    private final int bottomRight;
    private final ScreenRect clip;
    private final ScreenRect bounds;

    GradientQuad(Matrix3x2f pose, ScreenRect clip, int x1, int y1, int x2, int y2, int topLeft, int topRight, int bottomLeft, int bottomRight)
    {
        ScreenRect area = new ScreenRect(x1, y1, x2 - x1, y2 - y1).transformEachVertex(pose);

        this.pose = pose;
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
        this.topLeft = topLeft;
        this.topRight = topRight;
        this.bottomLeft = bottomLeft;
        this.bottomRight = bottomRight;
        this.clip = clip;
        this.bounds = clip == null ? area : clip.intersection(area);
    }

    @Override
    public void setupVertices(VertexConsumer vertices)
    {
        vertices.vertex(this.pose, this.x1, this.y1).color(this.topLeft);
        vertices.vertex(this.pose, this.x1, this.y2).color(this.bottomLeft);
        vertices.vertex(this.pose, this.x2, this.y2).color(this.bottomRight);
        vertices.vertex(this.pose, this.x2, this.y1).color(this.topRight);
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
