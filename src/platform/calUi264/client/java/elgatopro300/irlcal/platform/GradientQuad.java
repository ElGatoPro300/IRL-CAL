package elgatopro300.irlcal.platform;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;

import org.joml.Matrix3x2f;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * A rectangle with a color in each corner, which the game cannot draw by itself. The interface compares every
 * element with the ones before it, so splitting the gradient into strips costs far more than drawing it.
 */
abstract class GradientQuad implements GuiElementRenderState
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
    private final ScreenRectangle clip;
    private final ScreenRectangle bounds;

    GradientQuad(Matrix3x2f pose, ScreenRectangle clip, int x1, int y1, int x2, int y2, int topLeft, int topRight, int bottomLeft, int bottomRight)
    {
        ScreenRectangle area = new ScreenRectangle(x1, y1, x2 - x1, y2 - y1).transformMaxBounds(pose);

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
    public void buildVertices(VertexConsumer vertices)
    {
        vertices.addVertexWith2DPose(this.pose, this.x1, this.y1).setColor(this.topLeft);
        vertices.addVertexWith2DPose(this.pose, this.x1, this.y2).setColor(this.bottomLeft);
        vertices.addVertexWith2DPose(this.pose, this.x2, this.y2).setColor(this.bottomRight);
        vertices.addVertexWith2DPose(this.pose, this.x2, this.y1).setColor(this.topRight);
    }

    @Override
    public TextureSetup textureSetup()
    {
        return TextureSetup.noTexture();
    }

    @Override
    public ScreenRectangle scissorArea()
    {
        return this.clip;
    }

    @Override
    public ScreenRectangle bounds()
    {
        return this.bounds;
    }
}
