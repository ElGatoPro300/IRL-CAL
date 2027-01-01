package elgatopro300.irlcal.light;

import elgatopro300.irlcal.bbs.client.diag.VlProfiler;
import elgatopro300.irlcal.core.light.LightBuffer;
import elgatopro300.irlcal.core.light.LightMath;
import elgatopro300.irlcal.core.light.LightRegistry;
import elgatopro300.irlcal.core.light.VlGlobalsBuffer;
import elgatopro300.irlcal.core.light.shadow.PointDepthAtlas;
import elgatopro300.irlcal.light.auto.AutoLightManager;
import elgatopro300.irlcal.light.cookie.CookieArray;
import elgatopro300.irlcal.manager.LightInstance;
import elgatopro300.irlcal.manager.LightKind;
import elgatopro300.irlcal.manager.LightManager;
import elgatopro300.irlcal.math.AreaLightMath;
import elgatopro300.irlcal.math.LightOrientationMath;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Feeds CAL's managed lights (manual + auto) into {@link LightRegistry} each
 * frame along with live VL, outline, shadow, and surface global UBO settings.
 */
public final class LightDriver
{
    private static final int AUTO_SHADOW_RAMP_STEP = 2;
    private static int autoShadowRamp;

    private LightDriver()
    {
    }

    public static void resetAutoShadowRamp()
    {
        autoShadowRamp = 0;
    }

    /**
     * Collects global UBO knobs and active point/spot/auto lights for the current frame.
     */
    public static void collect(ClientLevel world, Vec3 cameraPos, float tickDelta)
    {
        LightRegistry.setUploadCap(LightConfig.maxShaderLights());
        LightBuffer.setVlGlobalIntensity(LightConfig.vlIntensity());
        LightBuffer.setVlFlags((LightConfig.vlShadows() ? 1 : 0) | (LightConfig.vlNoise() ? 2 : 0));

        VlGlobalsBuffer.set(
            LightConfig.vlIntensity(),
            LightConfig.vlMaxDist(),
            LightConfig.vlTipBoost(),
            LightConfig.vlTipRadius(),
            LightConfig.vlNoiseAmount(),
            LightConfig.vlNoiseScale(),
            LightConfig.vlNoiseSpeed(),
            LightConfig.vlNoiseMorph(),
            LightConfig.vlSteps(),
            LightConfig.vlShadowStride(),
            LightConfig.vlNoiseStride(),
            (LightConfig.vlShadows() ? 1 : 0) | (LightConfig.vlNoise() ? 2 : 0)
                | (LightConfig.vlBlueNoise() ? 4 : 0) | (LightConfig.vlDitherTemporal() ? 8 : 0)
                | (LightConfig.vlClusterCull() ? 16 : 0) | (LightConfig.vlShadowHiz() ? 32 : 0)
                | (LightConfig.VL_BILATERAL ? 64 : 0)
        );

        VlGlobalsBuffer.setOutline(
            LightConfig.outline, LightConfig.outlineTarget, LightConfig.outlineStrength,
            LightConfig.outlineFresnelPower, LightConfig.outlineBack, LightConfig.outlineFront,
            LightConfig.outlineFrontStrength, LightConfig.outlineGlow, LightConfig.outlineGlowStrength,
            LightConfig.outlinePixelSize
        );

        VlGlobalsBuffer.setShadow(LightConfig.shadowsLive, LightConfig.shadowSoftness);

        VlGlobalsBuffer.setSurface(
            LightConfig.surfaceDiffuse(),
            LightConfig.surfaceIntensity(),
            LightConfig.surfaceSpecular(),
            LightConfig.surfaceSpecularIntensity(),
            LightConfig.toon(),
            LightConfig.toonBands(),
            LightConfig.toonSmooth()
        );

        VlGlobalsBuffer.setTranslucency(LightConfig.surfaceTranslucency);

        VlProfiler.overrideVlGlobals();

        if (world == null || cameraPos == null)
        {
            return;
        }

        int manualShadowPoints = 0;

        for (LightInstance l : LightManager.INSTANCE.getPointLights())
        {
            if (!l.visible)
            {
                continue;
            }

            emitPoint(l);

            if (l.shadowEnabled)
            {
                manualShadowPoints++;
            }
        }

        for (LightInstance l : LightManager.INSTANCE.getSpotLights())
        {
            if (l.visible)
            {
                emitSpot(l);
            }
        }

        for (LightInstance l : LightManager.INSTANCE.getLights(LightKind.AREA))
        {
            if (l.visible)
            {
                emitArea(l);
            }
        }

        if (LightConfig.autoLights())
        {
            int headroom = Math.max(0, LightBuffer.MAX_LIGHTS - LightRegistry.getCount());
            int feedMax = Math.min(LightConfig.autoLightMax(), headroom);

            autoShadowRamp = Math.min(PointDepthAtlas.blockCount(), autoShadowRamp + AUTO_SHADOW_RAMP_STEP);

            int shadowBudget = LightConfig.autoLightShadows()
                ? Math.min(autoShadowRamp, Math.max(0, PointDepthAtlas.blockCount() - manualShadowPoints))
                : 0;

            List<PlacedLight> autos = AutoLightManager.nearest(cameraPos, feedMax);
            int granted = 0;

            for (PlacedLight l : autos)
            {
                if (l == null)
                {
                    continue;
                }

                boolean wantShadow = l.autoShadowEligible && granted < shadowBudget;

                l.shadows = wantShadow;

                if (wantShadow)
                {
                    granted++;
                }

                emitAutoPoint(l);
            }
        }
        else
        {
            autoShadowRamp = 0;
        }
    }

