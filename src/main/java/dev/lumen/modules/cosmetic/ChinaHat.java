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

/** Головные уборы: шляпа-конус, корона, кошачьи ушки, рожки, звёздный венок. */
public class ChinaHat extends Module {
    public static final ChinaHat INSTANCE = new ChinaHat();

    public final ModeSetting style = add(new ModeSetting("Вид", "Шляпа", "Шляпа", "Корона", "Ушки", "Рожки", "Венок"));
    public final ColorScheme colors = new ColorScheme(this, "", 0xFF8B5CFF, 0xFF2FD6FF);
    public final NumberSetting radius = add(new NumberSetting("Ширина", 0.65, 0.2, 1.4, 0.01));
    public final NumberSetting hatHeight = add(new NumberSetting("Высота", 0.3, 0.05, 0.9, 0.01));
    public final NumberSetting offset = add(new NumberSetting("Подъём над головой", 0.0, -0.3, 0.6, 0.01));
    public final NumberSetting opacity = add(new NumberSetting("Непрозрачность", 55, 10, 100, 1, "%"));
    public final NumberSetting spin = add(new NumberSetting("Вращение", 0.3, 0, 3, 0.05, "x"));
    public final BoolSetting outline = add(new BoolSetting("Светящийся край", true));
    public final BoolSetting firstPerson = add(new BoolSetting("Видно от 1-го лица", false));
    public final BoolSetting others = add(new BoolSetting("На всех игроках", false));

