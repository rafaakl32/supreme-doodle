package dev.lumen.modules.visual;

import dev.lumen.Lumen;
import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.BoolSetting;
import dev.lumen.setting.KeySetting;
import org.lwjgl.glfw.GLFW;
import dev.lumen.setting.ModeSetting;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.MathHelper;

/** Свободный обзор: камера крутится вокруг игрока, а направление взгляда не меняется. */
public class Freelook extends Module {
    public static final Freelook INSTANCE = new Freelook();

    public final KeySetting key = add(new KeySetting("Клавиша обзора", GLFW.GLFW_KEY_LEFT_ALT));
    public final ModeSetting mode = add(new ModeSetting("Режим", "Удержание", "Удержание", "Переключение"));
    public final BoolSetting invert = add(new BoolSetting("Инверсия Y", false));

    private boolean active;
    private boolean keyWasDown;
    private Perspective previous;
    private float yaw;
    private float pitch;

    private Freelook() {
        super("Freelook", "Свободный обзор вокруг персонажа на Left Alt", Category.VISUAL);
        setEnabled(true);
    }

    public boolean isActive() {
        return isEnabled() && active;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;
        boolean down = Lumen.keyDown(key.get()) && mc.currentScreen == null;
        if (mode.is("Удержание")) {
            if (down && !active) start();
            else if (!down && active) stop();
        } else if (down && !keyWasDown) {
            if (active) stop();
            else start();
        }
        keyWasDown = down;
    }

    @Override
    public void onDisable() {
        if (active) stop();
    }

    private void start() {
        active = true;
        yaw = mc.player.getYaw();
        pitch = mc.player.getPitch();
        previous = mc.options.getPerspective();
        if (previous.isFirstPerson()) mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
    }

    private void stop() {
        active = false;
        if (previous != null) mc.options.setPerspective(previous);
    }

    /** Миксин мыши: вместо поворота игрока вращаем камеру. */
    public void look(double dx, double dy) {
        yaw += (float) (dx * 0.15);
        pitch += (float) (dy * 0.15) * (invert.on() ? -1 : 1);
        pitch = MathHelper.clamp(pitch, -90f, 90f);
    }
}
