package dev.lumen.mixin;

import dev.lumen.modules.visual.Animations;
import dev.lumen.modules.visual.Freelook;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Camera.class)
public abstract class CameraMixin {

    /** Freelook: подменяем поворот камеры (первый вызов setRotation в update). */
    @ModifyArg(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V", ordinal = 0), index = 0)
    private float lumen$freeYaw(float yaw) {
        return Freelook.INSTANCE.isActive() ? Freelook.INSTANCE.getYaw() : yaw;
    }

    @ModifyArg(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V", ordinal = 0), index = 1)
    private float lumen$freePitch(float pitch) {
        return Freelook.INSTANCE.isActive() ? Freelook.INSTANCE.getPitch() : pitch;
    }

    /** Дистанция и плавный выезд камеры от третьего лица. */
    @ModifyArg(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;clipToSpace(F)F"), index = 0)
    private float lumen$distance(float distance) {
        return Animations.INSTANCE.isEnabled() ? Animations.INSTANCE.cameraDistance(distance) : distance;
    }
}
