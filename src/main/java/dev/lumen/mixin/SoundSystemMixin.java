package dev.lumen.mixin;

import dev.lumen.modules.client.SoundController;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundSystem.class)
public abstract class SoundSystemMixin {

    @Inject(method = "getAdjustedVolume(Lnet/minecraft/client/sound/SoundInstance;)F", at = @At("RETURN"), cancellable = true)
    private void lumen$volume(SoundInstance sound, CallbackInfoReturnable<Float> cir) {
        float f = SoundController.INSTANCE.factor(sound);
        if (f != 1f) cir.setReturnValue(cir.getReturnValue() * f);
    }
}
