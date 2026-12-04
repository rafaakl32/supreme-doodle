package dev.lumen.mixin;

import dev.lumen.modules.pvp.LockSlot;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {

    @Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
    private void lumen$lockSlot(boolean entireStack, CallbackInfoReturnable<Boolean> cir) {
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        int slot = self.getInventory().selectedSlot;
        if (LockSlot.INSTANCE.isLocked(slot)) {
            self.sendMessage(Text.literal("§cСлот " + (slot + 1) + " заблокирован (Lock Slot)"), true);
            cir.setReturnValue(false);
        }
    }
}
