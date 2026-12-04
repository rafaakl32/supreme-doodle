package dev.lumen.render;

import dev.lumen.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;

/**
 * 2D-графика интерфейса со сглаживанием.
 * Фигуры строятся из полигонов с субпиксельными координатами, а край сглаживается тонкой
 * полупрозрачной «бахромой» шириной в один физический пиксель. Тени и свечение — это такие же
 * кольца, но широкие и с плавным затуханием.
 */
public final class R2D {
    private R2D() {
    }

    private static final int MAX = 4 * 20 + 8;
    private static final float[] PX = new float[MAX], PY = new float[MAX], NX = new float[MAX], NY = new float[MAX];
    private static int count;

    // ------------------------------------------------------------------ служебное

    /** Размер одного физического пикселя в единицах интерфейса. */
    public static float pixel() {
        double s = MinecraftClient.getInstance().getWindow().getScaleFactor();
        return (float) (1.0 / Math.max(1.0, s));
    }

    private static void quad(VertexConsumer vc, Matrix4f m,
                             float x1, float y1, int c1, float x2, float y2, int c2,
                             float x3, float y3, int c3, float x4, float y4, int c4) {
        float area = (x1 * y2 - x2 * y1) + (x2 * y3 - x3 * y2) + (x3 * y4 - x4 * y3) + (x4 * y1 - x1 * y4);
        if (Math.abs(area) < 1e-7f) return;
        if (area < 0) {
            vc.vertex(m, x1, y1, 0).color(c1);
            vc.vertex(m, x2, y2, 0).color(c2);
            vc.vertex(m, x3, y3, 0).color(c3);
            vc.vertex(m, x4, y4, 0).color(c4);
        } else {
            vc.vertex(m, x1, y1, 0).color(c1);
            vc.vertex(m, x4, y4, 0).color(c4);
            vc.vertex(m, x3, y3, 0).color(c3);
            vc.vertex(m, x2, y2, 0).color(c2);
        }
    }

    private static int segmentsFor(float r) {
        float physical = r / pixel();
        return Math.max(2, Math.min(18, Math.round(physical * 0.5f) + 2));
    }

    /** Контур скруглённого прямоугольника с отдельным радиусом каждого угла (по часовой стрелке). */
    private static void buildRound(float x, float y, float w, float h, float rTL, float rTR, float rBR, float rBL) {
        float max = Math.min(w, h) / 2f;
        rTL = Math.max(0, Math.min(max, rTL));
        rTR = Math.max(0, Math.min(max, rTR));
        rBR = Math.max(0, Math.min(max, rBR));
        rBL = Math.max(0, Math.min(max, rBL));
        count = 0;
        corner(x + rTL, y + rTL, rTL, 180, 270);
        corner(x + w - rTR, y + rTR, rTR, 270, 360);
        corner(x + w - rBR, y + h - rBR, rBR, 0, 90);
        corner(x + rBL, y + h - rBL, rBL, 90, 180);
    }

    private static void corner(float cx, float cy, float r, float fromDeg, float toDeg) {
        int seg = r <= 0.01f ? 2 : segmentsFor(r);
        for (int i = 0; i <= seg; i++) {
            double a = Math.toRadians(fromDeg + (toDeg - fromDeg) * i / seg);
            float nx = (float) Math.cos(a), ny = (float) Math.sin(a);
            PX[count] = cx + nx * r;
            PY[count] = cy + ny * r;
            NX[count] = nx;
            NY[count] = ny;
            count++;
        }
    }

    private static void buildCircle(float cx, float cy, float r) {
        int seg = Math.max(12, Math.min(MAX - 1, Math.round(r / pixel() * 0.9f) + 8));
        count = 0;
        for (int i = 0; i < seg; i++) {
            double a = Math.PI * 2 * i / seg;
            float nx = (float) Math.cos(a), ny = (float) Math.sin(a);
            PX[count] = cx + nx * r;
            PY[count] = cy + ny * r;
            NX[count] = nx;
            NY[count] = ny;
            count++;
        }
    }

    @FunctionalInterface
    private interface Shader {
        int at(float x, float y);
    }

