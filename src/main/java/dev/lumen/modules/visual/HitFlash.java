package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.ColorScheme;
import dev.lumen.module.Module;
import dev.lumen.render.Fonts;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

/**
 * Экранные эффекты удара: мягкое свечение по краям экрана, всплывающая надпись «КРИТ!»
 * и пульсирующее кольцо вокруг прицела.
 */
public class HitFlash extends Module {
    public static final HitFlash INSTANCE = new HitFlash();

    public final BoolSetting edges = add(new BoolSetting("Свечение по краям", true));
    public final BoolSetting critText = add(new BoolSetting("Надпись «КРИТ!»", true));
    public final BoolSetting ring = add(new BoolSetting("Кольцо у прицела", true));
    public final NumberSetting strength = add(new NumberSetting("Яркость", 45, 10, 100, 5, "%"));
    public final ColorScheme colors = new ColorScheme(this);

    private long hitAt, critAt;
    private float critRot;

    private HitFlash() {
        super("Hit Flash", "Свечение краёв экрана, «КРИТ!» и кольцо у прицела при ударе", Category.VISUAL);
    }

    @Override
    public void onAttack(Entity target) {
        if (mc.player == null || !(target instanceof LivingEntity)) return;
        hitAt = System.currentTimeMillis();
        boolean crit = mc.player.fallDistance > 0 && !mc.player.isOnGround() && !mc.player.isClimbing() && !mc.player.isTouchingWater();
        if (crit) {
            critAt = hitAt;
            critRot = (float) (Math.random() - 0.5) * 16f;
        }
    }

    @Override
    public void onRender2D(DrawContext ctx, float tickDelta) {
        long now = System.currentTimeMillis();
        float w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        float k = strength.getFloat() / 100f;

        float t = (now - hitAt) / 380f;
        if (t < 1f) {
            float a = (1f - t) * (1f - t);
            if (edges.on()) {
                int c = colors.color(0), c2 = colors.color(180);
                float e = Math.min(w, h) * 0.16f;
                int in = ColorUtil.fade(c, a * k), in2 = ColorUtil.fade(c2, a * k);
                R2D.gradientV(ctx, 0, 0, w, e, in, ColorUtil.withAlpha(c, 0));
                R2D.gradientV(ctx, 0, h - e, w, e, ColorUtil.withAlpha(c2, 0), in2);
                R2D.gradientH(ctx, 0, 0, e, h, in, ColorUtil.withAlpha(c, 0));
                R2D.gradientH(ctx, w - e, 0, e, h, ColorUtil.withAlpha(c2, 0), in2);
            }
            if (ring.on()) {
                float rr = 6f + 14f * Anim.easeOutCubic(t);
                R2D.ringCircle(ctx, w / 2f, h / 2f, rr, 1.6f * (1f - t) + 0.4f, ColorUtil.fade(colors.color(90), a));
            }
        }

        float ct = (now - critAt) / 700f;
        if (critText.on() && ct < 1f) {
            float pop = Anim.easeOutBack(Math.min(1f, ct * 4f));
            float a = ct < 0.6f ? 1f : 1f - (ct - 0.6f) / 0.4f;
            var m = ctx.getMatrices();
            m.push();
            m.translate(w / 2f + 26f, h / 2f - 18f - ct * 10f, 0);
            m.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(critRot));
            float s = 1.3f * pop;
            m.scale(s, s, 1f);
            final float fa = a;
            Fonts.gradient(ctx, "КРИТ!", -Fonts.width("КРИТ!", true) / 2f, -4f,
                    i -> ColorUtil.fade(colors.color(i * 40), fa), true, 1f);
            m.pop();
        }
    }
}
