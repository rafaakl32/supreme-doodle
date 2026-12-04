package dev.lumen.module;

import dev.lumen.render.R3D;
import dev.lumen.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    protected static final MinecraftClient mc = MinecraftClient.getInstance();

    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting<?>> settings = new ArrayList<>();
    private boolean enabled;
    private int key = -1;

    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    public <S extends Setting<?>> S add(S setting) {
        settings.add(setting);
        return setting;
    }

    public String getName() {
        return name;
    }

    /** Стабильный идентификатор для конфига. */
    public String getId() {
        return getClass().getSimpleName();
    }

    public String getDescription() {
        return description;
    }

    public Category getCategory() {
        return category;
    }

    public List<Setting<?>> getSettings() {
        return settings;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Модули, которые нельзя выключить (например, тема). */
    public boolean canToggle() {
        return true;
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) return;
        if (!enabled && !canToggle()) return;
        this.enabled = enabled;
        if (enabled) onEnable();
        else onDisable();
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    /** Переключение руками игрока (меню или клавиша) — с уведомлением. */
    public void toggleByUser() {
        boolean before = enabled;
        toggle();
        if (before != enabled) dev.lumen.modules.hud.Notifications.moduleToggled(this);
    }

    public int getKey() {
        return key;
    }

    public void setKey(int key) {
        this.key = key;
    }

    protected boolean inGame() {
        return mc.player != null && mc.world != null;
    }

    // ---- события (вызываются только для включённых модулей) ----

    public void onEnable() {
    }

    public void onDisable() {
    }

    public void onTick() {
    }

    public void onRender3D(R3D r) {
    }

    public void onRender2D(DrawContext ctx, float tickDelta) {
    }

    public void onAttack(Entity target) {
    }
}
