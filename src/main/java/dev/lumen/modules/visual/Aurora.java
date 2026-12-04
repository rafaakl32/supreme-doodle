package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.ColorScheme;
import dev.lumen.module.Module;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Северное сияние в небе: переливающиеся светящиеся занавесы. */
public class Aurora extends Module {
    public static final Aurora INSTANCE = new Aurora();

    public final ColorScheme colors = new ColorScheme(this, "", 0xFF2BFFA4, 0xFF8B5CFF);
    public final NumberSetting brightness = add(new NumberSetting("Яркость", 45, 10, 100, 5, "%"));
    public final NumberSetting heightK = add(new NumberSetting("Высота", 60, 20, 140, 5, " бл."));
    public final NumberSetting speed = add(new NumberSetting("Скорость", 1.0, 0.1, 3.0, 0.1, "x"));
    public final BoolSetting nightOnly = add(new BoolSetting("Только ночью", true));

    private Aurora() {
        super("Aurora", "Северное сияние в небе — переливающиеся светящиеся занавесы", Category.VISUAL);
        colors.mode.set("Градиент");
    }

    @Override
    public void onRender3D(R3D r) {
        if (mc.world == null) return;
        float a = brightness.getFloat() / 100f;
        if (nightOnly.on()) {
            long time = mc.world.getTimeOfDay() % 24000;
            float night = time > 12500 && time < 23500 ? 1f : 0f;
            if (time > 12500 && time < 13800) night = (time - 12500) / 1300f;
            if (time > 22200 && time < 23500) night = (23500 - time) / 1300f;
            a *= night;
            float rain = mc.world.getRainGradient(r.tickDelta);
            a *= 1f - rain;
        }
        if (a < 0.01f) return;
        double t = System.currentTimeMillis() / 1000.0 * speed.get();
        Vec3d c = r.cam;
        double baseY = c.y + heightK.get();
        for (int band = 0; band < 3; band++) {
            List<Vec3d> pts = new ArrayList<>();
            double dist = 110 + band * 25;
            int n = 64;
            double arcStart = -1.2 + band * 0.9, arcLen = 2.4;
            for (int i = 0; i <= n; i++) {
                double f = i / (double) n;
                double ang = arcStart + f * arcLen + Math.sin(t * 0.07 + band) * 0.2;
                double wave = Math.sin(f * 9 + t * 0.6 + band * 2) * 6 + Math.sin(f * 23 - t * 0.9) * 2.5;
                double x = c.x + Math.cos(ang) * (dist + wave);
                double z = c.z + Math.sin(ang) * (dist + wave);
                double y = baseY + band * 8 + Math.sin(f * 5 + t * 0.3) * 4;
                pts.add(new Vec3d(x, y, z));
            }
            int off = band * 110;
            float ba = a * (band == 1 ? 1f : 0.7f);
            double h = 26 + band * 6;
            r.ribbon(pts, h,
                    q -> ColorUtil.fade(colors.color((int) (q * 400) + off), ba * edge(q)),
                    q -> ColorUtil.fade(colors.color((int) (q * 400) + off + 120), 0f), true);
            r.ribbon(pts, -h * 0.25,
                    q -> ColorUtil.fade(colors.color((int) (q * 400) + off), ba * 0.6f * edge(q)),
                    q -> ColorUtil.fade(colors.color((int) (q * 400) + off), 0f), true);
        }
    }

    /** Плавное затухание к концам занавеса. */
    private static float edge(float q) {
        float e = Math.min(q, 1f - q) * 5f;
        return Math.min(1f, e);
    }
}
