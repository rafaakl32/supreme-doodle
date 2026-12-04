package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.modules.client.Theme;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ColorSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import dev.lumen.util.Targets;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

/** Подсветка текущей цели: кольцо, «призраки» или маркер. */
public class TargetESP extends Module {
    public static final TargetESP INSTANCE = new TargetESP();

    public final ModeSetting mode = add(new ModeSetting("Режим", "Кольцо", "Кольцо", "Призраки", "Орбиты", "Маркер"));
    public final BoolSetting crosshair = add(new BoolSetting("Цель по прицелу", false));
    public final NumberSetting speed = add(new NumberSetting("Скорость", 1.0, 0.2, 3.0, 0.1, "x"));
    public final NumberSetting size = add(new NumberSetting("Размер", 1.0, 0.5, 2.0, 0.05, "x"));
    public final BoolSetting themed = add(new BoolSetting("Цвет клиента", true));
    public final ColorSetting color = add(new ColorSetting("Цвет", 0xFFFF4F6D).visibleIf(() -> !INSTANCE.themed.on()));

    private LivingEntity shown;
    private float alpha;

    private TargetESP() {
        super("Target ESP", "Эффект вокруг противника, по которому вы бьёте", Category.VISUAL);
    }

    private int col(int offset) {
        return themed.on() ? Theme.color(offset) : color.get();
    }

    @Override
    public void onRender3D(R3D r) {
        LivingEntity target = Targets.current(4000, crosshair.on());
        if (target != null && target != mc.player) shown = target;
        alpha = Anim.approach(alpha, target != null ? 1f : 0f, 10f, Anim.dt());
        if (shown == null || alpha < 0.01f) {
            if (alpha < 0.01f) shown = null;
            return;
        }
        LivingEntity e = shown;
        Vec3d p = e.getLerpedPos(r.tickDelta);
        double time = System.currentTimeMillis() / 1000.0 * speed.get();
        switch (mode.get()) {
            case "Призраки" -> ghosts(r, e, p, time);
            case "Маркер" -> marker(r, e, p, time);
            case "Орбиты" -> orbits(r, e, p, time);
            default -> ring(r, e, p, time);
        }
    }

    private void ring(R3D r, LivingEntity e, Vec3d p, double time) {
        double h = e.getHeight();
        double radius = e.getWidth() * 0.85 * size.get();
        double wave = (Math.sin(time * 2.2) + 1) / 2; // 0..1
        double y = p.y + wave * h;
        double dir = Math.cos(time * 2.2) > 0 ? -1 : 1; // хвост тянется против движения
        double tail = 0.35 * size.get();
        float a = alpha;
        r.band(p.x, y, p.z, radius, tail * dir, 48,
                t -> ColorUtil.fade(col((int) (t * 360)), 0.55f * a),
                t -> ColorUtil.fade(col((int) (t * 360)), 0f), true);
        r.ring(p.x, y, p.z, radius - 0.02, radius + 0.02, 48,
                t -> ColorUtil.fade(col((int) (t * 360)), a),
                t -> ColorUtil.fade(col((int) (t * 360)), a), true);
    }

    private void ghosts(R3D r, LivingEntity e, Vec3d p, double time) {
        double radius = e.getWidth() * 0.9 * size.get();
        double h = e.getHeight();
        float a = alpha;
        for (int g = 0; g < 3; g++) {
            double phase = g * Math.PI * 2 / 3;
            int trail = 14;
            for (int i = trail; i >= 0; i--) {
                double tt = time * 3.0 - i * 0.06;
                double ang = tt + phase;
                double yy = p.y + h * 0.5 + Math.sin(tt * 1.3 + phase) * h * 0.45;
                double x = p.x + Math.cos(ang) * radius;
                double z = p.z + Math.sin(ang) * radius;
                float k = 1f - i / (float) (trail + 1);
                int c = col(g * 120 + i * 8);
                double s = (0.06 + 0.16 * k) * size.get();
                r.glowDot(x, yy, z, s, ColorUtil.fade(c, 0.85f * k * a), ColorUtil.withAlpha(c, 0), 10);
            }
        }
    }

    /** Три наклонные орбиты, как у атома, с бегущими огоньками. */
    private void orbits(R3D r, LivingEntity e, Vec3d p, double time) {
        double radius = e.getWidth() * 1.05 * size.get();
        Vec3d c = p.add(0, e.getHeight() * 0.5, 0);
        float a = alpha;
        for (int k = 0; k < 3; k++) {
            double tilt = Math.toRadians(55);
            double spin = time * 0.6 + k * Math.PI * 2 / 3;
            java.util.List<Vec3d> pts = new java.util.ArrayList<>();
            int seg = 48;
            for (int i = 0; i <= seg; i++) {
                double ang = i / (double) seg * Math.PI * 2;
                pts.add(c.add(orbitPoint(ang, radius, tilt, spin)));
            }
            int base = col(k * 120);
            r.polyline(pts, t -> ColorUtil.fade(base, 0.55f * a));
            for (int j = 0; j < 6; j++) {
                double ang = time * 2.4 + k - j * 0.09;
                Vec3d dot = c.add(orbitPoint(ang, radius, tilt, spin));
                float fade = 1f - j / 6f;
                r.glowDot(dot.x, dot.y, dot.z, (0.05 + 0.08 * fade) * size.get(), ColorUtil.fade(col(k * 120 + j * 10), fade * a), ColorUtil.withAlpha(base, 0), 10);
            }
        }
    }

    private static Vec3d orbitPoint(double ang, double radius, double tilt, double spin) {
        double x = Math.cos(ang) * radius, z = Math.sin(ang) * radius;
        double y = z * Math.sin(tilt);
        z = z * Math.cos(tilt);
        double rx = x * Math.cos(spin) - z * Math.sin(spin);
        double rz = x * Math.sin(spin) + z * Math.cos(spin);
        return new Vec3d(rx, y, rz);
    }

    private void marker(R3D r, LivingEntity e, Vec3d p, double time) {
        double y = p.y + e.getHeight() * 0.55;
        float a = alpha;
        double s = e.getWidth() * 0.55 * size.get();
        double rot = time * 1.6;
        float pulse = (float) (0.85 + 0.15 * Math.sin(time * 6));
        int c = col(0);
        r.screenRing(p.x, y, p.z, s * 0.82 * pulse, s * pulse, rot, 4,
                t -> ColorUtil.fade(col((int) (t * 360)), a), true);
        r.screenDiamond(p.x, y, p.z, s * 0.18, -rot * 2, ColorUtil.fade(c, 0.9f * a), true);
        r.glowDot(p.x, y, p.z, s * 0.9, ColorUtil.fade(c, 0.18f * a), ColorUtil.withAlpha(c, 0), 20);
    }
}
