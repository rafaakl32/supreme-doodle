package dev.lumen.modules.pvp;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.BoolSetting;

/** Запрещает выбрасывать предмет (Q) из выбранных слотов хотбара. */
public class LockSlot extends Module {
    public static final LockSlot INSTANCE = new LockSlot();

    private final BoolSetting[] slots = new BoolSetting[9];

    private LockSlot() {
        super("Lock Slot", "Защита от случайного выброса предметов из выбранных слотов", Category.PVP);
        for (int i = 0; i < 9; i++) slots[i] = add(new BoolSetting("Слот " + (i + 1), i == 0));
    }

    public boolean isLocked(int hotbarSlot) {
        return isEnabled() && hotbarSlot >= 0 && hotbarSlot < 9 && slots[hotbarSlot].on();
    }
}
