package dev.lumen.render;

import dev.lumen.modules.client.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Шрифт клиента: Inter (TTF через шрифтовую систему игры) с откатом на ванильный,
 * если файл шрифта не найден или шрифт выключен в настройках темы.
 */
public final class Fonts {
    public static final Identifier MEDIUM = Identifier.of("lumen", "medium");
    public static final Identifier BOLD = Identifier.of("lumen", "bold");

    private static Boolean present;

    /** Небольшой кэш готовых Text, чтобы не создавать объекты каждый кадр. */
    private static final Map<String, Text> CACHE = new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Text> eldest) {
            return size() > 512;
        }
    };

    private Fonts() {
    }

    private static TextRenderer tr() {
        return MinecraftClient.getInstance().textRenderer;
    }

    public static boolean custom() {
        if (!Theme.INSTANCE.customFont.on()) return false;
        if (present == null) {
            try {
                var rm = MinecraftClient.getInstance().getResourceManager();
                if (rm == null) return false;
                present = rm.getResource(Identifier.of("lumen", "font/inter_medium.ttf")).isPresent();
            } catch (Exception e) {
                present = false;
            }
        }
        return present;
    }

    public static Text text(String s, boolean bold) {
        if (!custom()) return Text.literal(s);
        String key = (bold ? "b" : "m") + s;
        Text t = CACHE.get(key);
        if (t == null) {
            MutableText m = Text.literal(s);
            m.setStyle(Style.EMPTY.withFont(bold ? BOLD : MEDIUM));
            t = m;
            CACHE.put(key, t);
        }
        return t;
    }

    public static int width(String s, boolean bold) {
        if (!custom()) return tr().getWidth(s);
        MutableText m = Text.literal(s);
        m.setStyle(Style.EMPTY.withFont(bold ? BOLD : MEDIUM));
        return tr().getWidth(m);
    }

    private static final Map<String, String> TRIM_CACHE = new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
            return size() > 512;
        }
    };

    public static float width(String s, boolean bold, float scale) {
        return width(s, bold) * scale;
    }

    /** Рисует текст в дробных координатах (через сдвиг матрицы). */
    public static void draw(DrawContext ctx, String s, float x, float y, int color, boolean bold) {
        draw(ctx, s, x, y, color, bold, 1f, false);
    }

    public static void draw(DrawContext ctx, String s, float x, float y, int color, boolean bold, float scale, boolean shadow) {
        if (s == null || s.isEmpty() || (color >>> 24) == 0) return;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0);
        if (scale != 1f) ctx.getMatrices().scale(scale, scale, 1f);
        ctx.drawText(tr(), text(s, bold), 0, 0, color, shadow);
        ctx.getMatrices().pop();
    }

    public static void centered(DrawContext ctx, String s, float cx, float y, int color, boolean bold, float scale) {
        draw(ctx, s, cx - width(s, bold) * scale / 2f, y, color, bold, scale, false);
    }

    /** Текст с переливом цвета по буквам. */
    public static void gradient(DrawContext ctx, String s, float x, float y, java.util.function.IntUnaryOperator color, boolean bold, float scale) {
        float cx = x;
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            draw(ctx, ch, cx, y, color.applyAsInt(i), bold, scale, false);
            cx += width(ch, bold) * scale;
        }
    }

    public static String trim(String s, float maxWidth, boolean bold, float scale) {
        String key = s + '\u0000' + Math.round(maxWidth * 10) + (bold ? 'b' : 'm') + Math.round(scale * 100) + (custom() ? 'c' : 'v');
        String cached = TRIM_CACHE.get(key);
        if (cached != null) return cached;
        String result = s;
        if (width(s, bold) * scale > maxWidth) {
            String dots = "…";
            String cut = s;
            while (!cut.isEmpty() && width(cut + dots, bold) * scale > maxWidth) cut = cut.substring(0, cut.length() - 1);
            result = cut + dots;
        }
        TRIM_CACHE.put(key, result);
        return result;
    }

    /** Высота строки для текущего шрифта (в пикселях интерфейса). */
    public static float lineHeight(float scale) {
        return 9f * scale;
    }
}
