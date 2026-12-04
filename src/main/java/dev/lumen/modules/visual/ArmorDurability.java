package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ColorSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.item.ItemStack;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Перекрашивает надетую броню (и элитру) по прочности: зелёная — целая,
 * жёлтая — около половины, красная — почти сломана. Видно на всех игроках вокруг.
 */
public class ArmorDurability extends Module {
    public static final ArmorDurability INSTANCE = new ArmorDurability();

    public final ModeSetting paint = add(new ModeSetting("Окраска", "Яркая", "Яркая", "Мягкий оттенок"));
    public final BoolSetting glowing = add(new BoolSetting("Светится в темноте", true));
    public final ModeSetting mode = add(new ModeSetting("Переход цвета", "Ступени", "Ступени", "Плавно"));
    public final NumberSetting yellowAt = add(new NumberSetting("Жёлтая ниже", 60, 20, 90, 5, "%"));
    public final NumberSetting redAt = add(new NumberSetting("Красная ниже", 25, 5, 50, 5, "%"));
    public final NumberSetting strength = add(new NumberSetting("Насыщенность", 100, 20, 100, 5, "%"));
    public final BoolSetting colorFull = add(new BoolSetting("Красить целую броню", true));
    public final BoolSetting blink = add(new BoolSetting("Мигать при поломке", true));
    public final BoolSetting playersOnly = add(new BoolSetting("Только игроки", true));
    public final BoolSetting self = add(new BoolSetting("Своя броня", true));
    public final BoolSetting elytra = add(new BoolSetting("Элитра", true));
    public final ColorSetting green = add(new ColorSetting("Зелёный (целая)", 0xFF00FF2A));
    public final ColorSetting yellow = add(new ColorSetting("Жёлтый (половина)", 0xFFFFE600));
    public final ColorSetting red = add(new ColorSetting("Красный (ломается)", 0xFFFF0A0A));

    /** Можно ли красить броню у сущности, которую сейчас рисуют. */
    private static boolean entityAllowed;
    private static ItemStack currentStack = ItemStack.EMPTY;

    private ArmorDurability() {
        super("Armor Durability", "Броня игроков меняет цвет по прочности: зелёная → жёлтая → красная", Category.VISUAL);
    }

    // ---- вызываются из миксинов

    public static void beginEntity(BipedEntityRenderState state, boolean isElytra) {
        ArmorDurability m = INSTANCE;
        entityAllowed = false;
        if (!m.isEnabled()) return;
        if (isElytra && !m.elytra.on()) return;
        if (state instanceof PlayerEntityRenderState player) {
            if (!m.self.on() && m.mc_player_id() == player.id) return;
            entityAllowed = true;
        } else {
            entityAllowed = !m.playersOnly.on();
        }
    }

    public static void endEntity() {
        entityAllowed = false;
        currentStack = ItemStack.EMPTY;
    }

    public static void setStack(ItemStack stack) {
        currentStack = stack == null ? ItemStack.EMPTY : stack;
    }

    /** Доля прочности текущего слоя брони или -1, если красить не нужно. */
    private static float fraction() {
        if (!entityAllowed || currentStack.isEmpty()) return -1f;
        ItemStack st = currentStack;
        if (!st.isDamageable() || st.getMaxDamage() <= 0) return -1f;
        float f = 1f - st.getDamage() / (float) st.getMaxDamage();
        if (f >= 0.999f && !INSTANCE.colorFull.on()) return -1f;
        return f;
    }

    private static boolean vivid() {
        return INSTANCE.paint.is("Яркая");
    }

    /** В ярком режиме броня рисуется по «отбелённой» текстуре, поэтому цвет получается чистым и насыщенным. */
    public static Identifier texture(Identifier tex) {
        if (tex == null || fraction() < 0f || !vivid()) return tex;
        return WHITE.computeIfAbsent(tex, ArmorDurability::makeWhite);
    }

    /** Свет слоя брони: в темноте окрашенная броня всё равно хорошо видна. */
    public static int light(int light) {
        return INSTANCE.glowing.on() && fraction() >= 0f ? 0xF000F0 : light;
    }

    private static final Map<Identifier, Identifier> WHITE = new HashMap<>();

    /** Делает серую копию текстуры брони (с сохранением рисунка и прозрачности). */
    private static Identifier makeWhite(Identifier tex) {
        try {
            Optional<Resource> res = mc.getResourceManager().getResource(tex);
            if (res.isEmpty()) return tex;
            NativeImage img;
            try (InputStream in = res.get().getInputStream()) {
                img = NativeImage.read(in);
            }
            int w = img.getWidth(), h = img.getHeight();
            int min = 255, max = 0;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int c = img.getColorArgb(x, y);
                    if ((c >>> 24) == 0) continue;
                    int l = lum(c);
                    min = Math.min(min, l);
                    max = Math.max(max, l);
                }
            }
            int span = Math.max(1, max - min);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int c = img.getColorArgb(x, y);
                    int a = c >>> 24;
                    if (a == 0) continue;
                    // светлый диапазон 150..255 — цвет яркий, но рисунок брони виден
                    int v = 150 + (lum(c) - min) * 105 / span;
                    img.setColorArgb(x, y, (a << 24) | (v << 16) | (v << 8) | v);
                }
            }
            Identifier id = Identifier.of("lumen", "armor_white/" + tex.getNamespace() + "/" + tex.getPath());
            mc.getTextureManager().registerTexture(id, new NativeImageBackedTexture(img));
            return id;
        } catch (Exception e) {
            return tex;
        }
    }

    private static int lum(int c) {
        return (((c >> 16) & 255) * 30 + ((c >> 8) & 255) * 59 + (c & 255) * 11) / 100;
    }

    /** Цвет слоя брони (ARGB), который игра умножит на текстуру. */
    public static int tint(int vanillaColor) {
        float f = fraction();
        if (f < 0f) return vanillaColor;
        ArmorDurability m = INSTANCE;

        int c = m.colorFor(f);
        float k = m.strength.getFloat() / 100f;
        if (m.blink.on() && f * 100 < m.redAt.get() * 0.5) {
            k *= 0.55f + 0.45f * (float) ((Math.sin(System.currentTimeMillis() / 120.0) + 1) / 2);
        }
        int mix = ColorUtil.lerp(0xFFFFFFFF, c, k);
        if (vivid()) return ColorUtil.withAlpha(mix, 255);
        // перемножаем с исходным цветом слоя, чтобы крашеная кожаная броня не теряла оттенок
        return ColorUtil.argb(ColorUtil.alpha(vanillaColor) == 0 ? 255 : ColorUtil.alpha(vanillaColor),
                ColorUtil.red(vanillaColor) * ColorUtil.red(mix) / 255,
                ColorUtil.green(vanillaColor) * ColorUtil.green(mix) / 255,
                ColorUtil.blue(vanillaColor) * ColorUtil.blue(mix) / 255);
    }

    public int colorFor(float f) {
        float y = yellowAt.getFloat() / 100f, r = redAt.getFloat() / 100f;
        if (mode.is("Плавно")) {
            if (f >= y) return ColorUtil.lerp(yellow.get(), green.get(), (f - y) / Math.max(0.01f, 1f - y));
            if (f >= r) return ColorUtil.lerp(red.get(), yellow.get(), (f - r) / Math.max(0.01f, y - r));
            return red.get();
        }
        if (f < r) return red.get();
        if (f < y) return yellow.get();
        return green.get();
    }

    private int mc_player_id() {
        return mc.player == null ? Integer.MIN_VALUE : mc.player.getId();
    }
}
