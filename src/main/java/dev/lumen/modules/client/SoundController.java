package dev.lumen.modules.client;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.NumberSetting;
import net.minecraft.client.sound.SoundInstance;

/** Громкость отдельных частых звуков: взрывы, тотемы, надевание брони и т.д. */
public class SoundController extends Module {
    public static final SoundController INSTANCE = new SoundController();

    public final NumberSetting explosions = add(new NumberSetting("Взрывы", 50, 0, 100, 5, "%"));
    public final NumberSetting totems = add(new NumberSetting("Тотемы", 60, 0, 100, 5, "%"));
    public final NumberSetting armor = add(new NumberSetting("Надевание брони", 40, 0, 100, 5, "%"));
    public final NumberSetting hits = add(new NumberSetting("Удары и урон", 100, 0, 100, 5, "%"));
    public final NumberSetting pearls = add(new NumberSetting("Жемчуг и снаряды", 100, 0, 100, 5, "%"));
    public final NumberSetting eating = add(new NumberSetting("Еда и зелья", 70, 0, 100, 5, "%"));
    public final NumberSetting weather = add(new NumberSetting("Дождь и гром", 40, 0, 100, 5, "%"));

    private SoundController() {
        super("Sound Controller", "Тише частые звуки: взрывы, тотемы, броня, дождь", Category.CLIENT);
    }

    /** Множитель громкости для конкретного звука. */
    public float factor(SoundInstance sound) {
        if (!isEnabled() || sound == null || sound.getId() == null) return 1f;
        String id = sound.getId().getPath();
        NumberSetting s = null;
        if (id.contains("explode") || id.contains("explosion")) s = explosions;
        else if (id.contains("totem")) s = totems;
        else if (id.contains("armor.equip")) s = armor;
        else if (id.contains("attack") || id.contains(".hurt")) s = hits;
        else if (id.contains("ender_pearl") || id.contains("arrow") || id.contains("trident") || id.contains("snowball")) s = pearls;
        else if (id.contains("eat") || id.contains("drink") || id.contains("burp")) s = eating;
        else if (id.contains("weather") || id.contains("thunder")) s = weather;
        return s == null ? 1f : s.getFloat() / 100f;
    }
}
