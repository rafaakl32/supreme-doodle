package dev.lumen.mixin;

import dev.lumen.modules.pvp.TotemTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {

    @Inject(method = "onEntityStatus", at = @At("HEAD"))
    private void lumen$status(EntityStatusS2CPacket packet, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        // пакет сначала приходит в сетевой поток, затем повторно в основной — обрабатываем только основной
        if (!mc.isOnThread() || mc.world == null) return;
        Entity e = packet.getEntity(mc.world);
        if (e == null) return;
        if (TotemTracker.INSTANCE.isEnabled()) TotemTracker.INSTANCE.onStatus(e, packet.getStatus());
        if (packet.getStatus() == 35) dev.lumen.modules.visual.TotemPop.INSTANCE.onPop(e);
    }
}
