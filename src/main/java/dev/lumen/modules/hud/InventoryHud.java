package dev.lumen.modules.hud;

import dev.lumen.module.HudModule;
import dev.lumen.render.R2D;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

/** Содержимое инвентаря (3 ряда) прямо на экране. */
public class InventoryHud extends HudModule {
    public static final InventoryHud INSTANCE = new InventoryHud();

    private InventoryHud() {
        super("Inventory HUD", "Показывает инвентарь на экране", 6, 300);
    }

    @Override
    public void render(DrawContext ctx, float tickDelta, boolean preview) {
        if (mc.player == null) {
            width = 0;
            height = 0;
            return;
        }
        float slot = 18;
        width = Math.round(slot * 9 + 8);
        height = Math.round(slot * 3 + 20);
        HudStyle.panelAccent(ctx, x, y, width, height);
        HudStyle.title(ctx, "Инвентарь", x + 7, y + 5, 1f);
        var inv = mc.player.getInventory();
        for (int i = 0; i < 27; i++) {
            float sx = x + 4 + (i % 9) * slot, sy = y + 16 + (i / 9) * slot;
            R2D.round(ctx, sx + 1, sy + 1, slot - 2, slot - 2, 3, 0x1CFFFFFF);
            ItemStack st = inv.getStack(9 + i);
            if (st.isEmpty()) continue;
            ctx.drawItem(st, Math.round(sx + 1), Math.round(sy + 1));
            ctx.drawStackOverlay(mc.textRenderer, st, Math.round(sx + 1), Math.round(sy + 1));
        }
    }
}
