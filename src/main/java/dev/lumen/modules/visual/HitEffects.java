package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.ColorScheme;
import dev.lumen.module.Module;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Красивые эффекты удара: светящиеся искры со шлейфом, вспышка, ударная волна,
 * осколки, молнии и звёзды. Всё рисуется своим светящимся рендером, без ванильных частиц.
 */
public class HitEffects extends Module {
    public static final HitEffects INSTANCE = new HitEffects();

    public final ModeSetting style = add(new ModeSetting("Эффект", "Сияние",
            "Сияние", "Ударная волна", "Осколки", "Молнии", "Звёзды", "Всё сразу"));
    public final ColorScheme colors = new ColorScheme(this);
    public final NumberSetting size = add(new NumberSetting("Размер", 1.0, 0.4, 2.5, 0.05, "x"));
    public final NumberSetting count = add(new NumberSetting("Количество искр", 16, 4, 48, 1));
    public final NumberSetting duration = add(new NumberSetting("Длительность", 650, 250, 1500, 25, " мс"));
    public final NumberSetting brightness = add(new NumberSetting("Яркость", 100, 30, 100, 5, "%"));
    public final BoolSetting critBoost = add(new BoolSetting("Крит — сильнее", true));
    public final BoolSetting gravity = add(new BoolSetting("Гравитация искр", true));
    public final BoolSetting flash = add(new BoolSetting("Вспышка в центре", true));
    public final BoolSetting playersOnly = add(new BoolSetting("Только по игрокам", false));

    private static final int SPARK = 0, SHARD = 1, STAR = 2;

    private static final class Particle {
        Vec3d pos, vel;
        final List<Vec3d> trail = new ArrayList<>();
        float age, life, size, rot, spin;
        int kind, colorOffset;
    }

    private record Burst(Vec3d pos, long start, float power, int seed, String style) {
    }

    private final List<Particle> particles = new ArrayList<>();
    private final List<Burst> bursts = new ArrayList<>();

    private HitEffects() {
        super("Hit Effects", "Яркие эффекты удара: искры со шлейфом, волна, осколки, молнии", Category.VISUAL);
    }

    @Override
    public void onDisable() {
        particles.clear();
        bursts.clear();
    }

    @Override
    public void onAttack(Entity target) {
        if (mc.player == null || !(target instanceof LivingEntity)) return;
        if (playersOnly.on() && !(target instanceof PlayerEntity)) return;
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        Vec3d center = target.getPos().add(0, target.getHeight() * 0.6, 0);
        Vec3d toPlayer = mc.player.getEyePos().subtract(center).normalize();
        center = center.add(toPlayer.multiply(target.getWidth() * 0.55));

        boolean crit = mc.player.fallDistance > 0 && !mc.player.isOnGround() && !mc.player.isClimbing() && !mc.player.isTouchingWater();
        float power = critBoost.on() && crit ? 1.45f : 1f;
        String st = style.get();
        if (st.equals("Всё сразу")) {
            String[] all = {"Сияние", "Ударная волна", "Осколки", "Молнии", "Звёзды"};
            for (String s : all) spawn(center, toPlayer, power * 0.8f, s, rnd);
        } else {
            spawn(center, toPlayer, power, st, rnd);
        }
        while (particles.size() > 400) particles.remove(0);
        while (bursts.size() > 24) bursts.remove(0);
    }

    private void spawn(Vec3d c, Vec3d toPlayer, float power, String st, ThreadLocalRandom rnd) {
        bursts.add(new Burst(c, System.currentTimeMillis(), power, rnd.nextInt(1 << 20), st));
        int n = Math.round(count.getInt() * power);
        double sz = size.get() * power;
        switch (st) {
            case "Сияние" -> {
                for (int i = 0; i < n; i++) {
                    Vec3d dir = randomDir(rnd).add(toPlayer.multiply(0.35)).normalize();
                    addParticle(c, dir.multiply((2.2 + rnd.nextDouble() * 3.2) * sz), SPARK,
                            (float) (0.05 * sz), 0.45f + rnd.nextFloat() * 0.45f, rnd);
                }
            }
            case "Осколки" -> {
                for (int i = 0; i < Math.max(6, n * 2 / 3); i++) {
                    Vec3d dir = randomDir(rnd).add(0, 0.4, 0).normalize();
                    addParticle(c, dir.multiply((1.6 + rnd.nextDouble() * 2.4) * sz), SHARD,
                            (float) ((0.06 + rnd.nextDouble() * 0.07) * sz), 0.6f + rnd.nextFloat() * 0.5f, rnd);
                }
            }
            case "Звёзды" -> {
                for (int i = 0; i < Math.max(5, n / 2); i++) {
                    Vec3d dir = randomDir(rnd);
                    addParticle(c, dir.multiply((0.8 + rnd.nextDouble() * 1.6) * sz), STAR,
                            (float) ((0.08 + rnd.nextDouble() * 0.08) * sz), 0.7f + rnd.nextFloat() * 0.5f, rnd);
                }
            }
            case "Ударная волна" -> {
                for (int i = 0; i < n / 2; i++) {
                    double a = rnd.nextDouble() * Math.PI * 2;
                    Vec3d dir = new Vec3d(Math.cos(a), 0.15 + rnd.nextDouble() * 0.2, Math.sin(a));
                    addParticle(c, dir.multiply((2.5 + rnd.nextDouble() * 1.5) * sz), SPARK,
                            (float) (0.035 * sz), 0.35f + rnd.nextFloat() * 0.25f, rnd);
                }
            }
            default -> {
            }
        }
    }

