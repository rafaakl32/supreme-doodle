package dev.lumen.mixin;

import dev.lumen.modules.visual.CustomHand;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    /** Скорость анимации удара своей руки (только визуально, на клиенте). */
    @Inject(method = "getHandSwingDuration", at = @At("RETURN"), cancellable = true)
    private void lumen$swingSpeed(CallbackInfoReturnable<Integer> cir) {
        CustomHand h = CustomHand.INSTANCE;
        if (!h.isEnabled() || h.swingSpeed.get() == 1.0) return;
        if ((Object) this != MinecraftClient.getInstance().player) return;
        int base = cir.getReturnValue();
        cir.setReturnValue(Math.max(1, Math.round(base / h.swingSpeed.getFloat())));
    }
}
