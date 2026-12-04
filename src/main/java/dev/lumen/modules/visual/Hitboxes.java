package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.modules.client.Theme;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ColorSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Яркие настраиваемые хитбоксы (как F3+B, но красивее). */
public class Hitboxes extends Module {
    public static final Hitboxes INSTANCE = new Hitboxes();

    public final ModeSetting style = add(new ModeSetting("Вид", "Полный", "Полный", "Уголки"));
    public final BoolSetting playersOnly = add(new BoolSetting("Только игроки", true));
    public final BoolSetting themed = add(new BoolSetting("Цвет клиента", true));
    public final ColorSetting color = add(new ColorSetting("Цвет", 0xFFFFFFFF).visibleIf(() -> !INSTANCE.themed.on()));
    public final BoolSetting fill = add(new BoolSetting("Заливка", true));
    public final NumberSetting fillAlpha = add(new NumberSetting("Прозрачность заливки", 15, 3, 60, 1, "%").visibleIf(() -> INSTANCE.fill.on()));
    public final BoolSetting lookLine = add(new BoolSetting("Линия взгляда", true));
    public final BoolSetting eyeLine = add(new BoolSetting("Уровень глаз", false));
    public final NumberSetting range = add(new NumberSetting("Дистанция", 48, 8, 128, 4, " бл."));

    private Hitboxes() {
        super("Hitbox Customizer", "Яркие хитбоксы с заливкой и линией взгляда", Category.VISUAL);
    }

    @Override
    public void onRender3D(R3D r) {
        if (mc.world == null || mc.player == null) return;
        double maxSq = range.get() * range.get();
        boolean firstPerson = mc.options.getPerspective().isFirstPerson();
        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player && firstPerson) continue;
            if (playersOnly.on() && !(e instanceof PlayerEntity)) continue;
            if (!playersOnly.on() && !(e instanceof LivingEntity)) continue;
            if (e.isInvisible() || e.squaredDistanceTo(mc.player) > maxSq) continue;

            Vec3d lerped = e.getLerpedPos(r.tickDelta);
            Vec3d shift = lerped.subtract(e.getPos());
            Box box = e.getBoundingBox().offset(shift);
            int c = themed.on() ? Theme.color((int) (e.getId() * 37 % 360)) : color.get();

            if (fill.on()) r.boxFilled(box, ColorUtil.withAlpha(c, Math.round(fillAlpha.getFloat() / 100f * 255f)), false);
            if (style.is("Уголки")) r.boxCorners(box, 0.25, ColorUtil.withAlpha(c, 240));
            else r.boxOutline(box, ColorUtil.withAlpha(c, 230));

            if (eyeLine.on()) {
                double y = lerped.y + e.getStandingEyeHeight();
                r.line(box.minX, y, box.minZ, box.maxX, y, box.minZ, 0xFFFF4444, 0xFFFF4444);
                r.line(box.maxX, y, box.minZ, box.maxX, y, box.maxZ, 0xFFFF4444, 0xFFFF4444);
                r.line(box.maxX, y, box.maxZ, box.minX, y, box.maxZ, 0xFFFF4444, 0xFFFF4444);
                r.line(box.minX, y, box.maxZ, box.minX, y, box.minZ, 0xFFFF4444, 0xFFFF4444);
            }
            if (lookLine.on()) {
                Vec3d eye = new Vec3d(lerped.x, lerped.y + e.getStandingEyeHeight(), lerped.z);
                Vec3d end = eye.add(e.getRotationVec(r.tickDelta).multiply(2.0));
                r.line(eye.x, eye.y, eye.z, end.x, end.y, end.z, 0xFF3D7BFF, 0x203D7BFF);
            }
        }
    }
}
