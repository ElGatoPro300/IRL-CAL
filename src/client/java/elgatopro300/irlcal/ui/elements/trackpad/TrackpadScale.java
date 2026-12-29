package elgatopro300.irlcal.ui.elements.trackpad;

import java.util.Locale;

/**
 * Limits, steps and number format of a trackpad: everything about its value that does not need a screen.
 */
public final class TrackpadScale
{
    /** Shift and Alt make a step this many times bigger or smaller, as in BBS CML. */
    public static final double MODIFIER = 5D;

    /** A wider range than this does not show how full it is. */
    private static final double MAX_FILL_RANGE = 1000D;

    private double min;
    private double max;
    private double normal;
    private double increment;
    private boolean whole;

    public TrackpadScale(double min, double max)
    {
        this.setLimits(min, max);
        this.setIncrement(0.05D);
    }

    /**
     * Text of a value with up to three decimals, without the zeros at its end.
     */
    public static String format(double value)
    {
        String text = String.format(Locale.ROOT, "%.3f", value);
        int end = text.length();

        while (text.charAt(end - 1) == '0')
        {
            end--;
        }

        if (text.charAt(end - 1) == '.')
        {
            end--;
        }

        text = text.substring(0, end);

        return text.equals("-0") ? "0" : text;
    }

    public void setLimits(double min, double max)
    {
        this.min = min;
        this.max = max;
    }

    /**
     * Sets the step of the arrows; a pixel of the drag is the fifth part of it.
     */
    public void setIncrement(double increment)
    {
        this.setSteps(increment / 5D, increment);
    }

    public void setSteps(double normal, double increment)
    {
        this.normal = normal;
        this.increment = increment;
    }

    /**
     * Only takes numbers without decimals, as a time in ticks.
     */
    public void setWhole(boolean whole)
    {
        this.whole = whole;
    }

    /**
     * Closest value the trackpad can have.
     */
    public double clamp(double value)
    {
        return this.limit(this.whole ? Math.rint(value) : value);
    }

    /**
     * Place of the drag {@code pixels} after {@code value}; it keeps the decimals that the value may not have.
     */
    public double drag(double value, double pixels, double factor)
    {
        return this.limit(value + pixels * this.normal * factor);
    }

    public double step(double value, double steps, double factor)
    {
        return this.clamp(value + steps * this.increment * factor);
    }

    /**
     * Closest multiple of the step of the arrows.
     */
    public double snap(double value)
    {
        return this.clamp(Math.rint(value / this.increment) * this.increment);
    }

    /**
     * Part of the range (0 to 1) below the value, or -1 when the range is too wide to show it.
     */
    public float fill(double value)
    {
        double range = this.max - this.min;

        return range <= 0D || range > MAX_FILL_RANGE ? -1F : (float) ((this.clamp(value) - this.min) / range);
    }

    private double limit(double value)
    {
        return Math.max(this.min, Math.min(this.max, value));
    }
}
