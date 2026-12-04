package dev.lumen.module;

import dev.lumen.setting.NumberSetting;
import net.minecraft.client.gui.DrawContext;

/** Элемент HUD, который можно перетаскивать, масштабировать и перекрашивать. */
public abstract class HudModule extends Module {
    public float x;
    public float y;
    protected int width = 60;
    protected int height = 16;

    /** Общие настройки любого элемента HUD. */
    public final NumberSetting scale = add(new NumberSetting("Размер", 1.0, 0.5, 2.0, 0.05, "x"));
    public final ColorScheme accent = new ColorScheme(this, "Акцент", 0xFF8B5CFF, 0xFF2FD6FF);
    public final NumberSetting background = add(new NumberSetting("Фон", 86, 0, 100, 2, "%"));

    protected HudModule(String name, String description, float defaultX, float defaultY) {
        this(name, description, Category.HUD, defaultX, defaultY);
    }

    protected HudModule(String name, String description, Category category, float defaultX, float defaultY) {
        super(name, description, category);
        this.x = defaultX;
        this.y = defaultY;
    }

    /**
     * Рисует элемент в точке (x, y) в своём масштабе 1:1 и обновляет width/height.
     * Масштаб «Размер» применяется снаружи.
     *
     * @param preview true, когда открыт редактор: показываем пример, даже если данных нет
     */
    public abstract void render(DrawContext ctx, float tickDelta, boolean preview);

    /** Ширина на экране (с учётом размера). */
    public int getWidth() {
        return Math.round(width * scale.getFloat());
    }

    public int getHeight() {
        return Math.round(height * scale.getFloat());
    }

    /** Не даём элементу уйти за экран. */
    public void clampToScreen() {
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        x = Math.max(0, Math.min(sw - getWidth(), x));
        y = Math.max(0, Math.min(sh - getHeight(), y));
    }

    public boolean isHovered(double mx, double my) {
        return mx >= x && mx <= x + getWidth() && my >= y && my <= y + getHeight();
    }

    /** Отрисовка с масштабом и цветами элемента — вызывается менеджером модулей. */
    public void renderScaled(DrawContext ctx, float tickDelta, boolean preview) {
        float s = scale.getFloat();
        dev.lumen.modules.hud.HudStyle.begin(accent, background.getFloat() / 100f);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0);
        ctx.getMatrices().scale(s, s, 1f);
        ctx.getMatrices().translate(-x, -y, 0);
        try {
            render(ctx, tickDelta, preview);
        } finally {
            ctx.getMatrices().pop();
            dev.lumen.modules.hud.HudStyle.end();
        }
    }
}
