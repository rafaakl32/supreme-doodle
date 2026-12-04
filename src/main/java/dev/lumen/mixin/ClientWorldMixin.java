package dev.lumen.mixin;

import dev.lumen.modules.visual.WorldCustomizer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.class)
public abstract class ClientWorldMixin {

    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void lumen$sky(Vec3d cameraPos, float tickDelta, CallbackInfoReturnable<Integer> cir) {
        WorldCustomizer w = WorldCustomizer.INSTANCE;
        if (!w.isEnabled() || !w.skyColorOn.on()) return;
        // сохраняем тёмное небо ночью: умножаем свой цвет на яркость ванильного
        int vanilla = cir.getReturnValue();
        float bright = Math.max(((vanilla >> 16) & 0xFF), Math.max((vanilla >> 8) & 0xFF, vanilla & 0xFF)) / 255f;
        int c = w.skyColor.get();
        int r = Math.round(((c >> 16) & 0xFF) * bright);
        int g = Math.round(((c >> 8) & 0xFF) * bright);
        int b = Math.round((c & 0xFF) * bright);
        cir.setReturnValue((vanilla & 0xFF000000) | (r << 16) | (g << 8) | b);
    }
}
