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

import java.util.concurrent.ThreadLocalRandom;

/** Аниме-линии скорости по краям экрана при быстром движении и полёте на элитрах. */
public class SpeedLines extends Module {
    public static final SpeedLines INSTANCE = new SpeedLines();

    public final NumberSetting threshold = add(new NumberSetting("С какой скорости", 8, 3, 30, 0.5, " бл/с"));
    public final NumberSetting density = add(new NumberSetting("Количество", 40, 10, 120, 5));
    public final NumberSetting strength = add(new NumberSetting("Яркость", 60, 10, 100, 5, "%"));
    public final BoolSetting onlyElytra = add(new BoolSetting("Только на элитрах", false));
    public final ColorSetting color = add(new ColorSetting("Цвет", 0xFFFFFFFF));

    private float intensity;
    private final float[] angles = new float[120];
    private final float[] lens = new float[120];
    private final long[] born = new long[120];

    private SpeedLines() {
        super("Speed Lines", "Линии скорости по краям экрана при быстром движении", Category.VISUAL);
    }

    @Override
    public void onRender2D(DrawContext ctx, float tickDelta) {
        if (mc.player == null) return;
        double bps = mc.player.getVelocity().length() * 20;
        boolean allowed = !onlyElytra.on() || mc.player.isGliding();
        float target = allowed ? (float) Math.max(0, Math.min(1, (bps - threshold.get()) / (threshold.get() * 1.5))) : 0f;
        intensity = Anim.approach(intensity, target, 5f, Anim.dt());
        if (intensity < 0.02f) return;

        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        float cx = sw / 2f, cy = sh / 2f;
        float maxR = (float) Math.sqrt(cx * cx + cy * cy);
        long now = System.currentTimeMillis();
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        int n = Math.min(angles.length, density.getInt());
        float a = intensity * strength.getFloat() / 100f;
        for (int i = 0; i < n; i++) {
            if (now - born[i] > 120 + rnd.nextInt(160)) {
                angles[i] = (float) (rnd.nextDouble() * Math.PI * 2);
                lens[i] = 0.15f + rnd.nextFloat() * 0.35f;
                born[i] = now;
            }
            float life = Math.min(1f, (now - born[i]) / 200f);
            float ang = angles[i];
            float r0 = maxR * (0.62f + 0.3f * (1 - lens[i])) - life * 20;
            float r1 = r0 + maxR * lens[i];
            float x0 = cx + (float) Math.cos(ang) * r0, y0 = cy + (float) Math.sin(ang) * r0;
            float x1 = cx + (float) Math.cos(ang) * r1, y1 = cy + (float) Math.sin(ang) * r1;
            float la = a * (1f - Math.abs(life - 0.5f) * 1.6f);
            if (la <= 0) continue;
            R2D.line(ctx, x0, y0, x1, y1, 1.2f + lens[i] * 2f, ColorUtil.fade(color.get(), la * 0.7f));
        }
    }
}
