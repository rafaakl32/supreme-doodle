package dev.lumen.modules.visual;

import dev.lumen.mixin.OverlayTextureAccessor;
import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.modules.client.Theme;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ColorSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;

/**
 * Меняет цвет «покраснения» мобов и игроков при ударе.
 * Ванилла берёт его из маленькой текстуры-оверлея 16×16: верхние 8 строк — цвет урона.
 */
public class HitColor extends Module {
    public static final HitColor INSTANCE = new HitColor();
    private static final int VANILLA = 0xB2FF0000;

    public final BoolSetting themed = add(new BoolSetting("Цвет клиента", false));
    public final ColorSetting color = add(new ColorSetting("Цвет", 0xFF7A3CFF).visibleIf(() -> !INSTANCE.themed.on()));
    public final NumberSetting alpha = add(new NumberSetting("Насыщенность", 70, 10, 100, 1, "%"));

    private int applied = 0;

    private HitColor() {
        super("Hit Color", "Свой цвет подсветки сущностей при получении урона", Category.VISUAL);
    }

    @Override
    public void onTick() {
        int base = themed.on() ? Theme.color() : color.get();
        int c = ColorUtil.withAlpha(base, Math.round(alpha.getFloat() / 100f * 255f));
        if (c != applied) apply(c);
    }

    @Override
    public void onDisable() {
        apply(VANILLA);
        applied = 0;
    }

    private void apply(int argb) {
        if (mc.gameRenderer == null) return;
        OverlayTexture overlay = mc.gameRenderer.getOverlayTexture();
        NativeImageBackedTexture texture = ((OverlayTextureAccessor) (Object) overlay).lumen$getTexture();
        NativeImage image = texture.getImage();
        if (image == null) return;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 16; x++) image.setColorArgb(x, y, argb);
        }
        texture.upload();
        applied = argb;
    }
}
