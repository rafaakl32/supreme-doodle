package dev.lumen.modules.pvp;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.modules.client.Theme;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.entity.projectile.thrown.ThrownEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.HitResult;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Траектории полёта жемчуга, зелий, стрел и трезубца + точка падения. */
public class Predictions extends Module {
    public static final Predictions INSTANCE = new Predictions();

    public final BoolSetting own = add(new BoolSetting("Свои броски", true));
    public final BoolSetting flying = add(new BoolSetting("Летящие снаряды", true));
    public final BoolSetting pearlsOnly = add(new BoolSetting("Только жемчуг (летящие)", true).visibleIf(() -> INSTANCE.flying.on()));

    private record Physics(double speed, double gravity, double drag, double waterDrag, float pitchOffset) {
    }

    private record Path(List<Vec3d> points, Vec3d end, Entity hitEntity, boolean hitBlock) {
    }

    private Predictions() {
        super("Predictions", "Траектории жемчуга, зелий, стрел и трезубца", Category.PVP);
    }

    private Physics physicsFor(ItemStack st) {
        Item it = st.getItem();
        if (it == Items.ENDER_PEARL || it == Items.SNOWBALL || it == Items.EGG) return new Physics(1.5, 0.03, 0.99, 0.8, 0);
        if (it == Items.SPLASH_POTION || it == Items.LINGERING_POTION) return new Physics(0.5, 0.05, 0.99, 0.8, -20);
        if (it == Items.EXPERIENCE_BOTTLE) return new Physics(0.7, 0.07, 0.99, 0.8, -20);
        if (it == Items.TRIDENT) {
            if (!mc.player.isUsingItem()) return null;
            return new Physics(2.5, 0.05, 0.99, 0.99, 0);
        }
        if (it == Items.BOW) {
            if (!mc.player.isUsingItem()) return null;
            float pull = BowItem.getPullProgress(mc.player.getItemUseTime());
            if (pull < 0.1f) return null;
            return new Physics(pull * 3.0, 0.05, 0.99, 0.6, 0);
        }
        if (it == Items.CROSSBOW) {
            if (!CrossbowItem.isCharged(st)) return null;
            return new Physics(3.15, 0.05, 0.99, 0.6, 0);
        }
        return null;
    }

    @Override
    public void onRender3D(R3D r) {
        if (mc.player == null || mc.world == null) return;

        if (own.on()) {
            ItemStack st = mc.player.getMainHandStack();
            Physics ph = physicsFor(st);
            if (ph == null) {
                st = mc.player.getOffHandStack();
                ph = physicsFor(st);
            }
            if (ph != null) {
                float yaw = mc.player.getYaw(r.tickDelta);
                float pitch = mc.player.getPitch(r.tickDelta);
                Vec3d eye = mc.player.getLerpedPos(r.tickDelta).add(0, mc.player.getStandingEyeHeight() - 0.1, 0);
                float f = -MathHelper.sin(yaw * 0.017453292f) * MathHelper.cos(pitch * 0.017453292f);
                float g = -MathHelper.sin((pitch + ph.pitchOffset) * 0.017453292f);
                float h = MathHelper.cos(yaw * 0.017453292f) * MathHelper.cos(pitch * 0.017453292f);
                Vec3d vel = new Vec3d(f, g, h).normalize().multiply(ph.speed);
                Vec3d pm = mc.player.getMovement();
                vel = vel.add(pm.x, mc.player.isOnGround() ? 0 : pm.y, pm.z);
                Path path = simulate(eye, vel, ph, mc.player);
                // начинаем линию чуть впереди, чтобы она не лезла в камеру
                List<Vec3d> pts = path.points.size() > 3 ? path.points.subList(2, path.points.size()) : path.points;
                draw(r, pts, path, true);
            }
        }

        if (flying.on()) {
            for (Entity e : mc.world.getEntities()) {
                boolean pearl = e instanceof EnderPearlEntity;
                if (pearlsOnly.on() && !pearl) continue;
                if (!(e instanceof ThrownEntity) && !(e instanceof PersistentProjectileEntity)) continue;
                Vec3d v = e.getVelocity();
                if (v.lengthSquared() < 0.01) continue;
                Physics ph = e instanceof PersistentProjectileEntity
                        ? new Physics(0, 0.05, 0.99, 0.6, 0)
                        : new Physics(0, 0.03, 0.99, 0.8, 0);
                Path path = simulate(e.getLerpedPos(r.tickDelta), v, ph, e);
                draw(r, path.points, path, false);
            }
        }
    }

