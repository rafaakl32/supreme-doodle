package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;

/** Показывает свой ник над головой при виде от третьего лица. */
public class SelfNametag extends Module {
    public static final SelfNametag INSTANCE = new SelfNametag();

    private SelfNametag() {
        super("Self Nametag", "Свой ник над головой в третьем лице", Category.VISUAL);
    }
}
