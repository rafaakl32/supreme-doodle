package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;

/** Визуальное время суток (видите только вы). */
public class TimeChanger extends Module {
    public static final TimeChanger INSTANCE = new TimeChanger();

    public final ModeSetting preset = add(new ModeSetting("Время", "Своё", "Утро", "День", "Закат", "Ночь", "Полночь", "Своё"));
    public final NumberSetting time = add(new NumberSetting("Тики", 13000, 0, 24000, 100).visibleIf(() -> INSTANCE.preset.is("Своё")));
    public final BoolSetting cycle = add(new BoolSetting("Смена дня и ночи", false));
    public final NumberSetting cycleSpeed = add(new NumberSetting("Скорость смены", 20, 1, 200, 1, "x").visibleIf(() -> INSTANCE.cycle.on()));

    private double cycleOffset;

    private TimeChanger() {
        super("Time Changer", "Своё время суток только для вас", Category.VISUAL);
    }

    @Override
    public void onTick() {
        if (cycle.on()) cycleOffset = (cycleOffset + cycleSpeed.get()) % 24000;
    }

    public long timeOfDay() {
        long base = switch (preset.get()) {
            case "Утро" -> 0;
            case "День" -> 6000;
            case "Закат" -> 12500;
            case "Ночь" -> 15000;
            case "Полночь" -> 18000;
            default -> time.getInt();
        };
        return (long) ((base + cycleOffset) % 24000);
    }
}
