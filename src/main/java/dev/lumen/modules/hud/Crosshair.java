package dev.lumen.modules.hud;

import dev.lumen.module.Category;
import dev.lumen.module.ColorScheme;
import dev.lumen.module.Module;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.GridSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.AttackIndicator;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.GameMode;

/**
 * Прицел. «Как в Minecraft» — инвертирует цвета под собой и всегда виден.
 * «Свой рисунок» — нарисуйте прицел по пикселям в редакторе. Остальные — векторные стили.
 */
public class Crosshair extends Module {
    public static final Crosshair INSTANCE = new Crosshair();
    public static final int GRID = 15;
    private static final Identifier VANILLA = Identifier.ofVanilla("hud/crosshair");
    private static final Identifier IND_FULL = Identifier.ofVanilla("hud/crosshair_attack_indicator_full");
    private static final Identifier IND_BG = Identifier.ofVanilla("hud/crosshair_attack_indicator_background");
    private static final Identifier IND_PROGRESS = Identifier.ofVanilla("hud/crosshair_attack_indicator_progress");
    private static final Identifier CUSTOM = Identifier.of("lumen", "crosshair_custom");

    public final ModeSetting style = add(new ModeSetting("Стиль", "Свой рисунок", "Как в Minecraft", "Свой рисунок", "Крест", "Крест + точка", "Точка", "Круг", "Уголки"));
    public final GridSetting pixels = add(new GridSetting("Рисунок прицела", GRID, GridSetting.gapCross(GRID)).visibleIf(() -> INSTANCE.style.is("Свой рисунок")));
    public final BoolSetting invert = add(new BoolSetting("Инверсия (как в Minecraft)", true).visibleIf(() -> INSTANCE.style.is("Свой рисунок") || INSTANCE.style.is("Как в Minecraft")));
    public final NumberSetting pixelScale = add(new NumberSetting("Масштаб", 1.0, 0.5, 3.0, 0.5, "x").visibleIf(() -> INSTANCE.style.is("Свой рисунок") || INSTANCE.style.is("Как в Minecraft")));
    public final NumberSetting size = add(new NumberSetting("Длина", 4.5, 1, 10, 0.5).visibleIf(() -> INSTANCE.vector()));
    public final NumberSetting gap = add(new NumberSetting("Отступ", 2.5, 0, 8, 0.5).visibleIf(() -> INSTANCE.vector()));
    public final NumberSetting thickness = add(new NumberSetting("Толщина", 1.2, 0.5, 3, 0.1).visibleIf(() -> INSTANCE.vector()));
    public final BoolSetting dynamic = add(new BoolSetting("Динамический", true).visibleIf(() -> INSTANCE.vector()));
    public final BoolSetting outline = add(new BoolSetting("Обводка", true).visibleIf(() -> INSTANCE.vector()));
    public final ColorScheme colors = new ColorScheme(this, "", 0xFFFFFFFF, 0xFF8B5CFF);
    public final NumberSetting opacity = add(new NumberSetting("Непрозрачность", 100, 10, 100, 5, "%"));
    public final BoolSetting targetColor = add(new BoolSetting("Красный на цели", false));
    public final ModeSetting indicator = add(new ModeSetting("Индикатор удара", "Как в Minecraft", "Как в Minecraft", "Дуга", "Нет"));

    private float spread;
    private float onTarget;
    private NativeImageBackedTexture texture;
    private int uploadedVersion = -1;

    private Crosshair() {
        super("Crosshair", "Прицел как в Minecraft, нарисованный по пикселям или векторный", Category.HUD);
        colors.mode.set("Один цвет");
    }

    public boolean vector() {
        return !style.is("Свой рисунок") && !style.is("Как в Minecraft");
    }

    /** Миксин скрывает ванильный прицел, кроме экрана отладки F3 (там оси координат). */
    public static boolean replacesVanilla() {
        var mc = net.minecraft.client.MinecraftClient.getInstance();
        return INSTANCE.isEnabled() && !mc.getDebugHud().shouldShowDebugHud();
    }

    @Override
    public void onRender2D(DrawContext ctx, float tickDelta) {
        if (mc.player == null || mc.interactionManager == null) return;
        if (!mc.options.getPerspective().isFirstPerson() || mc.getDebugHud().shouldShowDebugHud()) return;
        if (mc.interactionManager.getCurrentGameMode() == GameMode.SPECTATOR && mc.targetedEntity == null) return;

        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        float cx = sw / 2f, cy = sh / 2f;
        float dt = Anim.dt();
        boolean target = mc.crosshairTarget != null && mc.crosshairTarget.getType() == HitResult.Type.ENTITY;
        onTarget = Anim.approach(onTarget, target && targetColor.on() ? 1f : 0f, 14f, dt);
        float alpha = opacity.getFloat() / 100f;
        int base = ColorUtil.lerp(colors.color(0), 0xFFFF4F5E, onTarget);
        int c = ColorUtil.fade(base, alpha);

        switch (style.get()) {
            case "Как в Minecraft" -> {
                int s = Math.round(15 * pixelScale.getFloat());
                int x = Math.round(cx - s / 2f), y = Math.round(cy - s / 2f);
                if (invert.on()) ctx.drawGuiTexture(RenderLayer::getCrosshair, VANILLA, x, y, s, s);
                else ctx.drawGuiTexture(RenderLayer::getGuiTextured, VANILLA, x, y, s, s, c);
            }
            case "Свой рисунок" -> {
                updateTexture();
                if (texture != null) {
                    int s = Math.round(GRID * pixelScale.getFloat());
                    int x = Math.round(cx - s / 2f), y = Math.round(cy - s / 2f);
                    if (invert.on()) ctx.drawTexture(RenderLayer::getCrosshair, CUSTOM, x, y, 0, 0, s, s, s, s);
                    else ctx.drawTexture(RenderLayer::getGuiTextured, CUSTOM, x, y, 0, 0, s, s, s, s, c);
                }
            }
            default -> drawVector(ctx, cx, cy, c, dt);
        }
        drawIndicator(ctx, cx, cy, sw, sh);
    }

