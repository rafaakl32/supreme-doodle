package dev.lumen.modules.visual;

import dev.lumen.mixin.SimpleOptionAccessor;
import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.NumberSetting;

/** Яркость выше максимума: темнота пещер и ночи становится светлой (только визуально). */
public class Fullbright extends Module {
    public static final Fullbright INSTANCE = new Fullbright();

    public final NumberSetting gamma = add(new NumberSetting("Яркость", 12, 1, 16, 0.5, "x"));

    private Double saved;

    private Fullbright() {
        super("Fullbright", "Максимальная яркость: светло даже в пещерах и ночью", Category.VISUAL);
    }

    @Override
    public void onTick() {
        if (mc.options == null) return;
        if (saved == null) saved = mc.options.getGamma().getValue();
        double target = gamma.get();
        if (mc.options.getGamma().getValue() != target) {
            ((SimpleOptionAccessor) (Object) mc.options.getGamma()).lumen$setValue(target);
        }
    }

    @Override
    public void onDisable() {
        restore();
    }

    /** Возвращает исходную яркость (и при выходе из игры, чтобы в настройки не попало 1200%). */
    public void restore() {
        if (saved != null && mc.options != null) {
            ((SimpleOptionAccessor) (Object) mc.options.getGamma()).lumen$setValue(saved);
            saved = null;
        }
    }
}
