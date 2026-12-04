package dev.lumen.modules.hud;

import dev.lumen.module.HudModule;
import dev.lumen.render.Fonts;
import dev.lumen.render.R2D;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

/** Счётчик комбо: удары подряд без пропущенного урона. */
public class ComboCounter extends HudModule {
    public static final ComboCounter INSTANCE = new ComboCounter();

    private int combo;
    private long lastHit;
    private long popTime;
    private int lastHurt;
    private float visible;

    private ComboCounter() {
        super("Combo Counter", "Сколько ударов подряд вы нанесли, не получив урона", -1, -1);
    }

    @Override
    public void onAttack(Entity target) {
        if (!(target instanceof LivingEntity)) return;
        long now = System.currentTimeMillis();
        combo = now - lastHit < 2500 ? combo + 1 : 1;
        lastHit = now;
        popTime = now;
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        if (mc.player.hurtTime > lastHurt && mc.player.hurtTime > 0) combo = 0;
        lastHurt = mc.player.hurtTime;
        if (System.currentTimeMillis() - lastHit > 2500) combo = 0;
    }

    @Override
    public void render(DrawContext ctx, float tickDelta, boolean preview) {
        if (x < 0 || y < 0) {
            x = mc.getWindow().getScaledWidth() / 2f - 30;
            y = mc.getWindow().getScaledHeight() / 2f - 60;
        }
        int shown = combo >= 2 ? combo : (preview ? 5 : 0);
        visible = Anim.approach(visible, shown > 0 ? 1f : 0f, 10f, Anim.dt());
        width = 60;
        height = 30;
        if (visible < 0.02f) return;
        float pop = 1f + (1f - Anim.easeOutCubic(Math.min(1f, (System.currentTimeMillis() - popTime) / 250f))) * 0.35f;
        String num = "x" + Math.max(shown, 1);
        float cx = x + width / 2f;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx, y + 12, 0);
        ctx.getMatrices().scale(pop, pop, 1);
        R2D.softDot(ctx, 0, 0, 22, ColorUtil.fade(ColorUtil.withAlpha(HudStyle.accent(0), 70), visible));
        Fonts.gradient(ctx, num, -Fonts.width(num, true) * 1.6f / 2f, -7, i -> ColorUtil.fade(HudStyle.accent(i * 40), visible), true, 1.6f);
        ctx.getMatrices().pop();
        Fonts.centered(ctx, "КОМБО", cx, y + 22, ColorUtil.fade(0xFFF3F3F8, visible), true, 0.75f);
    }
}
