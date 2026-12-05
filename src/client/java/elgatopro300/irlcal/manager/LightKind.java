package elgatopro300.irlcal.manager;

/**
 * Emitter shape of a CAL light. Pure domain value: decides which manager bucket,
 * inspector sections, gizmo and GPU light type a {@link LightInstance} uses.
 */
public enum LightKind
{
    /** Omnidirectional bulb. */
    POINT,
    /** Cone emitter with an optional projected cookie. */
    SPOT,
    /** Rectangular emitter (window, panel); rendered as a spot from a virtual apex. */
    AREA;

    /**
     * Resolves a serialized kind, falling back to the legacy {@code isSpot} flag
     * written by saves that predate this enum.
     */
    public static LightKind fromSerialized(String name, boolean legacySpot)
    {
        if (name != null)
        {
            for (LightKind kind : values())
            {
                if (kind.name().equalsIgnoreCase(name))
                {
                    return kind;
                }
            }
        }

        return legacySpot ? SPOT : POINT;
    }
}
