package dev.lumen.util;

import net.minecraft.client.util.InputUtil;

public final class Keys {
    private Keys() {
    }

    public static String name(int key) {
        if (key <= 0) return "—";
        try {
            String s = InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
            return s.length() > 12 ? s.substring(0, 12) : s;
        } catch (Exception e) {
            return "#" + key;
        }
    }
}
