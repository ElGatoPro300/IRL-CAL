#version 330 core

/*
 * CAL lens flare: one fullscreen pass per light, blended additively over the
 * finished frame. Everything is built in "aspect space": the screen center is
 * the origin, the height spans 1 and the width spans the aspect ratio, so
 * circles stay round. Ghosts sit on the line from the light through the center,
 * like the reflections between real lens elements.
 *
 * Occlusion, edge flash, facing and twinkle are already folded into the
 * strength on the CPU (FlarePass / FlareMath).
 */

in vec2 vUv;
out vec4 fragColor;

/* xy = light position in screen UV, z = aspect (width / height), w = strength */
uniform vec4 uLight;
/* x = style (FlareStyle ordinal), y = scale, zw unused */
uniform vec4 uStyle;
/* Light color, normalized so its brightest channel is 1 */
uniform vec3 uColor;

const int STYLE_STAR = 0;
const int STYLE_ANAMORPHIC = 1;
const int STYLE_SUN = 2;
const int STYLE_CLEAN = 3;

const vec3 ANAMORPHIC_TINT = vec3(0.35, 0.62, 1.0);

/* Ghost train: position along the light-to-center line (negative = past the
 * center), radius and gain. Shared by every style; each style picks how many. */
const float GHOST_POS[6] = float[6](-0.28, -0.58, -0.92, 0.38, -1.30, 0.68);
const float GHOST_SIZE[6] = float[6](0.034, 0.060, 0.024, 0.020, 0.095, 0.030);
const float GHOST_GAIN[6] = float[6](0.22, 0.15, 0.28, 0.18, 0.10, 0.14);

/* Hue wheel: 0 = red, 1/3 = green, 2/3 = blue */
vec3 spectrum(float hue)
{
    return clamp(abs(mod(hue * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
}

float ring(float r, float radius, float width)
{
    float d = (r - radius) / width;

    return exp(-d * d);
}

/* Soft disc, or soft hexagon when hex > 0.5, with a slightly brighter rim */
float ghostShape(vec2 q, float radius, float hex)
{
    vec2 a = abs(q);
    float hexDist = max(a.x * 0.866025 + a.y * 0.5, a.y);
    float dist = mix(length(q), hexDist, step(0.5, hex));
    float body = 1.0 - smoothstep(radius * 0.7, radius, dist);
    float rim = smoothstep(radius * 0.45, radius * 0.95, dist);

    return body * (0.6 + 0.4 * rim);
}

vec3 ghosts(vec2 p, vec2 light, float scale, int count, float hex, vec2 squash, vec3 tint, float colorMix)
{
    vec3 acc = vec3(0.0);

    for (int i = 0; i < 6; i++)
    {
        if (i >= count)
        {
            break;
        }

        vec2 q = (p - light * GHOST_POS[i]) * squash;
        float shape = ghostShape(q, GHOST_SIZE[i] * scale, hex);
        vec3 color = mix(tint, spectrum(float(i) * 0.17 + 0.08), colorMix);

        acc += color * shape * GHOST_GAIN[i];
    }

    return acc;
}

/* Thin radial rays: count rays around the light, sharper with a higher power */
float rays(vec2 d, float count, float sharpness, float twist)
{
    float angle = atan(d.y, d.x) + twist;

    return pow(abs(cos(angle * count * 0.5)), sharpness);
}

void main()
{
    float aspect = uLight.z;
    float scale = max(uStyle.y, 0.05);
    int style = int(uStyle.x + 0.5);

    vec2 p = (vUv - 0.5) * vec2(aspect, 1.0);
    vec2 light = (uLight.xy - 0.5) * vec2(aspect, 1.0);
    vec2 d = p - light;
    float r = length(d);

    vec3 hot = mix(uColor, vec3(1.0), 0.6);
    float core = exp(-r / (0.006 * scale));
    float bloom = exp(-r / (0.05 * scale));
    vec3 color = vec3(0.0);

    if (style == STYLE_ANAMORPHIC)
    {
        vec3 streakTint = mix(uColor, ANAMORPHIC_TINT, 0.65);
        float streak = exp(-abs(d.y) / (0.0035 * scale)) * exp(-abs(d.x) / (0.55 * scale));
        float haze = exp(-abs(d.y) / (0.02 * scale)) * exp(-abs(d.x) / (0.25 * scale));

        color += hot * core + uColor * bloom * 0.25;
        color += streakTint * (streak * 0.9 + haze * 0.15);
        color += ghosts(p, light, scale, 4, 0.0, vec2(0.6, 1.0), ANAMORPHIC_TINT, 0.2);
    }
    else if (style == STYLE_SUN)
    {
        float wide = exp(-r / (0.15 * scale));
        float fine = rays(d, 12.0, 300.0, 0.15) * exp(-r / (0.3 * scale));
        float haloRadius = 0.22 * scale;
        float halo = ring(r, haloRadius, 0.03 * scale);
        vec3 haloColor = spectrum((r - haloRadius) / (0.06 * scale) * 0.5 + 0.45);

        color += hot * core * 1.4 + uColor * (bloom * 0.35 + wide * 0.3);
        color += hot * fine * 0.5;
        color += haloColor * halo * 0.12;
        color += ghosts(p, light, scale, 6, 0.0, vec2(1.0), uColor, 0.7);
    }
    else if (style == STYLE_CLEAN)
    {
        color += hot * core + uColor * bloom * 0.35;
        color += uColor * ring(r, 0.12 * scale, 0.02 * scale) * 0.05;
        color += ghosts(p, light, scale, 3, 0.0, vec2(1.0), uColor, 0.3) * 0.6;
    }
    else
    {
        float star = rays(d, 6.0, 60.0, 0.26) * exp(-r / (0.18 * scale));

        color += hot * core + uColor * bloom * 0.4;
        color += hot * star * 0.7;
        color += uColor * ring(r, 0.2 * scale, 0.012 * scale) * 0.06;
        color += ghosts(p, light, scale, 6, 1.0, vec2(1.0), uColor, 0.55);
    }

    fragColor = vec4(color * uLight.w, 0.0);
}
