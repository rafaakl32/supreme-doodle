package dev.lumen.modules.pvp;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.modules.client.Theme;
import dev.lumen.setting.BoolSetting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Пишет в чат, когда у игрока срабатывает тотем (статус сущности 35). */
public class TotemTracker extends Module {
    public static final TotemTracker INSTANCE = new TotemTracker();

    public final BoolSetting self = add(new BoolSetting("Свои тотемы", false));
    public final BoolSetting deaths = add(new BoolSetting("Сообщать о смерти", true));

    private final Map<UUID, Integer> pops = new HashMap<>();

    private TotemTracker() {
        super("Totem Tracker", "Сообщения в чат о сломанных тотемах противников", Category.PVP);
    }

    /** Вызывается из миксина обработчика пакетов. */
    public void onStatus(Entity entity, byte status) {
        if (!(entity instanceof PlayerEntity player)) return;
        if (status == 35) {
            if (player == mc.player && !self.on()) return;
            int n = pops.merge(player.getUuid(), 1, Integer::sum);
            send(Text.literal(player.getName().getString()).styled(s -> s.withColor(TextColor.fromRgb(0xFFFFFF)))
                    .append(Text.literal(" потерял " + n + " " + plural(n)).styled(s -> s.withColor(TextColor.fromRgb(0xB8B8C8)))));
        } else if (status == 3 && deaths.on()) {
            Integer n = pops.remove(player.getUuid());
            if (n != null && n > 0 && player != mc.player) {
                send(Text.literal(player.getName().getString()).styled(s -> s.withColor(TextColor.fromRgb(0xFFFFFF)))
                        .append(Text.literal(" умер, потеряв " + n + " " + plural(n)).styled(s -> s.withColor(TextColor.fromRgb(0xFF6B6B)))));
            }
        }
    }

    private void send(Text body) {
        MutableText prefix = Text.literal("[Lumen] ").styled(s -> s.withColor(TextColor.fromRgb(Theme.color() & 0xFFFFFF)));
        mc.inGameHud.getChatHud().addMessage(prefix.append(body));
    }

    private static String plural(int n) {
        int m10 = n % 10, m100 = n % 100;
        if (m10 == 1 && m100 != 11) return "тотем";
        if (m10 >= 2 && m10 <= 4 && (m100 < 12 || m100 > 14)) return "тотема";
        return "тотемов";
    }

    @Override
    public void onTick() {
        if (mc.world == null) pops.clear();
    }
}
