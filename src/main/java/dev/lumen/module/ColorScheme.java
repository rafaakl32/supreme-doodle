package dev.lumen.module;

import dev.lumen.modules.client.Theme;
import dev.lumen.setting.ColorSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.ColorUtil;

/**
 * Набор настроек цвета для эффекта: цвета клиента, свой градиент из двух цветов, один цвет или радуга.
 * Добавляется в модуль одной строкой и даёт метод color(offset).
 */
public final class ColorScheme {
    public final ModeSetting mode;
    public final ColorSetting first;
    public final ColorSetting second;
    public final NumberSetting speed;

    public ColorScheme(Module module, String prefix, int defFirst, int defSecond) {
        String p = prefix.isEmpty() ? "" : prefix + ": ";
        mode = module.add(new ModeSetting(p + "Цвета", "Клиент", "Клиент", "Градиент", "Один цвет", "Радуга"));
        first = module.add(new ColorSetting(p + "Цвет 1", defFirst).visibleIf(() -> !mode.is("Клиент") && !mode.is("Радуга")));
        second = module.add(new ColorSetting(p + "Цвет 2", defSecond).visibleIf(() -> mode.is("Градиент")));
        speed = module.add(new NumberSetting(p + "Скорость перелива", 1.0, 0.1, 4.0, 0.1, "x").visibleIf(() -> !mode.is("Один цвет")));
    }

    public ColorScheme(Module module) {
        this(module, "", 0xFF8B5CFF, 0xFF2FD6FF);
    }

    /** Цвет со сдвигом по фазе (0..360) — соседние точки эффекта дают перелив. */
    public int color(int offset) {
        double time = System.currentTimeMillis() / 1000.0 * speed.get() * 90.0;
        return switch (mode.get()) {
            case "Один цвет" -> first.get();
            case "Градиент" -> {
                float k = (float) ((Math.sin(Math.toRadians(time + offset)) + 1) / 2);
                yield ColorUtil.lerp(first.get(), second.get(), k);
            }
            case "Радуга" -> ColorUtil.fromHsv((float) (((time + offset) % 360 + 360) % 360 / 360.0), 0.65f, 1f, 255);
            default -> Theme.color(offset);
        };
    }

    public int color() {
        return color(0);
    }
}
