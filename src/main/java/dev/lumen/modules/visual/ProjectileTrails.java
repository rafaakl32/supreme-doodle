package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.ColorScheme;
import dev.lumen.module.Module;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.ColorUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Светящиеся шлейфы за стрелами, жемчугом, трезубцами и снежками. */
public class ProjectileTrails extends Module {
    public static final ProjectileTrails INSTANCE = new ProjectileTrails();

    public final ColorScheme colors = new ColorScheme(this, "", 0xFF8B5CFF, 0xFF2FD6FF);
    public final NumberSetting length = add(new NumberSetting("Длина", 20, 5, 60, 1, " тиков"));
    public final NumberSetting width = add(new NumberSetting("Толщина", 0.12, 0.03, 0.4, 0.01));
    public final BoolSetting pearlColor = add(new BoolSetting("Жемчуг — бирюзовый", true));
    public final BoolSetting stuck = add(new BoolSetting("Гасить воткнувшиеся", true));

    private final Map<Integer, Deque<Vec3d>> trails = new HashMap<>();

    private ProjectileTrails() {
        super("Projectile Trails", "Светящиеся шлейфы за стрелами, жемчугом и трезубцами", Category.VISUAL);
    }

    @Override
    public void onDisable() {
        trails.clear();
    }

    @Override
    public void onTick() {
        if (mc.world == null) {
            trails.clear();
            return;
        }
        Map<Integer, Boolean> alive = new HashMap<>();
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof ProjectileEntity)) continue;
            boolean moving = e.getVelocity().lengthSquared() > 0.001;
            if (stuck.on() && e instanceof PersistentProjectileEntity && !moving) continue;
            alive.put(e.getId(), true);
            Deque<Vec3d> d = trails.computeIfAbsent(e.getId(), k -> new ArrayDeque<>());
            d.addLast(e.getPos().add(0, e.getHeight() / 2, 0));
            while (d.size() > length.getInt()) d.removeFirst();
        }
        // исчезнувшие снаряды: хвост постепенно укорачивается
        trails.entrySet().removeIf(en -> {
            if (alive.containsKey(en.getKey())) return false;
            Deque<Vec3d> d = en.getValue();
            d.pollFirst();
            d.pollFirst();
            return d.size() < 2;
        });
    }

    @Override
    public void onRender3D(R3D r) {
        if (mc.world == null) return;
        for (Map.Entry<Integer, Deque<Vec3d>> en : trails.entrySet()) {
            Deque<Vec3d> d = en.getValue();
            if (d.size() < 2) continue;
            List<Vec3d> pts = new ArrayList<>(d);
            Entity e = mc.world.getEntityById(en.getKey());
            if (e != null) pts.add(e.getLerpedPos(r.tickDelta).add(0, e.getHeight() / 2, 0));
            boolean pearl = e instanceof EnderPearlEntity && pearlColor.on();
            double w = width.get();
            r.beam(pts, w * 2.4, t -> ColorUtil.fade(pearl ? 0xFF2FE3B0 : colors.color((int) (t * 300)), t * 0.25f), true);
            r.beam(pts, w, t -> ColorUtil.fade(pearl ? 0xFF2FE3B0 : colors.color((int) (t * 300)), t), true);
        }
    }
}
