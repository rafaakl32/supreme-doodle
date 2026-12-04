package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ColorSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;

/** Красная вспышка по краям экрана при уроне и пульсация при низком здоровье. */
public class DamageVignette extends Module {
    public static final DamageVignette INSTANCE = new DamageVignette();

    public final BoolSetting flash = add(new BoolSetting("Вспышка при уроне", true));
    public final BoolSetting lowHp = add(new BoolSetting("Пульс при низком HP", true));
    public final NumberSetting threshold = add(new NumberSetting("Низкое HP ниже", 6, 1, 15, 0.5, " ❤").visibleIf(() -> INSTANCE.lowHp.on()));
    public final NumberSetting strength = add(new NumberSetting("Сила", 70, 10, 100, 5, "%"));
    public final ColorSetting color = add(new ColorSetting("Цвет", 0xFFFF1E3C));

    private float hurt;
    private int lastHurtTime;

    private DamageVignette() {
        super("Damage Vignette", "Красная вспышка по краям экрана при уроне и при низком HP", Category.VISUAL);
    }

    @Override
    public void onRender2D(DrawContext ctx, float tickDelta) {
        if (mc.player == null) return;
        float dt = Anim.dt();
        if (flash.on() && mc.player.hurtTime > lastHurtTime) hurt = 1f;
        lastHurtTime = mc.player.hurtTime;
        hurt = Anim.approach(hurt, 0f, 3.5f, dt);

        float hp = (mc.player.getHealth() + mc.player.getAbsorptionAmount()) / 2f;
        float low = 0f;
        if (lowHp.on() && hp <= threshold.getFloat() && mc.player.isAlive()) {
            float k = 1f - hp / threshold.getFloat();
            float pulse = (float) ((Math.sin(System.currentTimeMillis() / (220.0 - k * 90)) + 1) / 2);
            low = (0.35f + 0.65f * k) * (0.55f + 0.45f * pulse);
        }
        float a = Math.max(hurt, low) * strength.getFloat() / 100f;
        if (a < 0.01f) return;

        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        int edge = ColorUtil.fade(color.get(), a * 0.75f), clear = ColorUtil.withAlpha(color.get(), 0);
        float d = Math.min(sw, sh) * 0.22f;
        R2D.gradientV(ctx, 0, 0, sw, d, edge, clear);
        R2D.gradientV(ctx, 0, sh - d, sw, d, clear, edge);
        R2D.gradientH(ctx, 0, 0, d, sh, edge, clear);
        R2D.gradientH(ctx, sw - d, 0, d, sh, clear, edge);
    }
}
