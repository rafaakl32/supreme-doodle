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

import java.util.ArrayList;
import java.util.List;

/** Крылья за спиной: 5 форм, 4 стиля, свои цвета, размер, взмах и наклон. */
public class Wings extends Module {
    public static final Wings INSTANCE = new Wings();

    public final ModeSetting shape = add(new ModeSetting("Форма", "Ангел", "Ангел", "Демон", "Бабочка", "Дракон", "Фея"));
    public final ModeSetting style = add(new ModeSetting("Стиль", "Свечение", "Свечение", "Перья", "Контур", "Мягкие", "Кристалл"));
    public final ColorScheme colors = new ColorScheme(this, "", 0xFFFFFFFF, 0xFF8B5CFF);
    public final NumberSetting size = add(new NumberSetting("Размер", 1.0, 0.4, 2.2, 0.05, "x"));
    public final NumberSetting opacity = add(new NumberSetting("Непрозрачность", 55, 10, 100, 1, "%"));
    public final NumberSetting spread = add(new NumberSetting("Раскрытие", 25, 0, 70, 1, "°"));
    public final NumberSetting flap = add(new NumberSetting("Сила взмаха", 22, 0, 50, 1, "°"));
    public final NumberSetting speed = add(new NumberSetting("Скорость взмаха", 1.0, 0.1, 3.0, 0.1, "x"));
    public final NumberSetting tilt = add(new NumberSetting("Наклон вверх", 10, -30, 45, 1, "°"));
    public final NumberSetting height = add(new NumberSetting("Высота", 0, -0.5, 0.5, 0.02));
    public final BoolSetting sparkles = add(new BoolSetting("Искры на кончиках", true));
    public final BoolSetting flyFlap = add(new BoolSetting("Быстрее в полёте", true));
    public final BoolSetting others = add(new BoolSetting("На всех игроках", false));

    private static final float[][] ANGEL = {{0, 0.12f}, {0.18f, 0.38f}, {0.42f, 0.56f}, {0.72f, 0.64f}, {1.0f, 0.58f}, {0.92f, 0.38f},
            {0.98f, 0.22f}, {0.8f, 0.12f}, {0.86f, -0.04f}, {0.64f, -0.06f}, {0.66f, -0.24f}, {0.44f, -0.2f}, {0.4f, -0.4f}, {0.22f, -0.26f}, {0.1f, -0.42f}, {0.02f, -0.12f}};
    private static final float[][] DEMON = {{0, 0.15f}, {0.25f, 0.45f}, {0.55f, 0.7f}, {1.0f, 0.82f}, {0.86f, 0.4f}, {0.98f, 0.14f},
            {0.72f, 0.12f}, {0.8f, -0.16f}, {0.55f, -0.08f}, {0.56f, -0.36f}, {0.34f, -0.2f}, {0.22f, -0.42f}, {0.1f, -0.2f}, {0.02f, -0.1f}};
    private static final float[][] BUTTERFLY = {{0, 0.06f}, {0.2f, 0.5f}, {0.5f, 0.74f}, {0.82f, 0.7f}, {0.94f, 0.46f}, {0.7f, 0.2f},
            {0.5f, 0.06f}, {0.74f, -0.08f}, {0.8f, -0.32f}, {0.6f, -0.5f}, {0.34f, -0.44f}, {0.14f, -0.2f}, {0.02f, -0.06f}};
    private static final float[][] DRAGON = {{0, 0.2f}, {0.3f, 0.55f}, {0.62f, 0.86f}, {1.05f, 0.95f}, {0.9f, 0.62f}, {0.98f, 0.35f},
            {0.8f, 0.4f}, {0.86f, 0.05f}, {0.66f, 0.18f}, {0.66f, -0.18f}, {0.48f, 0.0f}, {0.4f, -0.36f}, {0.26f, -0.1f}, {0.1f, -0.3f}, {0.02f, -0.05f}};
    private static final float[][] FAIRY = {{0, 0.08f}, {0.12f, 0.44f}, {0.34f, 0.8f}, {0.6f, 0.92f}, {0.78f, 0.78f}, {0.72f, 0.48f},
            {0.46f, 0.16f}, {0.58f, 0.0f}, {0.7f, -0.22f}, {0.6f, -0.46f}, {0.4f, -0.5f}, {0.2f, -0.32f}, {0.06f, -0.1f}};

