package dev.lumen.mixin;

import dev.lumen.modules.visual.Zoom;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public abstract class MouseMixin {

    /** Колёсико во время зума меняет кратность, а не слот хотбара. */
    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void lumen$zoomScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (Zoom.INSTANCE.onScroll(vertical)) ci.cancel();
    }
}
