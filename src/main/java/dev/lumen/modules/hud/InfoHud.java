package dev.lumen.modules.hud;

import dev.lumen.module.HudModule;
import dev.lumen.modules.client.StreamMode;
import dev.lumen.modules.client.Theme;
import dev.lumen.render.Fonts;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Координаты, координаты в другом измерении, направление и скорость. */
public class InfoHud extends HudModule {
    public static final InfoHud INSTANCE = new InfoHud();

    public final BoolSetting coords = add(new BoolSetting("Координаты", true));
    public final BoolSetting otherDim = add(new BoolSetting("Незер / Обычный мир", true));
    public final BoolSetting direction = add(new BoolSetting("Направление", true));
    public final BoolSetting speed = add(new BoolSetting("Скорость", true));

    private InfoHud() {
        super("Info HUD", "Координаты, направление и скорость", 6, 330);
    }

    @Override
    public void render(DrawContext ctx, float tickDelta, boolean preview) {
        if (mc.player == null) {
            width = 0;
            height = 0;
            return;
        }
        List<String[]> rows = new ArrayList<>();
        boolean hide = StreamMode.hideCoords();
        if (coords.on()) {
            rows.add(new String[]{"XYZ", hide ? "скрыто" : String.format(Locale.ROOT, "%d  %d  %d", mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ())});
        }
        if (otherDim.on() && mc.world != null && !hide) {
            boolean nether = mc.world.getRegistryKey() == net.minecraft.world.World.NETHER;
            double k = nether ? 8 : 1 / 8.0;
            rows.add(new String[]{nether ? "Мир" : "Незер", String.format(Locale.ROOT, "%d  %d", (int) Math.floor(mc.player.getX() * k), (int) Math.floor(mc.player.getZ() * k))});
        }
        if (direction.on()) {
            Direction d = mc.player.getHorizontalFacing();
            String name = switch (d) {
                case NORTH -> "Север  −Z";
                case SOUTH -> "Юг  +Z";
                case WEST -> "Запад  −X";
                default -> "Восток  +X";
            };
            rows.add(new String[]{"Взгляд", name});
        }
        if (speed.on()) {
            double bps = mc.player.getVelocity().horizontalLength() * 20;
            double dx = mc.player.getX() - mc.player.prevX, dz = mc.player.getZ() - mc.player.prevZ;
            bps = Math.max(bps, Math.sqrt(dx * dx + dz * dz) * 20);
            rows.add(new String[]{"Скорость", String.format(Locale.ROOT, "%.1f бл/с", bps)});
        }
        if (rows.isEmpty()) {
            width = 0;
            height = 0;
            return;
        }
        float labelW = 0, valueW = 0;
        for (String[] r : rows) {
            labelW = Math.max(labelW, Fonts.width(r[0], false) * 0.85f);
            valueW = Math.max(valueW, Fonts.width(r[1], true));
        }
        width = Math.round(labelW + valueW + 24);
        height = 8 + rows.size() * 12;
        HudStyle.panelAccent(ctx, x, y, width, height);
        int i = 0;
        for (String[] r : rows) {
            float ry = y + 6 + i * 12;
            R2D.circle(ctx, x + 7, ry + 4, 1.4f, ColorUtil.withAlpha(HudStyle.accent(i * 40), 220));
            Fonts.draw(ctx, r[0], x + 12, ry + 0.8f, HudStyle.TEXT_DIM, false, 0.85f, false);
            Fonts.draw(ctx, r[1], x + width - 7 - Fonts.width(r[1], true), ry, HudStyle.TEXT, true);
            i++;
        }
    }
}
