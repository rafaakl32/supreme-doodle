package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

import java.util.concurrent.ThreadLocalRandom;

/** Атмосферные частицы в воздухе вокруг игрока. */
public class WorldParticles extends Module {
    public static final WorldParticles INSTANCE = new WorldParticles();

    public final ModeSetting type = add(new ModeSetting("Частицы", "Светлячки", "Светлячки", "Снег", "Пепел", "Пыльца", "Сакура", "Души", "Искры", "Магия", "Сияние", "Ноты"));
    public final NumberSetting amount = add(new NumberSetting("Количество", 4, 1, 20, 1));
    public final NumberSetting radius = add(new NumberSetting("Радиус", 12, 4, 32, 1, " бл."));

    private WorldParticles() {
        super("World Particles", "Красивые частицы в воздухе вокруг вас", Category.VISUAL);
    }

    private ParticleEffect effect() {
        return switch (type.get()) {
            case "Снег" -> ParticleTypes.SNOWFLAKE;
            case "Пепел" -> ParticleTypes.WHITE_ASH;
            case "Пыльца" -> ParticleTypes.SPORE_BLOSSOM_AIR;
            case "Души" -> ParticleTypes.SOUL_FIRE_FLAME;
            case "Искры" -> ParticleTypes.ELECTRIC_SPARK;
            case "Магия" -> ParticleTypes.ENCHANT;
            case "Сияние" -> ParticleTypes.GLOW;
            case "Сакура" -> ParticleTypes.CHERRY_LEAVES;
            case "Ноты" -> ParticleTypes.NOTE;
            default -> ParticleTypes.END_ROD;
        };
    }

    @Override
    public void onTick() {
        if (mc.world == null || mc.player == null || mc.isPaused()) return;
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        ParticleEffect fx = effect();
        double r = radius.get();
        boolean falling = type.is("Снег") || type.is("Пепел") || type.is("Сакура");
        for (int i = 0; i < amount.getInt(); i++) {
            double x = mc.player.getX() + (rnd.nextDouble() * 2 - 1) * r;
            double y = mc.player.getY() + rnd.nextDouble() * (falling ? 10 : 6) - (falling ? 0 : 1);
            double z = mc.player.getZ() + (rnd.nextDouble() * 2 - 1) * r;
            double vx = (rnd.nextDouble() - 0.5) * 0.02;
            double vy = falling ? -0.03 - rnd.nextDouble() * 0.03 : (rnd.nextDouble() - 0.3) * 0.02;
            double vz = (rnd.nextDouble() - 0.5) * 0.02;
            mc.world.addParticle(fx, x, y, z, vx, vy, vz);
        }
    }
}
