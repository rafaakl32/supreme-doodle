package dev.lumen.mixin;

import dev.lumen.modules.visual.Animations;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Новое сообщение плавно «выезжает» снизу. */
@Mixin(ChatHud.class)
public abstract class ChatHudMixin {

    @Inject(method = "addVisibleMessage", at = @At("HEAD"))
    private void lumen$newMessage(ChatHudLine message, CallbackInfo ci) {
        Animations.INSTANCE.onChatMessage();
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void lumen$renderStart(DrawContext context, int currentTick, int mouseX, int mouseY, boolean focused, CallbackInfo ci) {
        context.getMatrices().push();
        context.getMatrices().translate(0, Animations.INSTANCE.chatOffset(), 0);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void lumen$renderEnd(DrawContext context, int currentTick, int mouseX, int mouseY, boolean focused, CallbackInfo ci) {
        context.getMatrices().pop();
    }
}
