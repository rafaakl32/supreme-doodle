package dev.lumen.modules.hud;

import dev.lumen.modules.client.Theme;
import dev.lumen.render.Fonts;
import dev.lumen.render.R2D;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;

/** Единый стиль плашек HUD. */
public final class HudStyle {
    public static final int BG = 0xDC0F0F15;
    public static final int BG_LIGHT = 0xFF1A1A24;
    public static final int TEXT = 0xFFF3F3F8;
    public static final int TEXT_DIM = 0xFF8D8DA2;
    public static final float RADIUS = 6f;

    private HudStyle() {
    }

    private static dev.lumen.module.ColorScheme current;
    private static float bgAlpha = 1f;

    /** Цвета и прозрачность фона текущего рисуемого элемента HUD. */
    public static void begin(dev.lumen.module.ColorScheme scheme, float background) {
        current = scheme;
        bgAlpha = background;
    }

    public static void end() {
        current = null;
        bgAlpha = 1f;
    }

    /** Акцентный цвет текущего элемента (или цвет клиента). */
    public static int accent(int offset) {
        return current != null ? current.color(offset) : Theme.color(offset);
    }

    private static int bg(int color) {
        return ColorUtil.withAlpha(color, Math.round(ColorUtil.alpha(color) * bgAlpha));
    }

    public static void panel(DrawContext ctx, float x, float y, float w, float h) {
        panel(ctx, x, y, w, h, 1f);
    }

    public static void panel(DrawContext ctx, float x, float y, float w, float h, float alpha) {
        R2D.shadow(ctx, x, y, w, h, RADIUS, 9f, ColorUtil.fade(bg(0x80000000), alpha));
        R2D.round(ctx, x, y, w, h, RADIUS, ColorUtil.fade(bg(BG), alpha));
        R2D.roundOutline(ctx, x, y, w, h, RADIUS, 0.6f, ColorUtil.fade(bg(0x12FFFFFF), alpha));
    }

    /** Плашка с цветным свечением и полоской-градиентом сверху. */
    public static void panelAccent(DrawContext ctx, float x, float y, float w, float h) {
        panelAccent(ctx, x, y, w, h, 1f);
    }

    public static void panelAccent(DrawContext ctx, float x, float y, float w, float h, float alpha) {
        R2D.glow(ctx, x, y, w, h, RADIUS, 10f, ColorUtil.fade(ColorUtil.withAlpha(accent(0), 26), alpha));
        panel(ctx, x, y, w, h, alpha);
        R2D.roundGradientH(ctx, x + RADIUS, y + 0.6f, w - RADIUS * 2, 1.3f, 0.65f,
                ColorUtil.fade(accent(0), alpha), ColorUtil.fade(accent(180), alpha));
    }

    /** Заголовок плашки: цветная точка + жирный текст. */
    public static void title(DrawContext ctx, String text, float x, float y, float alpha) {
        R2D.softDot(ctx, x + 3, y + 4, 6, ColorUtil.fade(ColorUtil.withAlpha(accent(0), 90), alpha));
        R2D.circle(ctx, x + 3, y + 4, 2.1f, ColorUtil.fade(accent(0), alpha));
        Fonts.draw(ctx, text, x + 9, y, ColorUtil.fade(TEXT, alpha), true);
    }

    public static void bar(DrawContext ctx, float x, float y, float w, float h, float progress, int c1, int c2) {
        R2D.round(ctx, x, y, w, h, h / 2f, 0xFF262633);
        float pw = Math.max(0, Math.min(1, progress)) * w;
        if (pw >= 0.5f) R2D.roundGradientH(ctx, x, y, Math.max(h, pw), h, h / 2f, c1, c2);
    }

    public static int durabilityColor(float f) {
        if (f > 0.6f) return ColorUtil.lerp(0xFFFFD84A, 0xFF4BE37A, (f - 0.6f) / 0.4f);
        if (f > 0.25f) return ColorUtil.lerp(0xFFFF8A3D, 0xFFFFD84A, (f - 0.25f) / 0.35f);
        return ColorUtil.lerp(0xFFFF3D4F, 0xFFFF8A3D, f / 0.25f);
    }
}
