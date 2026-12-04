package dev.lumen.modules.cosmetic;

import dev.lumen.module.Category;
import dev.lumen.module.ColorScheme;
import dev.lumen.module.Module;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Расходящиеся круги на земле при прыжке и приземлении. */
public class JumpCircles extends Module {
    public static final JumpCircles INSTANCE = new JumpCircles();

    public final ModeSetting style = add(new ModeSetting("Вид", "Кольцо", "Кольцо", "Волна", "Двойное", "Звезда"));
    public final ColorScheme colors = new ColorScheme(this, "", 0xFF2FD6FF, 0xFF8B5CFF);
    public final NumberSetting size = add(new NumberSetting("Размер", 1.1, 0.4, 3.0, 0.05));
    public final NumberSetting duration = add(new NumberSetting("Длительность", 900, 300, 2500, 50, " мс"));
    public final BoolSetting onLand = add(new BoolSetting("При приземлении", false));
    public final BoolSetting others = add(new BoolSetting("Для всех игроков", false));

    private record Circle(Vec3d pos, long start) {
    }

    private final List<Circle> circles = new ArrayList<>();
    private final Map<UUID, Boolean> grounded = new HashMap<>();

    private JumpCircles() {
        super("Jump Circles", "Круги на земле при прыжке: кольцо, волна, двойное, звезда", Category.COSMETIC);
    }

    @Override
    public void onDisable() {
        circles.clear();
        grounded.clear();
    }

    @Override
    public void onTick() {
        if (mc.world == null || mc.player == null) return;
        if (others.on()) {
            for (PlayerEntity p : mc.world.getPlayers()) check(p);
        } else {
            check(mc.player);
        }
        if (grounded.size() > 200) grounded.clear();
    }

    private void check(PlayerEntity p) {
        boolean now = p.isOnGround();
        Boolean was = grounded.put(p.getUuid(), now);
        if (was == null) return;
        if (was && !now && p.getVelocity().y > 0.1) spawn(p.getPos());
        else if (!was && now && onLand.on()) spawn(p.getPos());
    }

    private void spawn(Vec3d pos) {
        circles.add(new Circle(pos.add(0, 0.02, 0), System.currentTimeMillis()));
        if (circles.size() > 40) circles.remove(0);
    }

    @Override
    public void onRender3D(R3D r) {
        long now = System.currentTimeMillis();
        double dur = duration.get();
        Iterator<Circle> it = circles.iterator();
        while (it.hasNext()) {
            Circle c = it.next();
            float t = (float) ((now - c.start) / dur);
            if (t >= 1f) {
                it.remove();
                continue;
            }
            float grow = Anim.easeOutCubic(t);
            float fade = 1f - t * t;
            double outer = size.get() * (0.2 + grow * 0.8);
            Vec3d p = c.pos;
            switch (style.get()) {
                case "Волна" -> {
                    for (int k = 0; k < 3; k++) {
                        float tk = Math.max(0f, t - k * 0.15f);
                        double rr = size.get() * Anim.easeOutCubic(tk);
                        float f = (1f - tk) * fade;
                        r.ring(p.x, p.y, p.z, rr * 0.92, rr, 64, q -> ColorUtil.fade(colors.color((int) (q * 720)), f),
                                q -> ColorUtil.fade(colors.color((int) (q * 720)), f), true);
                    }
                }
                case "Двойное" -> {
                    r.ring(p.x, p.y, p.z, outer * 0.9, outer, 64, q -> ColorUtil.fade(colors.color((int) (q * 720)), fade),
                            q -> ColorUtil.fade(colors.color((int) (q * 720)), fade), true);
                    r.ring(p.x, p.y + 0.01, p.z, outer * 0.5, outer * 0.58, 64, q -> ColorUtil.fade(colors.color((int) (q * 720) + 180), fade),
                            q -> ColorUtil.fade(colors.color((int) (q * 720) + 180), fade), true);
                }
                case "Звезда" -> {
                    int pts = 5;
                    List<Vec3d> star = new ArrayList<>();
                    double rot = t * Math.PI;
                    for (int i = 0; i <= pts * 2; i++) {
                        double ang = rot + Math.PI * i / pts;
                        double rr = (i % 2 == 0) ? outer : outer * 0.45;
                        star.add(new Vec3d(p.x + Math.cos(ang) * rr, p.y, p.z + Math.sin(ang) * rr));
                    }
                    r.fan(p, star, ColorUtil.fade(colors.color(0), fade * 0.4f), q -> ColorUtil.fade(colors.color((int) (q * 360)), fade), true);
                    r.polyline(star, q -> ColorUtil.fade(colors.color((int) (q * 360)), fade));
                }
                default -> {
                    double inner = outer * (0.55 + 0.35 * grow);
                    r.ring(p.x, p.y, p.z, inner, outer, 64,
                            k -> ColorUtil.fade(colors.color((int) (k * 720)), 0f),
                            k -> ColorUtil.fade(colors.color((int) (k * 720)), fade), true);
                    r.ring(p.x, p.y, p.z, outer, outer + 0.03, 64,
                            k -> ColorUtil.fade(colors.color((int) (k * 720)), fade),
                            k -> ColorUtil.fade(colors.color((int) (k * 720)), 0f), true);
                }
            }
        }
    }
}
