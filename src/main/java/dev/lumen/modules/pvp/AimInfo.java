package dev.lumen.modules.pvp;

import dev.lumen.module.Category;
import dev.lumen.module.HudModule;
import dev.lumen.modules.hud.HudStyle;
import dev.lumen.render.Fonts;
import dev.lumen.render.R2D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Информация об игроке, на которого вы навели прицел: HP, броня, предмет, дистанция, пинг, тотем.
 * Каждую строку можно включить/выключить, ширину и место — настроить (в редакторе HUD).
 */
public class AimInfo extends HudModule {
    public static final AimInfo INSTANCE = new AimInfo();

    public final NumberSetting panelWidth = add(new NumberSetting("Ширина", 150, 100, 260, 2, " px"));
    public final NumberSetting range = add(new NumberSetting("Дистанция наведения", 40, 6, 100, 2, " бл."));
    public final NumberSetting hold = add(new NumberSetting("Держать после отведения", 1.0, 0, 5, 0.25, " с"));
    public final ModeSetting who = add(new ModeSetting("Кого показывать", "Игроков", "Игроков", "Игроков и мобов"));
    public final BoolSetting showHead = add(new BoolSetting("Голова и ник", true));
    public final BoolSetting showHpBar = add(new BoolSetting("Полоска HP", true));
    public final BoolSetting showHpText = add(new BoolSetting("HP числом", true));
    public final BoolSetting showArmor = add(new BoolSetting("Броня с прочностью", true));
    public final BoolSetting showItems = add(new BoolSetting("Предметы в руках", true));
    public final BoolSetting showDistance = add(new BoolSetting("Дистанция", true));
    public final BoolSetting showPing = add(new BoolSetting("Пинг", true));
    public final BoolSetting showTotem = add(new BoolSetting("Есть ли тотем", true));
    public final BoolSetting showWin = add(new BoolSetting("Кто сильнее (HP)", false));
    public final BoolSetting invisible = add(new BoolSetting("Невидимые игроки тоже", true));

    private LivingEntity shown;
    private long lastSeen;
    private float alpha;
    private float hpAnim = -1;

    private AimInfo() {
        super("Aim Info", "Инфо об игроке при наведении: HP, броня, предметы, пинг, тотем", Category.PVP, 0, 0);
        this.x = -1;
    }

    private LivingEntity raycast(float td) {
        Entity cam = mc.getCameraEntity();
        if (cam == null || mc.world == null) return null;
        double dist = range.get();
        Vec3d start = cam.getCameraPosVec(td), dir = cam.getRotationVec(td), end = start.add(dir.multiply(dist));
        HitResult block = mc.world.raycast(new RaycastContext(start, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, cam));
        double maxSq = block.getType() == HitResult.Type.MISS ? dist * dist : start.squaredDistanceTo(block.getPos());
        Box box = cam.getBoundingBox().stretch(dir.multiply(dist)).expand(1.0);
        boolean mobs = who.is("Игроков и мобов");
        EntityHitResult hit = ProjectileUtil.raycast(cam, start, end, box,
                e -> e instanceof LivingEntity && e != mc.player && !e.isSpectator()
                        && (e instanceof PlayerEntity || mobs) && (!e.isInvisible() || invisible.on()), maxSq);
        return hit != null && hit.getEntity() instanceof LivingEntity le ? le : null;
    }

