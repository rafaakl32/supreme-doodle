package dev.lumen.modules.pvp;

import dev.lumen.Lumen;
import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.KeySetting;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Меняет элитру на нагрудник и обратно одной клавишей. */
public class ElytraSwap extends Module {
    public static final ElytraSwap INSTANCE = new ElytraSwap();

    public final KeySetting swapKey = add(new KeySetting("Клавиша свапа", GLFW.GLFW_KEY_X));

    private ElytraSwap() {
        super("ElytraSwap", "Смена элитры ↔ нагрудника на одну клавишу", Category.PVP);
    }

    @Override
    public void onTick() {
        if (Lumen.keyJustPressed(swapKey.get())) swap();
    }

    private static boolean isElytra(ItemStack st) {
        return !st.isEmpty() && st.contains(DataComponentTypes.GLIDER);
    }

    private static boolean isChestplate(ItemStack st) {
        if (st.isEmpty() || isElytra(st)) return false;
        EquippableComponent eq = st.get(DataComponentTypes.EQUIPPABLE);
        return eq != null && eq.slot() == EquipmentSlot.CHEST;
    }

    private void swap() {
        if (mc.player == null || mc.interactionManager == null) return;
        if (mc.player.currentScreenHandler != mc.player.playerScreenHandler) return;
        ItemStack worn = mc.player.getEquippedStack(EquipmentSlot.CHEST);
        boolean wantChestplate = isElytra(worn);

        var inv = mc.player.getInventory();
        int found = -1;
        for (int i = 0; i < 36; i++) {
            ItemStack st = inv.getStack(i);
            if (wantChestplate ? isChestplate(st) : isElytra(st)) {
                found = i;
                break;
            }
        }
        if (found < 0) {
            mc.player.sendMessage(Text.literal(wantChestplate ? "§7Нет нагрудника в инвентаре" : "§7Нет элитры в инвентаре"), true);
            return;
        }
        int syncId = mc.player.playerScreenHandler.syncId;
        int chestSlot = 6; // слот нагрудника в окне инвентаря игрока
        if (found < 9) {
            // хотбар: меняем «цифрой» за одно действие
            mc.interactionManager.clickSlot(syncId, chestSlot, found, SlotActionType.SWAP, mc.player);
        } else {
            mc.interactionManager.clickSlot(syncId, found, 0, SlotActionType.PICKUP, mc.player);
            mc.interactionManager.clickSlot(syncId, chestSlot, 0, SlotActionType.PICKUP, mc.player);
            mc.interactionManager.clickSlot(syncId, found, 0, SlotActionType.PICKUP, mc.player);
        }
        mc.player.sendMessage(Text.literal(wantChestplate ? "§aНадет нагрудник" : "§aНадета элитра"), true);
    }
}
