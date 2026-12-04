package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.ColorScheme;
import dev.lumen.module.Module;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Эффект, когда у игрока срабатывает тотем: золотые кольца и столб света. */
public class TotemPop extends Module {
    public static final TotemPop INSTANCE = new TotemPop();

    public final ColorScheme colors = new ColorScheme(this, "", 0xFFFFD43B, 0xFF5CFF8A);
    public final BoolSetting self = add(new BoolSetting("На себе", true));

    private record Pop(Vec3d pos, double height, long start) {
    }

    private final List<Pop> pops = new ArrayList<>();

    private TotemPop() {
        super("Totem Pop", "Золотые кольца и столб света, когда у игрока ломается тотем", Category.VISUAL);
        colors.mode.set("Градиент");
    }

    /** Вызывается из миксина пакетов (статус сущности 35). */
    public void onPop(Entity e) {
        if (!isEnabled() || (e == mc.player && !self.on())) return;
        pops.add(new Pop(e.getPos(), e.getHeight(), System.currentTimeMillis()));
        if (pops.size() > 12) pops.remove(0);
    }

    @Override
    public void onRender3D(R3D r) {
        long now = System.currentTimeMillis();
        Iterator<Pop> it = pops.iterator();
        while (it.hasNext()) {
            Pop p = it.next();
            float t = (now - p.start) / 1400f;
            if (t >= 1f) {
                it.remove();
                continue;
            }
            float fade = 1f - t;
            for (int k = 0; k < 3; k++) {
                float tk = Math.max(0f, t - k * 0.12f);
                double rad = 0.3 + Anim.easeOutCubic(tk) * 1.8;
                double y = p.pos.y + p.height * (0.15 + k * 0.35);
                float f = fade * (1f - tk);
                int off = k * 90;
                r.ring(p.pos.x, y, p.pos.z, rad * 0.9, rad, 48, q -> ColorUtil.fade(colors.color((int) (q * 720) + off), f),
                        q -> ColorUtil.fade(colors.color((int) (q * 720) + off), f), true);
            }
            double beamH = 3.5 * Anim.easeOutCubic(Math.min(1f, t * 2));
            r.band(p.pos.x, p.pos.y, p.pos.z, 0.35, beamH, 24,
                    q -> ColorUtil.fade(colors.color((int) (q * 360)), 0.5f * fade), q -> ColorUtil.fade(colors.color((int) (q * 360)), 0f), true);
            for (int i = 0; i < 10; i++) {
                double ang = i * 0.628 + t * 4;
                double rad = 0.5 + t * 0.8;
                double y = p.pos.y + t * 2.5 + (i % 3) * 0.3;
                int c = colors.color(i * 36);
                r.glowDot(p.pos.x + Math.cos(ang) * rad, y, p.pos.z + Math.sin(ang) * rad, 0.08, ColorUtil.fade(c, fade), ColorUtil.withAlpha(c, 0), 8);
            }
        }
    }
}
