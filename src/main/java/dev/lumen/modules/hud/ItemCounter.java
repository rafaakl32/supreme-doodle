package dev.lumen.modules.hud;

import dev.lumen.module.HudModule;
import dev.lumen.render.Fonts;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Сколько у вас тотемов, яблок, жемчуга, пузырьков опыта и т.д. */
public class ItemCounter extends HudModule {
    public static final ItemCounter INSTANCE = new ItemCounter();

    public final BoolSetting totems = add(new BoolSetting("Тотемы", true));
    public final BoolSetting gapples = add(new BoolSetting("Золотые яблоки", true));
    public final BoolSetting egapples = add(new BoolSetting("Зачарованные яблоки", true));
    public final BoolSetting pearls = add(new BoolSetting("Эндер-жемчуг", true));
    public final BoolSetting xp = add(new BoolSetting("Пузырьки опыта", true));
    public final BoolSetting crystals = add(new BoolSetting("Кристаллы энда", false));
    public final BoolSetting arrows = add(new BoolSetting("Стрелы", false));
    public final BoolSetting hideZero = add(new BoolSetting("Скрывать нули", false));

    private ItemCounter() {
        super("Item Counter", "Счётчик тотемов, яблок, жемчуга и опыта в инвентаре", 6, 280);
    }

    private int count(Item item) {
        int n = 0;
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack st = inv.getStack(i);
            if (st.isOf(item)) n += st.getCount();
        }
        return n;
    }

    @Override
    public void render(DrawContext ctx, float tickDelta, boolean preview) {
        if (mc.player == null) {
            width = 0;
            height = 0;
            return;
        }
        List<Item> items = new ArrayList<>();
        if (totems.on()) items.add(Items.TOTEM_OF_UNDYING);
        if (gapples.on()) items.add(Items.GOLDEN_APPLE);
        if (egapples.on()) items.add(Items.ENCHANTED_GOLDEN_APPLE);
        if (pearls.on()) items.add(Items.ENDER_PEARL);
        if (xp.on()) items.add(Items.EXPERIENCE_BOTTLE);
        if (crystals.on()) items.add(Items.END_CRYSTAL);
        if (arrows.on()) items.add(Items.ARROW);
        List<int[]> shown = new ArrayList<>();
        List<Item> shownItems = new ArrayList<>();
        for (Item it : items) {
            int c = count(it);
            if (c == 0 && hideZero.on() && !preview) continue;
            shown.add(new int[]{c});
            shownItems.add(it);
        }
        if (shownItems.isEmpty()) {
            width = 0;
            height = 0;
            return;
        }
        float cell = 26;
        width = Math.round(shownItems.size() * cell + 6);
        height = 30;
        HudStyle.panelAccent(ctx, x, y, width, height);
        for (int i = 0; i < shownItems.size(); i++) {
            float ix = x + 5 + i * cell;
            int c = shown.get(i)[0];
            ctx.drawItem(new ItemStack(shownItems.get(i)), Math.round(ix + 1), Math.round(y + 3));
            String s = String.valueOf(c);
            int col = c == 0 ? 0xFFFF5468 : HudStyle.TEXT;
            Fonts.centered(ctx, s, ix + 9, y + 20, col, true, 0.8f);
            if (c > 0) R2D.round(ctx, ix + 3, y + 28, 12, 1, 0.5f, ColorUtil.withAlpha(HudStyle.accent(i * 40), 200));
        }
    }
}
