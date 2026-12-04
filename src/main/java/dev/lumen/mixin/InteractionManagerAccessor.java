package dev.lumen.mixin;

import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Прогресс ломания блока — для эффекта Break Progress. */
@Mixin(ClientPlayerInteractionManager.class)
public interface InteractionManagerAccessor {
    @Accessor("currentBreakingProgress")
    float lumen$getProgress();

    @Accessor("currentBreakingPos")
    BlockPos lumen$getPos();

    @Accessor("breakingBlock")
    boolean lumen$isBreaking();
}
