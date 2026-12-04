package dev.lumen.gui;

import dev.lumen.Lumen;
import dev.lumen.config.ConfigManager;
import dev.lumen.module.Category;
import dev.lumen.module.HudModule;
import dev.lumen.module.Module;
import dev.lumen.module.ModuleManager;
import dev.lumen.modules.client.Theme;
import dev.lumen.modules.hud.Notifications;
import dev.lumen.render.Fonts;
import dev.lumen.render.Icons;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ColorSetting;
import dev.lumen.setting.GridSetting;
import dev.lumen.setting.KeySetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.setting.Setting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import dev.lumen.util.Keys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Главное меню: окно с боковой панелью категорий, карточками модулей,
 * выдвижной панелью настроек и редактором HUD.
 */
public class ClickGui extends Screen {
    // размеры окна в единицах интерфейса (до масштаба из темы)
    private static final float W = 452, H = 288;
    private static final float SIDEBAR = 122;
    private static final float CARD_H = 44;
    private static final float DRAWER_W = 196;
    private static final float R = 10;

    // палитра интерфейса
    private static final int WINDOW = 0xF20F0F15;
    private static final int SIDEBAR_BG = 0xFF0B0B10;
    private static final int CARD = 0xFF15151D;
    private static final int CARD_HOVER = 0xFF1A1A24;
    private static final int FIELD = 0xFF1B1B25;
    private static final int TEXT = 0xFFF3F3F8;
    private static final int TEXT_2 = 0xFFB9B9C8;
    private static final int TEXT_DIM = 0xFF7D7D92;
    private static final int TRACK = 0xFF2A2A37;

    @FunctionalInterface
    private interface ClickHandler {
        boolean click(double mx, double my, int button);
    }

    @FunctionalInterface
    private interface DragHandler {
        void drag(double mx, double my);
    }

