package dev.lumen.gui;

import dev.lumen.modules.client.Theme;
import dev.lumen.modules.hud.Crosshair;
import dev.lumen.render.Fonts;
import dev.lumen.render.R2D;
import dev.lumen.setting.GridSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Редактор своего прицела: рисуйте по клеткам ЛКМ, стирайте ПКМ. */
public class CrosshairEditor extends Screen {
    private final Screen parent;
    private final GridSetting grid = Crosshair.INSTANCE.pixels;
    private static final float CELL = 12;

    private Boolean paintValue;
    private float px, py;

    private record Button(String label, float x, float y, float w, float h, Runnable action) {
    }

    private final List<Button> buttons = new ArrayList<>();

    public CrosshairEditor(Screen parent) {
        super(Text.literal("Редактор прицела"));
        this.parent = parent;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, width, height, 0xC0050508, 0xD00D0820);
    }

    private float gridX() {
        return px + 16;
    }

    private float gridY() {
        return py + 38;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderBackground(ctx, mx, my, delta);
        int n = grid.size;
        float pw = 16 + n * CELL + 20 + 130 + 16, ph = 38 + n * CELL + 34;
        px = width / 2f - pw / 2f;
        py = height / 2f - ph / 2f;
        buttons.clear();

        R2D.shadow(ctx, px, py, pw, ph, 10, 20f, 0xB0000000);
        R2D.round(ctx, px, py, pw, ph, 10, 0xF20F0F15);
        R2D.roundOutline(ctx, px, py, pw, ph, 10, 0.6f, 0x18FFFFFF);
        Fonts.draw(ctx, "Свой прицел", px + 16, py + 12, 0xFFF3F3F8, true, 1.25f, false);
        Fonts.draw(ctx, "ЛКМ — рисовать, ПКМ — стирать, можно водить мышью", px + 16, py + 26, 0xFF7D7D92, false, 0.75f, false);

        // сетка
        float gx = gridX(), gy = gridY();
        R2D.round(ctx, gx - 3, gy - 3, n * CELL + 6, n * CELL + 6, 5, 0xFF16161F);
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                float cx = gx + x * CELL, cy = gy + y * CELL;
                boolean on = grid.get(x, y);
                boolean center = x == n / 2 || y == n / 2;
                int bg = center ? 0xFF22222E : 0xFF1C1C26;
                R2D.rect(ctx, cx + 0.5f, cy + 0.5f, CELL - 1, CELL - 1, on ? ColorUtil.withAlpha(Theme.color(x * 12 + y * 12), 255) : bg);
                if (mx >= cx && mx < cx + CELL && my >= cy && my < cy + CELL) R2D.outline(ctx, cx, cy, CELL, CELL, 0xA0FFFFFF);
            }
        }

        // кнопки
        float bx = gx + n * CELL + 20, by = gy;
        addButton(ctx, "Очистить", bx, by, grid::clear, mx, my);
        addButton(ctx, "Как в Minecraft", bx, by + 22, () -> grid.load(GridSetting.vanillaCross(n)), mx, my);
        addButton(ctx, "Крест с разрывом", bx, by + 44, () -> grid.load(GridSetting.gapCross(n)), mx, my);
        addButton(ctx, "Точка", bx, by + 66, () -> grid.load(GridSetting.dot(n)), mx, my);
        addButton(ctx, "Кружок", bx, by + 88, () -> grid.load(GridSetting.circle(n)), mx, my);
        addButton(ctx, "Инвертировать", bx, by + 110, () -> {
            boolean[] v = new boolean[n * n];
            for (int i = 0; i < v.length; i++) v[i] = !grid.get(i % n, i / n);
            grid.load(v);
        }, mx, my);

        // предпросмотр в реальном размере на светлом и тёмном фоне
        float pvy = by + 136;
        Fonts.draw(ctx, "Предпросмотр", bx, pvy, 0xFF9A9AB0, false, 0.8f, false);
        drawPreview(ctx, bx, pvy + 12, 0xFF6E8BA8, 1);
        drawPreview(ctx, bx + 42, pvy + 12, 0xFF2A2A2A, 1);
        drawPreview(ctx, bx + 84, pvy + 12, 0xFF6E8BA8, 2);

        // готово
        float dx = px + pw - 16 - 90, dy = py + ph - 26;
        boolean dh = mx >= dx && mx < dx + 90 && my >= dy && my < dy + 18;
        R2D.roundGradientH(ctx, dx, dy, 90, 18, 6, Theme.color(0), Theme.color(150));
        if (dh) R2D.roundOutline(ctx, dx, dy, 90, 18, 6, 1f, 0x80FFFFFF);
        Fonts.centered(ctx, "Готово", dx + 45, dy + 5, 0xFFFFFFFF, true, 0.95f);
        buttons.add(new Button("Готово", dx, dy, 90, 18, this::close));
    }

    private void drawPreview(DrawContext ctx, float x, float y, int bg, int scale) {
        int n = grid.size;
        float s = n * scale + 10;
        R2D.round(ctx, x, y, s, s, 4, bg);
        for (int yy = 0; yy < n; yy++) for (int xx = 0; xx < n; xx++) {
            if (grid.get(xx, yy)) {
                int c = (bg & 0xFF) > 0x60 ? 0xFF1A1A1A : 0xFFF0F0F0;
                R2D.rect(ctx, x + 5 + xx * scale, y + 5 + yy * scale, scale, scale, c);
            }
        }
    }

    private void addButton(DrawContext ctx, String label, float x, float y, Runnable action, int mx, int my) {
        float w = 130, h = 18;
        boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
        R2D.round(ctx, x, y, w, h, 6, hov ? 0xFF24242F : 0xFF1B1B25);
        R2D.roundOutline(ctx, x, y, w, h, 6, 0.6f, hov ? ColorUtil.withAlpha(Theme.color(0), 200) : 0x14FFFFFF);
        Fonts.draw(ctx, label, x + 8, y + 5, 0xFFD6D6E2, false, 0.88f, false);
        buttons.add(new Button(label, x, y, w, h, action));
    }

    private boolean paintAt(double mx, double my) {
        int n = grid.size;
        int x = (int) Math.floor((mx - gridX()) / CELL), y = (int) Math.floor((my - gridY()) / CELL);
        if (x < 0 || y < 0 || x >= n || y >= n) return false;
        if (paintValue != null) grid.set(x, y, paintValue);
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Button b : buttons) {
            if (mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h) {
                b.action.run();
                return true;
            }
        }
        paintValue = button == 0 ? Boolean.TRUE : button == 1 ? Boolean.FALSE : null;
        if (paintAt(mx, my)) return true;
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (paintValue != null && paintAt(mx, my)) return true;
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        paintValue = null;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }
}
