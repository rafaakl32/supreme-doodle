package dev.lumen.modules.cosmetic;

import dev.lumen.module.Category;
import dev.lumen.module.ColorScheme;
import dev.lumen.module.Module;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Светящийся след за игроком: лента, линия, луч, спираль или искры. */
public class Trails extends Module {
    public static final Trails INSTANCE = new Trails();

    public final ModeSetting mode = add(new ModeSetting("Вид", "Лента", "Лента", "Линия", "Луч", "Спираль", "Искры"));
    public final ColorScheme colors = new ColorScheme(this, "", 0xFF8B5CFF, 0xFF2FD6FF);
    public final NumberSetting length = add(new NumberSetting("Длина", 1200, 300, 4000, 100, " мс"));
    public final NumberSetting height = add(new NumberSetting("Высота ленты", 0.6, 0.1, 2.0, 0.05).visibleIf(() -> INSTANCE.mode.is("Лента")));
    public final NumberSetting width = add(new NumberSetting("Толщина", 0.12, 0.02, 0.5, 0.01).visibleIf(() -> !INSTANCE.mode.is("Лента")));
    public final NumberSetting lift = add(new NumberSetting("Высота от земли", 0.1, 0, 2, 0.05));
    public final NumberSetting opacity = add(new NumberSetting("Яркость", 70, 10, 100, 5, "%"));
    public final BoolSetting firstPerson = add(new BoolSetting("Видно от 1-го лица", false));

    private record Point(Vec3d pos, long time) {
    }

    private final List<Point> points = new ArrayList<>();

    private Trails() {
        super("Trails", "Светящийся след: лента, линия, луч, спираль или искры", Category.COSMETIC);
    }

    @Override
    public void onDisable() {
        points.clear();
    }

    @Override
    public void onRender3D(R3D r) {
        if (mc.player == null) return;
        long now = System.currentTimeMillis();
        Vec3d pos = mc.player.getLerpedPos(r.tickDelta);
        if (points.isEmpty() || points.get(points.size() - 1).pos.squaredDistanceTo(pos) > 0.0025) {
            points.add(new Point(pos, now));
        }
        long maxAge = (long) length.get().doubleValue();
        points.removeIf(p -> now - p.time > maxAge);
        if (points.size() > 600) points.subList(0, points.size() - 600).clear();

        if (mc.options.getPerspective().isFirstPerson() && !firstPerson.on()) return;
        if (points.size() < 2) return;
        float a = opacity.getFloat() / 100f;
        double l = lift.get();

        List<Vec3d> list = new ArrayList<>(points.size());
        for (Point p : points) list.add(p.pos.add(0, l, 0));

        switch (mode.get()) {
            case "Линия" -> {
                r.polyline(list, t -> ColorUtil.fade(colors.color((int) (t * 360)), t * a));
                r.beam(list, width.get() * 0.5, t -> ColorUtil.fade(colors.color((int) (t * 360)), t * a * 0.6f), true);
            }
            case "Луч" -> {
                r.beam(list, width.get() * 2.2, t -> ColorUtil.fade(colors.color((int) (t * 360)), t * a * 0.25f), true);
                r.beam(list, width.get(), t -> ColorUtil.fade(colors.color((int) (t * 360)), t * a), true);
            }
            case "Спираль" -> {
                List<Vec3d> spiral = new ArrayList<>(list.size());
                int n = list.size();
                for (int i = 0; i < n; i++) {
                    double ang = i * 0.35 - now / 200.0;
                    double rad = 0.35 * (i / (double) n);
                    spiral.add(list.get(i).add(Math.cos(ang) * rad, 0.5 + Math.sin(ang * 0.5) * 0.15, Math.sin(ang) * rad));
                }
                r.beam(spiral, width.get(), t -> ColorUtil.fade(colors.color((int) (t * 360)), t * a), true);
            }
            case "Искры" -> {
                int n = list.size();
                for (int i = 0; i < n; i += 2) {
                    Vec3d v = list.get(i);
                    float t = i / (float) n;
                    double wobble = Math.sin((now / 150.0) + i) * 0.05;
                    int c = colors.color((int) (t * 360));
                    r.glowDot(v.x, v.y + 0.4 + wobble, v.z, (0.04 + 0.08 * t) * width.get() / 0.12, ColorUtil.fade(c, t * a), ColorUtil.withAlpha(c, 0), 8);
                }
            }
            default -> r.ribbon(list, height.get(),
                    t -> ColorUtil.fade(colors.color((int) (t * 360)), t * a),
                    t -> ColorUtil.fade(colors.color((int) (t * 360)), 0f), true);
        }
    }
}
