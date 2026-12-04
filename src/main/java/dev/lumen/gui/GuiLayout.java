package dev.lumen.gui;

import com.google.gson.JsonObject;
import dev.lumen.module.Category;

/** Состояние меню, которое сохраняется между открытиями и в конфиге. */
public final class GuiLayout {
    /** Смещение центра окна от центра экрана. */
    public static float offsetX, offsetY;
    public static Category selected = Category.VISUAL;

    private GuiLayout() {
    }

    public static JsonObject save() {
        JsonObject o = new JsonObject();
        o.addProperty("offsetX", offsetX);
        o.addProperty("offsetY", offsetY);
        o.addProperty("category", selected.name());
        return o;
    }

    public static void load(JsonObject o) {
        try {
            if (o.has("offsetX")) offsetX = o.get("offsetX").getAsFloat();
            if (o.has("offsetY")) offsetY = o.get("offsetY").getAsFloat();
            if (o.has("category")) selected = Category.valueOf(o.get("category").getAsString());
        } catch (Exception ignored) {
        }
    }
}
