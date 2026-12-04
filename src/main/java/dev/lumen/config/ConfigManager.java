package dev.lumen.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.lumen.Lumen;
import dev.lumen.gui.GuiLayout;
import dev.lumen.module.HudModule;
import dev.lumen.module.Module;
import dev.lumen.module.ModuleManager;
import dev.lumen.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("lumen-visuals.json");

    private ConfigManager() {
    }

    public static void save() {
        try {
            JsonObject root = new JsonObject();
            JsonObject modules = new JsonObject();
            for (Module m : ModuleManager.all()) {
                JsonObject o = new JsonObject();
                o.addProperty("enabled", m.isEnabled());
                o.addProperty("key", m.getKey());
                if (m instanceof HudModule hud) {
                    o.addProperty("x", hud.x);
                    o.addProperty("y", hud.y);
                }
                JsonObject settings = new JsonObject();
                for (Setting<?> s : m.getSettings()) settings.add(s.getName(), s.toJson());
                o.add("settings", settings);
                modules.add(m.getId(), o);
            }
            root.add("modules", modules);
            root.add("gui", GuiLayout.save());
            Files.createDirectories(FILE.getParent());
            try (Writer w = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
                GSON.toJson(root, w);
            }
        } catch (Exception e) {
            Lumen.LOG.error("Не удалось сохранить конфиг", e);
        }
    }

    public static void load() {
        if (!Files.exists(FILE)) {
            ModuleManager.applyDefaults();
            return;
        }
        try (Reader r = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            JsonObject modules = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
            for (Module m : ModuleManager.all()) {
                if (!modules.has(m.getId())) {
                    // модуль появился в новой версии — включаем, если он из «стандартного набора»
                    if (ModuleManager.isNewDefault(m)) m.setEnabled(true);
                    continue;
                }
                JsonObject o = modules.getAsJsonObject(m.getId());
                if (o.has("settings")) {
                    JsonObject settings = o.getAsJsonObject("settings");
                    for (Setting<?> s : m.getSettings()) {
                        JsonElement e = settings.get(s.getName());
                        if (e != null) s.fromJson(e);
                    }
                }
                if (o.has("key")) m.setKey(o.get("key").getAsInt());
                if (m instanceof HudModule hud) {
                    if (o.has("x")) hud.x = o.get("x").getAsFloat();
                    if (o.has("y")) hud.y = o.get("y").getAsFloat();
                }
                if (o.has("enabled")) m.setEnabled(o.get("enabled").getAsBoolean());
            }
            if (root.has("gui") && root.get("gui").isJsonObject()) GuiLayout.load(root.getAsJsonObject("gui"));
        } catch (Exception e) {
            Lumen.LOG.error("Не удалось прочитать конфиг, используются настройки по умолчанию", e);
            ModuleManager.applyDefaults();
        }
    }
}
