package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.ColorScheme;
import dev.lumen.module.Module;
import dev.lumen.render.Fonts;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import dev.lumen.util.Targets;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/**
 * Здоровье над головой: полоска и/или число. Можно показывать только у того,
 * на кого навели прицел, у цели или у всех игроков.
 */
public class HealthBars extends Module {
    public static final HealthBars INSTANCE = new HealthBars();

    public final ModeSetting show = add(new ModeSetting("Когда показывать HP", "Над всеми игроками", "Над всеми игроками", "При наведении", "Цель (наведение + удар)"));
    public final ModeSetting look = add(new ModeSetting("Вид", "Полоска + число", "Полоска + число", "Только полоска", "Только число", "Сердечки"));
    public final BoolSetting invisible = add(new BoolSetting("Невидимые игроки тоже", true));
    public final BoolSetting mobs = add(new BoolSetting("Мобы тоже", false));
    public final NumberSetting range = add(new NumberSetting("Дистанция", 32, 6, 64, 2, " бл."));
    public final NumberSetting width = add(new NumberSetting("Ширина", 0.8, 0.4, 1.6, 0.05));
    public final NumberSetting height = add(new NumberSetting("Высота над головой", 0.55, 0.2, 1.5, 0.05));
    public final NumberSetting textSize = add(new NumberSetting("Размер текста", 1.0, 0.5, 2.0, 0.05, "x"));
    public final BoolSetting themed = add(new BoolSetting("Цвета клиента", false));
    public final ColorScheme colors = new ColorScheme(this);

    /** Плавное появление/исчезновение по id сущности. */
    private final Map<Integer, float[]> fade = new HashMap<>();

    private HealthBars() {
        super("Health Bars", "HP над головой игрока — при наведении, у цели или у всех", Category.VISUAL);
    }

    private boolean wanted(LivingEntity e) {
        if (e == mc.player || e.isSpectator() || e instanceof ArmorStandEntity) return false;
        if (!(e instanceof PlayerEntity) && !mobs.on()) return false;
        if (e.isInvisible() && !invisible.on()) return false;
        if (e.squaredDistanceTo(mc.player) > range.get() * range.get()) return false;
        return switch (show.get()) {
            case "При наведении" -> aimed == e;
            case "Цель (наведение + удар)" -> aimed == e || Targets.current(5000, false) == e;
            default -> true; // «Над всеми игроками»
        };
    }

    private Entity aimed;

    /** На кого смотрит прицел — на всю дистанцию модуля, а не только на длину руки. Стены перекрывают. */
    private Entity findAimed(float td) {
        Entity cam = mc.getCameraEntity();
        if (cam == null) return null;
        double dist = range.get();
        Vec3d start = cam.getCameraPosVec(td);
        Vec3d dir = cam.getRotationVec(td);
        Vec3d end = start.add(dir.multiply(dist));
        var blockHit = mc.world.raycast(new net.minecraft.world.RaycastContext(start, end,
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, cam));
        double maxSq = blockHit.getType() == net.minecraft.util.hit.HitResult.Type.MISS ? dist * dist : start.squaredDistanceTo(blockHit.getPos());
        net.minecraft.util.math.Box box = cam.getBoundingBox().stretch(dir.multiply(dist)).expand(1.0);
        var hit = net.minecraft.entity.projectile.ProjectileUtil.raycast(cam, start, end, box,
                e -> e instanceof LivingEntity && e != mc.player && !e.isSpectator() && (!e.isInvisible() || invisible.on()), maxSq);
        return hit == null ? null : hit.getEntity();
    }

