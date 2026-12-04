package dev.lumen.module;

import dev.lumen.Lumen;
import dev.lumen.modules.client.Theme;
import dev.lumen.modules.cosmetic.ChinaHat;
import dev.lumen.modules.cosmetic.JumpCircles;
import dev.lumen.modules.cosmetic.Nimbus;
import dev.lumen.modules.cosmetic.Trails;
import dev.lumen.modules.hud.ArmorHud;
import dev.lumen.modules.hud.CooldownsHud;
import dev.lumen.modules.hud.EffectsHud;
import dev.lumen.modules.hud.KeybindsHud;
import dev.lumen.modules.hud.TargetHud;
import dev.lumen.modules.hud.Watermark;
import dev.lumen.modules.pvp.ElytraSwap;
import dev.lumen.modules.pvp.ItemHighlighter;
import dev.lumen.modules.pvp.LockSlot;
import dev.lumen.modules.pvp.Predictions;
import dev.lumen.modules.pvp.TotemTracker;
import dev.lumen.modules.visual.Animations;
import dev.lumen.modules.visual.AspectRatio;
import dev.lumen.modules.visual.BlockOverlay;
import dev.lumen.modules.visual.CustomHand;
import dev.lumen.modules.visual.Fluid;
import dev.lumen.modules.visual.Freelook;
import dev.lumen.modules.visual.HitBubble;
import dev.lumen.modules.visual.HitColor;
import dev.lumen.modules.visual.HitParticles;
import dev.lumen.modules.visual.HitSound;
import dev.lumen.modules.visual.Hitboxes;
import dev.lumen.modules.visual.RenderTweaks;
import dev.lumen.modules.visual.SelfNametag;
import dev.lumen.modules.visual.TargetESP;
import dev.lumen.modules.visual.TimeChanger;
import dev.lumen.modules.visual.WorldCustomizer;
import dev.lumen.modules.visual.WorldParticles;
import dev.lumen.modules.visual.Zoom;
import dev.lumen.render.R3D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();

    private ModuleManager() {
    }

    public static void init() {
        // Визуал
        register(HitColor.INSTANCE);
        register(dev.lumen.modules.visual.HitEffects.INSTANCE);
        register(dev.lumen.modules.visual.HitFlash.INSTANCE);
        register(HitBubble.INSTANCE);
        register(HitParticles.INSTANCE);
        register(HitSound.INSTANCE);
        register(BlockOverlay.INSTANCE);
        register(Hitboxes.INSTANCE);
        register(TargetESP.INSTANCE);
        register(CustomHand.INSTANCE);
        register(Animations.INSTANCE);
        register(Zoom.INSTANCE);
        register(Freelook.INSTANCE);
        register(RenderTweaks.INSTANCE);
        register(Fluid.INSTANCE);
        register(TimeChanger.INSTANCE);
        register(WorldCustomizer.INSTANCE);
        register(WorldParticles.INSTANCE);
        register(AspectRatio.INSTANCE);
        register(SelfNametag.INSTANCE);
        register(dev.lumen.modules.visual.Fullbright.INSTANCE);
        register(dev.lumen.modules.visual.DamageNumbers.INSTANCE);
        register(dev.lumen.modules.visual.KillEffect.INSTANCE);
        register(dev.lumen.modules.visual.ArmorDurability.INSTANCE);
        register(dev.lumen.modules.visual.HitMarker.INSTANCE);
        register(dev.lumen.modules.visual.DamageVignette.INSTANCE);
        register(dev.lumen.modules.visual.TotemPop.INSTANCE);
        register(dev.lumen.modules.visual.ProjectileTrails.INSTANCE);
        register(dev.lumen.modules.visual.HealthBars.INSTANCE);
        register(dev.lumen.modules.visual.TrueSight.INSTANCE);
        register(dev.lumen.modules.visual.BreakProgress.INSTANCE);
        register(dev.lumen.modules.visual.SpeedLines.INSTANCE);
        register(dev.lumen.modules.visual.Aurora.INSTANCE);
        // Косметика
        register(ChinaHat.INSTANCE);
        register(JumpCircles.INSTANCE);
        register(Trails.INSTANCE);
        register(Nimbus.INSTANCE);
        register(dev.lumen.modules.cosmetic.Wings.INSTANCE);
        register(dev.lumen.modules.cosmetic.Pet.INSTANCE);
        register(dev.lumen.modules.cosmetic.Aura.INSTANCE);
        register(dev.lumen.modules.cosmetic.Cape.INSTANCE);
        // HUD
        register(Watermark.INSTANCE);
        register(ArmorHud.INSTANCE);
        register(EffectsHud.INSTANCE);
        register(CooldownsHud.INSTANCE);
        register(TargetHud.INSTANCE);
        register(KeybindsHud.INSTANCE);
        register(dev.lumen.modules.hud.InfoHud.INSTANCE);
        register(dev.lumen.modules.hud.InventoryHud.INSTANCE);
        register(dev.lumen.modules.hud.PickupLog.INSTANCE);
        register(dev.lumen.modules.hud.ComboCounter.INSTANCE);
        register(dev.lumen.modules.hud.ItemCounter.INSTANCE);
        register(dev.lumen.modules.hud.CustomHotbar.INSTANCE);
        register(dev.lumen.modules.hud.Crosshair.INSTANCE);
        register(dev.lumen.modules.hud.Notifications.INSTANCE);
        // ПвП
        register(ItemHighlighter.INSTANCE);
        register(TotemTracker.INSTANCE);
        register(Predictions.INSTANCE);
        register(ElytraSwap.INSTANCE);
        register(LockSlot.INSTANCE);
        register(dev.lumen.modules.pvp.PvPSave.INSTANCE);
        register(dev.lumen.modules.pvp.AimInfo.INSTANCE);
        // Клиент
        register(Theme.INSTANCE);
        register(dev.lumen.modules.client.StreamMode.INSTANCE);
        register(dev.lumen.modules.client.SoundController.INSTANCE);
        register(dev.lumen.modules.client.InventoryStyle.INSTANCE);
    }

    private static void register(Module m) {
        MODULES.add(m);
    }

    /** Новые модули, которые включаются сами и у тех, кто обновился со старой версии. */
    public static boolean isNewDefault(Module m) {
        return m == dev.lumen.modules.visual.HitEffects.INSTANCE
                || m == dev.lumen.modules.visual.HitFlash.INSTANCE
                || m == dev.lumen.modules.pvp.AimInfo.INSTANCE
                || m == dev.lumen.modules.client.InventoryStyle.INSTANCE;
    }

    /** Что включено при первом запуске. */
    public static void applyDefaults() {
        BlockOverlay.INSTANCE.setEnabled(true);
        dev.lumen.modules.visual.HitEffects.INSTANCE.setEnabled(true);
        CustomHand.INSTANCE.setEnabled(true);
        dev.lumen.modules.visual.HitFlash.INSTANCE.setEnabled(true);
        dev.lumen.modules.pvp.AimInfo.INSTANCE.setEnabled(true);
        TargetESP.INSTANCE.setEnabled(true);
        JumpCircles.INSTANCE.setEnabled(true);
        ArmorHud.INSTANCE.setEnabled(true);
        EffectsHud.INSTANCE.setEnabled(true);
        CooldownsHud.INSTANCE.setEnabled(true);
        ItemHighlighter.INSTANCE.setEnabled(true);
        dev.lumen.modules.hud.CustomHotbar.INSTANCE.setEnabled(true);
        dev.lumen.modules.hud.Crosshair.INSTANCE.setEnabled(true);
        dev.lumen.modules.visual.DamageNumbers.INSTANCE.setEnabled(true);
        dev.lumen.modules.pvp.PvPSave.INSTANCE.setEnabled(true);
        RenderTweaks.INSTANCE.setEnabled(true);
        dev.lumen.modules.visual.ArmorDurability.INSTANCE.setEnabled(true);
        dev.lumen.modules.visual.HitMarker.INSTANCE.setEnabled(true);
        dev.lumen.modules.visual.TotemPop.INSTANCE.setEnabled(true);
        dev.lumen.modules.visual.ProjectileTrails.INSTANCE.setEnabled(true);
        dev.lumen.modules.visual.BreakProgress.INSTANCE.setEnabled(true);
        dev.lumen.modules.visual.HealthBars.INSTANCE.setEnabled(true);
        dev.lumen.modules.client.InventoryStyle.INSTANCE.setEnabled(true);
    }

    public static List<Module> all() {
        return Collections.unmodifiableList(MODULES);
    }

    public static List<Module> byCategory(Category c) {
        List<Module> list = new ArrayList<>();
        for (Module m : MODULES) if (m.getCategory() == c) list.add(m);
        return list;
    }

    public static List<HudModule> huds() {
        List<HudModule> list = new ArrayList<>();
        for (Module m : MODULES) if (m instanceof HudModule h) list.add(h);
        return list;
    }

    public static void tick() {
        for (Module m : MODULES) {
            if (!m.isEnabled()) continue;
            try {
                m.onTick();
            } catch (Exception e) {
                fail(m, e);
            }
        }
    }

    public static void render3D(R3D r) {
        for (Module m : MODULES) {
            if (!m.isEnabled()) continue;
            try {
                m.onRender3D(r);
            } catch (Exception e) {
                fail(m, e);
            }
        }
    }

    public static void render2D(DrawContext ctx, float tickDelta) {
        boolean gui = MinecraftClient.getInstance().currentScreen instanceof dev.lumen.gui.ClickGui;
        boolean editor = dev.lumen.gui.ClickGui.hudEditorOpen();
        // поднимаем весь наш HUD «вперёд» по глубине: он рисуется поверх чата, табло, титров и всего остального
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0f, 0f, 4000f);
        try {
            renderAll(ctx, tickDelta, gui, editor);
        } finally {
            ctx.getMatrices().pop();
        }
    }

    private static void renderAll(DrawContext ctx, float tickDelta, boolean gui, boolean editor) {
        for (Module m : MODULES) {
            // в редакторе HUD показываем все элементы, даже выключенные, чтобы их можно было расставить
            if (!m.isEnabled() && !(editor && m instanceof HudModule && m != dev.lumen.modules.hud.Notifications.INSTANCE)) continue;
            // уведомления поверх меню рисует само меню
            if (gui && m == dev.lumen.modules.hud.Notifications.INSTANCE) continue;
            try {
                if (m instanceof HudModule hud) {
                    hud.renderScaled(ctx, tickDelta, gui);
                    if (hud.getWidth() > 0) hud.clampToScreen();
                } else {
                    m.onRender2D(ctx, tickDelta);
                }
            } catch (Exception e) {
                fail(m, e);
            }
        }
    }

    public static void attack(Entity target) {
        for (Module m : MODULES) {
            if (!m.isEnabled()) continue;
            try {
                m.onAttack(target);
            } catch (Exception e) {
                fail(m, e);
            }
        }
    }

    /** Ошибка в одном модуле не должна ронять игру: выключаем его и пишем в лог. */
    private static void fail(Module m, Exception e) {
        Lumen.LOG.error("Ошибка в модуле {} — модуль выключен", m.getName(), e);
        if (m.canToggle()) m.setEnabled(false);
    }
}
