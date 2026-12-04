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
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Расходящееся светящееся кольцо в точке удара. */
public class HitBubble extends Module {
    public static final HitBubble INSTANCE = new HitBubble();

    public final ModeSetting style = add(new ModeSetting("Стиль", "Кольцо", "Кольцо", "Двойное", "Вспышка"));
    public final NumberSetting size = add(new NumberSetting("Размер", 0.7, 0.3, 1.5, 0.05));
    public final NumberSetting duration = add(new NumberSetting("Длительность", 450, 200, 1200, 25, " мс"));
    public final BoolSetting themed = add(new BoolSetting("Цвет клиента", true));
    public final ColorSetting color = add(new ColorSetting("Цвет", 0xFFFFFFFF).visibleIf(() -> !INSTANCE.themed.on()));

    private record Bubble(Vec3d pos, long start, double spin) {
    }

    private final List<Bubble> bubbles = new ArrayList<>();

    private HitBubble() {
        super("Hit Bubble", "Эффект-кольцо на месте удара по сущности", Category.VISUAL);
    }

    @Override
    public void onAttack(Entity target) {
        if (mc.player == null) return;
        Vec3d center = target.getPos().add(0, target.getHeight() * 0.55, 0);
        // немного сдвигаем к игроку, чтобы кольцо было видно поверх модели
        Vec3d toPlayer = mc.player.getEyePos().subtract(center).normalize().multiply(target.getWidth() * 0.6);
        bubbles.add(new Bubble(center.add(toPlayer), System.currentTimeMillis(), Math.random() * Math.PI * 2));
        if (bubbles.size() > 20) bubbles.remove(0);
    }

    @Override
    public void onDisable() {
        bubbles.clear();
    }

    @Override
    public void onRender3D(R3D r) {
        long now = System.currentTimeMillis();
        double dur = duration.get();
        Iterator<Bubble> it = bubbles.iterator();
        while (it.hasNext()) {
            Bubble b = it.next();
            float t = (float) ((now - b.start) / dur);
            if (t >= 1f) {
                it.remove();
                continue;
            }
            float grow = Anim.easeOutCubic(t);
            float fade = 1f - Anim.easeInOutQuad(t);
            double radius = size.get() * (0.25 + grow * 0.75);
            double rot = b.spin + t * Math.PI;
            R3D.ColorFn col = k -> {
                int base = themed.on() ? Theme.color((int) (k * 360)) : color.get();
                return ColorUtil.fade(base, fade);
            };
            switch (style.get()) {
                case "Двойное" -> {
                    r.screenRing(b.pos.x, b.pos.y, b.pos.z, radius * 0.86, radius, rot, 40, col, true);
                    double r2 = radius * 0.6;
                    r.screenRing(b.pos.x, b.pos.y, b.pos.z, r2 * 0.8, r2, -rot, 32, col, true);
                }
                case "Вспышка" -> {
                    int c = themed.on() ? Theme.color() : color.get();
                    r.glowDot(b.pos.x, b.pos.y, b.pos.z, radius, ColorUtil.fade(c, fade * 0.9f), ColorUtil.withAlpha(c, 0), 24);
                    r.screenRing(b.pos.x, b.pos.y, b.pos.z, radius * 0.9, radius, rot, 40, col, true);
                }
                default -> r.screenRing(b.pos.x, b.pos.y, b.pos.z, radius * (0.78 + 0.1 * t), radius, rot, 40, col, true);
            }
        }
    }
}