    private ChinaHat() {
        super("Hats", "Шляпа, корона, ушки, рожки или венок над головой", Category.COSMETIC);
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
        if (p == mc.player && mc.options.getPerspective().isFirstPerson() && !firstPerson.on()) return;
        if (p.isInvisible()) return;
        Vec3d pos = p.getLerpedPos(r.tickDelta);
        double base = pos.y + p.getHeight() + (p.isSneaking() ? -0.05 : 0.02) + offset.get();
        float a = opacity.getFloat() / 100f;
        double rad = radius.get();
        double h = hatHeight.get();
        double rot = System.currentTimeMillis() / 1000.0 * spin.get() * 120;
        int ro = (int) rot;
        float headYaw = MathHelper.lerpAngleDegrees(r.tickDelta, p.prevHeadYaw, p.headYaw);
        double yaw = Math.toRadians(headYaw);
        Vec3d fwd = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d top = new Vec3d(pos.x, base, pos.z);

        switch (style.get()) {
            case "Корона" -> {
                double cr = rad * 0.55;
                r.band(pos.x, base - 0.02, pos.z, cr, h * 0.45, 40,
                        t -> ColorUtil.fade(colors.color((int) (t * 720) + ro), Math.min(1f, a + 0.3f)),
                        t -> ColorUtil.fade(colors.color((int) (t * 720) + ro), a), false);
                int spikes = 8;
                for (int i = 0; i < spikes; i++) {
                    double a0 = Math.PI * 2 * i / spikes, a1 = Math.PI * 2 * (i + 1) / spikes, am = (a0 + a1) / 2;
                    Vec3d p0 = new Vec3d(pos.x + Math.cos(a0) * cr, base + h * 0.42, pos.z + Math.sin(a0) * cr);
                    Vec3d p1 = new Vec3d(pos.x + Math.cos(a1) * cr, base + h * 0.42, pos.z + Math.sin(a1) * cr);
                    Vec3d tip = new Vec3d(pos.x + Math.cos(am) * cr, base + h, pos.z + Math.sin(am) * cr);
                    int c = colors.color(i * 45 + ro);
                    r.quad4(p0, tip, tip, p1, ColorUtil.fade(c, a + 0.2f), ColorUtil.fade(c, 1f), ColorUtil.fade(c, 1f), ColorUtil.fade(c, a + 0.2f), false);
                    r.glowDot(tip.x, tip.y, tip.z, 0.05, ColorUtil.fade(c, 0.9f), ColorUtil.withAlpha(c, 0), 10);
                }
                if (outline.on()) r.ring(pos.x, base + h * 0.42, pos.z, cr - 0.012, cr + 0.012, 40,
                        t -> colors.color((int) (t * 720)), t -> colors.color((int) (t * 720)), true);
            }
            case "Ушки" -> {
                for (int side = -1; side <= 1; side += 2) {
                    Vec3d b = top.add(right.multiply(side * rad * 0.38)).subtract(0, 0.06, 0);
                    Vec3d bl = b.add(right.multiply(-0.13 * rad)), br = b.add(right.multiply(0.13 * rad));
                    Vec3d tip = b.add(0, h * 0.9, 0).add(right.multiply(side * 0.05)).add(fwd.multiply(-0.02));
                    int c = colors.color(side * 60 + ro);
                    r.quad4(bl, tip, tip, br, ColorUtil.fade(c, a + 0.2f), ColorUtil.fade(c, a + 0.3f), ColorUtil.fade(c, a + 0.3f), ColorUtil.fade(c, a + 0.2f), false);
                    Vec3d ib = b.add(fwd.multiply(0.01)), ibl = ib.add(right.multiply(-0.07 * rad)), ibr = ib.add(right.multiply(0.07 * rad));
                    Vec3d itip = ib.add(0, h * 0.6, 0).add(right.multiply(side * 0.035));
                    r.quad4(ibl, itip, itip, ibr, 0xC0FFB3D1, 0xC0FFB3D1, 0xC0FFB3D1, 0xC0FFB3D1, false);
                    if (outline.on()) r.glowDot(tip.x, tip.y, tip.z, 0.06, ColorUtil.fade(c, 0.7f), ColorUtil.withAlpha(c, 0), 10);
                }
            }
            case "Рожки" -> {
                for (int side = -1; side <= 1; side += 2) {
                    Vec3d prev = top.add(right.multiply(side * rad * 0.3)).add(fwd.multiply(0.08)).subtract(0, 0.04, 0);
                    int segs = 7;
                    for (int i = 1; i <= segs; i++) {
                        double t = i / (double) segs;
                        Vec3d cur = top.add(right.multiply(side * (rad * 0.3 + t * 0.12)))
                                .add(fwd.multiply(0.08 - t * t * 0.18)).add(0, t * h * 1.1 - 0.04, 0);
                        double w0 = 0.07 * (1 - (i - 1) / (double) segs) * rad + 0.005, w1 = 0.07 * (1 - t) * rad + 0.005;
                        int c = colors.color(i * 20 + ro);
                        r.quad4(prev.add(right.multiply(w0)), cur.add(right.multiply(w1)), cur.add(right.multiply(-w1)), prev.add(right.multiply(-w0)),
                                ColorUtil.fade(c, a + 0.35f), ColorUtil.fade(c, a + 0.35f), ColorUtil.fade(c, a + 0.35f), ColorUtil.fade(c, a + 0.35f), false);
                        r.quad4(prev.add(fwd.multiply(w0)), cur.add(fwd.multiply(w1)), cur.add(fwd.multiply(-w1)), prev.add(fwd.multiply(-w0)),
                                ColorUtil.fade(c, a + 0.35f), ColorUtil.fade(c, a + 0.35f), ColorUtil.fade(c, a + 0.35f), ColorUtil.fade(c, a + 0.35f), false);
                        prev = cur;
                    }
                    if (outline.on()) r.glowDot(prev.x, prev.y, prev.z, 0.07, ColorUtil.fade(colors.color(ro), 0.8f), ColorUtil.withAlpha(colors.color(ro), 0), 10);
                }
            }
            case "Венок" -> {
                int n = 10;
                double wr = rad * 0.55;
                for (int i = 0; i < n; i++) {
                    double ang = Math.toRadians(rot) + Math.PI * 2 * i / n;
                    double bob = Math.sin(System.currentTimeMillis() / 300.0 + i) * 0.03;
                    double x = pos.x + Math.cos(ang) * wr, z = pos.z + Math.sin(ang) * wr, y = base + 0.08 + bob;
                    int c = colors.color(i * 36);
                    r.glowDot(x, y, z, 0.09 * rad / 0.65, ColorUtil.fade(c, 0.95f), ColorUtil.withAlpha(c, 0), 12);
                    r.screenDiamond(x, y, z, 0.035, ang, ColorUtil.fade(0xFFFFFFFF, 0.9f), true);
                }
                if (outline.on()) r.ring(pos.x, base + 0.08, pos.z, wr - 0.01, wr + 0.01, 40,
                        t -> ColorUtil.fade(colors.color((int) (t * 360)), 0.6f), t -> ColorUtil.fade(colors.color((int) (t * 360)), 0.6f), true);
            }
            default -> {
                r.cone(pos.x, base, pos.z, rad, base + h, 48,
                        t -> ColorUtil.fade(colors.color((int) (t * 720) + ro), a),
                        ColorUtil.fade(colors.color(ro), Math.min(1f, a + 0.25f)), false);
                if (outline.on()) {
                    r.ring(pos.x, base, pos.z, rad - 0.015, rad + 0.015, 48,
                            t -> ColorUtil.fade(colors.color((int) (t * 720) + ro), 0.95f),
                            t -> ColorUtil.fade(colors.color((int) (t * 720) + ro), 0.95f), true);
                }
            }
        }
    }
}
