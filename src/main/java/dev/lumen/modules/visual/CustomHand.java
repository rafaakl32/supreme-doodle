package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;

/** Положение, размер и анимация руки от первого лица. */
public class CustomHand extends Module {
    public static final CustomHand INSTANCE = new CustomHand();

    public final NumberSetting itemSize = add(new NumberSetting("Размер предмета", 1.0, 0.3, 1.5, 0.01, "x"));
    public final NumberSetting offItemSize = add(new NumberSetting("Размер предмета (левая рука)", 1.0, 0.3, 1.5, 0.01, "x"));
    public final NumberSetting x = add(new NumberSetting("Смещение X", 0, -1, 1, 0.01));
    public final NumberSetting y = add(new NumberSetting("Смещение Y", 0, -1, 1, 0.01));
    public final NumberSetting z = add(new NumberSetting("Смещение Z", 0, -1, 1, 0.01));
    public final NumberSetting scale = add(new NumberSetting("Размер руки целиком", 1.0, 0.3, 1.6, 0.01));
    public final BoolSetting offhandSame = add(new BoolSetting("Левая рука так же", true));
    public final ModeSetting swing = add(new ModeSetting("Анимация удара", "Ванильная", "Ванильная", "Плавная", "Вращение", "Укол", "Рубка", "Без анимации"));
    public final NumberSetting swingSpeed = add(new NumberSetting("Скорость удара", 1.0, 0.3, 2.0, 0.05, "x"));
    public final BoolSetting noEquip = add(new BoolSetting("Без анимации смены", false));

    private CustomHand() {
        super("Custom Hand", "Размер предмета в руке, положение руки и анимации удара", Category.VISUAL);
    }

    /** Масштаб самого предмета (рука не меняется, текстура остаётся та же). */
    public float itemScale(boolean mainHand) {
        if (!isEnabled()) return 1f;
        return mainHand ? itemSize.getFloat() : offItemSize.getFloat();
    }

    /** Вызывается из миксина перед отрисовкой предмета в руке. */
    public void apply(MatrixStack m, Hand hand, float swingProgress) {
        boolean main = hand == Hand.MAIN_HAND;
        if (!main && !offhandSame.on()) return;
        boolean rightArm = (mc.options.getMainArm().getValue() == net.minecraft.util.Arm.RIGHT) == main;
        float side = rightArm ? 1f : -1f;
        m.translate(x.getFloat() * side, y.getFloat(), z.getFloat());

        if (main && swingProgress > 0f) {
            float s = (float) Math.sin(Math.sqrt(swingProgress) * Math.PI);
            float s2 = (float) Math.sin(swingProgress * Math.PI);
            switch (swing.get()) {
                case "Плавная" -> {
                    m.translate(0, -0.05f * s, -0.05f * s);
                    m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-25f * s));
                }
                case "Вращение" -> m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 360f * swingProgress));
                case "Укол" -> m.translate(0, 0.05f * s2, -0.35f * s2);
                case "Рубка" -> {
                    m.translate(side * 0.1f * s, 0.12f * s, 0);
                    m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 40f * s));
                    m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-60f * s2));
                }
                default -> {
                }
            }
        }
        float sc = scale.getFloat();
        if (sc != 1f) m.scale(sc, sc, sc);
    }

    public boolean suppressVanillaSwing() {
        return isEnabled() && swing.is("Без анимации");
    }
}
