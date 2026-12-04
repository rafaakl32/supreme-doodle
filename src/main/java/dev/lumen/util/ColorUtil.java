package dev.lumen.util;

public final class ColorUtil {
    private ColorUtil() {
    }

    public static int argb(int a, int r, int g, int b) {
        return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    public static int alpha(int c) {
        return (c >>> 24) & 0xFF;
    }

    public static int red(int c) {
        return (c >> 16) & 0xFF;
    }

    public static int green(int c) {
        return (c >> 8) & 0xFF;
    }

    public static int blue(int c) {
        return c & 0xFF;
    }

    public static int withAlpha(int c, int a) {
        return (c & 0x00FFFFFF) | (clamp(a) << 24);
    }

    /** Умножает альфу цвета на f (0..1). */
    public static int fade(int c, float f) {
        return withAlpha(c, Math.round(alpha(c) * Math.max(0f, Math.min(1f, f))));
    }

    public static int lerp(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return argb(
                Math.round(alpha(c1) + (alpha(c2) - alpha(c1)) * t),
                Math.round(red(c1) + (red(c2) - red(c1)) * t),
                Math.round(green(c1) + (green(c2) - green(c1)) * t),
                Math.round(blue(c1) + (blue(c2) - blue(c1)) * t));
    }

    public static int brighter(int c, float f) {
        return argb(alpha(c),
                Math.round(red(c) + (255 - red(c)) * f),
                Math.round(green(c) + (255 - green(c)) * f),
                Math.round(blue(c) + (255 - blue(c)) * f));
    }

    public static int darker(int c, float f) {
        return argb(alpha(c), Math.round(red(c) * (1 - f)), Math.round(green(c) * (1 - f)), Math.round(blue(c) * (1 - f)));
    }

    /** h, s, v в диапазоне 0..1. */
    public static int fromHsv(float h, float s, float v, int alpha) {
        h = h - (float) Math.floor(h);
        float r, g, b;
        int i = (int) (h * 6f);
        float f = h * 6f - i;
        float p = v * (1 - s);
        float q = v * (1 - f * s);
        float t = v * (1 - (1 - f) * s);
        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return argb(alpha, Math.round(r * 255), Math.round(g * 255), Math.round(b * 255));
    }

    public static float[] toHsv(int c) {
        float r = red(c) / 255f, g = green(c) / 255f, b = blue(c) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;
        float h;
        if (d == 0) h = 0;
        else if (max == r) h = ((g - b) / d) % 6f;
        else if (max == g) h = (b - r) / d + 2f;
        else h = (r - g) / d + 4f;
        h /= 6f;
        if (h < 0) h += 1f;
        float s = max == 0 ? 0 : d / max;
        return new float[]{h, s, max};
    }

    public static float[] rgba(int c) {
        return new float[]{red(c) / 255f, green(c) / 255f, blue(c) / 255f, alpha(c) / 255f};
    }
}
