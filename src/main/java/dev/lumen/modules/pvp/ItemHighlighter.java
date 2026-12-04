package dev.lumen.modules.pvp;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;

/** Подсвечивает важные предметы в инвентаре и сундуках. */
public class ItemHighlighter extends Module {
    public static final ItemHighlighter INSTANCE = new ItemHighlighter();

    public final BoolSetting totems = add(new BoolSetting("Тотемы", true));
    public final BoolSetting apples = add(new BoolSetting("Золотые яблоки", true));
    public final BoolSetting pearls = add(new BoolSetting("Эндер-жемчуг", true));
    public final BoolSetting potions = add(new BoolSetting("Зелья", true));
    public final BoolSetting netherite = add(new BoolSetting("Незеритовые вещи", false));
    public final BoolSetting shulkers = add(new BoolSetting("Шалкеры", false));
    public final NumberSetting opacity = add(new NumberSetting("Яркость", 45, 10, 100, 1, "%"));

    private ItemHighlighter() {
        super("Item Highlighter", "Подсветка тотемов, яблок, жемчуга и зелий в инвентаре", Category.PVP);
    }

    private int colorFor(ItemStack st) {
        if (st.isEmpty()) return 0;
        if (totems.on() && st.isOf(Items.TOTEM_OF_UNDYING)) return 0xFFFFD43B;
        if (apples.on() && st.isOf(Items.ENCHANTED_GOLDEN_APPLE)) return 0xFFFF5CF0;
        if (apples.on() && st.isOf(Items.GOLDEN_APPLE)) return 0xFFFFB13B;
        if (pearls.on() && st.isOf(Items.ENDER_PEARL)) return 0xFF2FE3B0;
        if (potions.on() && (st.isOf(Items.SPLASH_POTION) || st.isOf(Items.POTION) || st.isOf(Items.LINGERING_POTION))) return 0xFF6C8CFF;
        if (netherite.on() && Registries.ITEM.getId(st.getItem()).getPath().contains("netherite")) return 0xFFB07CFF;
        if (shulkers.on() && Registries.ITEM.getId(st.getItem()).getPath().contains("shulker_box")) return 0xFFC48CFF;
        return 0;
    }

    /** Вызывается из миксина HandledScreen для каждого слота (координаты уже относительные). */
    public void drawSlot(DrawContext ctx, int sx, int sy, ItemStack stack) {
        int c = colorFor(stack);
        if (c == 0) return;
        float a = opacity.getFloat() / 100f;
        dev.lumen.render.R2D.roundGradientV(ctx, sx, sy, 16, 16, 3, ColorUtil.fade(c, a * 0.25f), ColorUtil.fade(c, a));
        dev.lumen.render.R2D.roundOutline(ctx, sx, sy, 16, 16, 3, 0.7f, ColorUtil.fade(c, Math.min(1f, a + 0.3f)));
    }
}
