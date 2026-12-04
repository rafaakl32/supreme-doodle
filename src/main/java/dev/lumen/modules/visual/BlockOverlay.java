package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.modules.client.Theme;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ColorSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;

/** Своя обводка/заливка блока под прицелом с плавным перемещением. */
public class BlockOverlay extends Module {
    public static final BlockOverlay INSTANCE = new BlockOverlay();

    public final ModeSetting look = add(new ModeSetting("Выделение блока", "Lumen", "Lumen", "Как в Minecraft"));
    public final ModeSetting mode = add(new ModeSetting("Режим", "Обводка + заливка", "Обводка", "Заливка", "Обводка + заливка"));
    public final BoolSetting themed = add(new BoolSetting("Цвет клиента", true));
    public final ColorSetting outlineColor = add(new ColorSetting("Цвет обводки", 0xFFFFFFFF).visibleIf(() -> !INSTANCE.themed.on()));
    public final ColorSetting fillColor = add(new ColorSetting("Цвет заливки", 0x40FFFFFF).visibleIf(() -> !INSTANCE.themed.on()));
    public final NumberSetting fillAlpha = add(new NumberSetting("Прозрачность заливки", 25, 5, 80, 1, "%").visibleIf(() -> INSTANCE.themed.on()));
    public final BoolSetting shimmer = add(new BoolSetting("Переливающаяся заливка", true));
    public final BoolSetting smooth = add(new BoolSetting("Плавность", true));
    public final BoolSetting pulse = add(new BoolSetting("Пульсация", false));
    public final BoolSetting fullBlock = add(new BoolSetting("Целый блок", false));

    private double minX, minY, minZ, maxX, maxY, maxZ;
    private boolean has;
    private float visibility;

    private BlockOverlay() {
        super("Block Overlay", "Выделение блока: красивое Lumen или обычное Minecraft", Category.VISUAL);
    }

    /** true — рисуем обычную ванильную рамку. */
    public boolean vanilla() {
        return look.is("Как в Minecraft");
    }

    @Override
    public void onRender3D(R3D r) {
        if (vanilla()) return;
        if (mc.world == null) return;
        Box target = null;
        HitResult hit = mc.crosshairTarget;
        if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = bhr.getBlockPos();
            BlockState state = mc.world.getBlockState(pos);
            if (!state.isAir() && mc.world.getWorldBorder().contains(pos)) {
                if (fullBlock.on()) {
                    target = new Box(pos);
                } else {
                    VoxelShape shape = state.getOutlineShape(mc.world, pos, ShapeContext.of(mc.getCameraEntity() != null ? mc.getCameraEntity() : mc.player));
                    if (!shape.isEmpty()) target = shape.getBoundingBox().offset(pos);
                }
            }
        }

        float dt = Anim.dt();
        visibility = Anim.approach(visibility, target != null ? 1f : 0f, 14f, dt);

        if (target != null) {
            if (!has || !smooth.on()) {
                set(target);
                has = true;
            } else {
                float k = 22f;
                minX = Anim.approach(minX, target.minX, k, dt);
                minY = Anim.approach(minY, target.minY, k, dt);
                minZ = Anim.approach(minZ, target.minZ, k, dt);
                maxX = Anim.approach(maxX, target.maxX, k, dt);
                maxY = Anim.approach(maxY, target.maxY, k, dt);
                maxZ = Anim.approach(maxZ, target.maxZ, k, dt);
            }
        }
        if (!has || visibility <= 0.01f) {
            if (target == null) has = false;
            return;
        }

        Box box = new Box(minX, minY, minZ, maxX, maxY, maxZ).expand(0.002);
        float pulseK = pulse.on() ? (float) (0.65 + 0.35 * Math.sin(System.currentTimeMillis() / 220.0)) : 1f;
        float a = visibility * pulseK;

        if (!mode.is("Обводка")) {
            int fill = themed.on()
                    ? ColorUtil.withAlpha(Theme.color(), Math.round(fillAlpha.getFloat() / 100f * 255f))
                    : fillColor.get();
            if (shimmer.on() && themed.on()) {
                int alphaByte = Math.round(fillAlpha.getFloat() / 100f * 255f);
                double t = System.currentTimeMillis() / 8.0;
                r.boxGradient(box, v -> ColorUtil.fade(Theme.color((int) (t + (v.x + v.y + v.z) * 90), alphaByte), a), false);
            } else {
                r.boxFilled(box, ColorUtil.fade(fill, a), false);
            }
        }
        if (!mode.is("Заливка")) {
            int line = themed.on() ? Theme.color(90) : outlineColor.get();
            r.boxOutline(box, ColorUtil.fade(line, a));
        }
    }

    private void set(Box b) {
        minX = b.minX;
        minY = b.minY;
        minZ = b.minZ;
        maxX = b.maxX;
        maxY = b.maxY;
        maxZ = b.maxZ;
    }
}
