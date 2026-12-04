package dev.lumen.mixin;

import dev.lumen.modules.visual.ArmorDurability;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.ElytraFeatureRenderer;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** То же для элитры: она тоже ломается, и в ПвП это важно видеть. */
@Mixin(ElytraFeatureRenderer.class)
public abstract class ElytraFeatureRendererMixin {

    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V",
            at = @At("HEAD"))
    private void lumen$begin(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, BipedEntityRenderState state,
                             float limbAngle, float limbDistance, CallbackInfo ci) {
        ArmorDurability.beginEntity(state, true);
    }

    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V",
            at = @At("RETURN"))
    private void lumen$end(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, BipedEntityRenderState state,
                           float limbAngle, float limbDistance, CallbackInfo ci) {
        ArmorDurability.endEntity();
    }
}
