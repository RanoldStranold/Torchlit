package net.ranold.client;

import java.util.List;

import net.minecraft.util.Mth;

// interface darkness at a screen point: ambient light, item lights, eye adaptation
public final class DarknessField {

    public static final int WHITE = 0xFFFFFF;

    private DarknessField() {
    }

    // rgb: light color (Polychrome), white without it
    public record PointLight(float x, float y, float luminance, float radius, int rgb) {
        public PointLight(float x, float y, float luminance, float radius) {
            this(x, y, luminance, radius, WHITE);
        }

        public PointLight withColor(int rgb) {
            return new PointLight(this.x, this.y, this.luminance, this.radius, rgb & WHITE);
        }
    }

    // brighter of the ambient light and the item lights at a screen point.
    // item lights blend like a screen layer: taking only the brightest made a dark crease where two glows met
    public static float lightAt(float x, float y, float ambient, List<PointLight> lights) {
        float unlit = 1.0f;

        for (PointLight source : lights) {
            float contribution = contribution(source, x, y);
            if (contribution > 0.0f) {
                unlit *= 1.0f - Mth.clamp(contribution / InventoryDarkness.FULL_BRIGHT_LEVEL, 0.0f, 1.0f);
            }
        }

        return Math.max(ambient, (1.0f - unlit) * InventoryDarkness.FULL_BRIGHT_LEVEL);
    }

    // hue of the item light at a point: colors weighted by how much each light gives there, brightest channel 255.
    // white where no light reaches (same idea as Polychrome's cl_hue)
    public static int hueAt(float x, float y, List<PointLight> lights) {
        float r = 0.0f;
        float g = 0.0f;
        float b = 0.0f;
        for (PointLight source : lights) {
            float contribution = contribution(source, x, y);
            if (contribution > 0.0f) {
                r += contribution * ((source.rgb() >> 16) & 0xFF);
                g += contribution * ((source.rgb() >> 8) & 0xFF);
                b += contribution * (source.rgb() & 0xFF);
            }
        }
        float peak = Math.max(r, Math.max(g, b));
        if (peak <= 0.0f) {
            return WHITE;
        }
        return (Math.round(r / peak * 255.0f) << 16) | (Math.round(g / peak * 255.0f) << 8) | Math.round(b / peak * 255.0f);
    }

    // smoothstep falloff, 0 outside the radius
    private static float contribution(PointLight source, float x, float y) {
        if (source.radius() <= 0.0f) {
            return 0.0f;
        }
        float dx = x - source.x();
        float dy = y - source.y();
        float distanceSquared = dx * dx + dy * dy;
        if (distanceSquared >= source.radius() * source.radius()) {
            return 0.0f;
        }
        float t = 1.0f - (float) Math.sqrt(distanceSquared) / source.radius();
        return source.luminance() * t * t * (3.0f - 2.0f * t);
    }

    // true when some light reaches into the rectangle; otherwise darkness there is the ambient value everywhere
    public static boolean lightsReach(float minX, float minY, float maxX, float maxY, List<PointLight> lights) {
        for (PointLight source : lights) {
            if (source.radius() <= 0.0f) {
                continue;
            }
            float dx = source.x() - Mth.clamp(source.x(), minX, maxX);
            float dy = source.y() - Mth.clamp(source.y(), minY, maxY);
            if (dx * dx + dy * dy < source.radius() * source.radius()) {
                return true;
            }
        }
        return false;
    }

    // 0 = untouched, maxDarkness = fully dark
    public static float darknessForLight(float light, float maxDarkness) {
        light = EyeAdaptation.perceived(light);
        int fullBright = Math.max(1, InventoryDarkness.FULL_BRIGHT_LEVEL);
        float t = Mth.clamp(light / fullBright, 0.0f, 1.0f);
        return (float) Math.pow(1.0f - t, InventoryDarkness.CURVE) * maxDarkness;
    }
}
