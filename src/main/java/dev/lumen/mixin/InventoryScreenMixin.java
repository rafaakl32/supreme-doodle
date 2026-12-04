package dev.lumen.mixin;

import dev.lumen.modules.client.InventoryStyle;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Свой фон инвентаря игрока (модель игрока рисуем сами). */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {

    @Inject(method = "drawBackground", at = @At("HEAD"), cancellable = true)
    private void lumen$background(DrawContext context, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        InventoryStyle style = InventoryStyle.INSTANCE;
        if (!style.appliesTo(this)) return;
        style.drawBackground(context, (HandledScreen<?>) (Object) this);
        style.drawInventoryExtras(context, (Screen) (Object) this, mouseX, mouseY);
        ci.cancel();
    }

    @ModifyArg(method = "drawForeground", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I"),
            index = 4, require = 0)
    private int lumen$labelColor(int color) {
        InventoryStyle style = InventoryStyle.INSTANCE;
        return style.appliesTo(this) ? style.labelColor() : color;
    }
}
