package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.NumberSetting;
import net.minecraft.client.option.Perspective;

/** Плавный переход в третье лицо и дистанция камеры. */
public class Animations extends Module {
    public static final Animations INSTANCE = new Animations();

    public final BoolSetting smoothCamera = add(new BoolSetting("Плавный 3-й вид", true));
    public final NumberSetting cameraSpeed = add(new NumberSetting("Скорость камеры", 8, 2, 20, 0.5).visibleIf(() -> INSTANCE.smoothCamera.on()));
    public final NumberSetting distance = add(new NumberSetting("Дистанция камеры", 4.0, 1.0, 12.0, 0.1, " бл."));
    public final BoolSetting chat = add(new BoolSetting("Анимация чата", true));

    private long lastMessage;

    public void onChatMessage() {
        lastMessage = System.currentTimeMillis();
    }

    /** Насколько поднять чат вниз (в пикселях), чтобы новое сообщение плавно «выехало». */
    public float chatOffset() {
        if (!isEnabled() || !chat.on()) return 0f;
        float t = (System.currentTimeMillis() - lastMessage) / 220f;
        if (t >= 1f) return 0f;
        float k = 1f - t;
        return 9f * k * k * k;
    }

    private Perspective lastPerspective = Perspective.FIRST_PERSON;
    private float animated = 0f;
    private long lastNanos = System.nanoTime();

    private Animations() {
        super("Animations", "Плавная камера от 3-го лица, её дистанция и анимация чата", Category.VISUAL);
    }

    /** Миксин камеры передаёт ванильную дистанцию (4 × масштаб игрока), возвращаем свою. */
    public float cameraDistance(float vanilla) {
        float scale = vanilla / 4f;
        float target = distance.getFloat() * scale;
        Perspective p = mc.options.getPerspective();
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        if (p != lastPerspective) {
            if (lastPerspective.isFirstPerson()) animated = 0f;
            lastPerspective = p;
        }
        if (!smoothCamera.on()) return target;
        float k = 1f - (float) Math.exp(-cameraSpeed.getFloat() * dt);
        animated += (target - animated) * k;
        if (Math.abs(target - animated) < 0.01f) animated = target;
        return animated;
    }
}
