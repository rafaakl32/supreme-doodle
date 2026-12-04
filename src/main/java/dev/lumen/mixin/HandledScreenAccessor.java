package dev.lumen.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Положение и размер окна инвентаря — для своего оформления. */
@Mixin(HandledScreen.class)
public interface HandledScreenAccessor {
    @Accessor("x")
    int lumen$getX();

    @Accessor("y")
    int lumen$getY();

    @Accessor("backgroundWidth")
    int lumen$getBackgroundWidth();

    @Accessor("backgroundHeight")
    int lumen$getBackgroundHeight();
}
