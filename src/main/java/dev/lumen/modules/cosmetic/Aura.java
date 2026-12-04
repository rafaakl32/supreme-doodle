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

/** Аура вокруг персонажа: вихрь, кольца Сатурна, сфера, пламя, крылья света. */
public class Aura extends Module {
    public static final Aura INSTANCE = new Aura();

    public final ModeSetting mode = add(new ModeSetting("Вид", "Вихрь", "Вихрь", "Сатурн", "Сфера", "Пламя", "Двойная спираль"));
    public final ColorScheme colors = new ColorScheme(this, "", 0xFF8B5CFF, 0xFF2FD6FF);
    public final NumberSetting size = add(new NumberSetting("Размер", 1.0, 0.4, 2.5, 0.05, "x"));
    public final NumberSetting speed = add(new NumberSetting("Скорость", 1.0, 0.1, 4.0, 0.1, "x"));
    public final NumberSetting density = add(new NumberSetting("Плотность", 12, 3, 40, 1));
    public final NumberSetting brightness = add(new NumberSetting("Яркость", 80, 10, 100, 5, "%"));
    public final BoolSetting firstPerson = add(new BoolSetting("Видно от 1-го лица", false));

    private Aura() {
        super("Aura", "Светящаяся аура: вихрь, кольца Сатурна, сфера, пламя", Category.COSMETIC);
    }

    @Override
    public void onRender3D(R3D r) {
        if (mc.player == null || mc.player.isInvisible()) return;
        if (mc.options.getPerspective().isFirstPerson() && !firstPerson.on()) return;
        Vec3d p = mc.player.getLerpedPos(r.tickDelta);
        double h = mc.player.getHeight();
        double t = System.currentTimeMillis() / 1000.0 * speed.get();
        double s = size.get();
        int n = density.getInt();
        float b = brightness.getFloat() / 100f;

        switch (mode.get()) {
            case "Сатурн" -> {
                for (int k = 0; k < 2; k++) {
                    double tilt = Math.toRadians(20 + k * 25);
                    double spin = t * (k == 0 ? 0.8 : -0.6);
                    Vec3d axisA = new Vec3d(Math.cos(spin), 0, Math.sin(spin));
                    Vec3d axisB = new Vec3d(-Math.sin(spin) * Math.cos(tilt), Math.sin(tilt), Math.cos(spin) * Math.cos(tilt));
                    double rad = (0.75 + k * 0.2) * s;
                    int off = k * 120;
                    r.ringAxes(p.add(0, h * 0.55, 0), axisA, axisB, rad - 0.03 * s, rad + 0.03 * s, 64,
                            q -> ColorUtil.fade(colors.color((int) (q * 720) + off), b),
                            q -> ColorUtil.fade(colors.color((int) (q * 720) + off), b * 0.2f), true);
                }
            }
            case "Сфера" -> {
                for (int i = 0; i < n * 2; i++) {
                    double phi = Math.acos(1 - 2 * (i + 0.5) / (n * 2));
                    double theta = Math.PI * (1 + Math.sqrt(5)) * i + t;
                    double rad = 0.85 * s;
                    double x = p.x + Math.cos(theta) * Math.sin(phi) * rad;
                    double y = p.y + h * 0.5 + Math.cos(phi) * rad;
                    double z = p.z + Math.sin(theta) * Math.sin(phi) * rad;
                    int c = colors.color(i * 15);
                    r.glowDot(x, y, z, 0.045 * s, ColorUtil.fade(c, b), ColorUtil.withAlpha(c, 0), 8);
                }
            }
            case "Пламя" -> {
                for (int i = 0; i < n; i++) {
                    double life = ((t * 0.7 + i / (double) n) % 1.0);
                    double ang = i * 2.399 + t * 0.5;
                    double rad = (0.45 - life * 0.25) * s;
                    double x = p.x + Math.cos(ang) * rad, z = p.z + Math.sin(ang) * rad;
                    double y = p.y + life * h * 1.1;
                    int c = colors.color(i * 20);
                    float f = (float) (1 - life) * b;
                    r.glowDot(x, y, z, (0.12 - life * 0.08) * s, ColorUtil.fade(c, f), ColorUtil.withAlpha(c, 0), 10);
                }
            }
            case "Двойная спираль" -> {
                for (int k = 0; k < 2; k++) {
                    for (int i = 0; i < n * 2; i++) {
                        double f = i / (double) (n * 2);
                        double ang = t * 2 + f * Math.PI * 4 + k * Math.PI;
                        double x = p.x + Math.cos(ang) * 0.6 * s, z = p.z + Math.sin(ang) * 0.6 * s;
                        double y = p.y + f * h;
                        int c = colors.color(k * 180 + i * 10);
                        r.glowDot(x, y, z, 0.05 * s, ColorUtil.fade(c, b * (0.4f + 0.6f * (float) f)), ColorUtil.withAlpha(c, 0), 8);
                    }
                }
            }
            default -> {
                for (int i = 0; i < n; i++) {
                    double f = i / (double) n;
                    double ang = t * 2.2 + f * Math.PI * 2;
                    double y = p.y + ((t * 0.5 + f) % 1.0) * h * 1.05;
                    double rad = (0.55 + Math.sin(t + i) * 0.08) * s;
                    double x = p.x + Math.cos(ang) * rad, z = p.z + Math.sin(ang) * rad;
                    int c = colors.color(i * 30);
                    r.glowDot(x, y, z, 0.07 * s, ColorUtil.fade(c, b), ColorUtil.withAlpha(c, 0), 10);
                    double ang2 = ang - 0.25;
                    r.glowDot(p.x + Math.cos(ang2) * rad, y - 0.05, p.z + Math.sin(ang2) * rad, 0.04 * s, ColorUtil.fade(c, b * 0.5f), ColorUtil.withAlpha(c, 0), 8);
                }
            }
        }
    }
}
