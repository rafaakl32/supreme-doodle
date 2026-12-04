package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.BoolSetting;
import net.minecraft.block.enums.CameraSubmersionType;

/** Убирает туман и затемнение под водой и в лаве. */
public class Fluid extends Module {
    public static final Fluid INSTANCE = new Fluid();

    public final BoolSetting water = add(new BoolSetting("Вода", true));
    public final BoolSetting lava = add(new BoolSetting("Лава", true));
    public final BoolSetting snow = add(new BoolSetting("Рыхлый снег", true));
    public final BoolSetting overlay = add(new BoolSetting("Без оверлея воды", true));

    private Fluid() {
        super("Fluid", "Чистый обзор под водой и в лаве", Category.VISUAL);
    }

    public boolean clears(CameraSubmersionType type) {
        if (!isEnabled()) return false;
        return switch (type) {
            case WATER -> water.on();
            case LAVA -> lava.on();
            case POWDER_SNOW -> snow.on();
            default -> false;
        };
    }

    public static boolean noOverlay() {
        return INSTANCE.isEnabled() && INSTANCE.overlay.on();
    }
}
