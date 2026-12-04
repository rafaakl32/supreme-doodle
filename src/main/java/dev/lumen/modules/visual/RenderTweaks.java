package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;

/** Убирает отвлекающие эффекты. Сами проверки — в миксинах. */
public class RenderTweaks extends Module {
    public static final RenderTweaks INSTANCE = new RenderTweaks();

    public final BoolSetting noWeather = add(new BoolSetting("Без погоды", true));
    public final BoolSetting noHurtCam = add(new BoolSetting("Без тряски от урона", true));
    public final ModeSetting fireMode = add(new ModeSetting("Огонь на экране", "Низкий", "Низкий", "Низкий + прозрачный", "Убрать", "Обычный"));
    public final NumberSetting fireLower = add(new NumberSetting("Насколько опустить огонь", 0.3, 0.05, 0.6, 0.05)
            .visibleIf(() -> INSTANCE.fireMode.get().startsWith("Низкий")));
    public final BoolSetting noTotem = add(new BoolSetting("Без анимации тотема", false));
    public final BoolSetting noBossBar = add(new BoolSetting("Без боссбара", false));
    public final BoolSetting noBob = add(new BoolSetting("Без покачивания камеры", false));
    public final BoolSetting noVignette = add(new BoolSetting("Без виньетки", true));
    public final BoolSetting noPumpkin = add(new BoolSetting("Без тыквы на голове", true));
    public final BoolSetting noPortal = add(new BoolSetting("Без эффекта портала", false));

    private RenderTweaks() {
        super("Render Tweaks", "Низкий огонь на экране, без погоды, тряски, тотема и боссбара", Category.VISUAL);
    }

    public static boolean weather() {
        return INSTANCE.isEnabled() && INSTANCE.noWeather.on();
    }

    public static boolean hurtCam() {
        return INSTANCE.isEnabled() && INSTANCE.noHurtCam.on();
    }

    /** Совсем убрать огонь с экрана. */
    public static boolean fire() {
        return INSTANCE.isEnabled() && INSTANCE.fireMode.is("Убрать");
    }

    /** На сколько опустить огонь (0 — не трогать). Огонь почти не закрывает обзор. */
    public static float fireOffset() {
        if (!INSTANCE.isEnabled() || !INSTANCE.fireMode.get().startsWith("Низкий")) return 0f;
        return INSTANCE.fireLower.getFloat();
    }

    /** Прозрачность огня (1 — как в игре). */
    public static float fireAlpha() {
        return INSTANCE.isEnabled() && INSTANCE.fireMode.is("Низкий + прозрачный") ? 0.45f : 1f;
    }

    public static boolean totem() {
        return INSTANCE.isEnabled() && INSTANCE.noTotem.on();
    }

    public static boolean bossBar() {
        return INSTANCE.isEnabled() && INSTANCE.noBossBar.on();
    }

    public static boolean bob() {
        return INSTANCE.isEnabled() && INSTANCE.noBob.on();
    }

    public static boolean vignette() {
        return INSTANCE.isEnabled() && INSTANCE.noVignette.on();
    }

    public static boolean pumpkin() {
        return INSTANCE.isEnabled() && INSTANCE.noPumpkin.on();
    }

    public static boolean portal() {
        return INSTANCE.isEnabled() && INSTANCE.noPortal.on();
    }
}
