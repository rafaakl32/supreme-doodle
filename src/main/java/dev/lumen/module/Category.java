package dev.lumen.module;

public enum Category {
    VISUAL("Визуал", "◈"),
    COSMETIC("Косметика", "✦"),
    HUD("HUD", "▣"),
    PVP("ПвП", "⚔"),
    CLIENT("Клиент", "⚙");

    public final String title;
    public final String icon;

    Category(String title, String icon) {
        this.title = title;
        this.icon = icon;
    }
}
