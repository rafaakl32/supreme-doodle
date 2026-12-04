package dev.lumen.modules.hud;

import dev.lumen.module.HudModule;
import dev.lumen.modules.client.Theme;
import dev.lumen.render.Fonts;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Лента подобранных предметов: «+3 Золотое яблоко». */
public class PickupLog extends HudModule {
    public static final PickupLog INSTANCE = new PickupLog();

    public final BoolSetting rareOnly = add(new BoolSetting("Только ценное", false));

    private static final class Entry {
        final ItemStack stack;
        int amount;
        long time;
        float anim;

        Entry(ItemStack stack, int amount) {
            this.stack = stack;
            this.amount = amount;
            this.time = System.currentTimeMillis();
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private Map<Item, Integer> last = new HashMap<>();
    private boolean hadScreen;

    private PickupLog() {
        super("Pickup Log", "Показывает, какие предметы вы подобрали", 6, 220);
    }

    private static boolean rare(Item item) {
        return item == Items.TOTEM_OF_UNDYING || item == Items.ENCHANTED_GOLDEN_APPLE || item == Items.GOLDEN_APPLE
                || item == Items.ENDER_PEARL || item == Items.NETHERITE_INGOT || item == Items.DIAMOND
                || item == Items.ELYTRA || item == Items.EXPERIENCE_BOTTLE || item == Items.END_CRYSTAL;
    }

    @Override
    public void onTick() {
        if (mc.player == null) {
            last.clear();
            return;
        }
        Map<Item, Integer> now = new HashMap<>();
        Map<Item, ItemStack> sample = new HashMap<>();
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack st = inv.getStack(i);
            if (st.isEmpty()) continue;
            now.merge(st.getItem(), st.getCount(), Integer::sum);
            sample.putIfAbsent(st.getItem(), st);
        }
        // во время открытого инвентаря/сундука изменения — это перекладывание, а не подбор
        boolean screen = mc.currentScreen != null;
        if (!last.isEmpty() && !screen && !hadScreen) {
            for (Map.Entry<Item, Integer> e : now.entrySet()) {
                int diff = e.getValue() - last.getOrDefault(e.getKey(), 0);
                if (diff <= 0) continue;
                if (rareOnly.on() && !rare(e.getKey())) continue;
                add(sample.get(e.getKey()), diff);
            }
        }
        hadScreen = screen;
        last = now;
    }

    private void add(ItemStack stack, int amount) {
        long t = System.currentTimeMillis();
        for (Entry en : entries) {
            if (en.stack.getItem() == stack.getItem() && t - en.time < 2500) {
                en.amount += amount;
                en.time = t;
                return;
            }
        }
        entries.add(new Entry(stack.copyWithCount(1), amount));
        if (entries.size() > 6) entries.remove(0);
    }

    @Override
    public void render(DrawContext ctx, float tickDelta, boolean preview) {
        long now = System.currentTimeMillis();
        entries.removeIf(e -> now - e.time > 3500);
        List<Entry> list = entries;
        if (list.isEmpty() && preview) {
            list = new ArrayList<>();
            list.add(new Entry(new ItemStack(Items.GOLDEN_APPLE), 3));
        }
        if (list.isEmpty()) {
            width = 0;
            height = 0;
            return;
        }
        float rowH = 20;
        width = 120;
        height = Math.round(list.size() * (rowH + 3) - 3);
        float dt = Anim.dt();
        int i = 0;
        for (Entry e : list) {
            e.anim = Anim.approach(e.anim, now - e.time > 3000 ? 0f : 1f, 10f, dt);
            float a = preview && entries.isEmpty() ? 1f : e.anim;
            float ry = y + i * (rowH + 3);
            float rx = x - (1 - Anim.easeOutCubic(a)) * 30;
            String name = e.stack.getName().getString();
            String amount = "+" + e.amount;
            float w = Math.min(width, 32 + Fonts.width(amount, true) + Fonts.width(name, false) * 0.85f + 6);
            HudStyle.panel(ctx, rx, ry, w, rowH, a);
            R2D.round(ctx, rx, ry + 4, 2, rowH - 8, 1, ColorUtil.fade(HudStyle.accent(i * 40), a));
            ctx.drawItem(e.stack, Math.round(rx + 5), Math.round(ry + 2));
            Fonts.draw(ctx, amount, rx + 24, ry + 6, ColorUtil.fade(HudStyle.accent(i * 40), a), true);
            Fonts.draw(ctx, Fonts.trim(name, w - 30 - Fonts.width(amount, true), false, 0.85f), rx + 27 + Fonts.width(amount, true), ry + 7, ColorUtil.fade(HudStyle.TEXT, a), false, 0.85f, false);
            i++;
        }
    }
}
