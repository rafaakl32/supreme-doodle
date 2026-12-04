package dev.lumen.mixin;

import dev.lumen.modules.visual.SelfNametag;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;D)Z", at = @At("RETURN"), cancellable = true)
    private void lumen$selfName(LivingEntity entity, double distance, CallbackInfoReturnable<Boolean> cir) {
        if (!SelfNametag.INSTANCE.isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (entity == mc.player && !mc.options.getPerspective().isFirstPerson() && !mc.options.hudHidden && !entity.isInvisible()) {
            cir.setReturnValue(true);
        }
    }
}
