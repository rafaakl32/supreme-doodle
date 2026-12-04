package dev.lumen.modules.cosmetic;

import dev.lumen.Lumen;
import dev.lumen.module.Category;
import dev.lumen.module.ColorScheme;
import dev.lumen.module.Module;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.BatEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Питомец, который летает рядом с вами. Это не настоящая сущность мира:
 * модель рисуется только у вас, её нельзя ударить, и сервер о ней не знает.
 */
public class Pet extends Module {
    public static final Pet INSTANCE = new Pet();

    public final ModeSetting type = add(new ModeSetting("Питомец", "Аллей", "Аллей", "Пчела", "Векс", "Попугай", "Летучая мышь", "Аксолотль", "Лиса", "Лягушка", "Кот", "Курица", "Слизень"));
    public final NumberSetting size = add(new NumberSetting("Размер", 0.8, 0.3, 2.0, 0.05, "x"));
    public final ModeSetting side = add(new ModeSetting("Сторона", "Справа", "Справа", "Слева", "Сзади", "Над головой"));
    public final NumberSetting distance = add(new NumberSetting("Дистанция", 1.0, 0.4, 3.0, 0.1, " бл."));
    public final NumberSetting height = add(new NumberSetting("Высота", 1.4, 0.0, 3.0, 0.05, " бл."));
    public final NumberSetting smooth = add(new NumberSetting("Плавность следования", 6, 1, 20, 0.5));
    public final BoolSetting bob = add(new BoolSetting("Покачивание", true));
    public final BoolSetting glow = add(new BoolSetting("Свечение вокруг", true));
    public final ColorScheme colors = new ColorScheme(this, "Свечение", 0xFF8B5CFF, 0xFF2FD6FF);
    public final BoolSetting sparkles = add(new BoolSetting("Искорки", true));

    private Entity pet;
    private World petWorld;
    private String petType;
    private Vec3d pos, prevPos;
    private float yaw, prevYaw;

    private Pet() {
        super("Pet", "Питомец, который летает рядом с вами (видите только вы)", Category.COSMETIC);
    }

    private EntityType<?> entityType() {
        return switch (type.get()) {
            case "Пчела" -> EntityType.BEE;
            case "Векс" -> EntityType.VEX;
            case "Попугай" -> EntityType.PARROT;
            case "Летучая мышь" -> EntityType.BAT;
            case "Аксолотль" -> EntityType.AXOLOTL;
            case "Лиса" -> EntityType.FOX;
            case "Лягушка" -> EntityType.FROG;
            case "Кот" -> EntityType.CAT;
            case "Курица" -> EntityType.CHICKEN;
            case "Слизень" -> EntityType.SLIME;
            default -> EntityType.ALLAY;
        };
    }

    @Override
    public void onDisable() {
        pet = null;
        petWorld = null;
    }

    private void ensurePet() {
        if (mc.world == null) {
            pet = null;
            return;
        }
        if (pet != null && petWorld == mc.world && type.get().equals(petType)) return;
        Entity e = entityType().create(mc.world, SpawnReason.LOAD);
        if (e == null) return;
        e.setId(Lumen.nextFakeId());
        if (e instanceof BatEntity bat) bat.setRoosting(false);
        e.setOnGround(false);
        pet = e;
        petWorld = mc.world;
        petType = type.get();
        pos = null;
    }

    private Vec3d target() {
        Vec3d p = mc.player.getPos();
        double ry = Math.toRadians(mc.player.bodyYaw);
        Vec3d fwd = new Vec3d(-Math.sin(ry), 0, Math.cos(ry));
        Vec3d right = new Vec3d(-Math.cos(ry), 0, -Math.sin(ry));
        double d = distance.get();
        Vec3d off = switch (side.get()) {
            case "Слева" -> right.multiply(-d).add(fwd.multiply(-0.3));
            case "Сзади" -> fwd.multiply(-d);
            case "Над головой" -> Vec3d.ZERO;
            default -> right.multiply(d).add(fwd.multiply(-0.3));
        };
        double h = side.is("Над головой") ? mc.player.getHeight() + 0.5 : height.get();
        return p.add(off).add(0, h, 0);
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        ensurePet();
        if (pet == null) return;
        Vec3d t = target();
        if (pos == null || pos.squaredDistanceTo(t) > 400) {
            pos = t;
            prevPos = t;
        }
        prevPos = pos;
        double k = Math.min(1.0, smooth.get() / 20.0);
        pos = pos.add(t.subtract(pos).multiply(k));
        pet.age++;

        prevYaw = yaw;
        Vec3d move = pos.subtract(prevPos);
        float targetYaw = move.horizontalLengthSquared() > 0.0004
                ? (float) Math.toDegrees(Math.atan2(-move.x, move.z))
                : mc.player.bodyYaw;
        yaw = yaw + MathHelper.wrapDegrees(targetYaw - yaw) * 0.25f;
    }

    @Override
    public void onRender3D(R3D r) {
        if (pet == null || pos == null || prevPos == null || mc.world == null) return;
        float td = r.tickDelta;
        Vec3d p = prevPos.lerp(pos, td);
        if (bob.on()) p = p.add(0, Math.sin((pet.age + td) / 9.0) * 0.08, 0);
        float y = MathHelper.lerpAngleDegrees(td, prevYaw, yaw);

        pet.setPosition(p.x, p.y, p.z);
        pet.prevX = p.x;
        pet.prevY = p.y;
        pet.prevZ = p.z;
        pet.lastRenderX = p.x;
        pet.lastRenderY = p.y;
        pet.lastRenderZ = p.z;
        pet.setYaw(y);
        pet.prevYaw = y;
        if (pet instanceof LivingEntity living) {
            living.bodyYaw = y;
            living.prevBodyYaw = y;
            living.headYaw = y;
            living.prevHeadYaw = y;
        }

        float s = size.getFloat();
        if (glow.on()) {
            int c = colors.color(0);
            double cy = p.y + pet.getHeight() * s * 0.5;
            r.glowDot(p.x, cy, p.z, 0.55 * s, ColorUtil.withAlpha(c, 70), ColorUtil.withAlpha(c, 0), 18);
        }
        if (sparkles.on()) {
            for (int i = 0; i < 4; i++) {
                double ang = (pet.age + td) / 12.0 + i * Math.PI / 2;
                double x = p.x + Math.cos(ang) * 0.45 * s, z = p.z + Math.sin(ang) * 0.45 * s;
                double yy = p.y + pet.getHeight() * s * 0.5 + Math.sin(ang * 2) * 0.15;
                int c = colors.color(i * 90);
                r.glowDot(x, yy, z, 0.05 * s, ColorUtil.withAlpha(c, 220), ColorUtil.withAlpha(c, 0), 8);
            }
        }

        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        MatrixStack m = r.matrices();
        m.push();
        m.translate(p.x - r.cam.x, p.y - r.cam.y, p.z - r.cam.z);
        m.scale(s, s, s);
        int light = WorldRenderer.getLightmapCoordinates(mc.world, BlockPos.ofFloored(p.x, p.y + 0.5, p.z));
        boolean shadows = mc.options.getEntityShadows().getValue();
        try {
            dispatcher.setRenderShadows(false);
            dispatcher.render(pet, 0, 0, 0, td, m, r.consumers, light);
        } catch (Exception ignored) {
            // некоторые модели могут не любить «ненастоящую» сущность — просто не рисуем
        } finally {
            dispatcher.setRenderShadows(shadows);
            m.pop();
        }
    }
}
