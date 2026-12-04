package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.ColorScheme;
import dev.lumen.module.Module;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

/** Хитмаркер у прицела при попадании, как в шутерах. */
public class HitMarker extends Module {
    public static final HitMarker INSTANCE = new HitMarker();

    public final ModeSetting style = add(new ModeSetting("Вид", "Крестик", "Крестик", "Кольцо", "Уголки"));
    public final ColorScheme colors = new ColorScheme(this, "", 0xFFFFFFFF, 0xFFFF4F5E);
    public final NumberSetting size = add(new NumberSetting("Размер", 1.0, 0.5, 2.5, 0.05, "x"));
    public final NumberSetting duration = add(new NumberSetting("Длительность", 350, 150, 1000, 25, " мс"));
    public final BoolSetting critRed = add(new BoolSetting("Красный при крите", true));

    private long start;
    private boolean crit;

    private HitMarker() {
        super("Hit Marker", "Хитмаркер у прицела при попадании, как в шутерах", Category.VISUAL);
    }

    @Override
    public void onAttack(Entity target) {
        if (!(target instanceof LivingEntity) || mc.player == null) return;
        start = System.currentTimeMillis();
        crit = mc.player.fallDistance > 0 && !mc.player.isOnGround() && !mc.player.isClimbing() && !mc.player.isTouchingWater();
    }

    @Override
    public void onRender2D(DrawContext ctx, float tickDelta) {
        float t = (System.currentTimeMillis() - start) / duration.getFloat();
        if (t >= 1f || start == 0) return;
        float cx = mc.getWindow().getScaledWidth() / 2f, cy = mc.getWindow().getScaledHeight() / 2f;
        float a = 1f - Anim.easeInOutQuad(t);
        float pop = 1f + (1f - Anim.easeOutCubic(Math.min(1f, t * 3))) * 0.6f;
        float s = size.getFloat() * pop;
        int c = crit && critRed.on() ? 0xFFFF3B4E : colors.color(0);
        c = ColorUtil.fade(c, a);
        int o = ColorUtil.fade(0xA0000000, a);
        switch (style.get()) {
            case "Кольцо" -> {
                R2D.ringCircle(ctx, cx, cy, 7 * s, 1.8f, o);
                R2D.ringCircle(ctx, cx, cy, 7 * s, 1.2f, c);
            }
            case "Уголки" -> {
                float d = 5 * s, l = 3 * s;
                for (int i = 0; i < 4; i++) {
                    float sx = i % 2 == 0 ? -1 : 1, sy = i < 2 ? -1 : 1;
                    R2D.line(ctx, cx + sx * d, cy + sy * d, cx + sx * (d + l), cy + sy * d, 1.4f, c);
                    R2D.line(ctx, cx + sx * d, cy + sy * d, cx + sx * d, cy + sy * (d + l), 1.4f, c);
                }
            }
            default -> {
                float in = 3.5f * s, out = 7.5f * s;
                for (int i = 0; i < 4; i++) {
                    float sx = i % 2 == 0 ? -1 : 1, sy = i < 2 ? -1 : 1;
                    R2D.line(ctx, cx + sx * in, cy + sy * in, cx + sx * out, cy + sy * out, 2.6f, o);
                    R2D.line(ctx, cx + sx * in, cy + sy * in, cx + sx * out, cy + sy * out, 1.5f, c);
                }
            }
        }
    }
}
