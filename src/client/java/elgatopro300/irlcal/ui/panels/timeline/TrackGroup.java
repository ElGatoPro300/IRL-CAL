package elgatopro300.irlcal.ui.panels.timeline;

import elgatopro300.irlcal.graphics.Icon;
import elgatopro300.irlcal.graphics.Icons;
import elgatopro300.irlcal.ui.IKey;
import elgatopro300.irlcal.ui.UIKeys;

/** The tracks of a light that are folded together. */
public enum TrackGroup
{
    TRANSFORM(UIKeys.TIMELINE_GROUP_TRANSFORM, 0xFF42A5F5),
    LIGHT(UIKeys.TIMELINE_GROUP_LIGHT, 0xFFFFCA28),
    FOG(UIKeys.TAB_FOG, 0xFF8888FF),
    EFFECTS(UIKeys.TIMELINE_GROUP_EFFECTS, 0xFFEC407A);

    public final IKey label;
    public final int color;

    TrackGroup(IKey label, int color)
    {
        this.label = label;
        this.color = color;
    }

    public static TrackGroup of(String property)
    {
        return switch (property)
        {
            case "transform", "rotation" -> TRANSFORM;
            case "fogEnabled", "beamStrength", "vlDensity", "anisotropy", "shadowEnabled", "bulbSize" -> FOG;
            default -> property.startsWith("prof") || property.equals("flareStrength") ? EFFECTS : LIGHT;
        };
    }

    public Icon icon()
    {
        return switch (this)
        {
            case TRANSFORM -> Icons.ALL_DIRECTIONS;
            case LIGHT -> Icons.LIGHT;
            case FOG -> Icons.PARTICLE;
            case EFFECTS -> Icons.SUN;
        };
    }
}
