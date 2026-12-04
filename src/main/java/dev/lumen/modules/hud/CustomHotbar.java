package dev.lumen.modules.hud;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.modules.client.Theme;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

/** Свой хотбар: скруглённые слоты и плавно скользящая подсветка выбранного. */
public class CustomHotbar extends Module {
    public static final CustomHotbar INSTANCE = new CustomHotbar();

    public final dev.lumen.module.ColorScheme colors = new dev.lumen.module.ColorScheme(this);
    public final BoolSetting glow = add(new BoolSetting("Свечение выбора", true));
    public final dev.lumen.setting.NumberSetting bgOpacity = add(new dev.lumen.setting.NumberSetting("Фон", 85, 0, 100, 5, "%"));
    public final BoolSetting numbers = add(new BoolSetting("Номера слотов", false));

    private float selectedX = -1;

    private CustomHotbar() {
        super("Custom Hotbar", "Красивый хотбар с плавной анимацией выбора слота", Category.HUD);
    }

    public static boolean active() {
        return INSTANCE.isEnabled() && INSTANCE.mc_ok();
    }

    private boolean mc_ok() {
        return mc.player != null && mc.interactionManager != null && !mc.player.isSpectator();
    }

    @Override
    public void onRender2D(DrawContext ctx, float tickDelta) {
        if (!mc_ok()) return;
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        float slot = 20, pad = 2;
        float w = slot * 9 + pad * 2, h = 22;
        float x = sw / 2f - w / 2f, y = sh - h - 1;

        R2D.shadow(ctx, x, y, w, h, 7, 9f, 0x80000000);
        R2D.round(ctx, x, y, w, h, 7, ColorUtil.withAlpha(0xFF0F0F15, Math.round(bgOpacity.getFloat() * 2.55f)));
        R2D.roundOutline(ctx, x, y, w, h, 7, 0.6f, 0x14FFFFFF);

        var inv = mc.player.getInventory();
        int sel = inv.selectedSlot;
        float target = x + pad + sel * slot;
        if (selectedX < 0) selectedX = target;
        selectedX = Anim.approach(selectedX, target, 20f, Anim.dt());

        if (glow.on()) R2D.glow(ctx, selectedX + 1, y + 2, slot - 2, h - 4, 5, 7f, ColorUtil.withAlpha(colors.color(0), 80));
        R2D.roundGradient(ctx, selectedX + 1, y + 2, slot - 2, h - 4, 5,
                ColorUtil.withAlpha(colors.color(0), 110), ColorUtil.withAlpha(colors.color(120), 70),
                ColorUtil.withAlpha(colors.color(180), 40), ColorUtil.withAlpha(colors.color(60), 80));
        R2D.roundOutline(ctx, selectedX + 1, y + 2, slot - 2, h - 4, 5, 0.8f, ColorUtil.withAlpha(colors.color(0), 220));

        for (int i = 0; i < 9; i++) {
            float sx = x + pad + i * slot;
            if (i != sel) R2D.round(ctx, sx + 2, y + 3, slot - 4, h - 6, 4, 0x22FFFFFF);
            ItemStack st = inv.getStack(i);
            if (!st.isEmpty()) {
                int ix = Math.round(sx + 2), iy = Math.round(y + 3);
                ctx.drawItem(mc.player, st, ix, iy, i + 1);
                ctx.drawStackOverlay(mc.textRenderer, st, ix, iy);
            }
            if (numbers.on()) R2D.text(ctx, String.valueOf(i + 1), sx + 3, y + 2, 0x60FFFFFF);
        }

        ItemStack off = mc.player.getOffHandStack();
        if (!off.isEmpty()) {
            boolean left = mc.options.getMainArm().getValue() == net.minecraft.util.Arm.RIGHT;
            float ox = left ? x - 26 : x + w + 4;
            R2D.shadow(ctx, ox, y, 22, h, 7, 9f, 0x80000000);
            R2D.round(ctx, ox, y, 22, h, 7, ColorUtil.withAlpha(0xFF0F0F15, Math.round(bgOpacity.getFloat() * 2.55f)));
            R2D.roundOutline(ctx, ox, y, 22, h, 7, 0.6f, 0x14FFFFFF);
            ctx.drawItem(mc.player, off, Math.round(ox + 3), Math.round(y + 3), 10);
            ctx.drawStackOverlay(mc.textRenderer, off, Math.round(ox + 3), Math.round(y + 3));
        }
    }
}
