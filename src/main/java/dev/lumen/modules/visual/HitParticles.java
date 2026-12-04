package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

import java.util.concurrent.ThreadLocalRandom;

/** Частицы вокруг цели при ударе. */
public class HitParticles extends Module {
    public static final HitParticles INSTANCE = new HitParticles();

    public final ModeSetting type = add(new ModeSetting("Частицы", "Криты", "Криты", "Магия", "Сердца", "Огонь", "Души", "Искры", "Звёзды", "Тотем", "Фейерверк"));
    public final NumberSetting count = add(new NumberSetting("Количество", 12, 1, 50, 1));
    public final NumberSetting speed = add(new NumberSetting("Разлёт", 0.25, 0.05, 1.0, 0.05));

    private HitParticles() {
        super("Hit Particles", "Частицы вокруг цели при ударе", Category.VISUAL);
    }

    public ParticleEffect effect() {
        return switch (type.get()) {
            case "Магия" -> ParticleTypes.ENCHANTED_HIT;
            case "Сердца" -> ParticleTypes.HEART;
            case "Огонь" -> ParticleTypes.FLAME;
            case "Души" -> ParticleTypes.SOUL_FIRE_FLAME;
            case "Искры" -> ParticleTypes.ELECTRIC_SPARK;
            case "Звёзды" -> ParticleTypes.END_ROD;
            case "Тотем" -> ParticleTypes.TOTEM_OF_UNDYING;
            case "Фейерверк" -> ParticleTypes.FIREWORK;
            default -> ParticleTypes.CRIT;
        };
    }

    @Override
    public void onAttack(Entity target) {
        if (mc.world == null || !(target instanceof LivingEntity)) return;
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        ParticleEffect fx = effect();
        double s = speed.get();
        for (int i = 0; i < count.getInt(); i++) {
            double x = target.getX() + (rnd.nextDouble() - 0.5) * target.getWidth();
            double y = target.getY() + rnd.nextDouble() * target.getHeight();
            double z = target.getZ() + (rnd.nextDouble() - 0.5) * target.getWidth();
            mc.world.addParticle(fx, x, y, z,
                    (rnd.nextDouble() - 0.5) * s * 2,
                    rnd.nextDouble() * s,
                    (rnd.nextDouble() - 0.5) * s * 2);
        }
    }
}
