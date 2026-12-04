package dev.lumen.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

/** Общая «цель» для Target ESP и Target HUD: последний ударенный или тот, на кого смотрим. */
public final class Targets {
    private static LivingEntity lastAttacked;
    private static long lastAttackTime;

    private Targets() {
    }

    public static void onAttack(Entity e) {
        if (e instanceof LivingEntity living) {
            lastAttacked = living;
            lastAttackTime = System.currentTimeMillis();
        }
    }

    /** Последний ударенный живой противник не старше maxAgeMs, иначе тот, на кого направлен прицел. */
    public static LivingEntity current(long maxAgeMs, boolean allowCrosshair) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return null;
        if (lastAttacked != null) {
            boolean fresh = System.currentTimeMillis() - lastAttackTime < maxAgeMs;
            boolean valid = lastAttacked.isAlive() && !lastAttacked.isRemoved() && lastAttacked.getWorld() == mc.world
                    && lastAttacked.squaredDistanceTo(mc.player) < 24 * 24;
            if (fresh && valid) return lastAttacked;
        }
        if (allowCrosshair) {
            HitResult hit = mc.crosshairTarget;
            if (hit instanceof EntityHitResult ehr && ehr.getEntity() instanceof LivingEntity living && living.isAlive()) {
                return living;
            }
        }
        return null;
    }

    public static long lastAttackTime() {
        return lastAttackTime;
    }

    private static long lastHurtTime;

    /** Вызывается каждый тик: запоминаем, когда игрок получал урон. */
    public static void tick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && mc.player.hurtTime > 0) lastHurtTime = System.currentTimeMillis();
    }

    /** Был ли бой (удар по игроку или от игрока) за последние ms миллисекунд. */
    public static boolean inCombat(long ms) {
        long now = System.currentTimeMillis();
        boolean attackedPlayer = lastAttacked instanceof net.minecraft.entity.player.PlayerEntity && now - lastAttackTime < ms;
        return attackedPlayer || now - lastHurtTime < ms;
    }
}
