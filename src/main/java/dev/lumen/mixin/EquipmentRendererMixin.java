package dev.lumen.mixin;

import dev.lumen.modules.visual.ArmorDurability;
import net.minecraft.client.model.Model;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.equipment.EquipmentModel;
import net.minecraft.client.render.entity.equipment.EquipmentRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Подмешиваем цвет прочности к каждому слою брони. */
@Mixin(EquipmentRenderer.class)
public abstract class EquipmentRendererMixin {
    private static final String RENDER = "render(Lnet/minecraft/client/render/entity/equipment/EquipmentModel$LayerType;"
            + "Lnet/minecraft/registry/RegistryKey;Lnet/minecraft/client/model/Model;Lnet/minecraft/item/ItemStack;"
            + "Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;"
            + "ILnet/minecraft/util/Identifier;)V";

    @Inject(method = RENDER, at = @At("HEAD"))
    private void lumen$stack(EquipmentModel.LayerType layerType, RegistryKey<?> assetKey, Model model, ItemStack stack,
                             MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, Identifier texture, CallbackInfo ci) {
        ArmorDurability.setStack(stack);
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/model/Model;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;III)V"),
            index = 4)
    private int lumen$tint(int color) {
        return ArmorDurability.tint(color);
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/model/Model;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;III)V"),
            index = 2, require = 0)
    private int lumen$light(int light) {
        return ArmorDurability.light(light);
    }

    /** Яркий режим: подменяем текстуру слоя на «отбелённую», чтобы цвет был чистым. */
    @ModifyArg(method = RENDER, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/RenderLayer;getArmorCutoutNoCull(Lnet/minecraft/util/Identifier;)Lnet/minecraft/client/render/RenderLayer;"),
            index = 0, require = 0)
    private Identifier lumen$texture(Identifier texture) {
        return ArmorDurability.texture(texture);
    }
}
