package elgatopro300.irlcal.manager;

import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Central registry for active point, spot and area lights in the client session.
 */
public class LightManager
{
    public static final LightManager INSTANCE = new LightManager();

    private final Map<LightKind, Map<Integer, LightInstance>> lightsByKind = new EnumMap<>(LightKind.class);
    private final Map<Integer, LightInstance> pointLights = this.bucket(LightKind.POINT);
    private final Map<Integer, LightInstance> spotLights = this.bucket(LightKind.SPOT);

    public LightInstance updatePoint(int id, double x, double y, double z, float r, float g, float b, float intensity, float radius)
    {
        LightInstance inst = this.pointLights.computeIfAbsent(id, k -> new LightInstance(id));

        inst.mark();
        inst.setPoint(x, y, z, r, g, b, intensity, radius);

        return inst;
    }

    public LightInstance updateSpot(
        int id,
        double x,
        double y,
        double z,
        float dx,
        float dy,
        float dz,
        float r,
        float g,
        float b,
        float intensity,
        float innerAngle,
        float outerAngle,
        float distance
    )
    {
        LightInstance inst = this.spotLights.computeIfAbsent(id, k -> new LightInstance(id));

        inst.mark();
        inst.setSpot(x, y, z, dx, dy, dz, r, g, b, intensity, innerAngle, outerAngle, distance);

        return inst;
    }

    public LightInstance updateArea(
        int id,
        double x,
        double y,
        double z,
        float dx,
        float dy,
        float dz,
        float r,
        float g,
        float b,
        float intensity,
        float distance
    )
    {
        LightInstance inst = this.bucket(LightKind.AREA).computeIfAbsent(id, k -> new LightInstance(id));

        inst.mark();
        inst.setArea(x, y, z, dx, dy, dz, r, g, b, intensity, distance);

        return inst;
    }

    /**
     * Removes the light with this id, whatever its kind.
     */
    public void remove(int id)
    {
        for (Map<Integer, LightInstance> lights : this.lightsByKind.values())
        {
            lights.remove(id);
        }
    }

    public void removePoint(int id)
    {
        this.pointLights.remove(id);
    }

    public void removeSpot(int id)
    {
        this.spotLights.remove(id);
    }

    /**
     * Moves a light to another kind's bucket, keeping its id and every shared attribute.
     */
    public void convertLightType(int id, LightKind target)
    {
        for (Map<Integer, LightInstance> lights : this.lightsByKind.values())
        {
            LightInstance inst = lights.get(id);

            if (inst != null && inst.kind != target)
            {
                lights.remove(id);
                inst.kind = target;
                this.bucket(target).put(id, inst);

                return;
            }
        }
    }

    public LightInstance findById(int id)
    {
        for (Map<Integer, LightInstance> lights : this.lightsByKind.values())
        {
            LightInstance light = lights.get(id);

            if (light != null)
            {
                return light;
            }
        }

        return null;
    }

    public void tick()
    {
        long now = System.currentTimeMillis();

        for (Map<Integer, LightInstance> lights : this.lightsByKind.values())
        {
            this.tickLightCollection(lights, now);
        }
    }

    public Collection<LightInstance> getPointLights()
    {
        return this.pointLights.values();
    }

    public Collection<LightInstance> getSpotLights()
    {
        return this.spotLights.values();
    }

    public Collection<LightInstance> getLights(LightKind kind)
    {
        return this.bucket(kind).values();
    }

    public void clear()
    {
        for (Map<Integer, LightInstance> lights : this.lightsByKind.values())
        {
            lights.clear();
        }
    }

    private Map<Integer, LightInstance> bucket(LightKind kind)
    {
        return this.lightsByKind.computeIfAbsent(kind, k -> new LinkedHashMap<>());
    }

    private void tickLightCollection(Map<Integer, LightInstance> lights, long now)
    {
        lights.entrySet().removeIf(entry ->
        {
            LightInstance light = entry.getValue();

            if (light.persistent)
            {
                if (light.animation != null && light.animation.enabled)
                {
                    light.animation.apply(light, now);
                }

                return false;
            }

            light.counter--;

            return light.counter <= 0;
        });
    }
}
