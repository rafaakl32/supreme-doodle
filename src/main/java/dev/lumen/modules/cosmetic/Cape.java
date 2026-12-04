package dev.lumen.modules.cosmetic;

import dev.lumen.module.Category;
import dev.lumen.module.ColorScheme;
import dev.lumen.module.Module;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Светящийся плащ, который развевается при беге. */
public class Cape extends Module {
    public static final Cape INSTANCE = new Cape();

    public final ModeSetting style = add(new ModeSetting("Вид", "Градиент", "Градиент", "Звёздный", "Полосы", "Призрачный"));
    public final ColorScheme colors = new ColorScheme(this, "", 0xFF8B5CFF, 0xFF2FD6FF);
    public final NumberSetting length = add(new NumberSetting("Длина", 1.0, 0.5, 1.8, 0.05, "x"));
    public final NumberSetting width = add(new NumberSetting("Ширина", 1.0, 0.6, 1.6, 0.05, "x"));
    public final NumberSetting opacity = add(new NumberSetting("Непрозрачность", 75, 15, 100, 5, "%"));
    public final BoolSetting glowEdge = add(new BoolSetting("Светящийся край", true));

    private float swing, prevSwing;

    private Cape() {
        super("Cape", "Светящийся плащ, который развевается при беге", Category.COSMETIC);
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        prevSwing = swing;
        double speed = mc.player.getVelocity().horizontalLength();
        float target = (float) Math.min(1.0, speed * 4.5) + (mc.player.isOnGround() ? 0 : 0.25f);
        swing += (target - swing) * 0.2f;
    }

    @Override
    public void onRender3D(R3D r) {
        if (mc.player == null || mc.player.isInvisible() || mc.options.getPerspective().isFirstPerson()) return;
        float td = r.tickDelta;
        Vec3d pos = mc.player.getLerpedPos(td);
        float bodyYaw = MathHelper.lerpAngleDegrees(td, mc.player.prevBodyYaw, mc.player.bodyYaw);
        double yaw = Math.toRadians(bodyYaw);
        Vec3d back = new Vec3d(Math.sin(yaw), 0, -Math.cos(yaw));
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        boolean sneak = mc.player.isSneaking();
        double shoulder = mc.player.getHeight() * (sneak ? 0.78 : 0.82);
        Vec3d top = pos.add(0, shoulder, 0).add(back.multiply(sneak ? 0.3 : 0.17));

        float sw = MathHelper.lerp(td, prevSwing, swing);
        double t = System.currentTimeMillis() / 1000.0;
        double len = 1.0 * length.get();
        double halfW = 0.3 * width.get();
        int rows = 10, cols = 4;
        float a = opacity.getFloat() / 100f;

        Vec3d[][] grid = new Vec3d[rows + 1][cols + 1];
        for (int i = 0; i <= rows; i++) {
            double f = i / (double) rows;
            double lift = sw * f * f * 0.9;
            double wave = Math.sin(t * 6 - f * 4) * 0.05 * (0.3 + sw) * f;
            for (int j = 0; j <= cols; j++) {
                double u = j / (double) cols - 0.5;
                double flutter = Math.sin(t * 7 + j * 1.3 - f * 3) * 0.03 * f * (0.4 + sw);
                Vec3d p = top.add(right.multiply(u * 2 * halfW * (1 + f * 0.15)))
                        .add(back.multiply(f * len * lift + wave + flutter))
                        .add(0, -f * len * (1 - lift * 0.5), 0);
                grid[i][j] = p;
            }
        }
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                float f0 = i / (float) rows, f1 = (i + 1) / (float) rows;
                int c0 = cellColor(i, j, f0, t), c1 = cellColor(i + 1, j, f1, t);
                int c2 = cellColor(i + 1, j + 1, f1, t), c3 = cellColor(i, j + 1, f0, t);
                r.quad4(grid[i][j], grid[i + 1][j], grid[i + 1][j + 1], grid[i][j + 1],
                        ColorUtil.fade(c0, a), ColorUtil.fade(c1, a), ColorUtil.fade(c2, a), ColorUtil.fade(c3, a), style.is("Призрачный"));
            }
        }
        if (style.is("Звёздный")) {
            for (int k = 0; k < 14; k++) {
                int i = 1 + (k * 7) % (rows - 1), j = (k * 3) % cols;
                Vec3d p = grid[i][j].lerp(grid[i + 1][j + 1], 0.5);
                double tw = (Math.sin(t * 4 + k * 1.7) + 1) / 2;
                r.glowDot(p.x, p.y, p.z, 0.025 + 0.025 * tw, ColorUtil.withAlpha(0xFFFFFFFF, (int) (230 * tw)), 0x00FFFFFF, 8);
            }
        }
        if (glowEdge.on()) {
            java.util.List<Vec3d> edge = new java.util.ArrayList<>();
            for (int j = 0; j <= cols; j++) edge.add(grid[rows][j]);
            r.beam(edge, 0.05, q -> ColorUtil.fade(colors.color((int) (q * 180) + 90), 0.9f), true);
            java.util.List<Vec3d> l = new java.util.ArrayList<>(), rr = new java.util.ArrayList<>();
            for (int i = 0; i <= rows; i++) {
                l.add(grid[i][0]);
                rr.add(grid[i][cols]);
            }
            r.beam(l, 0.03, q -> ColorUtil.fade(colors.color((int) (q * 180)), 0.7f), true);
            r.beam(rr, 0.03, q -> ColorUtil.fade(colors.color((int) (q * 180)), 0.7f), true);
        }
    }

    private int cellColor(int i, int j, float f, double t) {
        int c = colors.color((int) (f * 180) + j * 15);
        return switch (style.get()) {
            case "Полосы" -> (i % 2 == 0) ? c : ColorUtil.darker(c, 0.45f);
            case "Звёздный" -> ColorUtil.lerp(0xFF0B0B1E, c, 0.35f + 0.35f * f);
            case "Призрачный" -> ColorUtil.withAlpha(c, (int) (255 * (1 - f) * (0.6 + 0.4 * Math.sin(t * 3 + i))));
            default -> c;
        };
    }
}
