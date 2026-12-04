package dev.lumen.modules.client;

import dev.lumen.mixin.HandledScreenAccessor;
import dev.lumen.module.Category;
import dev.lumen.module.ColorScheme;
import dev.lumen.module.Module;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.Generic3x3ContainerScreen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.HopperScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import net.minecraft.screen.slot.Slot;

/**
 * Свой стиль инвентаря, сундуков и шалкеров: тёмная полупрозрачная панель, скруглённые слоты.
 * Выключите модуль — вернётся обычный вид Minecraft.
 */
public class InventoryStyle extends Module {
    public static final InventoryStyle INSTANCE = new InventoryStyle();

    public final ModeSetting style = add(new ModeSetting("Стиль", "Lumen", "Lumen", "Стекло", "Тёмный", "Неон"));
    public final ColorScheme colors = new ColorScheme(this);
    public final NumberSetting opacity = add(new NumberSetting("Непрозрачность фона", 85, 20, 100, 5, "%"));
    public final NumberSetting radius = add(new NumberSetting("Скругление", 8, 0, 14, 1));
    public final BoolSetting inventory = add(new BoolSetting("Инвентарь", true));
    public final BoolSetting chests = add(new BoolSetting("Сундуки, шалкеры, воронки", true));
    public final BoolSetting slotGlow = add(new BoolSetting("Подсветка заполненных слотов", false));

    private InventoryStyle() {
        super("Inventory Style", "Свой красивый инвентарь и сундуки вместо обычного вида Minecraft", Category.CLIENT);
    }

    public boolean appliesTo(Object screen) {
        if (!isEnabled()) return false;
        if (screen instanceof InventoryScreen) return inventory.on();
        if (screen instanceof GenericContainerScreen || screen instanceof ShulkerBoxScreen
                || screen instanceof HopperScreen || screen instanceof Generic3x3ContainerScreen) return chests.on();
        return false;
    }

    /** Цвет подписей («Инвентарь», «Сундук») на тёмном фоне. */
    public int labelColor() {
        return style.is("Неон") ? colors.color(0) : 0xFFE4E4EE;
    }

    private int panelColor() {
        int a = Math.round(opacity.getFloat() * 2.55f);
        return switch (style.get()) {
            case "Стекло" -> ColorUtil.withAlpha(0xFF1A1A28, Math.round(a * 0.55f));
            case "Тёмный" -> ColorUtil.withAlpha(0xFF0A0A0D, a);
            case "Неон" -> ColorUtil.withAlpha(0xFF0D0716, a);
            default -> ColorUtil.withAlpha(0xFF111119, a);
        };
    }

    /** Рисует фон окна вместо ванильной текстуры. */
    public void drawBackground(DrawContext ctx, HandledScreen<?> screen) {
        HandledScreenAccessor acc = (HandledScreenAccessor) (Object) screen;
        float x = acc.lumen$getX(), y = acc.lumen$getY();
        float w = acc.lumen$getBackgroundWidth(), h = acc.lumen$getBackgroundHeight();
        float r = radius.getFloat();
        int c1 = colors.color(0), c2 = colors.color(180);

        R2D.shadow(ctx, x, y, w, h, r, 16f, 0x90000000);
        if (style.is("Неон")) R2D.glow(ctx, x, y, w, h, r, 14f, ColorUtil.withAlpha(c1, 70));
        else R2D.glow(ctx, x, y, w, h, r, 12f, ColorUtil.withAlpha(c1, 28));
        R2D.round(ctx, x, y, w, h, r, panelColor());
        if (style.is("Стекло")) R2D.roundGradientV(ctx, x, y, w, h * 0.5f, r, 0x14FFFFFF, 0x00FFFFFF);
        R2D.roundOutline(ctx, x, y, w, h, r, style.is("Неон") ? 1f : 0.7f,
                style.is("Неон") ? ColorUtil.withAlpha(c1, 220) : 0x22FFFFFF);
        R2D.roundGradientH(ctx, x + r, y + 0.6f, w - r * 2, 1.3f, 0.65f, c1, c2);

        for (Slot slot : screen.getScreenHandler().slots) {
            float sx = x + slot.x - 1, sy = y + slot.y - 1;
            boolean filled = slot.hasStack();
            R2D.round(ctx, sx + 0.5f, sy + 0.5f, 17, 17, 3, 0x46000000);
            R2D.roundOutline(ctx, sx + 0.5f, sy + 0.5f, 17, 17, 3, 0.5f, 0x12FFFFFF);
            if (filled && slotGlow.on()) R2D.roundGradientV(ctx, sx + 0.5f, sy + 0.5f, 17, 17, 3, 0x00FFFFFF, ColorUtil.withAlpha(c1, 50));
        }
    }

    /** Для инвентаря: рамка вокруг модели игрока и стрелка крафта. */
    public void drawInventoryExtras(DrawContext ctx, Screen screen, int mouseX, int mouseY) {
        if (!(screen instanceof HandledScreen<?> hs)) return;
        HandledScreenAccessor acc = (HandledScreenAccessor) (Object) hs;
        int x = acc.lumen$getX(), y = acc.lumen$getY();
        R2D.round(ctx, x + 26, y + 8, 49, 70, 5, 0x5A000000);
        R2D.roundOutline(ctx, x + 26, y + 8, 49, 70, 5, 0.5f, 0x14FFFFFF);
        // стрелка от сетки крафта к результату
        int c = ColorUtil.withAlpha(colors.color(0), 220);
        float ay = y + 37, ax0 = x + 136, ax1 = x + 149;
        R2D.line(ctx, ax0, ay, ax1, ay, 1.6f, c);
        R2D.line(ctx, ax1, ay, ax1 - 4, ay - 3.5f, 1.6f, c);
        R2D.line(ctx, ax1, ay, ax1 - 4, ay + 3.5f, 1.6f, c);
        if (mc.player != null) {
            InventoryScreen.drawEntity(ctx, x + 26, y + 8, x + 75, y + 78, 30, 0.0625f, mouseX, mouseY, mc.player);
        }
    }
}
