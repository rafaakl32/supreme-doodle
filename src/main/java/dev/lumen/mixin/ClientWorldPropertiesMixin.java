package dev.lumen.mixin;

import dev.lumen.modules.visual.TimeChanger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Time Changer: подменяем время суток только на клиенте. */
@Mixin(targets = "net.minecraft.client.world.ClientWorld$Properties")
public abstract class ClientWorldPropertiesMixin {

    @Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true)
    private void lumen$time(CallbackInfoReturnable<Long> cir) {
        if (TimeChanger.INSTANCE.isEnabled()) cir.setReturnValue(TimeChanger.INSTANCE.timeOfDay());
    }
}