    private Wings() {
        super("Wings", "Настраиваемые крылья: 5 форм, 5 стилей, свои цвета и взмах", Category.COSMETIC);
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

    private float[][] outline() {
        return switch (shape.get()) {
            case "Демон" -> DEMON;
            case "Бабочка" -> BUTTERFLY;
            case "Дракон" -> DRAGON;
            case "Фея" -> FAIRY;
            default -> ANGEL;
        };
    }

    private void draw(R3D r, PlayerEntity player) {
        if (player.isInvisible()) return;
        if (player == mc.player && mc.options.getPerspective().isFirstPerson()) return;
        float td = r.tickDelta;
        Vec3d pos = player.getLerpedPos(td);
        float bodyYaw = MathHelper.lerpAngleDegrees(td, player.prevBodyYaw, player.bodyYaw);
        double yaw = Math.toRadians(bodyYaw);
        Vec3d forward = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3d back = forward.multiply(-1);
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        boolean sneak = player.isSneaking();
        Vec3d anchor = pos.add(0, player.getHeight() * (sneak ? 0.62 : 0.7) + height.get(), 0).add(back.multiply(sneak ? 0.32 : 0.2));

        double speedMul = speed.get();
        if (flyFlap.on() && (player.isGliding() || player.getAbilities().flying)) speedMul *= 2.2;
        double time = System.currentTimeMillis() / 1000.0 * speedMul;
        double open = Math.toRadians(spread.get() + Math.sin(time * 2.6) * flap.get());
        double tiltRad = Math.toRadians(tilt.get());
        float[][] shapePts = outline();
        double s = size.get() * 1.1;
        float a = opacity.getFloat() / 100f;

        for (int side = -1; side <= 1; side += 2) {
            Vec3d out = right.multiply(side * Math.cos(open)).add(back.multiply(Math.sin(open)));
            Vec3d upAxis = new Vec3d(0, Math.cos(tiltRad), 0).add(back.multiply(0.15)).add(out.multiply(Math.sin(tiltRad))).normalize();
            List<Vec3d> perimeter = new ArrayList<>(shapePts.length + 1);
            for (float[] p : shapePts) perimeter.add(anchor.add(out.multiply(p[0] * s)).add(upAxis.multiply(p[1] * s)));
            perimeter.add(perimeter.get(0));
            Vec3d root = anchor.add(out.multiply(0.06 * s));

            switch (style.get()) {
                case "Перья" -> feathers(r, anchor, out, upAxis, s, a, shapePts);
                case "Контур" -> {
                    r.beam(perimeter, 0.05 * s, t -> ColorUtil.fade(colors.color((int) (t * 300)), Math.min(1f, a + 0.3f)), true);
                    r.fan(root, perimeter, ColorUtil.fade(colors.color(0), a * 0.15f), t -> ColorUtil.fade(colors.color((int) (t * 300)), a * 0.05f), true);
                }
                case "Мягкие" -> {
                    r.fan(root, perimeter, ColorUtil.fade(colors.color(0), a * 0.8f), t -> ColorUtil.fade(colors.color((int) (t * 300)), a * 0.15f), false);
                    r.beam(perimeter, 0.025 * s, t -> ColorUtil.fade(colors.color((int) (t * 300)), a), true);
                }
                case "Кристалл" -> {
                    for (int i = 0; i < perimeter.size() - 1; i += 2) {
                        Vec3d p1 = perimeter.get(i), p2 = perimeter.get(Math.min(perimeter.size() - 1, i + 1));
                        int c = colors.color(i * 25);
                        r.quad4(root, p1, p2, root, ColorUtil.fade(c, a), ColorUtil.fade(c, a * 0.25f), ColorUtil.fade(c, a * 0.25f), ColorUtil.fade(c, a), i % 4 == 0);
                    }
                    r.polyline(perimeter, t -> ColorUtil.fade(colors.color((int) (t * 300)), 1f));
                }
                default -> {
                    r.fan(root, perimeter, ColorUtil.fade(colors.color(0), a * 0.9f), t -> ColorUtil.fade(colors.color((int) (t * 300)), a * 0.35f), true);
                    r.polyline(perimeter, t -> ColorUtil.fade(colors.color((int) (t * 300)), Math.min(1f, a + 0.35f)));
                }
            }

            if (sparkles.on()) {
                Vec3d tip = perimeter.get(Math.max(0, shapePts.length / 3));
                double pulse = (Math.sin(time * 5 + side) + 1) / 2;
                int c = colors.color(side * 90);
                r.glowDot(tip.x, tip.y, tip.z, 0.08 * s * (0.6 + pulse), ColorUtil.fade(c, 0.9f), ColorUtil.withAlpha(c, 0), 12);
            }
        }
    }

    /** Стиль «Перья»: отдельные пёрышки от корня к краю, слоями. */
    private void feathers(R3D r, Vec3d anchor, Vec3d out, Vec3d upAxis, double s, float a, float[][] shapePts) {
        int n = shapePts.length;
        for (int i = 1; i < n - 1; i++) {
            float[] p = shapePts[i];
            Vec3d tip = anchor.add(out.multiply(p[0] * s)).add(upAxis.multiply(p[1] * s));
            Vec3d base = anchor.add(out.multiply(p[0] * s * 0.25)).add(upAxis.multiply(p[1] * s * 0.25 + 0.02));
            Vec3d dir = tip.subtract(base);
            Vec3d side = dir.crossProduct(out.crossProduct(upAxis)).normalize().multiply(0.07 * s);
            int c = colors.color(i * 30);
            r.quad4(base.add(side.multiply(0.4)), tip.add(side), tip.subtract(side), base.subtract(side.multiply(0.4)),
                    ColorUtil.fade(c, a), ColorUtil.fade(c, a * 0.5f), ColorUtil.fade(c, a * 0.5f), ColorUtil.fade(c, a), false);
            r.line(base.x, base.y, base.z, tip.x, tip.y, tip.z, ColorUtil.fade(c, Math.min(1f, a + 0.3f)), ColorUtil.fade(c, a * 0.3f));
        }
    }
}
