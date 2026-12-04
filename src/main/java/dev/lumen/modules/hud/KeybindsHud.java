package dev.lumen.modules.hud;

import dev.lumen.module.HudModule;
import dev.lumen.module.Module;
import dev.lumen.module.ModuleManager;
import dev.lumen.modules.client.Theme;
import dev.lumen.render.R2D;
import dev.lumen.util.Keys;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

/** Список модулей с назначенными клавишами и их состоянием. */
public class KeybindsHud extends HudModule {
    public static final KeybindsHud INSTANCE = new KeybindsHud();

    private KeybindsHud() {
        super("Hot Keys", "Список биндов и включённых по ним модулей", 6, 60);
    }

    @Override
    public void render(DrawContext ctx, float tickDelta, boolean preview) {
        List<Module> bound = new ArrayList<>();
        for (Module m : ModuleManager.all()) if (m.getKey() > 0) bound.add(m);
        if (bound.isEmpty() && !preview) {
            width = 0;
            height = 0;
            return;
        }
        int rowH = 11;
        int w = 100;
        for (Module m : bound) w = Math.max(w, R2D.width(m.getName()) + R2D.width(Keys.name(m.getKey())) + 28);
        width = w;
        height = 18 + Math.max(1, bound.size()) * rowH + 3;
        HudStyle.panelAccent(ctx, x, y, width, height);
        HudStyle.title(ctx, "Бинды", x + 7, y + 5, 1f);
        R2D.rect(ctx, x + 7, y + 16, width - 14, 0.6f, 0x18FFFFFF);
        if (bound.isEmpty()) {
            R2D.text(ctx, "Нет биндов", x + 6, y + 19, HudStyle.TEXT_DIM);
            return;
        }
        int i = 0;
        for (Module m : bound) {
            float ry = y + 19 + i * rowH;
            boolean on = m.isEnabled();
            if (on) R2D.softDot(ctx, x + 9, ry + 4, 5, dev.lumen.util.ColorUtil.withAlpha(HudStyle.accent(i * 30), 90));
            R2D.circle(ctx, x + 9, ry + 4, 2, on ? HudStyle.accent(i * 30) : 0xFF3A3A48);
            R2D.text(ctx, m.getName(), x + 14, ry, on ? HudStyle.TEXT : HudStyle.TEXT_DIM);
            String key = "[" + Keys.name(m.getKey()) + "]";
            R2D.text(ctx, key, x + width - 6 - R2D.width(key), ry, HudStyle.TEXT_DIM);
            i++;
        }
    }
}