    private void drawVector(DrawContext ctx, float cx, float cy, int c, float dt) {
        float cd = mc.player.getAttackCooldownProgress(0f);
        double speed = mc.player.getVelocity().horizontalLength();
        float targetSpread = dynamic.on() ? (float) Math.min(4, speed * 10) + (1f - cd) * 3f : 0f;
        spread = Anim.approach(spread, targetSpread, 14f, dt);
        int o = ColorUtil.fade(0xC0000000, opacity.getFloat() / 100f);
        float t = thickness.getFloat(), len = size.getFloat(), g = gap.getFloat() + spread;
        switch (style.get()) {
            case "Точка" -> dot(ctx, cx, cy, t * 1.2f, c, o);
            case "Круг" -> {
                if (outline.on()) R2D.ringCircle(ctx, cx, cy, g + len * 0.6f, t + 1f, o);
                R2D.ringCircle(ctx, cx, cy, g + len * 0.6f, t, c);
                dot(ctx, cx, cy, t * 0.8f, c, o);
            }
            case "Уголки" -> {
                float d = g + 1;
                for (int i = 0; i < 4; i++) {
                    float sx = (i % 2 == 0 ? -1 : 1), sy = (i < 2 ? -1 : 1);
                    float ax = cx + sx * d, ay = cy + sy * d;
                    seg(ctx, ax, ay, ax + sx * len * 0.7f, ay, t, c, o);
                    seg(ctx, ax, ay, ax, ay + sy * len * 0.7f, t, c, o);
                }
            }
            default -> {
                seg(ctx, cx - g - len, cy, cx - g, cy, t, c, o);
                seg(ctx, cx + g, cy, cx + g + len, cy, t, c, o);
                seg(ctx, cx, cy - g - len, cx, cy - g, t, c, o);
                seg(ctx, cx, cy + g, cx, cy + g + len, t, c, o);
                if (style.is("Крест + точка")) dot(ctx, cx, cy, t * 0.75f, c, o);
            }
        }
    }

    private void drawIndicator(DrawContext ctx, float cx, float cy, int sw, int sh) {
        float cd = mc.player.getAttackCooldownProgress(0f);
        if (indicator.is("Нет")) return;
        if (indicator.is("Дуга")) {
            if (cd < 0.999f) {
                float r = 12;
                R2D.arc(ctx, cx, cy, r, 1.6f, 40, 100, 0x50000000);
                R2D.arc(ctx, cx, cy, r, 1.6f, 140, -100 * cd, ColorUtil.withAlpha(colors.color(0), 230));
            }
            return;
        }
        // как в ванилле, и только если в настройках игры выбран индикатор «прицел»
        if (mc.options.getAttackIndicator().getValue() != AttackIndicator.CROSSHAIR) return;
        boolean full = false;
        if (mc.targetedEntity instanceof LivingEntity living && cd >= 1.0f) {
            full = mc.player.getAttackCooldownProgressPerTick() > 5.0f && living.isAlive();
        }
        int y = sh / 2 - 7 + 16, x = sw / 2 - 8;
        if (full) {
            ctx.drawGuiTexture(RenderLayer::getCrosshair, IND_FULL, x, y, 16, 16);
        } else if (cd < 1.0f) {
            int l = (int) (cd * 17.0f);
            ctx.drawGuiTexture(RenderLayer::getCrosshair, IND_BG, x, y, 16, 4);
            ctx.drawGuiTexture(RenderLayer::getCrosshair, IND_PROGRESS, 16, 4, 0, 0, x, y, l, 4);
        }
    }

    /** Перерисовывает текстуру своего прицела, когда рисунок изменился. */
    private void updateTexture() {
        if (texture == null) {
            texture = new NativeImageBackedTexture(new NativeImage(GRID, GRID, true));
            mc.getTextureManager().registerTexture(CUSTOM, texture);
            uploadedVersion = -1;
        }
        if (uploadedVersion == pixels.version()) return;
        NativeImage img = texture.getImage();
        if (img == null) return;
        for (int y = 0; y < GRID; y++) {
            for (int x = 0; x < GRID; x++) img.setColorArgb(x, y, pixels.get(x, y) ? 0xFFFFFFFF : 0x00000000);
        }
        texture.upload();
        uploadedVersion = pixels.version();
    }

    private void seg(DrawContext ctx, float x1, float y1, float x2, float y2, float t, int c, int o) {
        if (outline.on()) R2D.line(ctx, x1, y1, x2, y2, t + 1.2f, o);
        R2D.line(ctx, x1, y1, x2, y2, t, c);
    }

    private void dot(DrawContext ctx, float x, float y, float r, int c, int o) {
        if (outline.on()) R2D.circle(ctx, x, y, r + 0.7f, o);
        R2D.circle(ctx, x, y, r, c);
    }
}
