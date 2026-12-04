package dev.lumen.modules.hud;

import dev.lumen.module.HudModule;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Броня и предметы в руках с прочностью. */
public class ArmorHud extends HudModule {
    public static final ArmorHud INSTANCE = new ArmorHud();

    public final ModeSetting layout = add(new ModeSetting("Расположение", "Горизонтально", "Горизонтально", "Вертикально"));
    public final BoolSetting hands = add(new BoolSetting("Предметы в руках", true));
    public final BoolSetting percent = add(new BoolSetting("Прочность в %", true));

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private ArmorHud() {
        super("Armor HUD", "Броня и предметы в руках с прочностью", 6, 120);
    }

    @Override
    public void render(DrawContext ctx, float tickDelta, boolean preview) {
        List<ItemStack> stacks = new ArrayList<>();
        if (mc.player != null) {
            for (EquipmentSlot s : ARMOR) {
                ItemStack st = mc.player.getEquippedStack(s);
                if (!st.isEmpty()) stacks.add(st);
            }
            if (hands.on()) {
                if (!mc.player.getMainHandStack().isEmpty()) stacks.add(mc.player.getMainHandStack());
                if (!mc.player.getOffHandStack().isEmpty()) stacks.add(mc.player.getOffHandStack());
            }
        }
        if (stacks.isEmpty() && preview) {
            stacks.add(new ItemStack(Items.NETHERITE_HELMET));
            stacks.add(new ItemStack(Items.NETHERITE_CHESTPLATE));
            stacks.add(new ItemStack(Items.NETHERITE_LEGGINGS));
            stacks.add(new ItemStack(Items.NETHERITE_BOOTS));
        }
        if (stacks.isEmpty()) {
            width = 0;
            height = 0;
            return;
        }

        boolean horizontal = layout.is("Горизонтально");
        int cell = horizontal ? 22 : 18;
        int pad = 4;
        if (horizontal) {
            width = pad * 2 + stacks.size() * cell - 2;
            height = percent.on() ? 34 : 28;
        } else {
            width = percent.on() ? 52 : 28;
            height = pad * 2 + stacks.size() * cell;
        }
        HudStyle.panel(ctx, x, y, width, height);

        for (int i = 0; i < stacks.size(); i++) {
            ItemStack st = stacks.get(i);
            int ix = Math.round(horizontal ? x + pad + i * cell + 1 : x + pad);
            int iy = Math.round(horizontal ? y + pad : y + pad + i * cell);
            ctx.drawItem(st, ix, iy);
            ctx.drawStackOverlay(R2D.font(), st, ix, iy);
            if (st.isDamageable() && st.getMaxDamage() > 0) {
                float f = 1f - st.getDamage() / (float) st.getMaxDamage();
                int c = HudStyle.durabilityColor(f);
                String txt = Math.round(f * 100) + "%";
                if (horizontal) {
                    HudStyle.bar(ctx, ix, iy + 18, 16, 2, f, c, c);
                    if (percent.on()) {
                        ctx.getMatrices().push();
                        ctx.getMatrices().translate(ix + 8, iy + 22, 0);
                        ctx.getMatrices().scale(0.6f, 0.6f, 1f);
                        R2D.textCentered(ctx, txt, 0, 0, c);
                        ctx.getMatrices().pop();
                    }
                } else if (percent.on()) {
                    R2D.text(ctx, txt, ix + 20, iy + 4, c);
                }
            }
        }
    }
}
