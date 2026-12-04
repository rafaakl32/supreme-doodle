package dev.lumen.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Отдельная клавиша действия внутри модуля (например, свап элитры). -1 — не назначена. */
public class KeySetting extends Setting<Integer> {
    public KeySetting(String name, int key) {
        super(name, key);
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(value);
    }

    @Override
    public void fromJson(JsonElement element) {
        if (element.isJsonPrimitive()) value = element.getAsInt();
    }
}
