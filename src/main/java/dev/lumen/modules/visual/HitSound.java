package dev.lumen.modules.visual;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.ModeSetting;
import dev.lumen.setting.NumberSetting;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/** Свой звук при попадании по сущности (слышен только вам). */
public class HitSound extends Module {
    public static final HitSound INSTANCE = new HitSound();

    public final ModeSetting sound = add(new ModeSetting("Звук", "Опыт", "Опыт", "Стрела", "Аметист", "Крит", "Колокол", "Нотный блок", "Стекло"));
    public final NumberSetting volume = add(new NumberSetting("Громкость", 80, 0, 100, 1, "%"));
    public final NumberSetting pitch = add(new NumberSetting("Тон", 1.0, 0.5, 2.0, 0.05));

    private HitSound() {
        super("Hit Sound", "Проигрывает выбранный звук при ударе", Category.VISUAL);
    }

    private SoundEvent selected() {
        return switch (sound.get()) {
            case "Стрела" -> SoundEvents.ENTITY_ARROW_HIT_PLAYER;
            case "Аметист" -> SoundEvents.BLOCK_AMETHYST_BLOCK_HIT;
            case "Крит" -> SoundEvents.ENTITY_PLAYER_ATTACK_CRIT;
            case "Колокол" -> SoundEvents.BLOCK_BELL_USE;
            case "Нотный блок" -> SoundEvents.BLOCK_NOTE_BLOCK_PLING.value();
            case "Стекло" -> SoundEvents.BLOCK_GLASS_BREAK;
            default -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
        };
    }

    @Override
    public void onAttack(Entity target) {
        if (!(target instanceof LivingEntity)) return;
        play();
    }

    public void play() {
        mc.getSoundManager().play(PositionedSoundInstance.master(selected(), pitch.getFloat(), volume.getFloat() / 100f));
    }
}
