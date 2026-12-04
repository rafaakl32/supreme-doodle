package dev.lumen.render;

import dev.lumen.module.Category;
import net.minecraft.client.gui.DrawContext;

/** Векторные иконки, нарисованные примитивами — чёткие при любом масштабе. */
public final class Icons {
    private Icons() {
    }

    public static void category(DrawContext ctx, Category c, float cx, float cy, float s, int color) {
        switch (c) {
            case VISUAL -> eye(ctx, cx, cy, s, color);
            case COSMETIC -> sparkle(ctx, cx, cy, s, color);
            case HUD -> layout(ctx, cx, cy, s, color);
            case PVP -> sword(ctx, cx, cy, s, color);
            case CLIENT -> gear(ctx, cx, cy, s, color);
        }
    }

    /** s — половина размера иконки. */
    public static void eye(DrawContext ctx, float cx, float cy, float s, int color) {
        float t = Math.max(1.1f, s * 0.2f);
        R2D.arc(ctx, cx, cy + s * 0.75f, s * 1.15f, t, 218, 104, color);
        R2D.arc(ctx, cx, cy - s * 0.75f, s * 1.15f, t, 38, 104, color);
        R2D.circle(ctx, cx, cy, s * 0.38f, color);
    }

    public static void sparkle(DrawContext ctx, float cx, float cy, float s, int color) {
        float t = Math.max(1.1f, s * 0.2f);
        R2D.line(ctx, cx, cy - s, cx, cy + s, t, color);
        R2D.line(ctx, cx - s, cy, cx + s, cy, t, color);
        float d = s * 0.45f;
        R2D.line(ctx, cx - d, cy - d, cx + d, cy + d, t * 0.75f, color);
        R2D.line(ctx, cx - d, cy + d, cx + d, cy - d, t * 0.75f, color);
        R2D.circle(ctx, cx, cy, t * 0.9f, color);
    }

    public static void layout(DrawContext ctx, float cx, float cy, float s, int color) {
        float t = Math.max(1.1f, s * 0.18f);
        R2D.roundOutline(ctx, cx - s, cy - s * 0.85f, s * 2, s * 1.7f, s * 0.35f, t, color);
        R2D.round(ctx, cx - s * 0.55f, cy - s * 0.4f, s * 0.45f, s * 0.8f, 1, color);
        R2D.round(ctx, cx + s * 0.1f, cy - s * 0.4f, s * 0.45f, s * 0.3f, 1, color);
        R2D.round(ctx, cx + s * 0.1f, cy + s * 0.1f, s * 0.45f, s * 0.3f, 1, color);
    }

    public static void sword(DrawContext ctx, float cx, float cy, float s, int color) {
        float t = Math.max(1.2f, s * 0.22f);
        R2D.line(ctx, cx - s * 0.55f, cy + s * 0.55f, cx + s, cy - s, t, color);
        R2D.line(ctx, cx - s * 0.75f, cy + s * 0.05f, cx - s * 0.05f, cy + s * 0.75f, t, color);
        R2D.line(ctx, cx - s * 0.6f, cy + s * 0.6f, cx - s, cy + s, t * 1.1f, color);
    }

    public static void gear(DrawContext ctx, float cx, float cy, float s, int color) {
        float t = Math.max(1.1f, s * 0.22f);
        R2D.ringCircle(ctx, cx, cy, s * 0.62f, t, color);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            float c = (float) Math.cos(a), sn = (float) Math.sin(a);
            R2D.line(ctx, cx + c * s * 0.6f, cy + sn * s * 0.6f, cx + c * s, cy + sn * s, t * 1.1f, color);
        }
    }

    public static void search(DrawContext ctx, float cx, float cy, float s, int color) {
        float t = Math.max(1.1f, s * 0.22f);
        R2D.ringCircle(ctx, cx - s * 0.2f, cy - s * 0.2f, s * 0.6f, t, color);
        R2D.line(ctx, cx + s * 0.25f, cy + s * 0.25f, cx + s * 0.9f, cy + s * 0.9f, t, color);
    }

    public static void dots(DrawContext ctx, float cx, float cy, float s, int color) {
        for (int i = -1; i <= 1; i++) R2D.circle(ctx, cx + i * s * 0.7f, cy, s * 0.22f, color);
    }

    public static void check(DrawContext ctx, float cx, float cy, float s, int color) {
        float t = Math.max(1.2f, s * 0.25f);
        R2D.line(ctx, cx - s * 0.7f, cy, cx - s * 0.2f, cy + s * 0.5f, t, color);
        R2D.line(ctx, cx - s * 0.2f, cy + s * 0.5f, cx + s * 0.75f, cy - s * 0.5f, t, color);
    }

    public static void cross(DrawContext ctx, float cx, float cy, float s, int color) {
        float t = Math.max(1.2f, s * 0.25f);
        R2D.line(ctx, cx - s * 0.6f, cy - s * 0.6f, cx + s * 0.6f, cy + s * 0.6f, t, color);
        R2D.line(ctx, cx - s * 0.6f, cy + s * 0.6f, cx + s * 0.6f, cy - s * 0.6f, t, color);
    }

    public static void move(DrawContext ctx, float cx, float cy, float s, int color) {
        float t = Math.max(1.1f, s * 0.2f);
        R2D.line(ctx, cx - s, cy, cx + s, cy, t, color);
        R2D.line(ctx, cx, cy - s, cx, cy + s, t, color);
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i;
            float c = (float) Math.cos(a), sn = (float) Math.sin(a);
            float tipX = cx + c * s, tipY = cy + sn * s;
            R2D.line(ctx, tipX, tipY, tipX - c * s * 0.35f - sn * s * 0.3f, tipY - sn * s * 0.35f + c * s * 0.3f, t, color);
            R2D.line(ctx, tipX, tipY, tipX - c * s * 0.35f + sn * s * 0.3f, tipY - sn * s * 0.35f - c * s * 0.3f, t, color);
        }
    }

    public static void bell(DrawContext ctx, float cx, float cy, float s, int color) {
        float t = Math.max(1.1f, s * 0.2f);
        R2D.arc(ctx, cx, cy, s * 0.6f, t, 180, 180, color);
        R2D.line(ctx, cx - s * 0.6f, cy, cx - s * 0.8f, cy + s * 0.6f, t, color);
        R2D.line(ctx, cx + s * 0.6f, cy, cx + s * 0.8f, cy + s * 0.6f, t, color);
        R2D.line(ctx, cx - s * 0.9f, cy + s * 0.6f, cx + s * 0.9f, cy + s * 0.6f, t, color);
        R2D.circle(ctx, cx, cy + s * 0.85f, s * 0.18f, color);
    }

    /** Логотип клиента: кольцо с точкой и «лучами». */
    public static void logo(DrawContext ctx, float cx, float cy, float s, int c1, int c2) {
        R2D.softDot(ctx, cx, cy, s * 1.9f, dev.lumen.util.ColorUtil.withAlpha(c1, 70));
        R2D.circleGradient(ctx, cx, cy, s, c1, c2);
        R2D.circle(ctx, cx, cy, s * 0.55f, 0xFF0E0E15);
        R2D.circle(ctx, cx, cy, s * 0.28f, 0xFFFFFFFF);
    }
}
