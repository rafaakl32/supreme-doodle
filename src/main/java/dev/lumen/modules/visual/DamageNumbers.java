package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.render.Fonts;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Всплывающие цифры урона над сущностями. */
public class DamageNumbers extends Module {
    public static final DamageNumbers INSTANCE = new DamageNumbers();

    public final BoolSetting heal = add(new BoolSetting("Показывать лечение", false));
    public final BoolSetting self = add(new BoolSetting("Свой урон", false));
    public final NumberSetting size = add(new NumberSetting("Размер", 1.0, 0.5, 2.0, 0.05, "x"));
    public final NumberSetting range = add(new NumberSetting("Дистанция", 24, 6, 64, 2, " бл."));

    private record Popup(Vec3d pos, String text, int color, long start, double drift) {
    }

    private final Map<Integer, Float> health = new HashMap<>();
    private final List<Popup> popups = new ArrayList<>();

    private DamageNumbers() {
        super("Damage Numbers", "Всплывающие цифры урона над противниками", Category.VISUAL);
    }

    @Override
    public void onDisable() {
        health.clear();
        popups.clear();
    }

    @Override
    public void onTick() {
        if (mc.world == null || mc.player == null) {
            health.clear();
            return;
        }
        double maxSq = range.get() * range.get();
        Map<Integer, Float> seen = new HashMap<>();
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof LivingEntity living) || e.squaredDistanceTo(mc.player) > maxSq) continue;
            if (e == mc.player && !self.on()) continue;
            float hp = living.getHealth() + living.getAbsorptionAmount();
            seen.put(e.getId(), hp);
            Float before = health.get(e.getId());
            if (before == null) continue;
            float diff = hp - before;
            if (Math.abs(diff) < 0.05f) continue;
            if (diff > 0 && !heal.on()) continue;
            ThreadLocalRandom r = ThreadLocalRandom.current();
            Vec3d pos = e.getPos().add((r.nextDouble() - 0.5) * e.getWidth(), e.getHeight() + 0.25, (r.nextDouble() - 0.5) * e.getWidth());
            String txt = String.format(Locale.ROOT, diff > 0 ? "+%.1f" : "%.1f", diff / 2f);
            int color = diff > 0 ? 0xFF5CFF8A : (-diff >= 6 ? 0xFFFF4F5E : (-diff >= 3 ? 0xFFFFA43D : 0xFFFFE15C));
            popups.add(new Popup(pos, txt, color, System.currentTimeMillis(), (r.nextDouble() - 0.5) * 0.4));
            if (popups.size() > 60) popups.remove(0);
        }
        health.clear();
        health.putAll(seen);
    }

    @Override
    public void onRender3D(R3D r) {
        if (popups.isEmpty()) return;
        long now = System.currentTimeMillis();
        TextRenderer tr = mc.textRenderer;
        Iterator<Popup> it = popups.iterator();
        while (it.hasNext()) {
            Popup p = it.next();
            float t = (now - p.start) / 1100f;
            if (t >= 1f) {
                it.remove();
                continue;
            }
            float rise = (float) (1 - Math.pow(1 - t, 3));
            double x = p.pos.x + r.right.x * p.drift * rise;
            double y = p.pos.y + rise * 0.7;
            double z = p.pos.z + r.right.z * p.drift * rise;
            float pop = t < 0.15f ? 0.6f + t / 0.15f * 0.55f : 1.15f - Math.min(0.15f, (t - 0.15f) * 0.5f);
            float s = 0.028f * size.getFloat() * pop * (float) Math.max(1.0, Math.sqrt(r.cam.distanceTo(new Vec3d(x, y, z))) * 0.35);
            float alpha = t > 0.7f ? 1f - (t - 0.7f) / 0.3f : 1f;

            Matrix4f m = new Matrix4f(
                    (float) r.right.x * s, (float) r.right.y * s, (float) r.right.z * s, 0,
                    (float) -r.up.x * s, (float) -r.up.y * s, (float) -r.up.z * s, 0,
                    0, 0, s, 0,
                    (float) (x - r.cam.x), (float) (y - r.cam.y), (float) (z - r.cam.z), 1);
            Text text = Fonts.text(p.text, true);
            float w = tr.getWidth(text);
            int color = ColorUtil.fade(p.color, alpha);
            int outline = ColorUtil.fade(0xFF000000, alpha * 0.85f);
            for (int[] o : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                tr.draw(text, -w / 2f + o[0] * 0.6f, -4.5f + o[1] * 0.6f, outline, false, m, r.consumers, net.minecraft.client.font.TextRenderer.TextLayerType.SEE_THROUGH, 0, 0xF000F0);
            }
            tr.draw(text, -w / 2f, -4.5f, color, false, m, r.consumers, net.minecraft.client.font.TextRenderer.TextLayerType.SEE_THROUGH, 0, 0xF000F0);
        }
        // цифры рисуются слоями текста — отправляем их сразу, чтобы они точно попали в этот кадр
        if (r.consumers instanceof net.minecraft.client.render.VertexConsumerProvider.Immediate imm) imm.draw();
    }
}