    private record Hit(float x, float y, float w, float h, float clipTop, float clipBottom, ClickHandler handler) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h && my >= clipTop && my < clipBottom;
        }
    }

    private static final Map<Object, float[]> ANIM = new HashMap<>();
    private static final Map<Category, float[]> SCROLL = new EnumMap<>(Category.class);
    private static final Set<ColorSetting> PICKERS = new HashSet<>();
    private static int frame;

    private final List<Hit> hits = new ArrayList<>();
    private final List<Hit> editorHits = new ArrayList<>();
    private DragHandler drag;
    private DragHandler windowDrag;
    private Object draggingSetting;
    private double rawX, rawY;
    private Module bindingModule;
    private KeySetting bindingSetting;
    private Module drawerModule;
    private Module drawerShown;
    private final float[] drawerScroll = new float[2];
    private String search = "";
    private boolean searchFocused;
    private boolean hudEdit;

    /** Открыт ли сейчас редактор HUD (тогда видны все элементы, даже выключенные). */
    public static boolean hudEditorOpen() {
        return net.minecraft.client.MinecraftClient.getInstance().currentScreen instanceof ClickGui g && g.hudEdit;
    }
    private HudModule draggingHud;
    private float hudOffX, hudOffY;

    private float open;
    private float closing = -1;
    private long lastFrame = System.nanoTime();
    private float dt;

    // текущая трансформация окна
    private float wx, wy, scale = 1f, mouseX, mouseY;

    public ClickGui() {
        super(Text.literal("Lumen"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        float a = hudEdit ? 0.35f : 1f;
        if (Theme.INSTANCE.blur.on() && !hudEdit && client != null && client.world != null) applyBlur();
        ctx.fillGradient(0, 0, width, height, ColorUtil.fade(0x8A050508, a * open), ColorUtil.fade(0x9A0D0820, a * open));
    }

    // ================================================================== отрисовка

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long now = System.nanoTime();
        dt = Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        frame = (frame + 1) & 0xFFFFF;
        hits.clear();
        editorHits.clear();

        if (closing >= 0) {
            open = Anim.approach(open, 0f, 16f, dt);
            if (open < 0.02f) {
                super.close();
                return;
            }
        } else {
            open = Anim.approach(open, 1f, 11f, dt);
        }

        renderBackground(ctx, mx, my, delta);

        float edit = anim("hudEdit", hudEdit ? 1f : 0f, 12f);
        if (edit > 0.01f) drawHudEditor(ctx, mx, my, edit);

        float windowAlpha = open * (1f - edit);
        if (windowAlpha > 0.01f) {
            float fit = Math.min(1f, Math.min((width - 12) / W, (height - 12) / H));
            float s = Theme.INSTANCE.guiScale.getFloat() * fit * (0.92f + 0.08f * Anim.easeOutCubic(open)) * (1f - 0.06f * edit);
            scale = s;
            wx = width / 2f + GuiLayout.offsetX - W / 2f;
            wy = height / 2f + GuiLayout.offsetY - H / 2f;
            float cx = wx + W / 2f, cy = wy + H / 2f;
            mouseX = (mx - cx) / s + cx;
            mouseY = (my - cy) / s + cy;

            ctx.getMatrices().push();
            ctx.getMatrices().translate(cx, cy, 0);
            ctx.getMatrices().scale(s, s, 1);
            ctx.getMatrices().translate(-cx, -cy, 0);
            drawWindow(ctx, windowAlpha);
            ctx.getMatrices().pop();
        }

        Notifications.INSTANCE.onRender2D(ctx, delta);
    }

    private float anim(Object key, float target, float speed) {
        float[] st = ANIM.get(key);
        if (st == null) {
            st = new float[]{target, frame};
            ANIM.put(key, st);
            return target;
        }
        if (st[1] != frame) {
            st[0] = Anim.approach(st[0], target, speed, dt);
            st[1] = frame;
        }
        return st[0];
    }

    /** Мелкий текст не становится нечитаемым, когда окно уменьшено. */
    private float fs(float base) {
        return Math.min(base * 1.4f, Math.max(base, 0.7f / Math.max(0.3f, scale)));
    }

    private int a(int color, float alpha) {
        return ColorUtil.fade(color, alpha);
    }

    private boolean hover(float x, float y, float w, float h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private void drawWindow(DrawContext ctx, float al) {
        // окно
        R2D.shadow(ctx, wx, wy, W, H, R, 22f, a(0xB0000000, al));
        R2D.glow(ctx, wx, wy, W, H, R, 30f, a(ColorUtil.withAlpha(Theme.color(0), 28), al));
        R2D.round(ctx, wx, wy, W, H, R, a(WINDOW, al));
        R2D.round(ctx, wx, wy, SIDEBAR, H, R, 0, 0, R, a(SIDEBAR_BG, al));
        R2D.rect(ctx, wx + SIDEBAR, wy + 10, 0.6f, H - 20, a(0x12FFFFFF, al));
        R2D.roundOutline(ctx, wx, wy, W, H, R, 0.6f, a(0x16FFFFFF, al));

        drawSidebar(ctx, al);
        drawContent(ctx, al);
        drawDrawer(ctx, al);

        // перетаскивание окна за шапку
        hits.add(0, new Hit(wx, wy, W, 44, wy, wy + 44, (x, y, b) -> {
            if (b != 0) return false;
            float ox = (float) rawX, oy = (float) rawY;
            float startX = GuiLayout.offsetX, startY = GuiLayout.offsetY;
            windowDrag = (dx, dy) -> {
                GuiLayout.offsetX = startX + ((float) dx - ox);
                GuiLayout.offsetY = startY + ((float) dy - oy);
            };
            return true;
        }));
    }

    // ------------------------------------------------------------------ боковая панель

    private void drawSidebar(DrawContext ctx, float al) {
        float x = wx, y = wy;
        Icons.logo(ctx, x + 22, y + 24, 7, a(Theme.color(0), al), a(Theme.color(180), al));
        Fonts.gradient(ctx, "Lumen", x + 35, y + 15, i -> a(Theme.color(i * 30), al), true, 1.3f);
        Fonts.draw(ctx, "visuals  ·  3.4", x + 35.5f, y + 28, a(TEXT_DIM, al), false, fs(0.72f), false);

        float listY = y + 54;
        float itemH = 26;
        Category[] cats = Category.values();
        int selectedIndex = GuiLayout.selected.ordinal();
        boolean searching = !search.isEmpty();
        float indicator = anim("catY", listY + selectedIndex * (itemH + 3), 16f);
        if (!searching) {
            float px = x + 9, pw = SIDEBAR - 18;
            R2D.glow(ctx, px, indicator, pw, itemH, 7, 8f, a(ColorUtil.withAlpha(Theme.color(0), 40), al));
            R2D.roundGradientH(ctx, px, indicator, pw, itemH, 7,
                    a(ColorUtil.withAlpha(Theme.color(0), 70), al), a(ColorUtil.withAlpha(Theme.color(180), 22), al));
            R2D.round(ctx, px, indicator + 7, 2.2f, itemH - 14, 1.1f, a(Theme.color(0), al));
        }

        for (int i = 0; i < cats.length; i++) {
            Category c = cats[i];
            float iy = listY + i * (itemH + 3);
            boolean active = c == GuiLayout.selected && !searching;
            boolean hov = hover(x + 9, iy, SIDEBAR - 18, itemH);
            float h = anim("cat:" + c.name(), hov && !active ? 1f : 0f, 14f);
            if (h > 0.01f) R2D.round(ctx, x + 9, iy, SIDEBAR - 18, itemH, 7, a(ColorUtil.withAlpha(0xFFFFFFFF, Math.round(10 * h)), al));
            int col = active ? TEXT : ColorUtil.lerp(TEXT_DIM, TEXT_2, h);
            Icons.category(ctx, c, x + 25, iy + itemH / 2f, 4.6f, a(active ? Theme.color(i * 40) : col, al));
            Fonts.draw(ctx, c.title, x + 37, iy + 9, a(col, al), active);
            long enabled = ModuleManager.byCategory(c).stream().filter(Module::isEnabled).count();
            if (enabled > 0 && c != Category.CLIENT) {
                String n = String.valueOf(enabled);
                float nw = Fonts.width(n, false) * fs(0.75f) + 7;
                R2D.round(ctx, x + SIDEBAR - 14 - nw, iy + 8, nw, 10, 5, a(active ? ColorUtil.withAlpha(Theme.color(0), 90) : 0xFF1E1E29, al));
                Fonts.draw(ctx, n, x + SIDEBAR - 14 - nw + 3.5f, iy + 9.7f, a(active ? TEXT : TEXT_DIM, al), false, fs(0.75f), false);
            }
            hits.add(new Hit(x + 9, iy, SIDEBAR - 18, itemH, 0, height * 4f, (mx, my, b) -> {
                if (b != 0) return false;
                GuiLayout.selected = c;
                search = "";
                drawerModule = null;
                return true;
            }));
        }

        // кнопка редактора HUD
        float by = y + H - 66;
        boolean hb = hover(x + 9, by, SIDEBAR - 18, 22);
        float hh = anim("hudBtn", hb ? 1f : 0f, 14f);
        R2D.round(ctx, x + 9, by, SIDEBAR - 18, 22, 7, a(ColorUtil.lerp(0xFF16161F, 0xFF1E1E2A, hh), al));
        R2D.roundOutline(ctx, x + 9, by, SIDEBAR - 18, 22, 7, 0.6f, a(ColorUtil.withAlpha(Theme.color(0), Math.round(40 + 60 * hh)), al));
        Icons.move(ctx, x + 22, by + 11, 4.2f, a(Theme.color(0), al));
        Fonts.draw(ctx, "Редактор HUD", x + 32, by + 7, a(TEXT_2, al), false, fs(0.9f), false);
        hits.add(new Hit(x + 9, by, SIDEBAR - 18, 22, 0, height * 4f, (mx, my, b) -> {
            if (b != 0) return false;
            hudEdit = true;
            drawerModule = null;
            return true;
        }));

        // профиль
        float py = y + H - 36;
        R2D.rect(ctx, x + 12, py - 6, SIDEBAR - 24, 0.6f, a(0x10FFFFFF, al));
        if (client != null && client.player != null) {
            R2D.round(ctx, x + 13, py + 1, 18, 18, 5, a(ColorUtil.withAlpha(Theme.color(0), 160), al));
            ctx.getMatrices().push();
            PlayerSkinDrawer.draw(ctx, client.player.getSkinTextures(), Math.round(x + 14), Math.round(py + 2), 16, ColorUtil.withAlpha(0xFFFFFF, Math.round(255 * al)));
            ctx.getMatrices().pop();
            String name = client.player.getName().getString();
            if (dev.lumen.modules.client.StreamMode.hideName()) name = dev.lumen.modules.client.StreamMode.INSTANCE.alias();
            Fonts.draw(ctx, Fonts.trim(name, SIDEBAR - 46, true, fs(0.9f)), x + 37, py + 2.5f, a(TEXT, al), true, fs(0.9f), false);
            Fonts.draw(ctx, "Right Shift — меню", x + 37, py + 12.5f, a(TEXT_DIM, al), false, fs(0.68f), false);
        }
    }

    // ------------------------------------------------------------------ карточки модулей

    private List<Module> modules() {
        List<Module> list = new ArrayList<>();
        String q = search.toLowerCase(Locale.ROOT).trim();
        for (Module m : ModuleManager.all()) {
            if (q.isEmpty()) {
                if (m.getCategory() == GuiLayout.selected) list.add(m);
            } else if (m.getName().toLowerCase(Locale.ROOT).contains(q) || m.getDescription().toLowerCase(Locale.ROOT).contains(q)) {
                list.add(m);
            }
        }
        return list;
    }

    private void drawContent(DrawContext ctx, float al) {
        float x = wx + SIDEBAR + 14, y = wy;
        float cw = W - SIDEBAR - 28;
        List<Module> mods = modules();

        String title = search.isEmpty() ? GuiLayout.selected.title : "Поиск";
        Fonts.draw(ctx, title, x, y + 13, a(TEXT, al), true, 1.35f, false);
        long on = mods.stream().filter(Module::isEnabled).count();
        Fonts.draw(ctx, mods.size() + " модулей  ·  " + on + " включено", x, y + 28, a(TEXT_DIM, al), false, fs(0.72f), false);

        // поиск
        float sw = 128, sh = 20, sx = wx + W - 14 - sw, sy = y + 13;
        boolean sHover = hover(sx, sy, sw, sh);
        float focus = anim("searchFocus", searchFocused || !search.isEmpty() ? 1f : 0f, 14f);
        R2D.round(ctx, sx, sy, sw, sh, 7, a(ColorUtil.lerp(FIELD, 0xFF20202C, sHover ? 0.5f : 0f), al));
        R2D.roundOutline(ctx, sx, sy, sw, sh, 7, 0.7f, a(ColorUtil.lerp(0x14FFFFFF, ColorUtil.withAlpha(Theme.color(0), 200), focus), al));
        Icons.search(ctx, sx + 11, sy + sh / 2f, 3.6f, a(ColorUtil.lerp(TEXT_DIM, Theme.color(0), focus), al));
        boolean caret = searchFocused && (System.currentTimeMillis() / 500) % 2 == 0;
        String shown = search.isEmpty() && !searchFocused ? "Поиск модулей…" : search + (caret ? "|" : "");
        Fonts.draw(ctx, Fonts.trim(shown, sw - 28, false, fs(0.85f)), sx + 20, sy + 6.5f, a(search.isEmpty() && !searchFocused ? TEXT_DIM : TEXT, al), false, fs(0.85f), false);
        hits.add(new Hit(sx, sy, sw, sh, 0, height * 4f, (mx, my, b) -> {
            searchFocused = true;
            if (b == 1) search = "";
            return true;
        }));

        // сетка карточек
        float gx = x, gy = y + 46, gw = cw, gh = H - 46 - 12;
        int cols = 2;
        float gap = 8;
        float cardW = (gw - gap * (cols - 1)) / cols;
        int rows = (mods.size() + cols - 1) / cols;
        float contentH = rows * (CARD_H + gap) - gap;
        float maxScroll = Math.max(0, contentH - gh);
        float[] sc = SCROLL.computeIfAbsent(search.isEmpty() ? GuiLayout.selected : Category.CLIENT, k -> new float[2]);
        sc[0] = Math.max(0, Math.min(maxScroll, sc[0]));
        sc[1] = Anim.approach(sc[1], sc[0], 16f, dt);

        if (mods.isEmpty()) {
            Fonts.centered(ctx, "Ничего не найдено", gx + gw / 2f, gy + 40, a(TEXT_DIM, al), false, 1f);
        }

        ctx.enableScissor(Math.round(toScreenX(gx)), Math.round(toScreenY(gy)), Math.round(toScreenX(gx + gw)), Math.round(toScreenY(gy + gh)));
        for (int i = 0; i < mods.size(); i++) {
            int col = i % cols, row = i / cols;
            float cx = gx + col * (cardW + gap);
            float cy = gy + row * (CARD_H + gap) - sc[1];
            if (cy + CARD_H < gy || cy > gy + gh) continue;
            drawCard(ctx, mods.get(i), cx, cy, cardW, al, gy, gy + gh, i);
        }
        ctx.disableScissor();

        // мягкое затухание сверху/снизу списка
        if (sc[1] > 1) R2D.gradientV(ctx, gx, gy, gw, 10, a(WINDOW, al), a(ColorUtil.withAlpha(WINDOW, 0), al));
        if (sc[1] < maxScroll - 1) R2D.gradientV(ctx, gx, gy + gh - 12, gw, 12, a(ColorUtil.withAlpha(WINDOW, 0), al), a(WINDOW, al));

        if (maxScroll > 0) {
            float barH = Math.max(18, gh * gh / contentH);
            float barY = gy + (gh - barH) * (sc[1] / maxScroll);
            R2D.round(ctx, wx + W - 7, barY, 2.5f, barH, 1.25f, a(0x40FFFFFF, al));
        }
    }

    private float toScreenX(float x) {
        float cx = wx + W / 2f;
        return (x - cx) * scale + cx;
    }

    private float toScreenY(float y) {
        float cy = wy + H / 2f;
        return (y - cy) * scale + cy;
    }

    private void drawCard(DrawContext ctx, Module m, float x, float y, float w, float al, float clipTop, float clipBottom, int index) {
        boolean hov = drawerModule == null && hover(x, y, w, CARD_H) && mouseY >= clipTop && mouseY < clipBottom;
        float h = anim("hov:" + m.getId(), hov ? 1f : 0f, 14f);
        float on = anim("on:" + m.getId(), m.isEnabled() ? 1f : 0f, 12f);
        int c1 = Theme.color(index * 25), c2 = Theme.color(index * 25 + 150);
        hits.add(new Hit(x, y, w, CARD_H, clipTop, clipBottom, (mx, my, b) -> {
            if (b == 0) {
                if (m.canToggle()) m.toggleByUser();
                else openDrawer(m);
                return true;
            }
            if (b == 1) {
                if (!m.getSettings().isEmpty()) openDrawer(m);
                return true;
            }
            if (b == 2) {
                bindingModule = m;
                bindingSetting = null;
                return true;
            }
            return false;
        }));

        if (on > 0.01f) R2D.glow(ctx, x, y, w, CARD_H, 8, 7f, a(ColorUtil.withAlpha(c1, Math.round(38 * on)), al));
        R2D.round(ctx, x, y, w, CARD_H, 8, a(ColorUtil.lerp(CARD, CARD_HOVER, h), al));
        if (on > 0.01f) {
            R2D.roundGradient(ctx, x, y, w, CARD_H, 8,
                    a(ColorUtil.withAlpha(c1, Math.round(48 * on)), al), a(ColorUtil.withAlpha(c2, Math.round(14 * on)), al),
                    a(ColorUtil.withAlpha(c2, Math.round(6 * on)), al), a(ColorUtil.withAlpha(c1, Math.round(22 * on)), al));
        }
        R2D.roundOutline(ctx, x, y, w, CARD_H, 8, 0.7f,
                a(ColorUtil.lerp(ColorUtil.withAlpha(0xFFFFFFFF, Math.round(10 + 8 * h)), ColorUtil.withAlpha(c1, 150), on), al));

        boolean binding = bindingModule == m;
        String name = binding ? "Нажмите клавишу…" : m.getName();
        Fonts.draw(ctx, Fonts.trim(name, w - 44, true, 1f), x + 10, y + 9, a(binding ? Theme.color(0) : ColorUtil.lerp(TEXT_2, TEXT, Math.max(on, h)), al), true);
        Fonts.draw(ctx, Fonts.trim(m.getDescription(), (w - 20), false, fs(0.74f)), x + 10, y + 22, a(TEXT_DIM, al), false, fs(0.74f), false);

        // переключатель
        if (m.canToggle()) drawSwitch(ctx, x + w - 30, y + 8, on, al, c1, c2);

        // нижняя строка: клавиша и кнопка настроек
        float by = y + CARD_H - 13;
        float rx = x + w - 10;
        if (!m.getSettings().isEmpty()) {
            boolean gh = hover(rx - 12, by - 3, 14, 12);
            Icons.dots(ctx, rx - 5, by + 3, 3.2f, a(gh ? Theme.color(0) : ColorUtil.lerp(TEXT_DIM, TEXT_2, h), al));
            hits.add(new Hit(rx - 14, by - 4, 18, 14, clipTop, clipBottom, (mx, my, b) -> {
                openDrawer(m);
                return true;
            }));
            rx -= 18;
        }
        if (m.getKey() > 0 && !binding) {
            String k = Keys.name(m.getKey());
            float kw = Fonts.width(k, false) * fs(0.7f) + 8;
            R2D.round(ctx, rx - kw, by - 1.5f, kw, 9.5f, 3, a(0xFF22222E, al));
            Fonts.draw(ctx, k, rx - kw + 4, by + 0.5f, a(TEXT_2, al), false, fs(0.7f), false);
        }

    }

    private void drawSwitch(DrawContext ctx, float x, float y, float on, float al, int c1, int c2) {
        float w = 21, h = 11.5f;
        int off = TRACK;
        R2D.roundGradientH(ctx, x, y, w, h, h / 2f, a(ColorUtil.lerp(off, c1, on), al), a(ColorUtil.lerp(off, c2, on), al));
        float kx = x + h / 2f + (w - h) * on;
        if (on > 0.05f) R2D.softDot(ctx, kx, y + h / 2f, 8f, a(ColorUtil.withAlpha(c1, Math.round(70 * on)), al));
        R2D.circle(ctx, kx, y + h / 2f, h / 2f - 1.6f, a(ColorUtil.lerp(0xFFB0B0BE, 0xFFFFFFFF, on), al));
    }

    private void openDrawer(Module m) {
        drawerModule = m;
        drawerScroll[0] = 0;
        drawerScroll[1] = 0;
    }

    // ------------------------------------------------------------------ панель настроек

    private void drawDrawer(DrawContext ctx, float al) {
        float p = anim("drawer", drawerModule != null ? 1f : 0f, 14f);
        if (drawerModule != null) drawerShown = drawerModule;
        if (p < 0.01f || drawerShown == null) return;
        Module m = drawerShown;
        float e = Anim.easeOutCubic(p);

        // затемнение карточек
        R2D.round(ctx, wx + SIDEBAR, wy, W - SIDEBAR, H, 0, R, R, 0, a(0x90000000, al * e));
        if (drawerModule != null) {
            hits.add(new Hit(wx + SIDEBAR, wy, W - SIDEBAR - DRAWER_W, H, 0, height * 4f, (mx, my, b) -> {
                drawerModule = null;
                return true;
            }));
        }

        float x = wx + W - DRAWER_W * e, y = wy;
        R2D.shadow(ctx, x, y, DRAWER_W, H, R, 16f, a(0x90000000, al * e));
        R2D.round(ctx, x, y, DRAWER_W, H, R, R, R, R, a(0xFF111118, al));
        R2D.roundOutline(ctx, x, y, DRAWER_W, H, R, 0.6f, a(0x18FFFFFF, al));
        // блокируем клики «сквозь» панель
        hits.add(new Hit(x, y, DRAWER_W, H, 0, height * 4f, (mx, my, b) -> true));

        // шапка
        boolean backHover = hover(x + 8, y + 10, 18, 18);
        R2D.round(ctx, x + 8, y + 10, 18, 18, 6, a(backHover ? 0xFF22222E : FIELD, al));
        R2D.line(ctx, x + 19, y + 14.5f, x + 14.5f, y + 19, 1.4f, a(TEXT_2, al));
        R2D.line(ctx, x + 14.5f, y + 19, x + 19, y + 23.5f, 1.4f, a(TEXT_2, al));
        hits.add(new Hit(x + 8, y + 10, 18, 18, 0, height * 4f, (mx, my, b) -> {
            drawerModule = null;
            return true;
        }));
        Fonts.draw(ctx, Fonts.trim(m.getName(), DRAWER_W - 70, true, 1.1f), x + 32, y + 11, a(TEXT, al), true, 1.1f, false);
        Fonts.draw(ctx, Fonts.trim(m.getDescription(), DRAWER_W - 42, false, fs(0.68f)), x + 32, y + 22.5f, a(TEXT_DIM, al), false, fs(0.68f), false);
        if (m.canToggle()) {
            float on = anim("on:" + m.getId(), m.isEnabled() ? 1f : 0f, 12f);
            drawSwitch(ctx, x + DRAWER_W - 31, y + 13, on, al, Theme.color(0), Theme.color(180));
            hits.add(new Hit(x + DRAWER_W - 34, y + 10, 26, 18, 0, height * 4f, (mx, my, b) -> {
                m.toggleByUser();
                return true;
            }));
        }
        R2D.rect(ctx, x + 10, y + 36, DRAWER_W - 20, 0.6f, a(0x12FFFFFF, al));

        // список настроек
        float lx = x + 12, lw = DRAWER_W - 24;
        float top = y + 40, bottom = y + H - 8;
        float total = 0;
        for (Setting<?> s : m.getSettings()) if (s.isVisible()) total += settingHeight(s, lw);
        total += 30; // строка клавиши модуля
        float maxScroll = Math.max(0, total - (bottom - top));
        drawerScroll[0] = Math.max(0, Math.min(maxScroll, drawerScroll[0]));
        drawerScroll[1] = Anim.approach(drawerScroll[1], drawerScroll[0], 16f, dt);

        ctx.enableScissor(Math.round(toScreenX(x)), Math.round(toScreenY(top)), Math.round(toScreenX(x + DRAWER_W)), Math.round(toScreenY(bottom)));
        float sy = top + 4 - drawerScroll[1];
        for (Setting<?> s : m.getSettings()) {
            if (!s.isVisible()) continue;
            float h = settingHeight(s, lw);
            if (sy + h > top && sy < bottom) drawSetting(ctx, s, lx, sy, lw, al, top, bottom);
            sy += h;
        }
        drawModuleKey(ctx, m, lx, sy + 4, lw, al, top, bottom);
        ctx.disableScissor();
        if (maxScroll > 0) {
            float trackH = bottom - top;
            float barH = Math.max(16, trackH * trackH / total);
            float barY = top + (trackH - barH) * (drawerScroll[1] / maxScroll);
            R2D.round(ctx, x + DRAWER_W - 5, barY, 2.2f, barH, 1.1f, a(0x40FFFFFF, al));
        }
    }

    private float settingHeight(Setting<?> s, float w) {
        if (s instanceof NumberSetting) return 30;
        if (s instanceof GridSetting) return 40;
        if (s instanceof ModeSetting mode) return 18 + chipRows(mode, w) * 17 + 6;
        if (s instanceof ColorSetting cs) {
            float p = anim("pick:" + System.identityHashCode(cs), PICKERS.contains(cs) ? 1f : 0f, 14f);
            return 24 + 74 * p;
        }
        return 24;
    }

    private int chipRows(ModeSetting mode, float w) {
        int rows = 1;
        float cx = 0;
        for (String opt : mode.getModes()) {
            float cw = Fonts.width(opt, false) * fs(0.8f) + 12;
            if (cx > 0 && cx + cw > w) {
                rows++;
                cx = 0;
            }
            cx += cw + 4;
        }
        return rows;
    }

    private void drawSetting(DrawContext ctx, Setting<?> s, float x, float y, float w, float al, float clipTop, float clipBottom) {
        int label = a(TEXT_2, al);
        if (s instanceof BoolSetting b) {
            float on = anim(b, b.on() ? 1f : 0f, 14f);
            Fonts.draw(ctx, Fonts.trim(b.getName(), w - 30, false, fs(0.9f)), x, y + 7, label, false, fs(0.9f), false);
            drawSwitch(ctx, x + w - 21, y + 5, on, al, Theme.color(0), Theme.color(180));
            hits.add(new Hit(x, y, w, 22, clipTop, clipBottom, (mx, my, btn) -> {
                b.toggle();
                return true;
            }));
        } else if (s instanceof NumberSetting n) {
            String val = n.display();
            Fonts.draw(ctx, Fonts.trim(n.getName(), w - 40, false, fs(0.9f)), x, y + 3, label, false, fs(0.9f), false);
            float vw = Fonts.width(val, false) * fs(0.8f) + 8;
            R2D.round(ctx, x + w - vw, y + 1, vw, 11, 4, a(FIELD, al));
            Fonts.draw(ctx, val, x + w - vw + 4, y + 2.8f, a(TEXT, al), false, fs(0.8f), false);
            float ty = y + 19;
            float p = anim(n, (float) n.percent(), 18f);
            boolean active = draggingSetting == n;
            R2D.round(ctx, x, ty, w, 4, 2, a(TRACK, al));
            if (p > 0.005f) R2D.roundGradientH(ctx, x, ty, Math.max(4, w * p), 4, 2, a(Theme.color(0), al), a(Theme.color(140), al));
            float kx = x + w * p;
            if (active || hover(x - 3, y + 12, w + 6, 16)) R2D.softDot(ctx, kx, ty + 2, 9, a(ColorUtil.withAlpha(Theme.color(0), 90), al));
            R2D.circle(ctx, kx, ty + 2, 4.3f, a(0xFFFFFFFF, al));
            R2D.ringCircle(ctx, kx, ty + 2, 4.3f, 1.1f, a(Theme.color(0), al));
            hits.add(new Hit(x - 4, y + 12, w + 8, 16, clipTop, clipBottom, (mx, my, btn) -> {
                if (btn != 0) return false;
                draggingSetting = n;
                DragHandler d = (dx, dy) -> {
                    double f = Math.max(0, Math.min(1, (dx - x) / w));
                    n.set(n.getMin() + (n.getMax() - n.getMin()) * f);
                };
                d.drag(mx, my);
                drag = d;
                return true;
            }));
        } else if (s instanceof ModeSetting mode) {
            Fonts.draw(ctx, mode.getName(), x, y + 3, label, false, fs(0.9f), false);
            float cx = 0, cy = y + 16;
            for (String opt : mode.getModes()) {
                float cw = Fonts.width(opt, false) * fs(0.8f) + 12;
                if (cx > 0 && cx + cw > w) {
                    cx = 0;
                    cy += 17;
                }
                boolean sel = mode.is(opt);
                float chipX = x + cx, chipY = cy;
                float sa = anim("chip:" + System.identityHashCode(mode) + opt, sel ? 1f : 0f, 14f);
                boolean ch = hover(chipX, chipY, cw, 14);
                R2D.round(ctx, chipX, chipY, cw, 14, 5, a(ColorUtil.lerp(FIELD, 0xFF242431, ch ? 0.6f : 0f), al));
                if (sa > 0.01f) R2D.roundGradientH(ctx, chipX, chipY, cw, 14, 5,
                        a(ColorUtil.withAlpha(Theme.color(0), Math.round(200 * sa)), al), a(ColorUtil.withAlpha(Theme.color(150), Math.round(200 * sa)), al));
                Fonts.draw(ctx, opt, chipX + 6, chipY + 3.5f, a(ColorUtil.lerp(TEXT_DIM, 0xFFFFFFFF, Math.max(sa, ch ? 0.5f : 0f)), al), sel, fs(0.8f), false);
                hits.add(new Hit(chipX, chipY, cw, 14, clipTop, clipBottom, (mx, my, btn) -> {
                    mode.set(opt);
                    return true;
                }));
                cx += cw + 4;
            }
        } else if (s instanceof ColorSetting cs) {
            Fonts.draw(ctx, Fonts.trim(cs.getName(), w - 30, false, fs(0.9f)), x, y + 7, label, false, fs(0.9f), false);
            float sx = x + w - 20;
            R2D.round(ctx, sx, y + 4, 20, 13, 5, a(0xFF000000, al));
            R2D.round(ctx, sx + 1, y + 5, 18, 11, 4, a(ColorUtil.withAlpha(cs.get(), 255), al));
            hits.add(new Hit(x, y, w, 22, clipTop, clipBottom, (mx, my, btn) -> {
                if (!PICKERS.remove(cs)) PICKERS.add(cs);
                return true;
            }));
            float p = anim("pick:" + System.identityHashCode(cs), PICKERS.contains(cs) ? 1f : 0f, 14f);
            if (p > 0.02f) drawPicker(ctx, cs, x, y + 24, w, clipTop, Math.min(clipBottom, y + 24 + 74 * p), al * p);
        } else if (s instanceof GridSetting g) {
            Fonts.draw(ctx, g.getName(), x, y + 4, label, false, fs(0.9f), false);
            // мини-превью рисунка
            float cell = 1.6f, pvx = x, pvy = y + 15;
            R2D.round(ctx, pvx - 2, pvy - 2, g.size * cell + 4, g.size * cell + 4, 3, a(0xFF22222E, al));
            for (int gy = 0; gy < g.size; gy++) for (int gx = 0; gx < g.size; gx++) {
                if (g.get(gx, gy)) R2D.rect(ctx, pvx + gx * cell, pvy + gy * cell, cell, cell, a(0xFFFFFFFF, al));
            }
            float bw = 86, bx = x + w - bw, by = y + 15;
            boolean bh = hover(bx, by, bw, 18);
            R2D.roundGradientH(ctx, bx, by, bw, 18, 6, a(Theme.color(0), al), a(Theme.color(150), al));
            if (bh) R2D.roundOutline(ctx, bx, by, bw, 18, 6, 1f, a(0x80FFFFFF, al));
            Fonts.centered(ctx, "Нарисовать", bx + bw / 2f, by + 5, a(0xFFFFFFFF, al), true, fs(0.85f));
            hits.add(new Hit(x, y, w, 36, clipTop, clipBottom, (mx, my, btn) -> {
                if (client != null) client.setScreen(new CrosshairEditor(this));
                return true;
            }));
        } else if (s instanceof KeySetting k) {
            boolean waiting = bindingSetting == k;
            String val = waiting ? "…" : Keys.name(k.get());
            Fonts.draw(ctx, Fonts.trim(k.getName(), w - 50, false, fs(0.9f)), x, y + 7, label, false, fs(0.9f), false);
            float kw = Fonts.width(val, false) * fs(0.85f) + 12;
            R2D.round(ctx, x + w - kw, y + 3, kw, 15, 5, a(waiting ? ColorUtil.withAlpha(Theme.color(0), 120) : FIELD, al));
            Fonts.draw(ctx, val, x + w - kw + 6, y + 7, a(TEXT, al), false, fs(0.85f), false);
            hits.add(new Hit(x, y, w, 22, clipTop, clipBottom, (mx, my, btn) -> {
                if (btn == 0) {
                    bindingSetting = k;
                    bindingModule = null;
                } else if (btn == 1) {
                    k.set(-1);
                }
                return true;
            }));
        }
    }

    private void drawModuleKey(DrawContext ctx, Module m, float x, float y, float w, float al, float clipTop, float clipBottom) {
        R2D.rect(ctx, x, y - 2, w, 0.6f, a(0x10FFFFFF, al));
        boolean waiting = bindingModule == m;
        String val = waiting ? "Нажмите клавишу…" : (m.getKey() > 0 ? Keys.name(m.getKey()) : "Нет");
        Fonts.draw(ctx, "Клавиша модуля", x, y + 8, a(TEXT_2, al), false, fs(0.9f), false);
        float kw = Fonts.width(val, false) * fs(0.85f) + 12;
        R2D.round(ctx, x + w - kw, y + 4, kw, 15, 5, a(waiting ? ColorUtil.withAlpha(Theme.color(0), 120) : FIELD, al));
        Fonts.draw(ctx, val, x + w - kw + 6, y + 8, a(TEXT, al), false, fs(0.85f), false);
        hits.add(new Hit(x, y, w, 22, clipTop, clipBottom, (mx, my, btn) -> {
            if (btn == 0) {
                bindingModule = m;
                bindingSetting = null;
            } else if (btn == 1) {
                m.setKey(-1);
            }
            return true;
        }));
    }

    private void drawPicker(DrawContext ctx, ColorSetting cs, float x, float y, float w, float clipTop, float clipBottom, float al) {
        float svH = 44;
        float hue = cs.getHue();
        int steps = 48;
        float colW = w / steps;
        for (int i = 0; i < steps; i++) {
            float sat = i / (float) (steps - 1);
            int top = ColorUtil.fromHsv(hue, sat, 1f, 255);
            R2D.gradientV(ctx, x + i * colW, y, colW + 0.3f, svH, a(top, al), a(0xFF000000, al));
        }
        R2D.roundOutline(ctx, x, y, w, svH, 4, 0.6f, a(0x30FFFFFF, al));
        float px = x + cs.getSaturation() * w, py = y + (1 - cs.getBrightness()) * svH;
        R2D.ringCircle(ctx, px, py, 3.2f, 1.2f, a(0xFFFFFFFF, al));

        float hy = y + svH + 6;
        for (int i = 0; i < steps; i++) {
            R2D.rect(ctx, x + i * colW, hy, colW + 0.3f, 7, a(ColorUtil.fromHsv(i / (float) steps, 1f, 1f, 255), al));
        }
        R2D.circle(ctx, x + hue * w, hy + 3.5f, 4.2f, a(0xFFFFFFFF, al));
        R2D.circle(ctx, x + hue * w, hy + 3.5f, 3f, a(ColorUtil.fromHsv(hue, 1f, 1f, 255), al));

        float ay = hy + 12;
        R2D.round(ctx, x, ay, w, 7, 3.5f, a(0xFF2A2A36, al));
        R2D.roundGradientH(ctx, x, ay, w, 7, 3.5f, a(ColorUtil.withAlpha(cs.get(), 0), al), a(ColorUtil.withAlpha(cs.get(), 255), al));
        R2D.circle(ctx, x + cs.alpha() / 255f * w, ay + 3.5f, 4.2f, a(0xFFFFFFFF, al));

        hits.add(new Hit(x, y, w, svH, clipTop, clipBottom, (mx, my, b) -> {
            DragHandler d = (dx, dy) -> cs.setHsv(cs.getHue(),
                    (float) Math.max(0, Math.min(1, (dx - x) / w)),
                    (float) (1 - Math.max(0, Math.min(1, (dy - y) / svH))));
            d.drag(mx, my);
            drag = d;
            return true;
        }));
        hits.add(new Hit(x - 3, hy - 3, w + 6, 13, clipTop, clipBottom, (mx, my, b) -> {
            DragHandler d = (dx, dy) -> cs.setHsv((float) Math.max(0, Math.min(0.999, (dx - x) / w)), cs.getSaturation(), cs.getBrightness());
            d.drag(mx, my);
            drag = d;
            return true;
        }));
        hits.add(new Hit(x - 3, ay - 3, w + 6, 13, clipTop, clipBottom, (mx, my, b) -> {
            DragHandler d = (dx, dy) -> cs.setAlpha((int) Math.round(Math.max(0, Math.min(1, (dx - x) / w)) * 255));
            d.drag(mx, my);
            drag = d;
            return true;
        }));
    }

    // ------------------------------------------------------------------ редактор HUD

    private void drawHudEditor(DrawContext ctx, int mx, int my, float edit) {
        for (HudModule hud : ModuleManager.huds()) {
            if (hud.getWidth() <= 0) continue;
            boolean hov = hud.isHovered(mx, my) || hud == draggingHud;
            int c = hov ? Theme.color(0) : 0x50FFFFFF;
            if (!hud.isEnabled()) {
                // выключенный элемент — затемнён, СКМ включает
                R2D.round(ctx, hud.x - 3, hud.y - 3, hud.getWidth() + 6, hud.getHeight() + 6, 5, ColorUtil.fade(0xB0000000, edit));
                Fonts.centered(ctx, "выкл", hud.x + hud.getWidth() / 2f, hud.y + hud.getHeight() / 2f - 3, ColorUtil.fade(0xFFFF6B6B, edit), true, fs(0.75f));
                c = hov ? Theme.color(0) : 0x30FFFFFF;
            }
            R2D.roundOutline(ctx, hud.x - 3, hud.y - 3, hud.getWidth() + 6, hud.getHeight() + 6, 5, 0.8f, ColorUtil.fade(c, edit));
            if (hov) {
                float tw = Fonts.width(hud.getName(), false) * 0.75f + 8;
                R2D.round(ctx, hud.x - 3, hud.y - 15, tw, 10, 4, ColorUtil.fade(0xE0101018, edit));
                Fonts.draw(ctx, hud.getName(), hud.x + 1, hud.y - 13.5f, ColorUtil.fade(TEXT, edit), false, fs(0.75f), false);
            }
        }
        if (draggingHud != null) {
            float cx = draggingHud.x + draggingHud.getWidth() / 2f;
            float cy = draggingHud.y + draggingHud.getHeight() / 2f;
            if (Math.abs(cx - width / 2f) < 1) R2D.rect(ctx, width / 2f - 0.5f, 0, 1, height, 0x60FFFFFF);
            if (Math.abs(cy - height / 2f) < 1) R2D.rect(ctx, 0, height / 2f - 0.5f, width, 1, 0x60FFFFFF);
        }

        // плашка сверху
        String hint = "Тащите мышью · колёсико — размер · СКМ — вкл/выкл · ПКМ — настройки";
        float tw = Fonts.width(hint, false) * fs(0.9f);
        float pw = tw + 90, ph = 24, px = width / 2f - pw / 2f, py = 10 - (1 - edit) * 30;
        R2D.shadow(ctx, px, py, pw, ph, 8, 10f, ColorUtil.fade(0x90000000, edit));
        R2D.round(ctx, px, py, pw, ph, 8, ColorUtil.fade(0xF0111118, edit));
        Icons.move(ctx, px + 14, py + ph / 2f, 4.2f, ColorUtil.fade(Theme.color(0), edit));
        Fonts.draw(ctx, hint, px + 26, py + 8, ColorUtil.fade(TEXT_2, edit), false, fs(0.9f), false);
        float bx = px + pw - 54, by = py + 4;
        R2D.roundGradientH(ctx, bx, by, 48, 16, 6, ColorUtil.fade(Theme.color(0), edit), ColorUtil.fade(Theme.color(150), edit));
        Fonts.centered(ctx, "Готово", bx + 24, by + 4.5f, ColorUtil.fade(0xFFFFFFFF, edit), true, fs(0.9f));
        if (hudEdit) {
            // клики в редакторе идут в экранных координатах — подменяем mouseX/mouseY
            editorHits.add(new Hit(bx, by, 48, 16, 0, height * 4f, (x, y, b) -> {
                hudEdit = false;
                return true;
            }));
        }
    }

    // ================================================================== ввод

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (bindingModule != null || bindingSetting != null) {
            bindingModule = null;
            bindingSetting = null;
            return true;
        }
        searchFocused = false;
        rawX = mx;
        rawY = my;
        if (hudEdit) {
            for (int i = editorHits.size() - 1; i >= 0; i--) {
                Hit h = editorHits.get(i);
                if (h.contains(mx, my) && h.handler.click(mx, my, button)) return true;
            }
        } else {
            float cx = wx + W / 2f, cy = wy + H / 2f;
            double tx = (mx - cx) / scale + cx;
            double ty = (my - cy) / scale + cy;
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (h.contains(tx, ty) && h.handler.click(tx, ty, button)) return true;
            }
        }
        if (hudEdit && (button == 0 || button == 1 || button == 2)) {
            List<HudModule> huds = ModuleManager.huds();
            for (int i = huds.size() - 1; i >= 0; i--) {
                HudModule hud = huds.get(i);
                if (hud.getWidth() > 0 && hud.isHovered(mx, my)) {
                    if (button == 2) {
                        hud.toggleByUser();
                        return true;
                    }
                    if (button == 1) {
                        // ПКМ по элементу — сразу его настройки (размер, цвета, фон)
                        hudEdit = false;
                        GuiLayout.selected = hud.getCategory();
                        openDrawer(hud);
                        return true;
                    }
                    draggingHud = hud;
                    hudOffX = (float) mx - hud.x;
                    hudOffY = (float) my - hud.y;
                    return true;
                }
            }
        }
        if (!hudEdit && drawerModule != null) {
            drawerModule = null;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double deltaX, double deltaY) {
        if (windowDrag != null) {
            windowDrag.drag(mx, my);
            return true;
        }
        if (drag != null) {
            if (hudEdit) {
                drag.drag(mx, my);
            } else {
                float cx = wx + W / 2f, cy = wy + H / 2f;
                drag.drag((mx - cx) / scale + cx, (my - cy) / scale + cy);
            }
            return true;
        }
        if (draggingHud != null) {
            HudModule h = draggingHud;
            float nx = (float) mx - hudOffX;
            float ny = (float) my - hudOffY;
            float snap = 4;
            if (Math.abs(nx - 4) < snap) nx = 4;
            if (Math.abs(ny - 4) < snap) ny = 4;
            if (Math.abs(nx + h.getWidth() - (width - 4)) < snap) nx = width - 4 - h.getWidth();
            if (Math.abs(ny + h.getHeight() - (height - 4)) < snap) ny = height - 4 - h.getHeight();
            if (Math.abs(nx + h.getWidth() / 2f - width / 2f) < snap) nx = width / 2f - h.getWidth() / 2f;
            if (Math.abs(ny + h.getHeight() / 2f - height / 2f) < snap) ny = height / 2f - h.getHeight() / 2f;
            h.x = nx;
            h.y = ny;
            h.clampToScreen();
            return true;
        }
        return super.mouseDragged(mx, my, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        drag = null;
        windowDrag = null;
        draggingHud = null;
        draggingSetting = null;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (hudEdit) {
            // колёсико над элементом HUD — изменить его размер
            for (HudModule hud : ModuleManager.huds()) {
                if (hud.getWidth() > 0 && hud.isHovered(mx, my)) {
                    hud.scale.set(hud.scale.get() + vertical * 0.05);
                    return true;
                }
            }
            return true;
        }
        float cx = wx + W / 2f, cy = wy + H / 2f;
        float tx = (float) ((mx - cx) / scale + cx);
        if (drawerModule != null && tx > wx + W - DRAWER_W) {
            drawerScroll[0] -= (float) vertical * 22f;
            return true;
        }
        float[] sc = SCROLL.computeIfAbsent(search.isEmpty() ? GuiLayout.selected : Category.CLIENT, k -> new float[2]);
        sc[0] -= (float) vertical * 26f;
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean clear = keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE || keyCode == GLFW.GLFW_KEY_BACKSPACE;
        if (bindingModule != null) {
            bindingModule.setKey(clear ? -1 : keyCode);
            bindingModule = null;
            return true;
        }
        if (bindingSetting != null) {
            bindingSetting.set(clear ? -1 : keyCode);
            bindingSetting = null;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (hudEdit) {
                hudEdit = false;
                return true;
            }
            if (drawerModule != null) {
                drawerModule = null;
                return true;
            }
            if (!search.isEmpty()) {
                search = "";
                return true;
            }
            close();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            return true;
        }
        if (Lumen.guiKey != null && Lumen.guiKey.matchesKey(keyCode, scanCode) && !searchFocused) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (bindingModule != null || bindingSetting != null || hudEdit) return true;
        if (!Character.isISOControl(chr) && search.length() < 24) {
            search += chr;
            searchFocused = true;
            drawerModule = null;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public void close() {
        if (closing < 0) {
            closing = 0;
            ConfigManager.save();
        }
    }
}
