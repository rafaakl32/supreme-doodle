package dev.lumen.mixin;

import dev.lumen.modules.visual.Fluid;
import dev.lumen.modules.visual.WorldCustomizer;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import net.minecraft.client.render.FogShape;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BackgroundRenderer.class)
public abstract class BackgroundRendererMixin {

    /** Слепоту и тьму не трогаем — это игровые эффекты, а не просто визуал. */
    private static boolean lumen$blinded(Camera camera) {
        Entity e = camera.getFocusedEntity();
        return e instanceof LivingEntity living
                && (living.hasStatusEffect(StatusEffects.BLINDNESS) || living.hasStatusEffect(StatusEffects.DARKNESS));
    }

    @Inject(method = "applyFog", at = @At("RETURN"), cancellable = true)
    private static void lumen$fog(CallbackInfoReturnable<Fog> cir) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.gameRenderer == null) return;
        Camera camera = mc.gameRenderer.getCamera();
        if (camera == null || lumen$blinded(camera)) return;
        Fog fog = cir.getReturnValue();
        if (fog == null) return;
        float vd = mc.gameRenderer.getViewDistance();
        CameraSubmersionType sub = camera.getSubmersionType();

        if (sub != CameraSubmersionType.NONE) {
            if (Fluid.INSTANCE.clears(sub)) {
                float start = vd - Math.max(4f, Math.min(64f, vd / 10f));
                cir.setReturnValue(new Fog(start, vd, FogShape.CYLINDER, fog.red(), fog.green(), fog.blue(), fog.alpha()));
            }
            return;
        }

        WorldCustomizer w = WorldCustomizer.INSTANCE;
        if (!w.isEnabled() || w.fog.is("Ванильный")) return;
        if (w.fog.is("Без тумана")) {
            cir.setReturnValue(new Fog(vd * 4f, vd * 5f, fog.shape(), fog.red(), fog.green(), fog.blue(), fog.alpha()));
        } else {
            float start = vd * w.fogStart.getFloat() / 100f;
            float end = Math.max(start + 1f, vd * w.fogEnd.getFloat() / 100f);
            cir.setReturnValue(new Fog(start, end, fog.shape(), fog.red(), fog.green(), fog.blue(), fog.alpha()));
        }
    }

    @Inject(method = "getFogColor", at = @At("RETURN"), cancellable = true)
    private static void lumen$fogColor(CallbackInfoReturnable<Vector4f> cir) {
        WorldCustomizer w = WorldCustomizer.INSTANCE;
        if (!w.isEnabled() || !w.fogColorOn.on()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        Camera camera = mc.gameRenderer == null ? null : mc.gameRenderer.getCamera();
        if (camera == null || camera.getSubmersionType() != CameraSubmersionType.NONE || lumen$blinded(camera)) return;
        Vector4f v = cir.getReturnValue();
        if (v == null) return;
        // яркость берём из ванильного цвета, чтобы ночью туман оставался тёмным
        float bright = Math.max(v.x, Math.max(v.y, v.z));
        int c = w.fogColorValue();
        cir.setReturnValue(new Vector4f(((c >> 16) & 0xFF) / 255f * bright, ((c >> 8) & 0xFF) / 255f * bright, (c & 0xFF) / 255f * bright, v.w));
    }
}
