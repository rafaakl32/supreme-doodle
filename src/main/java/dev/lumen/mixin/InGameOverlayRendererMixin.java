package dev.lumen.mixin;

import dev.lumen.modules.visual.Fluid;
import dev.lumen.modules.visual.RenderTweaks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameOverlayRenderer.class)
public abstract class InGameOverlayRendererMixin {

    @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true)
    private static void lumen$noFire(MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        if (RenderTweaks.fire()) {
            ci.cancel();
            return;
        }
        matrices.push();
        float down = RenderTweaks.fireOffset();
        if (down > 0f) matrices.translate(0f, -down, 0f);
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void lumen$fireEnd(MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        matrices.pop();
    }

    /** Прозрачность огня (последний аргумент color(r, g, b, a)). */
    @ModifyArg(method = "renderFireOverlay", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/VertexConsumer;color(FFFF)Lnet/minecraft/client/render/VertexConsumer;"),
            index = 3, require = 0)
    private static float lumen$fireAlpha(float alpha) {
        return alpha * RenderTweaks.fireAlpha();
    }

    @Inject(method = "renderUnderwaterOverlay", at = @At("HEAD"), cancellable = true)
    private static void lumen$noWater(MinecraftClient client, MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        if (Fluid.noOverlay()) ci.cancel();
    }
}