    private void addParticle(Vec3d pos, Vec3d vel, int kind, float size, float life, ThreadLocalRandom rnd) {
        Particle p = new Particle();
        p.pos = pos;
        p.vel = vel;
        p.kind = kind;
        p.size = size;
        p.life = life * (float) (duration.get() / 650.0);
        p.rot = rnd.nextFloat() * 6.28f;
        p.spin = (rnd.nextFloat() - 0.5f) * 14f;
        p.colorOffset = rnd.nextInt(360);
        particles.add(p);
    }

    private static Vec3d randomDir(ThreadLocalRandom rnd) {
        double u = rnd.nextDouble() * 2 - 1, a = rnd.nextDouble() * Math.PI * 2;
        double s = Math.sqrt(1 - u * u);
        return new Vec3d(s * Math.cos(a), u, s * Math.sin(a));
    }

    private int col(int offset, float alpha) {
        return ColorUtil.fade(colors.color(offset), alpha * brightness.getFloat() / 100f);
    }

    @Override
    public void onRender3D(R3D r) {
        float dt = Math.min(0.05f, Anim.dt());
        long now = System.currentTimeMillis();
        double dur = duration.get();

        // ---- вспышки, кольца, молнии
        Iterator<Burst> bi = bursts.iterator();
        while (bi.hasNext()) {
            Burst b = bi.next();
            float t = (float) ((now - b.start) / dur);
            if (t >= 1f) {
                bi.remove();
                continue;
            }
            double sz = size.get() * b.power;
            float fade = 1f - Anim.easeInOutQuad(t);
            Vec3d p = b.pos;
            if (flash.on() && t < 0.35f) {
                float ft = t / 0.35f;
                float fa = (1f - ft) * (1f - ft);
                r.glowDot(p.x, p.y, p.z, sz * (0.25 + 0.35 * Anim.easeOutCubic(ft)), col(0, fa), col(0, 0), 24);
                r.glowDot(p.x, p.y, p.z, sz * 0.12 * (1 - ft), ColorUtil.fade(0xFFFFFFFF, fa), ColorUtil.fade(0xFFFFFFFF, 0), 16);
            }
            switch (b.style) {
                case "Сияние" -> {
                    double rad = sz * (0.2 + 0.7 * Anim.easeOutCubic(t));
                    double th = 0.05 * sz * fade + 0.01;
                    r.screenRing(p.x, p.y, p.z, rad - th, rad, b.seed, 48, k -> col((int) (k * 360), fade), true);
                }
                case "Ударная волна" -> {
                    float e = Anim.easeOutCubic(t);
                    double rad = sz * (0.3 + 1.4 * e);
                    double th = 0.12 * sz * fade + 0.01;
                    r.ring(p.x, p.y - 0.25, p.z, rad - th, rad, 64, k -> col((int) (k * 360), 0), k -> col((int) (k * 360), fade), true);
                    r.ring(p.x, p.y - 0.25, p.z, Math.max(0, rad - th * 3), rad - th, 64, k -> col((int) (k * 360), 0), k -> col((int) (k * 360), fade * 0.5f), true);
                    double rad2 = sz * (0.15 + 0.8 * e);
                    r.screenRing(p.x, p.y, p.z, rad2 - 0.04 * sz * fade - 0.005, rad2, 0, 48, k -> col(180 + (int) (k * 360), fade), true);
                }
                case "Осколки" -> {
                    double rad = sz * (0.15 + 0.55 * Anim.easeOutCubic(t));
                    r.screenRing(p.x, p.y, p.z, rad * 0.9, rad, b.seed, 6, k -> col((int) (k * 360), fade), true);
                }
                case "Молнии" -> drawLightning(r, b, t, sz);
                case "Звёзды" -> {
                    float s = Anim.easeOutBack(Math.min(1f, t * 3f)) * (1f - t);
                    star(r, p, 0.35 * sz * s, t * 2f, col(0, fade));
                }
                default -> {
                }
            }
        }

        // ---- частицы
        Iterator<Particle> pi = particles.iterator();
        while (pi.hasNext()) {
            Particle p = pi.next();
            p.age += dt;
            if (p.age >= p.life) {
                pi.remove();
                continue;
            }
            p.trail.add(0, p.pos);
            if (p.trail.size() > 7) p.trail.remove(p.trail.size() - 1);
            double drag = Math.pow(p.kind == STAR ? 0.08 : 0.04, dt);
            p.vel = p.vel.multiply(drag);
            if (gravity.on() && p.kind != STAR) p.vel = p.vel.add(0, -6.5 * dt, 0);
            p.pos = p.pos.add(p.vel.multiply(dt));
            p.rot += p.spin * dt;
            float t = p.age / p.life;
            float a = (1f - t) * (1f - t * 0.3f);
            switch (p.kind) {
                case SPARK -> {
                    List<Vec3d> pts = new ArrayList<>(p.trail.size() + 1);
                    pts.add(p.pos);
                    pts.addAll(p.trail);
                    int off = p.colorOffset;
                    r.beam(pts, p.size, k -> col(off, a * (1f - k)), true);
                    r.glowDot(p.pos.x, p.pos.y, p.pos.z, p.size * 1.6, col(off, a), col(off, 0), 10);
                }
                case SHARD -> {
                    double s = p.size * (1f - t * 0.5f);
                    r.screenDiamond(p.pos.x, p.pos.y, p.pos.z, s, p.rot, col(p.colorOffset, a), true);
                    r.screenDiamond(p.pos.x, p.pos.y, p.pos.z, s * 0.45, p.rot, ColorUtil.fade(0xFFFFFFFF, a * 0.8f), true);
                }
                case STAR -> {
                    float tw = 0.65f + 0.35f * (float) Math.sin(p.age * 18 + p.colorOffset);
                    star(r, p.pos, p.size * tw * (1f - t * 0.4f), p.rot, col(p.colorOffset, a));
                }
                default -> {
                }
            }
        }
    }

