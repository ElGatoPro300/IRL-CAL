package elgatopro300.irlcal.manager;

/**
 * Lens flare look of a CAL light. Pure domain value, serialized by name so the
 * order can change freely. The flare shader reads {@link #ordinal()}.
 */
public enum FlareStyle
{
    /** Hot core, six-point star and a hexagonal ghost train. */
    STAR,
    /** Long horizontal cyan streak of an anamorphic lens. */
    ANAMORPHIC,
    /** Wide bloom, fine rays and a chromatic halo ring. */
    SUN,
    /** Soft core and faint round ghosts only. */
    CLEAN;

    /**
     * Resolves a serialized style, falling back to {@link #STAR}.
     */
    public static FlareStyle fromSerialized(String name)
    {
        if (name != null)
        {
            for (FlareStyle style : values())
            {
                if (style.name().equalsIgnoreCase(name))
                {
                    return style;
                }
            }
        }

        return STAR;
    }

    /**
     * Returns the style {@code step} places away, wrapping around.
     */
    public FlareStyle cycle(int step)
    {
        FlareStyle[] all = values();
        int index = Math.floorMod(this.ordinal() + step, all.length);

        return all[index];
    }
}
