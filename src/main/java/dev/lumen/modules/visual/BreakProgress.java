package dev.lumen.modules.visual;

import dev.lumen.mixin.InteractionManagerAccessor;
import dev.lumen.module.Category;
import dev.lumen.module.ColorScheme;
import dev.lumen.module.Module;
import dev.lumen.render.Fonts;
import dev.lumen.render.R3D;
import dev.lumen.setting.BoolSetting;
import dev.lumen.util.Anim;
import dev.lumen.util.ColorUtil;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Растущий куб внутри ломаемого блока и процент прогресса. */
public class BreakProgress extends Module {
    public static final BreakProgress INSTANCE = new BreakProgress();

    public final ColorScheme colors = new ColorScheme(this);
    public final BoolSetting percent = add(new BoolSetting("Проценты", true));

    private float shown;

    private BreakProgress() {
        super("Break Progress", "Растущий куб и проценты при ломании блока", Category.VISUAL);
    }

    @Override
    public void onRender3D(R3D r) {
        if (mc.interactionManager == null || mc.world == null) return;
        InteractionManagerAccessor acc = (InteractionManagerAccessor) (Object) mc.interactionManager;
        if (!acc.lumen$isBreaking() || acc.lumen$getPos() == null) {
            shown = 0;
            return;
        }
        BlockPos pos = acc.lumen$getPos();
        float progress = Math.max(0, Math.min(1, acc.lumen$getProgress()));
        shown = Anim.approach(shown, progress, 18f, Anim.dt());
        double s = 0.5 * shown;
        Vec3d c = Vec3d.ofCenter(pos);
        Box box = new Box(c.x - s, c.y - s, c.z - s, c.x + s, c.y + s, c.z + s).expand(0.003);
        int col = ColorUtil.lerp(0xFFFF4F5E, colors.color(0), shown);
        r.boxFilled(box, ColorUtil.withAlpha(col, 70), false);
        r.boxOutline(box, ColorUtil.withAlpha(col, 230));

        if (percent.on()) {
            String txt = Math.round(shown * 100) + "%";
            TextRenderer tr = mc.textRenderer;
            Text t = Fonts.text(txt, true);
            float sc = 0.022f;
            Vec3d p = c.add(0, 0.75, 0);
            Matrix4f m = new Matrix4f(
                    (float) r.right.x * sc, (float) r.right.y * sc, (float) r.right.z * sc, 0,
                    (float) -r.up.x * sc, (float) -r.up.y * sc, (float) -r.up.z * sc, 0,
                    0, 0, sc, 0,
                    (float) (p.x - r.cam.x), (float) (p.y - r.cam.y), (float) (p.z - r.cam.z), 1);
            float w = tr.getWidth(t);
            tr.draw(t, -w / 2f, -4.5f, 0xFFFFFFFF, true, m, r.consumers, TextRenderer.TextLayerType.SEE_THROUGH, 0x60000000, 0xF000F0);
            if (r.consumers instanceof net.minecraft.client.render.VertexConsumerProvider.Immediate imm) imm.draw();
        }
    }
}
