package dev.lumen.mixin;

import dev.lumen.Lumen;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Надёжно ловим каждый удар игрока по сущности (для эффектов удара, цели, комбо). */
@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {

    @Inject(method = "attackEntity", at = @At("HEAD"))
    private void lumen$attack(PlayerEntity player, Entity target, CallbackInfo ci) {
        Lumen.onAttack(target);
    }
}
