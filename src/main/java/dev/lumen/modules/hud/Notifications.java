package dev.lumen.modules.hud;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.modules.client.Theme;
import dev.lumen.render.Fonts;
import dev.lumen.render.Icons;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

/** Всплывающие уведомления в правом нижнем углу. */
public class Notifications extends Module {
    public static final Notifications INSTANCE = new Notifications();

    public enum Type { ON, OFF, INFO, WARN }

    public final BoolSetting modules = add(new BoolSetting("О включении модулей", true));
    public final NumberSetting duration = add(new NumberSetting("Длительность", 2.2, 1, 6, 0.1, " с"));
    public final NumberSetting size = add(new NumberSetting("Размер", 1.0, 0.6, 1.6, 0.05, "x"));
    public final dev.lumen.module.ColorScheme colors = new dev.lumen.module.ColorScheme(this);

    private static final class Note {
        final String title, text;
        final Type type;
        final long start;
        float slide;
        float y = -1;

        Note(String title, String text, Type type) {
            this.title = title;
            this.text = text;
            this.type = type;
            this.start = System.currentTimeMillis();
        }
    }

    private final List<Note> notes = new ArrayList<>();

    private Notifications() {
        super("Notifications", "Красивые уведомления о модулях и событиях", Category.HUD);
        setEnabled(true);
    }

    public static void push(String title, String text, Type type) {
        if (!INSTANCE.isEnabled()) return;
        INSTANCE.notes.add(new Note(title, text, type));
        if (INSTANCE.notes.size() > 6) INSTANCE.notes.remove(0);
    }

    public static void moduleToggled(Module m) {
        if (!INSTANCE.isEnabled() || !INSTANCE.modules.on() || m == INSTANCE) return;
        push(m.getName(), m.isEnabled() ? "Модуль включён" : "Модуль выключен", m.isEnabled() ? Type.ON : Type.OFF);
    }

    @Override
    public void onRender2D(DrawContext ctx, float tickDelta) {
        if (notes.isEmpty()) return;
        long now = System.currentTimeMillis();
        long life = (long) (duration.get() * 1000);
        float sc = size.getFloat();
        int sw = Math.round(mc.getWindow().getScaledWidth() / sc), sh = Math.round(mc.getWindow().getScaledHeight() / sc);
        ctx.getMatrices().push();
        ctx.getMatrices().scale(sc, sc, 1f);
        float dt = Anim.dt();
        float targetY = sh - 8;
        for (int i = notes.size() - 1; i >= 0; i--) {
            Note n = notes.get(i);
            long age = now - n.start;
            boolean leaving = age > life;
            n.slide = Anim.approach(n.slide, leaving ? 0f : 1f, leaving ? 9f : 11f, dt);
            if (leaving && n.slide < 0.01f) {
                notes.remove(i);
                continue;
            }
            float h = 30;
            float w = Math.max(130, Math.max(Fonts.width(n.title, true), Fonts.width(n.text, false) * 0.85f) + 46);
            targetY -= h + 5;
            if (n.y < 0) n.y = targetY;
            n.y = Anim.approach(n.y, targetY, 12f, dt);
            float x = sw - 8 - w * Anim.easeOutCubic(n.slide) - 2;
            float a = Anim.clamp01(n.slide * 1.4f);
            draw(ctx, n, x, n.y, w, h, a, Math.min(1f, age / (float) life));
        }
        ctx.getMatrices().pop();
    }

    private void draw(DrawContext ctx, Note n, float x, float y, float w, float h, float a, float progress) {
        int accent = switch (n.type) {
            case ON -> colors.color(0);
            case OFF -> 0xFF6E6E82;
            case WARN -> 0xFFFFB347;
            default -> colors.color(120);
        };
        R2D.shadow(ctx, x, y, w, h, 7, 10f, ColorUtil.fade(0x70000000, a));
        R2D.round(ctx, x, y, w, h, 7, ColorUtil.fade(0xF0111118, a));
        R2D.roundOutline(ctx, x, y, w, h, 7, 0.6f, ColorUtil.fade(0x14FFFFFF, a));

        // иконка
        float icx = x + 15, icy = y + h / 2f;
        R2D.softDot(ctx, icx, icy, 13, ColorUtil.fade(ColorUtil.withAlpha(accent, 60), a));
        R2D.circle(ctx, icx, icy, 8, ColorUtil.fade(ColorUtil.withAlpha(accent, 50), a));
        int iconColor = ColorUtil.fade(accent, a);
        switch (n.type) {
            case ON -> Icons.check(ctx, icx, icy, 4.2f, iconColor);
            case OFF -> Icons.cross(ctx, icx, icy, 3.6f, iconColor);
            case WARN -> {
                R2D.line(ctx, icx, icy - 3.5f, icx, icy + 0.8f, 1.6f, iconColor);
                R2D.circle(ctx, icx, icy + 3.2f, 0.95f, iconColor);
            }
            default -> Icons.bell(ctx, icx, icy - 0.5f, 4f, iconColor);
        }

        Fonts.draw(ctx, n.title, x + 30, y + 6, ColorUtil.fade(0xFFF4F4FA, a), true);
        Fonts.draw(ctx, n.text, x + 30, y + 17, ColorUtil.fade(0xFF9A9AB0, a), false, 0.85f, false);

        // полоска времени
        float bw = (w - 16) * (1f - progress);
        if (bw > 1) R2D.roundGradientH(ctx, x + 8, y + h - 2.5f, bw, 1.2f, 0.6f,
                ColorUtil.fade(accent, a * 0.9f), ColorUtil.fade(ColorUtil.withAlpha(accent, 40), a));
    }
}
