package dev.lumen.modules.client;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ColorSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.ColorUtil;

/** Оформление клиента: палитра, переливы, шрифт и размытие меню. */
public class Theme extends Module {
    public static final Theme INSTANCE = new Theme();

    public final ModeSetting palette = add(new ModeSetting("Палитра", "Лаванда",
            "Лаванда", "Океан", "Закат", "Мята", "Роза", "Неон", "Золото", "Лёд", "Своя"));
    public final ColorSetting first = add(new ColorSetting("Цвет 1", 0xFF8B5CFF).visibleIf(() -> INSTANCE.palette.is("Своя")));
    public final ColorSetting second = add(new ColorSetting("Цвет 2", 0xFF2FD6FF).visibleIf(() -> INSTANCE.palette.is("Своя")));
    public final ModeSetting mode = add(new ModeSetting("Перелив", "Градиент", "Градиент", "Статичный", "Радуга"));
    public final NumberSetting speed = add(new NumberSetting("Скорость перелива", 4, 1, 10, 0.5).visibleIf(() -> !INSTANCE.mode.is("Статичный")));
    public final BoolSetting customFont = add(new BoolSetting("Шрифт Inter", true));
    public final BoolSetting blur = add(new BoolSetting("Размытие за меню", true));
    public final NumberSetting guiScale = add(new NumberSetting("Масштаб меню", 1.0, 0.7, 1.3, 0.05, "x"));

    private Theme() {
        super("Interface", "Палитра, переливы, шрифт и размытие меню", Category.CLIENT);
        setEnabled(true);
    }

    @Override
    public boolean canToggle() {
        return false;
    }

    public int[] colors() {
        return switch (palette.get()) {
            case "Океан" -> new int[]{0xFF3A7BFF, 0xFF2FE6C8};
            case "Закат" -> new int[]{0xFFFF5F6D, 0xFFFFC371};
            case "Мята" -> new int[]{0xFF2BE7A0, 0xFF3AC4FF};
            case "Роза" -> new int[]{0xFFFF4FA3, 0xFFA46BFF};
            case "Неон" -> new int[]{0xFF00F0FF, 0xFFFF2BD6};
            case "Золото" -> new int[]{0xFFFFA63D, 0xFFFFE07A};
            case "Лёд" -> new int[]{0xFF9EC9FF, 0xFFE9F4FF};
            case "Своя" -> new int[]{first.get(), second.get()};
            default -> new int[]{0xFF8B5CFF, 0xFF2FD6FF};
        };
    }

    /**
     * Цвет клиента со сдвигом по фазе.
     *
     * @param offset сдвиг в «градусах» (0..360): соседние элементы с разным offset дают перелив
     */
    public static int color(int offset) {
        Theme t = INSTANCE;
        int[] c = t.colors();
        double time = System.currentTimeMillis() / 1000.0 * t.speed.get() * 40.0;
        double phase = ((time + offset) % 360.0 + 360.0) % 360.0;
        if (t.mode.is("Статичный")) {
            // без анимации, но offset всё равно даёт градиент между двумя цветами
            float k = (float) ((Math.sin(Math.toRadians(offset)) + 1.0) / 2.0);
            return ColorUtil.lerp(c[0], c[1], k);
        }
        if (t.mode.is("Радуга")) {
            float[] hsv = ColorUtil.toHsv(c[0]);
            return ColorUtil.fromHsv((float) (phase / 360.0), Math.max(0.45f, hsv[1]), Math.max(0.85f, hsv[2]), 255);
        }
        float k = (float) ((Math.sin(Math.toRadians(phase)) + 1.0) / 2.0);
        return ColorUtil.lerp(c[0], c[1], k);
    }

    public static int color() {
        return color(0);
    }

    public static int color(int offset, int alpha) {
        return ColorUtil.withAlpha(color(offset), alpha);
    }

    public static int primary() {
        return INSTANCE.colors()[0];
    }

    public static int secondary() {
        return INSTANCE.colors()[1];
    }
}