    private static void emitPoint(LightInstance l)
    {
        float beamStrength = l.fogEnabled ? l.beamStrength : 0F;

        LightRegistry.registerPoint(
            l.x, l.y, l.z,
            l.r, l.g, l.b,
            l.intensity, l.radius,
            l.entitiesOnly, l.blocksOnly,
            l.anisotropy, l.vlDensity, beamStrength, l.bulbSize,
            l.shadowEnabled && !LightConfig.holdBake, (long) l.id
        );
        LightRegistry.setFade((long) l.id, l.fade, false);
        LightProfileRegistration.apply(l);
    }

    private static void emitSpot(LightInstance l)
    {
        float[] dir = LightMath.normalizeDir(l.dx, l.dy, l.dz, 0F, -1F, 0F, new float[3]);
        LightMath.Cone cone = LightMath.cone(l.getOuterAngleDeg(), l.getInnerAngleDeg());

        int cookieLayer = CookieArray.resolve(l.goboName);
        float cookieRot = LightOrientationMath.beamTwist(l, dir[0], dir[1], dir[2]) + (float) Math.toRadians(l.goboRotation);
        float cookieFlags = l.cookieInvert ? 1F : 0F;
        float beamStrength = l.fogEnabled ? l.beamStrength : 0F;

        LightRegistry.registerSpot(
            l.x, l.y, l.z,
            dir[0], dir[1], dir[2],
            l.r, l.g, l.b,
            l.intensity, l.distance, cone.cosOuter(), cone.cosInner(),
            l.entitiesOnly, l.blocksOnly,
            l.anisotropy, l.vlDensity, beamStrength, l.bulbSize,
            l.shadowEnabled && !LightConfig.holdBake,
            (float) cookieLayer, cookieRot, l.cookieScale, cookieFlags,
            (long) l.id
        );
        LightRegistry.setFade((long) l.id, l.fade, l.softCone);
        LightProfileRegistration.apply(l);
    }

    private static void emitArea(LightInstance l)
    {
        float[] dir = LightMath.normalizeDir(l.dx, l.dy, l.dz, 0F, -1F, 0F, new float[3]);
        AreaLightMath.AreaSpot spot = AreaLightMath.resolve(
            l.x, l.y, l.z,
            dir[0], dir[1], dir[2],
            l.areaWidth, l.areaHeight, l.areaSpread, l.distance
        );

        int cookieLayer = CookieArray.resolve(l.goboName);
        float roll = LightOrientationMath.beamTwist(l, dir[0], dir[1], dir[2]) + (float) Math.toRadians(l.areaRoll);
        /* The gobo rotation is relative to the rectangle, so it follows the roll */
        float cookieRot = roll + (float) Math.toRadians(l.goboRotation);
        float cookieFlags = l.cookieInvert ? 1F : 0F;
        float beamStrength = l.fogEnabled ? l.beamStrength : 0F;

        LightRegistry.registerArea(
            spot.apexX(), spot.apexY(), spot.apexZ(),
            dir[0], dir[1], dir[2],
            l.r, l.g, l.b,
            l.intensity, spot.range(), spot.cosOuter(), roll,
            l.entitiesOnly, l.blocksOnly,
            l.anisotropy, l.vlDensity, beamStrength, l.bulbSize,
            l.shadowEnabled && !LightConfig.holdBake,
            (float) cookieLayer, cookieRot, l.cookieScale, cookieFlags,
            spot.tanHalfW(), spot.tanHalfH(), spot.apexDist(), l.areaSoftness,
            (long) l.id
        );
        LightProfileRegistration.apply(l);
    }

    private static void emitAutoPoint(PlacedLight l)
    {
        LightRegistry.registerPoint(
            l.x, l.y, l.z,
            l.r, l.g, l.b,
            l.intensity, l.radius,
            l.entitiesOnly, l.blocksOnly,
            l.anisotropy, l.vlDensity, l.beamStrength, l.bulbSize,
            l.shadows && !LightConfig.holdBake, l.id
        );
    }
}
