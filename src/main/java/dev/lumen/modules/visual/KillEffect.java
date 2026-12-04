package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.util.Targets;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import java.util.concurrent.ThreadLocalRandom;

/** Эффект при убийстве противника: молния, взрыв частиц или души (видите только вы). */
public class KillEffect extends Module {
    public static final KillEffect INSTANCE = new KillEffect();

    public final ModeSetting effect = add(new ModeSetting("Эффект", "Молния", "Молния", "Взрыв", "Души", "Тотем", "Сердца"));
    public final BoolSetting playersOnly = add(new BoolSetting("Только игроки", true));
    public final BoolSetting sound = add(new BoolSetting("Звук", true));

    private LivingEntity tracked;

    private KillEffect() {
        super("Kill Effect", "Красивый эффект, когда вы убиваете противника", Category.VISUAL);
    }

    @Override
    public void onAttack(Entity target) {
        if (target instanceof LivingEntity living) tracked = living;
    }

    @Override
    public void onTick() {
        if (tracked == null || mc.world == null) return;
        if (System.currentTimeMillis() - Targets.lastAttackTime() > 3000) {
            tracked = null;
            return;
        }
        if (tracked.isDead() || tracked.getHealth() <= 0) {
            if (!playersOnly.on() || tracked instanceof PlayerEntity) play(tracked.getPos(), tracked.getHeight());
            tracked = null;
        }
    }

    private void play(Vec3d pos, float height) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        switch (effect.get()) {
            case "Молния" -> {
                LightningEntity bolt = new LightningEntity(EntityType.LIGHTNING_BOLT, mc.world);
                bolt.setCosmetic(true);
                bolt.setId(dev.lumen.Lumen.nextFakeId());
                bolt.setPosition(pos);
                mc.world.addEntity(bolt);
                if (sound.on()) mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.2f, 0.5f));
            }
            default -> {
                ParticleEffect fx = switch (effect.get()) {
                    case "Души" -> ParticleTypes.SOUL_FIRE_FLAME;
                    case "Тотем" -> ParticleTypes.TOTEM_OF_UNDYING;
                    case "Сердца" -> ParticleTypes.HEART;
                    default -> ParticleTypes.END_ROD;
                };
                int n = effect.is("Сердца") ? 14 : 60;
                for (int i = 0; i < n; i++) {
                    double a = r.nextDouble() * Math.PI * 2, up = r.nextDouble();
                    double sp = 0.12 + r.nextDouble() * 0.25;
                    mc.world.addParticle(fx, pos.x, pos.y + height * 0.5, pos.z,
                            Math.cos(a) * sp, up * 0.3, Math.sin(a) * sp);
                }
                if (effect.is("Взрыв")) mc.world.addParticle(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y + 0.5, pos.z, 0, 0, 0);
                if (sound.on()) mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.4f, 0.6f));
            }
        }
    }
}
