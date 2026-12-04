package dev.lumen.modules.cosmetic;

import dev.lumen.module.Category;
import dev.lumen.module.ColorScheme;
import dev.lumen.module.Module;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Нимб над головой: кольцо, двойное кольцо, звёзды, пульс. Наклоняется вместе с головой. */
public class Nimbus extends Module {
    public static final Nimbus INSTANCE = new Nimbus();

    public final ModeSetting style = add(new ModeSetting("Вид", "Кольцо", "Кольцо", "Двойное", "Звёзды", "Пульс"));
    public final ColorScheme colors = new ColorScheme(this, "", 0xFFFFE27A, 0xFFFFFFFF);
    public final NumberSetting radius = add(new NumberSetting("Радиус", 0.32, 0.12, 0.8, 0.01));
    public final NumberSetting thickness = add(new NumberSetting("Толщина", 0.05, 0.01, 0.2, 0.005));
    public final NumberSetting offset = add(new NumberSetting("Высота над головой", 0.22, 0.0, 0.8, 0.01));
    public final NumberSetting tiltK = add(new NumberSetting("Наклон с головой", 50, 0, 100, 5, "%"));
    public final NumberSetting spin = add(new NumberSetting("Вращение", 1.0, 0, 4, 0.1, "x"));
    public final BoolSetting floating = add(new BoolSetting("Парение", true));
    public final BoolSetting firstPerson = add(new BoolSetting("Видно от 1-го лица", false));
    public final BoolSetting others = add(new BoolSetting("На всех игроках", false));

    private Nimbus() {
        super("Nimbus", "Светящийся нимб: кольцо, двойной, звёзды или пульс", Category.COSMETIC);
    }

    @Override
    public void onRender3D(R3D r) {
        if (mc.world == null || mc.player == null) return;
        if (others.on()) {
            for (PlayerEntity p : mc.world.getPlayers()) draw(r, p);
        } else {
            draw(r, mc.player);
        }
    }

    private void draw(R3D r, PlayerEntity p) {
        if (p.isInvisible()) return;
        if (p == mc.player && mc.options.getPerspective().isFirstPerson() && !firstPerson.on()) return;
        Vec3d pos = p.getLerpedPos(r.tickDelta);
        double bob = floating.on() ? Math.sin(System.currentTimeMillis() / 400.0) * 0.04 : 0;
        Vec3d c = new Vec3d(pos.x, pos.y + p.getHeight() + offset.get() + bob - (p.isSneaking() ? 0.2 : 0), pos.z);

        // плоскость нимба наклоняется вслед за головой
        float headYaw = MathHelper.lerpAngleDegrees(r.tickDelta, p.prevHeadYaw, p.headYaw);
        float pitch = p.getPitch(r.tickDelta) * tiltK.getFloat() / 100f;
        double yaw = Math.toRadians(headYaw), pr = Math.toRadians(pitch);
        Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d axisF = fwd.multiply(Math.cos(pr)).add(0, -Math.sin(pr), 0);
        c = c.add(fwd.multiply(Math.sin(pr) * 0.15));

        double rad = radius.get(), th = thickness.get();
        int rot = (int) (System.currentTimeMillis() / 1000.0 * spin.get() * 90);
        switch (style.get()) {
            case "Двойное" -> {
                ring(r, c, right, axisF, rad, th, rot, 1f);
                ring(r, c.add(0, 0.06, 0), right, axisF, rad * 0.7, th * 0.8, -rot, 0.8f);
            }
            case "Звёзды" -> {
                ring(r, c, right, axisF, rad, th * 0.4, rot, 0.5f);
                int n = 7;
                for (int i = 0; i < n; i++) {
                    double ang = Math.toRadians(rot) + Math.PI * 2 * i / n;
                    Vec3d pt = c.add(right.multiply(Math.cos(ang) * rad)).add(axisF.multiply(Math.sin(ang) * rad));
                    int col = colors.color(i * 50);
                    r.glowDot(pt.x, pt.y, pt.z, th * 2.2, ColorUtil.fade(col, 0.95f), ColorUtil.withAlpha(col, 0), 10);
                    r.screenDiamond(pt.x, pt.y, pt.z, th * 0.9, ang * 2, 0xF0FFFFFF, true);
                }
            }
            case "Пульс" -> {
                double k = (System.currentTimeMillis() % 1200) / 1200.0;
                ring(r, c, right, axisF, rad, th, rot, 1f);
                ring(r, c, right, axisF, rad * (1 + k * 0.8), th * 0.6, rot, (float) (1 - k));
            }
            default -> ring(r, c, right, axisF, rad, th, rot, 1f);
        }
    }

    private void ring(R3D r, Vec3d c, Vec3d a, Vec3d b, double rad, double th, int rot, float alpha) {
        r.ringAxes(c, a, b, rad - th, rad + th, 48,
                t -> ColorUtil.fade(colors.color((int) (t * 720) + rot), 0.15f * alpha),
                t -> ColorUtil.fade(colors.color((int) (t * 720) + rot), 0.15f * alpha), true);
        r.ringAxes(c, a, b, rad - th * 0.4, rad + th * 0.4, 48,
                t -> ColorUtil.fade(colors.color((int) (t * 720) + rot), alpha),
                t -> ColorUtil.fade(colors.color((int) (t * 720) + rot), alpha), true);
    }
}
