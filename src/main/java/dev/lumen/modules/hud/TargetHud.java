package dev.lumen.modules.hud;

import dev.lumen.module.HudModule;
import dev.lumen.modules.client.StreamMode;
import dev.lumen.modules.client.Theme;
import dev.lumen.render.Fonts;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import dev.lumen.util.Targets;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

import java.util.Locale;

/** Информация о противнике: голова, ник, здоровье, броня, дистанция и кто побеждает. */
public class TargetHud extends HudModule {
    public static final TargetHud INSTANCE = new TargetHud();

    public final BoolSetting crosshair = add(new BoolSetting("Цель по прицелу", true));
    public final BoolSetting armor = add(new BoolSetting("Броня цели", true));
    public final BoolSetting advantage = add(new BoolSetting("Кто побеждает", true));

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

    private LivingEntity shown;
    private float visible;
    private float healthAnim;
    private float healthLag;

    private TargetHud() {
        super("Target HUD", "Здоровье, ник, броня противника и кто побеждает", -1, -1);
        setEnabled(true);
    }

    @Override
    public void render(DrawContext ctx, float tickDelta, boolean preview) {
        if (x < 0 || y < 0) {
            x = mc.getWindow().getScaledWidth() / 2f + 14;
            y = mc.getWindow().getScaledHeight() / 2f + 14;
        }
        LivingEntity target = Targets.current(5000, crosshair.on());
        if (target == null && preview && mc.player != null) target = mc.player;
        if (target != null && target != shown) {
            shown = target;
            healthAnim = target.getHealth() + target.getAbsorptionAmount();
            healthLag = healthAnim;
        }
        float dt = Anim.dt();
        visible = Anim.approach(visible, target != null ? 1f : 0f, 12f, dt);
        width = 146;
        height = armor.on() ? 56 : 44;
        if (shown == null || visible < 0.02f) {
            if (visible < 0.02f) shown = null;
            return;
        }
        LivingEntity e = shown;
        float al = visible;

        float max = Math.max(1, e.getMaxHealth() + e.getAbsorptionAmount());
        float hp = e.getHealth() + e.getAbsorptionAmount();
        healthAnim = Anim.approach(healthAnim, hp, 14f, dt);
        healthLag = Anim.approach(healthLag, hp, 2.6f, dt);

        ctx.getMatrices().push();
        float s = 0.8f + 0.2f * Anim.easeOutBack(visible);
        ctx.getMatrices().translate(x + width / 2f, y + height / 2f, 0);
        ctx.getMatrices().scale(s, s, 1);
        ctx.getMatrices().translate(-(x + width / 2f), -(y + height / 2f), 0);

        HudStyle.panelAccent(ctx, x, y, width, height, al);

        // голова
        float head = 32;
        float hx = x + 6, hy = y + 6;
        R2D.glow(ctx, hx, hy, head, head, 6, 6f, ColorUtil.fade(ColorUtil.withAlpha(HudStyle.accent(0), 70), al));
        R2D.roundGradient(ctx, hx - 1.2f, hy - 1.2f, head + 2.4f, head + 2.4f, 6,
                ColorUtil.fade(HudStyle.accent(0), al), ColorUtil.fade(HudStyle.accent(90), al), ColorUtil.fade(HudStyle.accent(180), al), ColorUtil.fade(HudStyle.accent(270), al));
        if (e instanceof AbstractClientPlayerEntity player) {
            int tint = e.hurtTime > 0 ? ColorUtil.argb(Math.round(255 * al), 255, 130, 130) : ColorUtil.argb(Math.round(255 * al), 255, 255, 255);
            PlayerSkinDrawer.draw(ctx, player.getSkinTextures(), Math.round(hx), Math.round(hy), Math.round(head), tint);
        } else {
            R2D.round(ctx, hx, hy, head, head, 5, ColorUtil.fade(0xFF1C1C26, al));
            String name = e.getName().getString();
            String letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
            Fonts.centered(ctx, letter, hx + head / 2f, hy + head / 2f - 6, ColorUtil.fade(0xFFFFFFFF, al), true, 1.4f);
        }

        float tx = x + 46, tw = width - 52;
        String name = e == mc.player ? StreamMode.playerName() : e.getDisplayName().getString();
        Fonts.draw(ctx, Fonts.trim(name, tw - 4, true, 1f), tx, y + 7, ColorUtil.fade(HudStyle.TEXT, al), true);

        // строка состояния
        String hpText = String.format(Locale.ROOT, "%.1f", hp / 2f);
        heart(ctx, tx + 3, y + 22, ColorUtil.fade(0xFFFF4F6D, al));
        Fonts.draw(ctx, hpText, tx + 9, y + 19, ColorUtil.fade(HudStyle.TEXT, al), true, 0.85f, false);
        float infoX = tx + 12 + Fonts.width(hpText, true) * 0.85f;
        if (mc.player != null && e != mc.player) {
            String dist = String.format(Locale.ROOT, "%.1f м", mc.player.distanceTo(e));
            Fonts.draw(ctx, dist, infoX + 4, y + 19.5f, ColorUtil.fade(HudStyle.TEXT_DIM, al), false, 0.78f, false);
            if (advantage.on()) {
                float mine = mc.player.getHealth() + mc.player.getAbsorptionAmount();
                boolean win = mine >= hp;
                String label = win ? "Побеждаете" : "Проигрываете";
                float lw = Fonts.width(label, true) * 0.68f + 8;
                int c = win ? 0xFF3DDC84 : 0xFFFF5468;
                R2D.round(ctx, x + width - 6 - lw, y + 18, lw, 10, 4, ColorUtil.fade(ColorUtil.withAlpha(c, 45), al));
                Fonts.draw(ctx, label, x + width - 2 - lw, y + 20, ColorUtil.fade(c, al), true, 0.68f, false);
            }
        }

        // здоровье: светлая «отстающая» часть показывает только что потерянное
        float by = y + 32, bh = 5;
        R2D.round(ctx, tx, by, tw, bh, bh / 2f, ColorUtil.fade(0xFF262633, al));
        float lag = Math.max(0, Math.min(1, healthLag / max));
        float cur = Math.max(0, Math.min(1, healthAnim / max));
        if (lag > cur + 0.005f) R2D.round(ctx, tx, by, tw * lag, bh, bh / 2f, ColorUtil.fade(0x70FFFFFF, al));
        if (cur > 0.01f) {
            R2D.glow(ctx, tx, by, Math.max(bh, tw * cur), bh, bh / 2f, 4f, ColorUtil.fade(ColorUtil.withAlpha(HudStyle.accent(0), 60), al));
            R2D.roundGradientH(ctx, tx, by, Math.max(bh, tw * cur), bh, bh / 2f, ColorUtil.fade(HudStyle.accent(0), al), ColorUtil.fade(HudStyle.accent(160), al));
        }

        if (armor.on()) {
            float ix = tx;
            for (EquipmentSlot slot : SLOTS) {
                ItemStack st = e.getEquippedStack(slot);
                if (st.isEmpty()) continue;
                ctx.getMatrices().push();
                ctx.getMatrices().translate(ix, y + 40, 0);
                ctx.getMatrices().scale(0.72f, 0.72f, 1f);
                ctx.drawItem(st, 0, 0);
                ctx.getMatrices().pop();
                if (st.isDamageable() && st.getMaxDamage() > 0) {
                    float f = 1f - st.getDamage() / (float) st.getMaxDamage();
                    R2D.round(ctx, ix + 1, y + 52.5f, 10, 1.4f, 0.7f, ColorUtil.fade(0xFF262633, al));
                    R2D.round(ctx, ix + 1, y + 52.5f, 10 * f, 1.4f, 0.7f, ColorUtil.fade(HudStyle.durabilityColor(f), al));
                }
                ix += 14;
            }
        }
        ctx.getMatrices().pop();
    }

    private static void heart(DrawContext ctx, float cx, float cy, int color) {
        R2D.circle(ctx, cx - 1.4f, cy - 1f, 1.7f, color);
        R2D.circle(ctx, cx + 1.4f, cy - 1f, 1.7f, color);
        R2D.line(ctx, cx - 2.6f, cy - 0.2f, cx, cy + 2.8f, 1.6f, color);
        R2D.line(ctx, cx + 2.6f, cy - 0.2f, cx, cy + 2.8f, 1.6f, color);
        R2D.circle(ctx, cx, cy + 0.6f, 1.5f, color);
    }
}