    @Override
    public void onRender3D(R3D r) {
        if (mc.world == null || mc.player == null) return;
        float dt = Anim.dt();
        aimed = findAimed(r.tickDelta);
        Map<Integer, LivingEntity> candidates = new HashMap<>();
        for (Entity e : mc.world.getEntities()) {
            if (e instanceof LivingEntity living && living.isAlive() && wanted(living)) candidates.put(e.getId(), living);
        }
        for (Integer id : candidates.keySet()) fade.computeIfAbsent(id, k -> new float[]{0f});
        Iterator<Map.Entry<Integer, float[]>> it = fade.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, float[]> en = it.next();
            boolean want = candidates.containsKey(en.getKey());
            en.getValue()[0] = Anim.approach(en.getValue()[0], want ? 1f : 0f, 12f, dt);
            Entity ent = mc.world.getEntityById(en.getKey());
            if (!want && (en.getValue()[0] < 0.01f || !(ent instanceof LivingEntity))) {
                it.remove();
                continue;
            }
            if (ent instanceof LivingEntity living) draw(r, living, en.getValue()[0]);
        }
    }

    private void draw(R3D r, LivingEntity p, float alpha) {
        Vec3d pos = p.getLerpedPos(r.tickDelta).add(0, p.getHeight() + height.get(), 0);
        float max = Math.max(1, p.getMaxHealth());
        float hp = p.getHealth() + p.getAbsorptionAmount();
        float frac = Math.max(0, Math.min(1, p.getHealth() / max));
        float abs = Math.max(0, Math.min(1, p.getAbsorptionAmount() / max));
        // подальше — крупнее, чтобы читалось
        double dist = r.cam.distanceTo(pos);
        double k = Math.max(1.0, Math.sqrt(dist) * 0.32);
        double w = width.get() * k, h = 0.075 * k;
        int good = themed.on() ? colors.color(0) : ColorUtil.lerp(0xFFFF3B4E, 0xFF3DE36B, frac);
        int good2 = themed.on() ? colors.color(160) : ColorUtil.lerp(0xFFFF8A3D, 0xFF8BFF5C, frac);
        boolean bar = !look.is("Только число") && !look.is("Сердечки");
        boolean number = !look.is("Только полоска");

        if (bar) {
            Vec3d left = pos.subtract(r.right.multiply(w / 2));
            Vec3d upv = r.up.multiply(h / 2);
            Vec3d a1 = left.subtract(upv), a2 = left.add(upv), a3 = a2.add(r.right.multiply(w)), a4 = a1.add(r.right.multiply(w));
            int bg = ColorUtil.fade(0xC0101016, alpha);
            r.quad4(a1, a2, a3, a4, bg, bg, bg, bg, false);
            Vec3d in = r.up.multiply(h * 0.2), sx = r.right.multiply(0.012 * k);
            Vec3d b1 = a1.add(in).add(sx), b2 = a2.subtract(in).add(sx);
            double inner = w - 0.024 * k;
            Vec3d b3 = b2.add(r.right.multiply(inner * frac)), b4 = b1.add(r.right.multiply(inner * frac));
            r.quad4(b1, b2, b3, b4, ColorUtil.fade(good, alpha), ColorUtil.fade(good, alpha), ColorUtil.fade(good2, alpha), ColorUtil.fade(good2, alpha), false);
            if (abs > 0) {
                Vec3d c1 = b4, c2 = b3, c3 = c2.add(r.right.multiply(inner * Math.min(abs, 1 - frac))), c4 = c1.add(r.right.multiply(inner * Math.min(abs, 1 - frac)));
                int gold = ColorUtil.fade(0xFFFFD43B, alpha);
                r.quad4(c1, c2, c3, c4, gold, gold, gold, gold, false);
            }
        }
        if (number || look.is("Сердечки")) {
            String txt = look.is("Сердечки")
                    ? hearts(hp, max)
                    : String.format(Locale.ROOT, "%.1f", hp / 2f) + " ❤";
            Vec3d tp = bar ? pos.add(r.up.multiply(h * 1.6)) : pos;
            text(r, txt, tp, (float) (0.022 * k * textSize.get()), ColorUtil.fade(look.is("Сердечки") ? 0xFFFF4F6D : good, alpha), alpha);
        }
    }

    private static String hearts(float hp, float max) {
        int full = Math.round(hp / 2f);
        int total = Math.max(full, Math.round(max / 2f));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(total, 15); i++) sb.append(i < full ? '❤' : '♡');
        return sb.toString();
    }

    private void text(R3D r, String s, Vec3d p, float scale, int color, float alpha) {
        TextRenderer tr = mc.textRenderer;
        Text t = Fonts.text(s, true);
        Matrix4f m = new Matrix4f(
                (float) r.right.x * scale, (float) r.right.y * scale, (float) r.right.z * scale, 0,
                (float) -r.up.x * scale, (float) -r.up.y * scale, (float) -r.up.z * scale, 0,
                0, 0, scale, 0,
                (float) (p.x - r.cam.x), (float) (p.y - r.cam.y), (float) (p.z - r.cam.z), 1);
        float w = tr.getWidth(t);
        int bg = ColorUtil.fade(0x70000000, alpha);
        tr.draw(t, -w / 2f, -8f, color, true, m, r.consumers, TextRenderer.TextLayerType.NORMAL, bg, 0xF000F0);
        if (r.consumers instanceof VertexConsumerProvider.Immediate imm) imm.draw();
    }
}
