package dev.lumen.mixin;

import dev.lumen.modules.pvp.ItemHighlighter;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin {

    @Inject(method = "drawSlot", at = @At("HEAD"))
    private void lumen$highlight(DrawContext context, Slot slot, CallbackInfo ci) {
        if (ItemHighlighter.INSTANCE.isEnabled()) {
            ItemHighlighter.INSTANCE.drawSlot(context, slot.x, slot.y, slot.getStack());
        }
    }
}
