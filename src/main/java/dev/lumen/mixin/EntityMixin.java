package dev.lumen.mixin;

import dev.lumen.modules.visual.Freelook;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {

    /** Во время Freelook мышь крутит камеру, а не персонажа. */
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void lumen$freelook(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
        if (Freelook.INSTANCE.isActive() && (Object) this == MinecraftClient.getInstance().player) {
            Freelook.INSTANCE.look(cursorDeltaX, cursorDeltaY);
            ci.cancel();
        }
    }

    /** True Sight: невидимые становятся полупрозрачными только у нас на экране (поток рендера клиента). */
    @Inject(method = "isInvisibleTo", at = @At("RETURN"), cancellable = true)
    private void lumen$trueSight(PlayerEntity player, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue()) return;
        dev.lumen.modules.visual.TrueSight ts = dev.lumen.modules.visual.TrueSight.INSTANCE;
        if (!ts.isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!mc.isOnThread() || player != mc.player) return;
        Object self = this;
        if (self == mc.player) return;
        boolean isPlayer = self instanceof PlayerEntity;
        if ((isPlayer && ts.players.on()) || (!isPlayer && self instanceof LivingEntity && ts.mobs.on())) cir.setReturnValue(false);
    }
}
