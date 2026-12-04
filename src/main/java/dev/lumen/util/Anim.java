package dev.lumen.util;

/** Плавные анимации, независимые от FPS. */
public final class Anim {
    private Anim() {
    }

    /**
     * Экспоненциальное приближение value к target.
     *
     * @param speed чем больше, тем быстрее (≈ сколько раз за секунду «догоняет»)
     * @param dt    прошедшее время в секундах
     */
    public static float approach(float value, float target, float speed, float dt) {
        float k = 1f - (float) Math.exp(-speed * dt);
        float r = value + (target - value) * k;
        if (Math.abs(target - r) < 0.0005f) return target;
        return r;
    }

    public static double approach(double value, double target, double speed, double dt) {
        double k = 1d - Math.exp(-speed * dt);
        double r = value + (target - value) * k;
        if (Math.abs(target - r) < 0.0005d) return target;
        return r;
    }

    public static float easeOutCubic(float t) {
        t = clamp01(t);
        float f = 1 - t;
        return 1 - f * f * f;
    }

    public static float easeInOutQuad(float t) {
        t = clamp01(t);
        return t < 0.5f ? 2 * t * t : 1 - (float) Math.pow(-2 * t + 2, 2) / 2;
    }

    public static float easeOutBack(float t) {
        t = clamp01(t);
        float c1 = 1.70158f;
        float c3 = c1 + 1;
        return 1 + c3 * (float) Math.pow(t - 1, 3) + c1 * (float) Math.pow(t - 1, 2);
    }

    public static float clamp01(float t) {
        return Math.max(0f, Math.min(1f, t));
    }

    /** Время кадра. Вызывается один раз за кадр из Lumen. */
    private static long lastFrame = System.nanoTime();
    private static float frameDelta = 0.016f;

    public static void tickFrame() {
        long now = System.nanoTime();
        frameDelta = Math.min(0.1f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
    }

    public static float dt() {
        return frameDelta;
    }

    public static long millis() {
        return System.currentTimeMillis();
    }
}
