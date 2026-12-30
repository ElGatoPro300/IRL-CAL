package elgatopro300.irlcal.graphics;

import java.util.Arrays;

/** Collects shapes of one color, to draw all of them at once. */
public final class QuadBuilder
{
    private static final int QUAD = 8;

    private float[] points = new float[QUAD * 16];
    private int size;

    /** The corners go around the shape, in any direction. */
    public void quad(float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4)
    {
        if (this.size + QUAD > this.points.length)
        {
            this.points = Arrays.copyOf(this.points, this.points.length * 2);
        }

        /* The game only draws the front of a shape, the one seen counterclockwise */
        boolean front = (x3 - x1) * (y4 - y2) - (x4 - x2) * (y3 - y1) <= 0F;

        this.point(x1, y1);
        this.point(front ? x2 : x4, front ? y2 : y4);
        this.point(x3, y3);
        this.point(front ? x4 : x2, front ? y4 : y2);
    }

    public void box(float x1, float y1, float x2, float y2)
    {
        this.quad(x1, y1, x1, y2, x2, y2, x2, y1);
    }

    public void triangle(float x1, float y1, float x2, float y2, float x3, float y3)
    {
        this.quad(x1, y1, x2, y2, x3, y3, x3, y3);
    }

    public void line(float x1, float y1, float x2, float y2, float thickness)
    {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float length = (float) Math.sqrt(dx * dx + dy * dy);

        if (length < 1E-4F)
        {
            return;
        }

        float half = thickness / 2F;
        float nx = -dy / length * half;
        float ny = dx / length * half;
        /* A bit longer, so the lines of a curve do not leave gaps between them */
        float ex = dx / length * half * 0.5F;
        float ey = dy / length * half * 0.5F;

        this.quad(
            x1 - ex + nx, y1 - ey + ny,
            x1 - ex - nx, y1 - ey - ny,
            x2 + ex - nx, y2 + ey - ny,
            x2 + ex + nx, y2 + ey + ny
        );
    }

    /** Draws what was collected and starts again. */
    public void flush(Batcher2D batcher, int color)
    {
        if (this.size > 0)
        {
            batcher.quads(Arrays.copyOf(this.points, this.size), color);
            this.size = 0;
        }
    }

    private void point(float x, float y)
    {
        this.points[this.size++] = x;
        this.points[this.size++] = y;
    }
}
