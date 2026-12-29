package elgatopro300.irlcal.manager;

import elgatopro300.irlcal.animation.LightAnimation;

/**
 * Serializable light snapshot DTO shared by world persistence, undo history, and clipboard copy/paste.
 */
public class LightInstanceDto
{
    public int id;
    public String name = "";
    /** Emitter kind name ({@link LightKind}); null in saves that predate it. */
    public String kind;
    /** Legacy flag kept so older CAL builds still read spot lights correctly. */
    public boolean isSpot;
    public double x;
    public double y;
    public double z;
    public float r;
    public float g;
    public float b;
    public float intensity;
    public float radius;
    public float dx;
    public float dy;
    public float dz;
    public float innerAngle;
    public float outerAngle;
    public float distance;
    public float fade;
    public boolean softCone;
    public boolean visible;
    public boolean fogEnabled;
    public float fogDispersion;
    public float fogDensity;
    public float fogAnisotropy;
    public float rx;
    public float ry;
    public float rz;
    public boolean shadowEnabled;
    public float shadowSoftness;
    public boolean entitiesOnly;
    public boolean blocksOnly;
    public String goboName = "None";
    public float goboRotation;
    public float cookieScale = 1F;
    public boolean cookieInvert;
    public float areaWidth = 2F;
    public float areaHeight = 1F;
    public float areaSpread = 3F;
    public float areaSoftness = 0.1F;
    public float areaRoll;
    public float flareStrength;
    /** Flare style name ({@link FlareStyle}); null in saves that predate flares. */
    public String flareStyle;
    public float flareScale = 1F;
    public LightAnimation animation;
    public LightEffectsProfile profile;

    public LightInstanceDto()
    {
    }

    /**
     * Resolves the emitter kind, honoring the legacy {@code isSpot} flag of older saves.
     */
    public LightKind resolveKind()
    {
        return LightKind.fromSerialized(this.kind, this.isSpot);
    }

    public LightInstanceDto(LightInstance light)
    {
        this.id = light.id;
        this.name = light.name == null ? "" : light.name;
        this.kind = light.kind.name();
        this.isSpot = light.isSpot();
        this.x = light.x;
        this.y = light.y;
        this.z = light.z;
        this.r = light.r;
        this.g = light.g;
        this.b = light.b;
        this.intensity = light.intensity;
        this.radius = light.radius;
        this.dx = light.dx;
        this.dy = light.dy;
        this.dz = light.dz;
        this.innerAngle = light.angle;
        this.outerAngle = light.soft;
        this.distance = light.distance;
        this.fade = light.fade;
        this.softCone = light.softCone;
        this.visible = light.visible;
        this.fogEnabled = light.fogEnabled;
        this.fogDispersion = light.beamStrength;
        this.fogDensity = light.vlDensity;
        this.fogAnisotropy = light.anisotropy;
        this.rx = light.rx;
        this.ry = light.ry;
        this.rz = light.rz;
        this.shadowEnabled = light.shadowEnabled;
        this.shadowSoftness = light.bulbSize;
        this.entitiesOnly = light.entitiesOnly;
        this.blocksOnly = light.blocksOnly;
        this.goboName = light.goboName == null ? "None" : light.goboName;
        this.goboRotation = light.goboRotation;
        this.cookieScale = light.cookieScale;
        this.cookieInvert = light.cookieInvert;
        this.areaWidth = light.areaWidth;
        this.areaHeight = light.areaHeight;
        this.areaSpread = light.areaSpread;
        this.areaSoftness = light.areaSoftness;
        this.areaRoll = light.areaRoll;
        this.flareStrength = light.flareStrength;
        this.flareStyle = light.flareStyle == null ? FlareStyle.STAR.name() : light.flareStyle.name();
        this.flareScale = light.flareScale;
        this.animation = light.animation;
        this.profile = light.getProfile().copy();
    }
}
