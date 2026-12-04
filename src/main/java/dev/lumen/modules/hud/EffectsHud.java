package dev.lumen.modules.hud;

import dev.lumen.module.HudModule;
import dev.lumen.modules.client.Theme;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.Sprite;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Активные эффекты зелий со временем и полоской. */
public class EffectsHud extends HudModule {
    public static final EffectsHud INSTANCE = new EffectsHud();

    public final BoolSetting hideVanilla = add(new BoolSetting("Скрыть ванильные", true));
    public final BoolSetting bars = add(new BoolSetting("Полоски времени", true));

    /** Максимальная длительность, которую видели, — для полоски. */
    private final Map<RegistryEntry<StatusEffect>, Integer> maxDuration = new HashMap<>();

    private EffectsHud() {
        super("Effects HUD", "Эффекты зелий с таймером", 6, 170);
    }

    public static boolean hideVanilla() {
        return INSTANCE.isEnabled() && INSTANCE.hideVanilla.on();
    }

    @Override
    public void render(DrawContext ctx, float tickDelta, boolean preview) {
        List<StatusEffectInstance> effects = new ArrayList<>();
        if (mc.player != null) effects.addAll(mc.player.getStatusEffects());
        effects.removeIf(e -> !e.shouldShowIcon());

        int rowH = 22;
        int w = 110;
        if (effects.isEmpty()) {
            if (!preview) {
                width = 0;
                height = 0;
                return;
            }
            width = w;
            height = rowH + 6;
            HudStyle.panelAccent(ctx, x, y, width, height);
            HudStyle.title(ctx, "Эффекты", x + 8, y + 9, 1f);
            return;
        }

        effects.sort((a, b) -> Integer.compare(b.getDuration(), a.getDuration()));
        width = w;
        height = 6 + effects.size() * rowH;
        HudStyle.panelAccent(ctx, x, y, width, height);

        int i = 0;
        for (StatusEffectInstance e : effects) {
            float ry = y + 3 + i * rowH;
            RegistryEntry<StatusEffect> type = e.getEffectType();
            Sprite sprite = mc.getStatusEffectSpriteManager().getSprite(type);
            ctx.drawSpriteStretched(RenderLayer::getGuiTextured, sprite, Math.round(x + 5), Math.round(ry + 2), 16, 16);

            String name = type.value().getName().getString();
            if (e.getAmplifier() > 0) name += " " + roman(e.getAmplifier() + 1);
            R2D.text(ctx, R2D.trim(name, w - 30), x + 25, ry + 3, HudStyle.TEXT);
            String time = e.isInfinite() ? "∞" : formatTime(e.getDuration());
            boolean low = !e.isInfinite() && e.getDuration() < 200;
            R2D.text(ctx, time, x + 25, ry + 12, low ? 0xFFFF6B6B : HudStyle.TEXT_DIM);

            if (bars.on() && !e.isInfinite()) {
                int max = Math.max(maxDuration.getOrDefault(type, 0), e.getDuration());
                maxDuration.put(type, max);
                float f = e.getDuration() / (float) Math.max(1, max);
                HudStyle.bar(ctx, x + 25 + R2D.width(time) + 4, ry + 14, w - 33 - R2D.width(time) - 4, 3, f,
                        HudStyle.accent(i * 40), HudStyle.accent(i * 40 + 120));
            }
            i++;
        }
        if (maxDuration.size() > 64) maxDuration.clear();
    }

    private static String formatTime(int ticks) {
        int sec = ticks / 20;
        return String.format("%d:%02d", sec / 60, sec % 60);
    }

    private static String roman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 0 && n < r.length ? r[n] : String.valueOf(n);
    }
}
