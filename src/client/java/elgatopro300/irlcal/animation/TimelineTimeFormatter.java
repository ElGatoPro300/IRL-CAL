package elgatopro300.irlcal.animation;

import java.util.Locale;

/**
 * Pure unit-conversion utilities for timeline ticks/seconds display.
 */
public final class TimelineTimeFormatter
{
    private TimelineTimeFormatter()
    {
    }

    /** As short as possible: whole ticks without decimals, seconds with one or two. */
    public static String formatMark(float ms, boolean ticksMode)
    {
        if (ticksMode)
        {
            float ticks = ms / 50F;

            return Math.abs(ticks - Math.round(ticks)) < 0.05F ? String.valueOf(Math.round(ticks)) : String.format(Locale.ROOT, "%.1f", ticks);
        }

        return String.format(Locale.ROOT, Math.abs(ms % 100F) < 0.5F ? "%.1fs" : "%.2fs", ms / 1000F);
    }

    public static float parseTimeToMs(float visualValue, boolean ticksMode)
    {
        return ticksMode ? visualValue * 50F : visualValue * 1000F;
    }

    public static float msToVisual(float ms, boolean ticksMode)
    {
        return ticksMode ? ms / 50F : ms / 1000F;
    }
}
