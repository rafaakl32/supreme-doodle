package dev.lumen.modules.hud;

import dev.lumen.module.HudModule;
import dev.lumen.modules.client.StreamMode;
import dev.lumen.modules.client.Theme;
import dev.lumen.render.Fonts;
import dev.lumen.render.Icons;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Логотип клиента + ник, FPS, пинг, сервер и время. */
public class Watermark extends HudModule {
    public static final Watermark INSTANCE = new Watermark();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    public final BoolSetting showName = add(new BoolSetting("Ник", true));
    public final BoolSetting showFps = add(new BoolSetting("FPS", true));
    public final BoolSetting showPing = add(new BoolSetting("Пинг", true));
    public final BoolSetting showServer = add(new BoolSetting("Сервер", false));
    public final BoolSetting showTime = add(new BoolSetting("Время", true));

    private Watermark() {
        super("Watermark", "Логотип, ник, FPS, пинг, сервер и время", 6, 6);
        setEnabled(true);
    }

    @Override
    public void render(DrawContext ctx, float tickDelta, boolean preview) {
        List<String[]> chips = new ArrayList<>();
        if (showName.on() && mc.player != null) chips.add(new String[]{"", StreamMode.playerName()});
        if (showFps.on()) chips.add(new String[]{String.valueOf(mc.getCurrentFps()), " fps"});
        if (showPing.on()) chips.add(new String[]{String.valueOf(ping()), " ms"});
        if (showServer.on()) chips.add(new String[]{"", server()});
        if (showTime.on()) chips.add(new String[]{"", LocalTime.now().format(TIME)});

        float h = 20, pad = 7;
        float logoW = 14 + Fonts.width("Lumen", true) + 4;
        float total = pad + logoW;
        for (String[] c : chips) total += 13 + Fonts.width(c[0], true) + Fonts.width(c[1], false);
        total += pad - 4;
        width = Math.round(total);
        height = Math.round(h);

        HudStyle.panelAccent(ctx, x, y, width, height);
        Icons.logo(ctx, x + pad + 4, y + h / 2f, 4.2f, HudStyle.accent(0), HudStyle.accent(180));
        Fonts.gradient(ctx, "Lumen", x + pad + 12, y + 6, i -> HudStyle.accent(i * 30), true, 1f);
        float cx = x + pad + logoW;
        for (String[] c : chips) {
            R2D.circle(ctx, cx + 4, y + h / 2f, 1.1f, 0x50FFFFFF);
            cx += 9;
            if (!c[0].isEmpty()) {
                Fonts.draw(ctx, c[0], cx, y + 6, HudStyle.TEXT, true);
                cx += Fonts.width(c[0], true);
            }
            Fonts.draw(ctx, c[1], cx, y + 6, c[0].isEmpty() ? HudStyle.TEXT : HudStyle.TEXT_DIM, false);
            cx += Fonts.width(c[1], false) + 4;
        }
    }

    private String server() {
        if (StreamMode.hideServer()) return "скрыто";
        if (mc.getCurrentServerEntry() != null) return mc.getCurrentServerEntry().address;
        return mc.isInSingleplayer() ? "одиночная игра" : "—";
    }

    private int ping() {
        if (mc.getNetworkHandler() == null || mc.player == null) return 0;
        PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        return e == null ? 0 : e.getLatency();
    }
}