    private Path simulate(Vec3d start, Vec3d velocity, Physics ph, Entity owner) {
        List<Vec3d> pts = new ArrayList<>();
        Vec3d pos = start;
        Vec3d vel = velocity;
        pts.add(pos);
        for (int i = 0; i < 300; i++) {
            Vec3d next = pos.add(vel);
            HitResult hit = mc.world.raycast(new RaycastContext(pos, next, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, owner));
            Entity hitEntity = null;
            double best = Double.MAX_VALUE;
            Box sweep = new Box(pos, next).expand(1.0);
            for (Entity e : mc.world.getOtherEntities(owner, sweep, x -> x instanceof LivingEntity && x.isAlive() && x != mc.player)) {
                Optional<Vec3d> o = e.getBoundingBox().expand(0.3).raycast(pos, next);
                if (o.isPresent()) {
                    double d = pos.squaredDistanceTo(o.get());
                    if (d < best) {
                        best = d;
                        hitEntity = e;
                    }
                }
            }
            if (hitEntity != null) {
                Vec3d p = pos.add(next.subtract(pos).normalize().multiply(Math.sqrt(best)));
                pts.add(p);
                return new Path(pts, p, hitEntity, false);
            }
            if (hit.getType() == HitResult.Type.BLOCK) {
                pts.add(hit.getPos());
                return new Path(pts, hit.getPos(), null, true);
            }
            boolean water = mc.world.getFluidState(BlockPos.ofFloored(next)).isIn(FluidTags.WATER);
            double drag = water ? ph.waterDrag : ph.drag;
            vel = vel.multiply(drag).add(0, -ph.gravity, 0);
            pos = next;
            pts.add(pos);
            if (pos.y < mc.world.getBottomY() - 16) break;
        }
        return new Path(pts, pos, null, false);
    }

    private void draw(R3D r, List<Vec3d> pts, Path path, boolean own) {
        if (pts.size() < 2) return;
        int c1 = Theme.color(0), c2 = Theme.color(180);
        boolean entity = path.hitEntity != null;
        r.polyline(pts, t -> entity ? ColorUtil.lerp(c1, 0xFFFF4F5E, t) : ColorUtil.lerp(c1, c2, t));
        Vec3d e = path.end;
        int endColor = entity ? 0xFFFF4F5E : c2;
        if (entity) {
            Box b = path.hitEntity.getBoundingBox().offset(path.hitEntity.getLerpedPos(r.tickDelta).subtract(path.hitEntity.getPos()));
            r.boxFilled(b, ColorUtil.withAlpha(0xFFFF4F5E, 50), false);
            r.boxOutline(b, 0xFFFF4F5E);
        } else if (path.hitBlock) {
            r.ring(e.x, e.y + 0.02, e.z, 0.18, 0.28, 32, t -> ColorUtil.withAlpha(endColor, 220), t -> ColorUtil.withAlpha(endColor, 0), true);
            r.ring(e.x, e.y + 0.02, e.z, 0, 0.12, 16, t -> ColorUtil.withAlpha(endColor, 200), t -> ColorUtil.withAlpha(endColor, 120), true);
        }
        if (!own) r.glowDot(pts.get(0).x, pts.get(0).y, pts.get(0).z, 0.15, ColorUtil.withAlpha(c1, 200), ColorUtil.withAlpha(c1, 0), 12);
    }
}
