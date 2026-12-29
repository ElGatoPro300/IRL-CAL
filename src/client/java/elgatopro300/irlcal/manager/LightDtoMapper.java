package elgatopro300.irlcal.manager;

import elgatopro300.irlcal.animation.LightAnimation;

import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Pure Java mapper between runtime {@link LightInstance} objects and {@link LightInstanceDto} snapshots.
 */
public final class LightDtoMapper
{
    private static final Gson GSON = new Gson();

    private LightDtoMapper()
    {
    }

    /**
     * Collects persistent point and spot lights into DTO snapshots.
     */
    public static List<LightInstanceDto> collectPersistentDtos(LightManager manager)
    {
        List<LightInstanceDto> list = new ArrayList<>();

        appendPersistent(manager.getPointLights(), list);
        appendPersistent(manager.getSpotLights(), list);
        appendPersistent(manager.getLights(LightKind.AREA), list);

        return list;
    }

    /**
     * Duplicates a copied DTO with a new ID, position, and name, deep-cloning any animation.
     */
    public static LightInstance duplicateIntoManager(
        LightManager manager,
        LightInstanceDto template,
        int newId,
        double x,
        double y,
        double z,
        String newName
    )
    {
        String json = GSON.toJson(template);
        LightInstanceDto copy = GSON.fromJson(json, LightInstanceDto.class);

        copy.id = newId;
        copy.x = x;
        copy.y = y;
        copy.z = z;
        copy.name = newName;

        if (template.animation != null)
        {
            copy.animation = GSON.fromJson(GSON.toJson(template.animation), LightAnimation.class);
        }

        return applyToManager(manager, copy, false);
    }

    /**
     * Restores a DTO into the given {@link LightManager}, unifying common point/spot/area attributes.
     */
    public static LightInstance applyToManager(
        LightManager manager,
        LightInstanceDto dto,
        boolean applyZeroDefaults
    )
    {
        LightKind kind = dto.resolveKind();
        LightInstance light;

        if (kind == LightKind.POINT)
        {
            light = manager.updatePoint(
                dto.id,
                dto.x,
                dto.y,
                dto.z,
                dto.r,
                dto.g,
                dto.b,
                dto.intensity,
                dto.radius
            );
        }
        else
        {
            light = kind == LightKind.AREA ? applyArea(manager, dto) : applySpot(manager, dto);
            light.goboName = dto.goboName == null ? "None" : dto.goboName;
            light.goboRotation = dto.goboRotation;
            light.cookieScale = dto.cookieScale == 0F ? 1F : dto.cookieScale;
            light.cookieInvert = dto.cookieInvert;

            if (!applyZeroDefaults || dto.rx != 0F || dto.ry != 0F || dto.rz != 0F)
            {
                light.rx = dto.rx;
                light.ry = dto.ry;
                light.rz = dto.rz;
            }
        }

        light.fade = Math.max(0F, Math.min(1F, dto.fade));
        light.softCone = dto.softCone;
        light.persistent = true;
        light.visible = dto.visible;
        light.fogEnabled = dto.fogEnabled;
        light.name = dto.name == null ? "" : dto.name;

        if (applyZeroDefaults)
        {
            light.beamStrength = dto.fogDispersion == 0F ? 1F : dto.fogDispersion;
            light.vlDensity = dto.fogDensity == 0F ? 0.05F : dto.fogDensity;
            light.anisotropy = dto.fogAnisotropy == 0F ? 0.4F : dto.fogAnisotropy;
        }
        else
        {
            light.beamStrength = dto.fogDispersion;
            light.vlDensity = dto.fogDensity;
            light.anisotropy = dto.fogAnisotropy;
        }

        light.shadowEnabled = dto.shadowEnabled;
        light.bulbSize = dto.shadowSoftness;
        light.entitiesOnly = dto.entitiesOnly;
        light.blocksOnly = dto.blocksOnly;
        light.flareStrength = Math.max(0F, dto.flareStrength);
        light.flareStyle = FlareStyle.fromSerialized(dto.flareStyle);
        light.flareScale = dto.flareScale <= 0F ? 1F : dto.flareScale;

        if (dto.animation != null)
        {
            light.animation = dto.animation;
        }

        if (dto.profile != null)
        {
            light.getProfile().copyFrom(dto.profile);
        }

        return light;
    }

    private static LightInstance applySpot(LightManager manager, LightInstanceDto dto)
    {
        return manager.updateSpot(
            dto.id,
            dto.x,
            dto.y,
            dto.z,
            dto.dx,
            dto.dy,
            dto.dz,
            dto.r,
            dto.g,
            dto.b,
            dto.intensity,
            dto.innerAngle,
            dto.outerAngle,
            dto.distance
        );
    }

    private static LightInstance applyArea(LightManager manager, LightInstanceDto dto)
    {
        LightInstance light = manager.updateArea(
            dto.id,
            dto.x,
            dto.y,
            dto.z,
            dto.dx,
            dto.dy,
            dto.dz,
            dto.r,
            dto.g,
            dto.b,
            dto.intensity,
            dto.distance
        );

        light.areaWidth = dto.areaWidth;
        light.areaHeight = dto.areaHeight;
        light.areaSpread = dto.areaSpread;
        light.areaSoftness = dto.areaSoftness;
        light.areaRoll = dto.areaRoll;

        return light;
    }

    private static void appendPersistent(Collection<LightInstance> lights, List<LightInstanceDto> out)
    {
        for (LightInstance light : lights)
        {
            if (light.persistent)
            {
                out.add(new LightInstanceDto(light));
            }
        }
    }
}