    /** Заливка текущего контура «веером» от центра + сглаженный край. */
    private static void fillPath(DrawContext ctx, Shader shader, float cx, float cy, boolean aa) {
        if (count < 3) return;
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        float f = pixel();
        int n = count;
        float[] px = PX.clone(), py = PY.clone(), nx = NX.clone(), ny = NY.clone();
        ctx.draw(vcp -> {
            VertexConsumer vc = vcp.getBuffer(RenderLayer.getGui());
            int cc = shader.at(cx, cy);
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                int ci = shader.at(px[i], py[i]), cj = shader.at(px[j], py[j]);
                quad(vc, m, cx, cy, cc, px[i], py[i], ci, px[j], py[j], cj, cx, cy, cc);
                if (aa) {
                    quad(vc, m, px[i], py[i], ci, px[j], py[j], cj,
                            px[j] + nx[j] * f, py[j] + ny[j] * f, ColorUtil.withAlpha(cj, 0),
                            px[i] + nx[i] * f, py[i] + ny[i] * f, ColorUtil.withAlpha(ci, 0));
                }
            }
        });
    }

    /** Кольцо вокруг текущего контура от смещения d0 до d1 с цветами c0 → c1. */
    private static void ringPath(DrawContext ctx, float d0, float d1, int c0, int c1) {
        if (count < 2) return;
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        int n = count;
        float[] px = PX.clone(), py = PY.clone(), nx = NX.clone(), ny = NY.clone();
        ctx.draw(vcp -> {
            VertexConsumer vc = vcp.getBuffer(RenderLayer.getGui());
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                quad(vc, m,
                        px[i] + nx[i] * d0, py[i] + ny[i] * d0, c0,
                        px[j] + nx[j] * d0, py[j] + ny[j] * d0, c0,
                        px[j] + nx[j] * d1, py[j] + ny[j] * d1, c1,
                        px[i] + nx[i] * d1, py[i] + ny[i] * d1, c1);
            }
        });
    }

    // ------------------------------------------------------------------ прямоугольники

    public static void rect(DrawContext ctx, float x, float y, float w, float h, int color) {
        if (w <= 0 || h <= 0 || ColorUtil.alpha(color) == 0) return;
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        ctx.draw(vcp -> quad(vcp.getBuffer(RenderLayer.getGui()), m, x, y, color, x, y + h, color, x + w, y + h, color, x + w, y, color));
    }

    public static void gradientH(DrawContext ctx, float x, float y, float w, float h, int left, int right) {
        if (w <= 0 || h <= 0) return;
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        ctx.draw(vcp -> quad(vcp.getBuffer(RenderLayer.getGui()), m, x, y, left, x, y + h, left, x + w, y + h, right, x + w, y, right));
    }

    public static void gradientV(DrawContext ctx, float x, float y, float w, float h, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        ctx.draw(vcp -> quad(vcp.getBuffer(RenderLayer.getGui()), m, x, y, top, x, y + h, bottom, x + w, y + h, bottom, x + w, y, top));
    }

    /** Скруглённый прямоугольник со сглаживанием. */
    public static void round(DrawContext ctx, float x, float y, float w, float h, float r, int color) {
        round(ctx, x, y, w, h, r, r, r, r, color);
    }

    public static void round(DrawContext ctx, float x, float y, float w, float h, float rTL, float rTR, float rBR, float rBL, int color) {
        if (w <= 0 || h <= 0 || ColorUtil.alpha(color) == 0) return;
        buildRound(x, y, w, h, rTL, rTR, rBR, rBL);
        fillPath(ctx, (px, py) -> color, x + w / 2f, y + h / 2f, true);
    }

    /** Скруглённый прямоугольник с градиентом по четырём углам. */
    public static void roundGradient(DrawContext ctx, float x, float y, float w, float h, float r,
                                     int topLeft, int topRight, int bottomRight, int bottomLeft) {
        if (w <= 0 || h <= 0) return;
        buildRound(x, y, w, h, r, r, r, r);
        fillPath(ctx, (px, py) -> {
            float u = (px - x) / w, v = (py - y) / h;
            int top = ColorUtil.lerp(topLeft, topRight, u);
            int bottom = ColorUtil.lerp(bottomLeft, bottomRight, u);
            return ColorUtil.lerp(top, bottom, v);
        }, x + w / 2f, y + h / 2f, true);
    }

    public static void roundGradientH(DrawContext ctx, float x, float y, float w, float h, float r, int left, int right) {
        roundGradient(ctx, x, y, w, h, r, left, right, right, left);
    }

    public static void roundGradientV(DrawContext ctx, float x, float y, float w, float h, float r, int top, int bottom) {
        roundGradient(ctx, x, y, w, h, r, top, top, bottom, bottom);
    }

    /** Обводка скруглённого прямоугольника. */
    public static void roundOutline(DrawContext ctx, float x, float y, float w, float h, float r, float thickness, int color) {
        if (w <= 0 || h <= 0 || ColorUtil.alpha(color) == 0) return;
        float f = pixel();
        buildRound(x, y, w, h, r, r, r, r);
        int clear = ColorUtil.withAlpha(color, 0);
        ringPath(ctx, -thickness - f, -thickness, clear, color);
        ringPath(ctx, -thickness, 0, color, color);
        ringPath(ctx, 0, f, color, clear);
    }

    /** Мягкая тень (размытие blur) вокруг скруглённого прямоугольника. */
    public static void shadow(DrawContext ctx, float x, float y, float w, float h, float r, float blur, int color) {
        if (ColorUtil.alpha(color) == 0 || blur <= 0) return;
        buildRound(x, y, w, h, r, r, r, r);
        int steps = 4;
        for (int i = 0; i < steps; i++) {
            float t0 = i / (float) steps, t1 = (i + 1) / (float) steps;
            float a0 = (1 - t0) * (1 - t0), a1 = (1 - t1) * (1 - t1);
            ringPath(ctx, blur * t0, blur * t1, ColorUtil.fade(color, a0), ColorUtil.fade(color, a1));
        }
    }

    /** Свечение — тень с цветом. Совместимость со старым API (size → blur). */
    public static void shadow(DrawContext ctx, float x, float y, float w, float h, float r, int size, int color) {
        shadow(ctx, x, y, w, h, r, (float) size, color);
    }

    public static void glow(DrawContext ctx, float x, float y, float w, float h, float r, float blur, int color) {
        shadow(ctx, x, y, w, h, r, blur, color);
    }

    /** Простая прямоугольная рамка в 1 пиксель интерфейса. */
    public static void outline(DrawContext ctx, float x, float y, float w, float h, int color) {
        rect(ctx, x, y, w, 1, color);
        rect(ctx, x, y + h - 1, w, 1, color);
        rect(ctx, x, y + 1, 1, h - 2, color);
        rect(ctx, x + w - 1, y + 1, 1, h - 2, color);
    }

    // ------------------------------------------------------------------ круги и дуги

    public static void circle(DrawContext ctx, float cx, float cy, float r, int color) {
        if (r <= 0 || ColorUtil.alpha(color) == 0) return;
        buildCircle(cx, cy, r);
        fillPath(ctx, (px, py) -> color, cx, cy, true);
    }

    public static void circleGradient(DrawContext ctx, float cx, float cy, float r, int c1, int c2) {
        if (r <= 0) return;
        buildCircle(cx, cy, r);
        fillPath(ctx, (px, py) -> ColorUtil.lerp(c1, c2, ((px - cx) / r + (py - cy) / r) * 0.25f + 0.5f), cx, cy, true);
    }

    /** Мягкое пятно света: центр цвета color, к краю прозрачное. */
    public static void softDot(DrawContext ctx, float cx, float cy, float r, int color) {
        buildCircle(cx, cy, 0.001f);
        ringPath(ctx, 0, r, color, ColorUtil.withAlpha(color, 0));
    }

    public static void ringCircle(DrawContext ctx, float cx, float cy, float r, float thickness, int color) {
        buildCircle(cx, cy, r);
        float f = pixel();
        int clear = ColorUtil.withAlpha(color, 0);
        ringPath(ctx, -thickness - f, -thickness, clear, color);
        ringPath(ctx, -thickness, 0, color, color);
        ringPath(ctx, 0, f, color, clear);
    }

    /** Дуга окружности (углы в градусах, 0 — вправо, по часовой стрелке). */
    public static void arc(DrawContext ctx, float cx, float cy, float r, float thickness, float startDeg, float sweepDeg, int color) {
        if (Math.abs(sweepDeg) < 0.5f || ColorUtil.alpha(color) == 0) return;
        int seg = Math.max(3, Math.min(64, Math.round(Math.abs(sweepDeg) / 6f)));
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        float rIn = r - thickness / 2f, rOut = r + thickness / 2f;
        float f = pixel();
        int clear = ColorUtil.withAlpha(color, 0);
        ctx.draw(vcp -> {
            VertexConsumer vc = vcp.getBuffer(RenderLayer.getGui());
            for (int i = 0; i < seg; i++) {
                double a0 = Math.toRadians(startDeg + sweepDeg * i / seg), a1 = Math.toRadians(startDeg + sweepDeg * (i + 1) / seg);
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                quad(vc, m, cx + c0 * rIn, cy + s0 * rIn, color, cx + c0 * rOut, cy + s0 * rOut, color,
                        cx + c1 * rOut, cy + s1 * rOut, color, cx + c1 * rIn, cy + s1 * rIn, color);
                quad(vc, m, cx + c0 * rOut, cy + s0 * rOut, color, cx + c0 * (rOut + f), cy + s0 * (rOut + f), clear,
                        cx + c1 * (rOut + f), cy + s1 * (rOut + f), clear, cx + c1 * rOut, cy + s1 * rOut, color);
                quad(vc, m, cx + c0 * (rIn - f), cy + s0 * (rIn - f), clear, cx + c0 * rIn, cy + s0 * rIn, color,
                        cx + c1 * rIn, cy + s1 * rIn, color, cx + c1 * (rIn - f), cy + s1 * (rIn - f), clear);
            }
        });
    }

    /** Отрезок заданной толщины со сглаживанием. */
    public static void line(DrawContext ctx, float x1, float y1, float x2, float y2, float thickness, int color) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1e-4f) return;
        float nx = -dy / len, ny = dx / len;
        float h = thickness / 2f, f = pixel();
        int clear = ColorUtil.withAlpha(color, 0);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        ctx.draw(vcp -> {
            VertexConsumer vc = vcp.getBuffer(RenderLayer.getGui());
            quad(vc, m, x1 + nx * h, y1 + ny * h, color, x2 + nx * h, y2 + ny * h, color, x2 - nx * h, y2 - ny * h, color, x1 - nx * h, y1 - ny * h, color);
            quad(vc, m, x1 + nx * h, y1 + ny * h, color, x1 + nx * (h + f), y1 + ny * (h + f), clear, x2 + nx * (h + f), y2 + ny * (h + f), clear, x2 + nx * h, y2 + ny * h, color);
            quad(vc, m, x1 - nx * h, y1 - ny * h, color, x2 - nx * h, y2 - ny * h, color, x2 - nx * (h + f), y2 - ny * (h + f), clear, x1 - nx * (h + f), y1 - ny * (h + f), clear);
        });
    }

    // ------------------------------------------------------------------ текст (совместимость)

    public static TextRenderer font() {
        return MinecraftClient.getInstance().textRenderer;
    }

    public static int text(DrawContext ctx, String s, float x, float y, int color) {
        Fonts.draw(ctx, s, x, y, color, false);
        return Math.round(x + width(s));
    }

    public static int textShadow(DrawContext ctx, String s, float x, float y, int color) {
        Fonts.draw(ctx, s, x, y, color, false, 1f, true);
        return Math.round(x + width(s));
    }

    public static void textCentered(DrawContext ctx, String s, float cx, float y, int color) {
        Fonts.centered(ctx, s, cx, y, color, false, 1f);
    }

    public static int width(String s) {
        return Fonts.width(s, false);
    }

    public static int height() {
        return 9;
    }

    public static void gradientText(DrawContext ctx, String s, float x, float y, java.util.function.IntUnaryOperator colorAtIndex, boolean bold) {
        Fonts.gradient(ctx, s, x, y, colorAtIndex, bold, 1f);
    }

    public static String trim(String s, int maxWidth) {
        return Fonts.trim(s, maxWidth, false, 1f);
    }
}
