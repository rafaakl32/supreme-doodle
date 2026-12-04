package dev.lumen.mixin;

import dev.lumen.modules.client.InventoryStyle;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Светлые подписи («Сундук», «Инвентарь») на тёмном фоне. */
@Mixin(HandledScreen.class)
public abstract class HandledScreenLabelMixin {

    @ModifyArg(method = "drawForeground", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I"),
            index = 4, require = 0)
    private int lumen$labelColor(int color) {
        InventoryStyle style = InventoryStyle.INSTANCE;
        return style.appliesTo(this) ? style.labelColor() : color;
    }
}