    /** Четырёхлучевая звезда-блик. */
    private void star(R3D r, Vec3d c, double s, double rot, int color) {
        if (s <= 0.001) return;
        Vec3d a1 = r.right.multiply(Math.cos(rot)).add(r.up.multiply(Math.sin(rot)));
        Vec3d a2 = r.right.multiply(-Math.sin(rot)).add(r.up.multiply(Math.cos(rot)));
        int clear = ColorUtil.withAlpha(color, 0);
        double w = s * 0.16;
        for (Vec3d axis : new Vec3d[]{a1, a2}) {
            Vec3d side = axis == a1 ? a2 : a1;
            Vec3d tip1 = c.add(axis.multiply(s)), tip2 = c.subtract(axis.multiply(s));
            r.quad4(tip1, c.add(side.multiply(w)), tip2, c.subtract(side.multiply(w)), clear, color, clear, color, true);
        }
        r.glowDot(c.x, c.y, c.z, s * 0.35, color, clear, 12);
    }

    /** Ломаные электрические разряды из точки удара. */
    private void drawLightning(R3D r, Burst b, float t, double sz) {
        if (t > 0.7f) return;
        float a = 1f - t / 0.7f;
        // молния «мерцает»: каждые ~45 мс новая форма
        long frame = (System.currentTimeMillis() - b.start) / 45;
        java.util.Random rnd = new java.util.Random(b.seed * 31L + frame);
        int arcs = 5 + Math.round(3 * b.power);
        for (int i = 0; i < arcs; i++) {
            Vec3d dir = new Vec3d(rnd.nextGaussian(), rnd.nextGaussian() * 0.7, rnd.nextGaussian()).normalize();
            double len = sz * (0.6 + rnd.nextDouble() * 0.7) * (0.5 + 0.5 * Anim.easeOutCubic(Math.min(1f, t * 4f)));
            List<Vec3d> pts = new ArrayList<>();
            Vec3d cur = b.pos;
            pts.add(cur);
            int seg = 6;
            for (int s = 1; s <= seg; s++) {
                Vec3d next = b.pos.add(dir.multiply(len * s / seg))
                        .add((rnd.nextDouble() - 0.5) * 0.18 * sz, (rnd.nextDouble() - 0.5) * 0.18 * sz, (rnd.nextDouble() - 0.5) * 0.18 * sz);
                pts.add(next);
            }
            int off = i * 47;
            r.beam(pts, 0.06 * sz, k -> col(off, a * (1f - k * 0.7f)), true);
            r.beam(pts, 0.018 * sz, k -> ColorUtil.fade(0xFFFFFFFF, a * (1f - k)), true);
        }
    }
}
