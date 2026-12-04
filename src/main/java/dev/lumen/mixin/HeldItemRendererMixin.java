package dev.lumen.mixin;

import dev.lumen.modules.visual.CustomHand;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ModelTransformationMode;
import net.minecraft.util.Arm;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void lumen$handStart(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress,
                                 ItemStack item, float equipProgress, MatrixStack matrices,
                                 VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        matrices.push();
        if (CustomHand.INSTANCE.isEnabled()) CustomHand.INSTANCE.apply(matrices, hand, swingProgress);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void lumen$handEnd(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress,
                               ItemStack item, float equipProgress, MatrixStack matrices,
                               VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        matrices.pop();
    }

    private static final String RENDER_ITEM = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;"
            + "Lnet/minecraft/item/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;"
            + "Lnet/minecraft/client/render/VertexConsumerProvider;I)V";

    /** Размер предмета в руке от первого лица. */
    @Inject(method = RENDER_ITEM, at = @At("HEAD"))
    private void lumen$itemStart(LivingEntity entity, ItemStack stack, ModelTransformationMode mode, boolean leftHanded,
                                 MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        matrices.push();
        if (mode != ModelTransformationMode.FIRST_PERSON_LEFT_HAND && mode != ModelTransformationMode.FIRST_PERSON_RIGHT_HAND) return;
        boolean leftArm = mode == ModelTransformationMode.FIRST_PERSON_LEFT_HAND;
        boolean mainIsLeft = MinecraftClient.getInstance().options.getMainArm().getValue() == Arm.LEFT;
        float s = CustomHand.INSTANCE.itemScale(leftArm == mainIsLeft);
        if (s != 1f) matrices.scale(s, s, s);
    }

    @Inject(method = RENDER_ITEM, at = @At("RETURN"))
    private void lumen$itemEnd(LivingEntity entity, ItemStack stack, ModelTransformationMode mode, boolean leftHanded,
                               MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        matrices.pop();
    }

    /** Третий float-аргумент — swingProgress. */
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), ordinal = 2, argsOnly = true)
    private float lumen$swing(float swingProgress) {
        return CustomHand.INSTANCE.suppressVanillaSwing() ? 0f : swingProgress;
    }

    /** Четвёртый float-аргумент — equipProgress. */
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), ordinal = 3, argsOnly = true)
    private float lumen$equip(float equipProgress) {
        CustomHand h = CustomHand.INSTANCE;
        return h.isEnabled() && h.noEquip.on() ? 0f : equipProgress;
    }
}
