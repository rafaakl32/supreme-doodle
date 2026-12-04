package dev.lumen.modules.hud;

import dev.lumen.module.HudModule;
import dev.lumen.modules.client.Theme;
import dev.lumen.render.R2D;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Кулдауны предметов (эндер-жемчуг, хорус, щит, яблоки на серверах с КД и т.д.).
 * Ванилла отдаёт только долю оставшегося времени, поэтому секунды оцениваем по скорости её убывания.
 */
public class CooldownsHud extends HudModule {
    public static final CooldownsHud INSTANCE = new CooldownsHud();

    private record Track(long start, float startProgress) {
    }

    private final Map<Item, Track> tracks = new HashMap<>();

    private CooldownsHud() {
        super("Cooldowns HUD", "Таймеры перезарядки предметов", 6, 250);
    }

    @Override
    public void render(DrawContext ctx, float tickDelta, boolean preview) {
        Map<Item, ItemStack> cooling = new LinkedHashMap<>();
        Map<Item, Float> progress = new HashMap<>();
        if (mc.player != null) {
            ItemCooldownManager cd = mc.player.getItemCooldownManager();
            var inv = mc.player.getInventory();
            for (int i = 0; i < inv.size(); i++) {
                ItemStack st = inv.getStack(i);
                if (st.isEmpty() || cooling.containsKey(st.getItem())) continue;
                float p = cd.getCooldownProgress(st, tickDelta);
                if (p > 0f) {
                    cooling.put(st.getItem(), st);
                    progress.put(st.getItem(), p);
                }
            }
        }
        long now = System.currentTimeMillis();
        tracks.keySet().removeIf(item -> !cooling.containsKey(item));
        for (Map.Entry<Item, Float> e : progress.entrySet()) {
            tracks.putIfAbsent(e.getKey(), new Track(now, e.getValue()));
        }

        List<Map.Entry<Item, ItemStack>> rows = new ArrayList<>(cooling.entrySet());
        boolean sample = rows.isEmpty() && preview;
        if (rows.isEmpty() && !preview) {
            width = 0;
            height = 0;
            return;
        }
        int rowH = 20;
        width = 110;
        height = 6 + (sample ? 1 : rows.size()) * rowH;
        HudStyle.panelAccent(ctx, x, y, width, height);

        if (sample) {
            drawRow(ctx, 0, new ItemStack(Items.ENDER_PEARL), 0.6f, "9.6с");
            return;
        }
        int i = 0;
        for (Map.Entry<Item, ItemStack> row : rows) {
            float p = progress.get(row.getKey());
            Track t = tracks.get(row.getKey());
            String txt = "…";
            if (t != null) {
                float spent = t.startProgress - p;
                long elapsed = now - t.start;
                if (spent > 0.02f && elapsed > 100) {
                    double total = elapsed / spent;
                    double left = p * total / 1000.0;
                    txt = String.format("%.1fс", left);
                }
            }
            drawRow(ctx, i++, row.getValue(), p, txt);
        }
    }

    private void drawRow(DrawContext ctx, int i, ItemStack stack, float p, String txt) {
        float ry = y + 3 + i * 20;
        ctx.drawItem(stack, Math.round(x + 4), Math.round(ry + 2));
        String name = R2D.trim(stack.getName().getString(), 60);
        R2D.text(ctx, name, x + 24, ry + 3, HudStyle.TEXT);
        R2D.text(ctx, txt, x + width - 6 - R2D.width(txt), ry + 3, HudStyle.TEXT_DIM);
        HudStyle.bar(ctx, x + 24, ry + 13, width - 30, 3, p, HudStyle.accent(i * 50), HudStyle.accent(i * 50 + 120));
    }
}
