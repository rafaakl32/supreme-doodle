package dev.lumen.mixin;

import dev.lumen.modules.visual.ArmorDurability;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Отмечаем, чью броню сейчас рисуют, — для окраски по прочности. */
@Mixin(ArmorFeatureRenderer.class)
public abstract class ArmorFeatureRendererMixin {

    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V",
            at = @At("HEAD"))
    private void lumen$begin(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, BipedEntityRenderState state,
                             float limbAngle, float limbDistance, CallbackInfo ci) {
        ArmorDurability.beginEntity(state, false);
    }

    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V",
            at = @At("RETURN"))
    private void lumen$end(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, BipedEntityRenderState state,
                           float limbAngle, float limbDistance, CallbackInfo ci) {
        ArmorDurability.endEntity();
    }
}
