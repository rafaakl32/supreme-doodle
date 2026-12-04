package dev.lumen.mixin;

import dev.lumen.modules.visual.AspectRatio;
import dev.lumen.modules.visual.RenderTweaks;
import dev.lumen.modules.visual.Zoom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void lumen$noHurtCam(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (RenderTweaks.hurtCam()) ci.cancel();
    }

    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void lumen$noBob(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (RenderTweaks.bob()) ci.cancel();
    }

    @Inject(method = "showFloatingItem", at = @At("HEAD"), cancellable = true)
    private void lumen$noTotem(ItemStack floatingItem, CallbackInfo ci) {
        if (RenderTweaks.totem()) ci.cancel();
    }

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void lumen$zoom(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        if (!changingFov) return;
        float mult = Zoom.INSTANCE.fovMultiplier();
        if (mult != 1f) cir.setReturnValue(cir.getReturnValue() * mult);
    }

    @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"), cancellable = true)
    private void lumen$aspect(float fovDegrees, CallbackInfoReturnable<Matrix4f> cir) {
        if (!AspectRatio.INSTANCE.isEnabled()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        int w = mc.getWindow().getFramebufferWidth();
        int h = mc.getWindow().getFramebufferHeight();
        if (w <= 0 || h <= 0) return;
        float real = w / (float) h;
        float target = AspectRatio.INSTANCE.ratio();
        Matrix4f m = cir.getReturnValue();
        m.m00(m.m00() * real / target);
        cir.setReturnValue(m);
    }
}
