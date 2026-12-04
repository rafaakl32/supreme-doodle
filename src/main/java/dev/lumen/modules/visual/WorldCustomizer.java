package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.modules.client.Theme;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ColorSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;

/** Настройка тумана и цвета неба. */
public class WorldCustomizer extends Module {
    public static final WorldCustomizer INSTANCE = new WorldCustomizer();

    public final ModeSetting fog = add(new ModeSetting("Туман", "Свой", "Ванильный", "Без тумана", "Свой"));
    public final NumberSetting fogStart = add(new NumberSetting("Начало тумана", 60, 0, 100, 1, "%").visibleIf(() -> INSTANCE.fog.is("Свой")));
    public final NumberSetting fogEnd = add(new NumberSetting("Конец тумана", 100, 10, 200, 1, "%").visibleIf(() -> INSTANCE.fog.is("Свой")));
    public final BoolSetting fogColorOn = add(new BoolSetting("Свой цвет тумана", true));
    public final BoolSetting fogThemed = add(new BoolSetting("Туман цвета клиента", false).visibleIf(() -> INSTANCE.fogColorOn.on()));
    public final ColorSetting fogColor = add(new ColorSetting("Цвет тумана", 0xFF9C7BFF).visibleIf(() -> INSTANCE.fogColorOn.on() && !INSTANCE.fogThemed.on()));
    public final BoolSetting skyColorOn = add(new BoolSetting("Свой цвет неба", true));
    public final ColorSetting skyColor = add(new ColorSetting("Цвет неба", 0xFF6A5BFF).visibleIf(() -> INSTANCE.skyColorOn.on()));

    private WorldCustomizer() {
        super("World Customizer", "Туман, его дальность и цвет, цвет неба", Category.VISUAL);
    }

    public int fogColorValue() {
        return fogThemed.on() ? Theme.color() : fogColor.get();
    }
}
