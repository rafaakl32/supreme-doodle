package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.BoolSetting;

/**
 * Невидимые игроки рисуются полупрозрачными «призраками», как союзники в одной команде.
 * Внимание: на многих серверах это считается нечестным преимуществом.
 */
public class TrueSight extends Module {
    public static final TrueSight INSTANCE = new TrueSight();

    public final BoolSetting players = add(new BoolSetting("Игроки", true));
    public final BoolSetting mobs = add(new BoolSetting("Мобы", false));

    private TrueSight() {
        super("True Sight", "Видеть невидимых игроков полупрозрачными (на серверах может считаться читом)", Category.VISUAL);
    }
}
