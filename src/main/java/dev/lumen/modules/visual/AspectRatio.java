package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;

/** Растянутое разрешение: своё соотношение сторон для мира. */
public class AspectRatio extends Module {
    public static final AspectRatio INSTANCE = new AspectRatio();

    public final ModeSetting preset = add(new ModeSetting("Соотношение", "4:3", "4:3", "5:4", "16:10", "1:1", "Своё"));
    public final NumberSetting custom = add(new NumberSetting("Своё значение", 1.33, 0.5, 3.0, 0.01).visibleIf(() -> INSTANCE.preset.is("Своё")));

    private AspectRatio() {
        super("Aspect Ratio", "Растягивает картинку под выбранное соотношение сторон", Category.VISUAL);
    }

    public float ratio() {
        return switch (preset.get()) {
            case "5:4" -> 5f / 4f;
            case "16:10" -> 16f / 10f;
            case "1:1" -> 1f;
            case "Своё" -> custom.getFloat();
            default -> 4f / 3f;
        };
    }
}
