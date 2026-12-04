package dev.lumen.mixin;

import dev.lumen.modules.client.InventoryStyle;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.Generic3x3ContainerScreen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.HopperScreen;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Свой фон сундуков, шалкеров, воронок и раздатчиков. */
@Mixin({GenericContainerScreen.class, ShulkerBoxScreen.class, HopperScreen.class, Generic3x3ContainerScreen.class})
public abstract class ContainerScreensMixin {

    @Inject(method = "drawBackground", at = @At("HEAD"), cancellable = true)
    private void lumen$background(DrawContext context, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        InventoryStyle style = InventoryStyle.INSTANCE;
        if (!style.appliesTo(this)) return;
        style.drawBackground(context, (HandledScreen<?>) (Object) this);
        ci.cancel();
    }
}
