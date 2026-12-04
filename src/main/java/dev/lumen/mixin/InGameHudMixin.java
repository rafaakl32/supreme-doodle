package dev.lumen.mixin;

import dev.lumen.modules.hud.Crosshair;
import dev.lumen.modules.hud.CustomHotbar;
import dev.lumen.modules.hud.EffectsHud;
import dev.lumen.modules.visual.RenderTweaks;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {

    @Inject(method = "renderStatusEffectOverlay", at = @At("HEAD"), cancellable = true)
    private void lumen$hideEffects(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (EffectsHud.hideVanilla()) ci.cancel();
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void lumen$crosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (Crosshair.replacesVanilla()) ci.cancel();
    }

    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
    private void lumen$hotbar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (CustomHotbar.active()) ci.cancel();
    }

    @Inject(method = "renderVignetteOverlay", at = @At("HEAD"), cancellable = true)
    private void lumen$vignette(DrawContext context, Entity entity, CallbackInfo ci) {
        if (RenderTweaks.vignette()) ci.cancel();
    }

    @Inject(method = "renderOverlay", at = @At("HEAD"), cancellable = true)
    private void lumen$pumpkin(DrawContext context, Identifier texture, float opacity, CallbackInfo ci) {
        if (RenderTweaks.pumpkin() && texture.getPath().contains("pumpkin")) ci.cancel();
    }

    @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true)
    private void lumen$portal(DrawContext context, float nauseaStrength, CallbackInfo ci) {
        if (RenderTweaks.portal()) ci.cancel();
    }
}
