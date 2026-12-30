package elgatopro300.irlcal.animation;

import elgatopro300.irlcal.manager.LightEffectsProfile;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.manager.LightKind;
import elgatopro300.irlcal.math.LightOrientationMath;

import java.util.ArrayList;
import java.util.List;

/** The values of a light that have a track, by the name saved with it. */
public final class LightProperties
{
    public static final String TRANSFORM = "transform";
    public static final String ROTATION = "rotation";
    public static final String COLOR = "color";

    private LightProperties()
    {
    }

    /** How many numbers its value has. */
    public static int components(String property)
    {
        return switch (property)
        {
            case TRANSFORM, ROTATION, COLOR -> 3;
            default -> 1;
        };
    }

    /** Whether it is only on or off. */
    public static boolean isToggle(String property)
    {
        return property.equals("fogEnabled") || property.equals("shadowEnabled");
    }

    /** The tracks of a kind of light. The ones of the effects only show when the light has its own. */
    public static List<String> of(LightKind kind, LightEffectsProfile profile)
    {
        List<String> properties = new ArrayList<>(switch (kind)
        {
            case SPOT -> List.of(TRANSFORM, ROTATION, COLOR, "intensity", "angle", "soft", "distance", "fade");
            case AREA -> List.of(TRANSFORM, ROTATION, COLOR, "intensity", "distance");
            case POINT -> List.of(TRANSFORM, COLOR, "intensity", "radius", "fade");
        });

        properties.addAll(List.of("fogEnabled", "beamStrength", "vlDensity", "anisotropy", "shadowEnabled", "bulbSize", "flareStrength"));

        if (profile != null && profile.customVl)
        {
            properties.addAll(List.of("profVlIntensity", "profVlMaxDist", "profVlTipBoost", "profVlTipRadius"));
        }

        if (profile != null && profile.customOutline)
        {
            properties.addAll(List.of("profOutStrength", "profOutFresnel", "profOutBack", "profOutFront", "profOutGlow"));
        }

        return properties;
    }

    public static float[] read(LightInstance light, String property)
    {
        LightEffectsProfile profile = light.getProfile();

        return switch (property)
        {
            case TRANSFORM -> new float[] { (float) light.x, (float) light.y, (float) light.z };
            case ROTATION -> new float[] { light.rx, light.ry, light.rz };
            case COLOR -> new float[] { light.r, light.g, light.b };
            case "intensity" -> new float[] { light.intensity };
            case "radius" -> new float[] { light.radius };
            case "angle" -> new float[] { light.angle };
            case "soft" -> new float[] { light.soft };
            case "distance" -> new float[] { light.distance };
            case "fade" -> new float[] { light.fade };
            case "fogEnabled" -> new float[] { light.fogEnabled ? 1F : 0F };
            case "beamStrength" -> new float[] { light.beamStrength };
            case "vlDensity" -> new float[] { light.vlDensity };
            case "anisotropy" -> new float[] { light.anisotropy };
            case "shadowEnabled" -> new float[] { light.shadowEnabled ? 1F : 0F };
            case "bulbSize" -> new float[] { light.bulbSize };
            case "flareStrength" -> new float[] { light.flareStrength };
            case "profVlIntensity" -> new float[] { profile.vlIntensity };
            case "profVlMaxDist" -> new float[] { profile.vlMaxDist };
            case "profVlTipBoost" -> new float[] { profile.vlTipBoost };
            case "profVlTipRadius" -> new float[] { profile.vlTipRadius };
            case "profOutStrength" -> new float[] { profile.outlineStrength };
            case "profOutFresnel" -> new float[] { profile.outlineFresnel };
            case "profOutBack" -> new float[] { profile.outlineBack };
            case "profOutFront" -> new float[] { profile.outlineFrontStrength };
            case "profOutGlow" -> new float[] { profile.outlineGlowStrength };
            default -> new float[1];
        };
    }

    public static void write(LightInstance light, String property, float[] values)
    {
        float value = values[0];

        switch (property)
        {
            case TRANSFORM ->
            {
                light.x = value;
                light.y = values[1];
                light.z = values[2];
            }
            case ROTATION -> writeRotation(light, values);
            case COLOR ->
            {
                light.r = clamp01(value);
                light.g = clamp01(values[1]);
                light.b = clamp01(values[2]);
            }
            case "intensity" -> light.intensity = Math.max(0F, value);
            case "radius" -> light.radius = Math.max(0.1F, value);
            case "angle" -> light.angle = Math.max(1F, value);
            case "soft" -> light.soft = Math.max(0F, value);
            case "distance" -> light.distance = Math.max(0F, value);
            case "fade" -> light.fade = clamp01(value);
            case "fogEnabled" -> light.fogEnabled = value >= 0.5F;
            case "beamStrength" -> light.beamStrength = Math.max(0F, value);
            case "vlDensity" -> light.vlDensity = Math.max(0F, value);
            case "anisotropy" -> light.anisotropy = value;
            case "shadowEnabled" -> light.shadowEnabled = value >= 0.5F;
            case "bulbSize" -> light.bulbSize = Math.max(0F, value);
            case "flareStrength" -> light.flareStrength = Math.max(0F, value);
            default -> writeProfile(light.getProfile(), property, value);
        }
    }

    private static void writeRotation(LightInstance light, float[] angles)
    {
        if (!light.isDirectional())
        {
            return;
        }

        light.rx = angles[0];
        light.ry = angles[1];
        light.rz = angles[2];
        LightOrientationMath.applyEulerToSpotDirection(light);
    }

    private static void writeProfile(LightEffectsProfile profile, String property, float value)
    {
        if (property.startsWith("profVl"))
        {
            profile.customVl = true;
        }
        else if (property.startsWith("profOut"))
        {
            profile.customOutline = true;
        }

        switch (property)
        {
            case "profVlIntensity" -> profile.vlIntensity = Math.max(0F, value);
            case "profVlMaxDist" -> profile.vlMaxDist = Math.max(1F, value);
            case "profVlTipBoost" -> profile.vlTipBoost = Math.max(0F, value);
            case "profVlTipRadius" -> profile.vlTipRadius = Math.max(0.01F, value);
            case "profOutStrength" -> profile.outlineStrength = Math.max(0F, value);
            case "profOutFresnel" -> profile.outlineFresnel = Math.max(0.01F, value);
            case "profOutBack" -> profile.outlineBack = Math.max(0F, value);
            case "profOutFront" ->
            {
                profile.outlineFront = true;
                profile.outlineFrontStrength = Math.max(0F, value);
            }
            case "profOutGlow" ->
            {
                profile.outlineGlow = true;
                profile.outlineGlowStrength = Math.max(0F, value);
            }
            default ->
            {
            }
        }
    }

    private static float clamp01(float value)
    {
        return Math.max(0F, Math.min(1F, value));
    }
}
