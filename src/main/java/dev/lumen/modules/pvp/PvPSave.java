package dev.lumen.modules.pvp;

import dev.lumen.module.Category;
import dev.lumen.module.Module;
import dev.lumen.setting.NumberSetting;
import dev.lumen.util.Targets;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;

import java.util.List;

/** Спрашивает подтверждение, если вы пытаетесь выйти с сервера во время боя. */
public class PvPSave extends Module {
    public static final PvPSave INSTANCE = new PvPSave();

    public final NumberSetting combatTime = add(new NumberSetting("Время боя", 15, 5, 60, 1, " с"));

    private PvPSave() {
        super("PvP Save", "Подтверждение выхода с сервера во время боя", Category.PVP);
    }

    public boolean inCombat() {
        return Targets.inCombat((long) (combatTime.get() * 1000));
    }

    /** Регистрируется один раз из Lumen: подменяет кнопку «Отключиться» в меню паузы. */
    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof GameMenuScreen menu)) return;
            List<ClickableWidget> buttons = Screens.getButtons(screen);
            for (int i = 0; i < buttons.size(); i++) {
                if (!(buttons.get(i) instanceof ButtonWidget original)) continue;
                if (!(original.getMessage().getContent() instanceof TranslatableTextContent t)) continue;
                if (!t.getKey().equals("menu.disconnect") && !t.getKey().equals("menu.returnToMenu")) continue;

                ButtonWidget replacement = ButtonWidget.builder(original.getMessage(), b -> {
                    if (!INSTANCE.isEnabled() || !INSTANCE.inCombat()) {
                        original.onPress();
                        return;
                    }
                    client.setScreen(new ConfirmScreen(confirmed -> {
                        if (confirmed) {
                            client.setScreen(menu);
                            original.onPress();
                        } else {
                            client.setScreen(menu);
                        }
                    }, Text.literal("§cВы в бою!"), Text.literal("Выход сейчас может стоить вам вещей. Всё равно выйти?"),
                            Text.literal("Выйти"), Text.literal("Остаться")));
                }).dimensions(original.getX(), original.getY(), original.getWidth(), original.getHeight()).build();
                buttons.set(i, replacement);
            }
        });
    }
}
