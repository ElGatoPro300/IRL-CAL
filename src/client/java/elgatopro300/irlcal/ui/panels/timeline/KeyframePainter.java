package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.animation.KeyframeShape;
import elgatopro300.irlcal.graphics.Batcher2D;
import elgatopro300.irlcal.graphics.QuadBuilder;

import java.util.LinkedHashMap;
import java.util.Map;

/** Draws keyframes: an outer shape of the color of the track, and an inner one that tells whether it is selected. */
public final class KeyframePainter
{
    private static final int OUTER = 3;
    private static final int INNER = 2;
    private static final int CIRCLE_SIDES = 12;

    private final Map<Integer, QuadBuilder> outer = new LinkedHashMap<>();
    private final Map<Integer, QuadBuilder> inner = new LinkedHashMap<>();

    public void add(KeyframeShape shape, float x, float y, int outerColor, int innerColor, boolean large)
    {
        append(builder(this.outer, outerColor), shape, x, y, large ? OUTER + 1 : OUTER);
        append(builder(this.inner, innerColor), shape, x, y, INNER);
    }

    public void flush(Batcher2D batcher)
    {
        this.outer.forEach((color, quads) -> quads.flush(batcher, color));
        this.inner.forEach((color, quads) -> quads.flush(batcher, color));
    }

    private static QuadBuilder builder(Map<Integer, QuadBuilder> builders, int color)
    {
        return builders.computeIfAbsent(color, (key) -> new QuadBuilder());
    }

    private static void append(QuadBuilder quads, KeyframeShape shape, float x, float y, float r)
    {
        switch (shape)
        {
            case SQUARE -> quads.box(x - r, y - r, x + r, y + r);
            case CIRCLE -> circle(quads, x, y, r * 1.25F);
            case TRIANGLE -> quads.triangle(x, y - r * 1.4F, x - r * 1.4F, y + r, x + r * 1.4F, y + r);
            case DIAMOND -> quads.quad(x, y - r * 1.5F, x - r * 1.5F, y, x, y + r * 1.5F, x + r * 1.5F, y);
            case TRI_STAR -> star(quads, x, y, r, 3);
            case FOUR_STAR -> star(quads, x, y, r, 4);
            case FIVE_STAR -> star(quads, x, y, r, 5);
            case SIX_STAR -> star(quads, x, y, r, 6);
        }
    }

    private static void circle(QuadBuilder quads, float x, float y, float r)
    {
        for (int i = 0; i < CIRCLE_SIDES; i++)
        {
            double a = Math.PI * 2D * i / CIRCLE_SIDES;
            double b = Math.PI * 2D * (i + 1) / CIRCLE_SIDES;

            quads.triangle(x, y, x + r * (float) Math.cos(a), y + r * (float) Math.sin(a), x + r * (float) Math.cos(b), y + r * (float) Math.sin(b));
        }
    }

    /** Branches that get thinner from the center, the first one up. */
    private static void star(QuadBuilder quads, float x, float y, float r, int branches)
    {
        float length = r * 2F;
        float base = length * (branches > 4 ? 0.3F : 0.4F);
        float tip = length * 0.12F;

        for (int i = 0; i < branches; i++)
        {
            double angle = Math.PI * 2D * i / branches - Math.PI / 2D;
            float dx = (float) Math.cos(angle);
            float dy = (float) Math.sin(angle);

            quads.quad(
                x - dy * base, y + dx * base,
                x + dy * base, y - dx * base,
                x + dx * length + dy * tip, y + dy * length - dx * tip,
                x + dx * length - dy * tip, y + dy * length + dx * tip
            );
        }
    }
}