    @Override
    public void render(DrawContext ctx, float tickDelta, boolean preview) {
        if (x < 0 && mc.getWindow() != null) {
            // по умолчанию — справа от прицела
            x = mc.getWindow().getScaledWidth() / 2f + 24;
            y = mc.getWindow().getScaledHeight() / 2f + 12;
        }
        long now = System.currentTimeMillis();
        LivingEntity aim = mc.player == null ? null : raycast(tickDelta);
        if (aim != null) {
            if (aim != shown) hpAnim = -1;
            shown = aim;
            lastSeen = now;
        }
        boolean visible = shown != null && shown.isAlive() && now - lastSeen <= hold.get() * 1000 + 1;
        LivingEntity e = visible ? shown : null;
        if (e == null && preview && mc.player != null) e = mc.player;
        alpha = Anim.approach(alpha, e != null ? 1f : 0f, 10f, Anim.dt());
        if (e == null || alpha < 0.02f) {
            if (!preview) shown = null;
            width = Math.round(panelWidth.getFloat());
            height = 40;
            return;
        }
        float al = preview ? 1f : alpha;
        float w = panelWidth.getFloat();
        float pad = 6, cy = y + pad;
        List<Runnable> rows = new ArrayList<>();
        final LivingEntity t = e;

        // высоту считаем заранее, чтобы фон был ровным
        float h = pad * 2;
        if (showHead.on()) h += 20;
        if (showHpBar.on() || showHpText.on()) h += 12;
        if (showArmor.on() || showItems.on()) h += 20;
        if (showDistance.on() || showPing.on() || showTotem.on() || showWin.on()) h += 11;
        h -= 2;
        width = Math.round(w);
        height = Math.round(h);
        HudStyle.panelAccent(ctx, x, y, w, h, al);

        float hp = t.getHealth() + t.getAbsorptionAmount(), max = Math.max(1, t.getMaxHealth());
        if (hpAnim < 0) hpAnim = hp;
        hpAnim = Anim.approach(hpAnim, hp, 8f, Anim.dt());

        if (showHead.on()) {
            float hx = x + pad;
            if (t instanceof AbstractClientPlayerEntity p) {
                PlayerSkinDrawer.draw(ctx, p.getSkinTextures(), Math.round(hx), Math.round(cy), 16, ColorUtil.fade(0xFFFFFFFF, al));
            } else {
                R2D.round(ctx, hx, cy, 16, 16, 4, ColorUtil.fade(HudStyle.accent(0), al));
            }
            String name = Fonts.trim(t.getName().getString(), w - pad * 2 - 22, true, 1f);
            Fonts.draw(ctx, name, hx + 21, cy + 1, ColorUtil.fade(HudStyle.TEXT, al), true);
            String sub = t.isInvisible() ? "невидимый" : (t instanceof PlayerEntity ? "игрок" : t.getType().getName().getString());
            Fonts.draw(ctx, sub, hx + 21, cy + 10, ColorUtil.fade(HudStyle.TEXT_DIM, al), false, 0.7f, false);
            cy += 20;
        }
        if (showHpBar.on() || showHpText.on()) {
            float frac = Math.min(1f, hpAnim / max);
            int c1 = ColorUtil.lerp(0xFFFF3B4E, 0xFF3DE36B, frac), c2 = ColorUtil.lerp(0xFFFF8A3D, 0xFF8BFF5C, frac);
            String txt = String.format(Locale.ROOT, "%.1f", hp / 2f) + " ❤";
            float tw = showHpText.on() ? Fonts.width(txt, true) * 0.8f + 4 : 0;
            if (showHpBar.on()) {
                float bw = w - pad * 2 - tw;
                R2D.round(ctx, x + pad, cy + 2, bw, 5, 2.5f, ColorUtil.fade(0x50000000, al));
                if (frac > 0) R2D.roundGradientH(ctx, x + pad, cy + 2, Math.max(5, bw * frac), 5, 2.5f, ColorUtil.fade(c1, al), ColorUtil.fade(c2, al));
            }
            if (showHpText.on()) {
                float tx = showHpBar.on() ? x + w - pad - tw + 4 : x + pad;
                Fonts.draw(ctx, txt, tx, cy, ColorUtil.fade(c2, al), true, 0.8f, false);
            }
            cy += 12;
        }
        if (showArmor.on() || showItems.on()) {
            float ix = x + pad;
            List<ItemStack> stacks = new ArrayList<>();
            if (showItems.on()) {
                stacks.add(t.getMainHandStack());
                stacks.add(t.getOffHandStack());
            }
            if (showArmor.on()) {
                stacks.add(t.getEquippedStack(EquipmentSlot.HEAD));
                stacks.add(t.getEquippedStack(EquipmentSlot.CHEST));
                stacks.add(t.getEquippedStack(EquipmentSlot.LEGS));
                stacks.add(t.getEquippedStack(EquipmentSlot.FEET));
            }
            float step = Math.min(19f, (w - pad * 2) / Math.max(1, stacks.size()));
            for (ItemStack st : stacks) {
                R2D.round(ctx, ix, cy, 17, 17, 3, ColorUtil.fade(0x30000000, al));
                if (!st.isEmpty()) {
                    ctx.drawItem(st, Math.round(ix) + 0, Math.round(cy) + 0);
                    if (st.isDamageable() && st.getMaxDamage() > 0) {
                        float f = 1f - st.getDamage() / (float) st.getMaxDamage();
                        R2D.rect(ctx, ix + 1, cy + 17.5f, 15 * f, 1.2f, ColorUtil.fade(HudStyle.durabilityColor(f), al));
                    }
                }
                ix += step;
            }
            cy += 20;
        }
        if (showDistance.on() || showPing.on() || showTotem.on() || showWin.on()) {
            StringBuilder sb = new StringBuilder();
            if (showDistance.on() && mc.player != null) sb.append(String.format(Locale.ROOT, "%.1f бл.", mc.player.distanceTo(t))).append("   ");
            if (showPing.on() && t instanceof PlayerEntity && mc.getNetworkHandler() != null) {
                PlayerListEntry pe = mc.getNetworkHandler().getPlayerListEntry(t.getUuid());
                if (pe != null) sb.append(pe.getLatency()).append(" мс").append("   ");
            }
            if (showTotem.on()) {
                boolean totem = t.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING) || t.getMainHandStack().isOf(Items.TOTEM_OF_UNDYING);
                sb.append(totem ? "тотем ✔" : "без тотема").append("   ");
            }
            if (showWin.on() && mc.player != null && t != mc.player) {
                float mine = mc.player.getHealth() + mc.player.getAbsorptionAmount();
                sb.append(mine >= hp ? "ты сильнее" : "он сильнее");
            }
            String s = Fonts.trim(sb.toString().trim(), w - pad * 2, false, 0.75f);
            Fonts.draw(ctx, s, x + pad, cy, ColorUtil.fade(HudStyle.TEXT_DIM, al), false, 0.75f, false);
        }
    }
}
