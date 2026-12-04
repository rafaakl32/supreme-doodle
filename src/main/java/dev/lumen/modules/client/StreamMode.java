package dev.lumen.modules.client;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;

/** Режим стримера: прячет ник, IP сервера и координаты в интерфейсе клиента. */
public class StreamMode extends Module {
    public static final StreamMode INSTANCE = new StreamMode();

    public final BoolSetting name = add(new BoolSetting("Скрыть ник", true));
    public final ModeSetting alias = add(new ModeSetting("Показывать вместо ника", "Игрок", "Игрок", "Lumen", "Стример"));
    public final BoolSetting server = add(new BoolSetting("Скрыть IP сервера", true));
    public final BoolSetting coords = add(new BoolSetting("Скрыть координаты", true));

    private StreamMode() {
        super("Stream Mode", "Прячет ник, IP сервера и координаты в HUD клиента", Category.CLIENT);
    }

    public String alias() {
        return alias.get();
    }

    public static boolean hideName() {
        return INSTANCE.isEnabled() && INSTANCE.name.on();
    }

    public static boolean hideServer() {
        return INSTANCE.isEnabled() && INSTANCE.server.on();
    }

    public static boolean hideCoords() {
        return INSTANCE.isEnabled() && INSTANCE.coords.on();
    }

    /** Ник игрока для показа в интерфейсе клиента. */
    public static String playerName() {
        var mc = net.minecraft.client.MinecraftClient.getInstance();
        if (hideName()) return INSTANCE.alias();
        return mc.player == null ? "" : mc.player.getName().getString();
    }
}
