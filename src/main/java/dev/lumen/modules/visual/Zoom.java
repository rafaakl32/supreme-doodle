package dev.lumen.modules.visual;

import dev.lumen.Lumen;
import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.KeySetting;
import org.lwjgl.glfw.GLFW;
import dev.lumen.setting.NumberSetting;

/** Приближение на клавишу (по умолчанию C, меняется в «Управлении»). */
public class Zoom extends Module {
    public static final Zoom INSTANCE = new Zoom();

    public final KeySetting key = add(new KeySetting("Клавиша зума", GLFW.GLFW_KEY_C));
    public final NumberSetting factor = add(new NumberSetting("Кратность", 4, 1.5, 15, 0.5, "x"));
    public final BoolSetting smooth = add(new BoolSetting("Плавность", true));
    public final BoolSetting scroll = add(new BoolSetting("Колёсико мыши", true));
    public final BoolSetting cinematic = add(new BoolSetting("Плавная мышь", false));

    private float current = 1f;
    private float scrollFactor = 0f;
    private boolean wasZooming;
    private boolean savedCinematic;
    private long lastNanos = System.nanoTime();

    private Zoom() {
        super("Zoom", "Приближение на клавишу C с плавной анимацией", Category.VISUAL);
        setEnabled(true);
    }

    public boolean zooming() {
        return isEnabled() && mc.currentScreen == null && Lumen.keyDown(key.get());
    }

    @Override
    public void onTick() {
        boolean z = zooming();
        if (z && !wasZooming) {
            scrollFactor = factor.getFloat();
            if (cinematic.on()) {
                savedCinematic = mc.options.smoothCameraEnabled;
                mc.options.smoothCameraEnabled = true;
            }
        } else if (!z && wasZooming && cinematic.on()) {
            mc.options.smoothCameraEnabled = savedCinematic;
        }
        wasZooming = z;
    }

    /** Возвращает множитель угла обзора (1 — без зума). */
    public float fovMultiplier() {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        float target = zooming() ? 1f / Math.max(1f, scrollFactor > 0 ? scrollFactor : factor.getFloat()) : 1f;
        if (!isEnabled()) target = 1f;
        if (!smooth.on()) {
            current = target;
        } else {
            float k = 1f - (float) Math.exp(-14f * dt);
            current += (target - current) * k;
            if (Math.abs(current - target) < 0.0005f) current = target;
        }
        return current;
    }

    /** @return true, если прокрутка поглощена зумом */
    public boolean onScroll(double amount) {
        if (!zooming() || !scroll.on() || amount == 0) return false;
        float f = scrollFactor > 0 ? scrollFactor : factor.getFloat();
        f *= amount > 0 ? 1.15f : 1f / 1.15f;
        scrollFactor = Math.max(1.5f, Math.min(40f, f));
        return true;
    }
}
