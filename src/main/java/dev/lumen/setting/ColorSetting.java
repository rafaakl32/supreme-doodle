package dev.lumen.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.lumen.util.ColorUtil;

/** Цвет в формате ARGB. Хранит HSV отдельно, чтобы оттенок не терялся на чёрном/белом. */
public class ColorSetting extends Setting<Integer> {
    private float hue;
    private float saturation;
    private float brightness;

    public ColorSetting(String name, int argb) {
        super(name, argb);
        syncHsv();
    }

    @Override
    public void set(Integer argb) {
        super.set(argb);
        syncHsv();
    }

    private void syncHsv() {
        float[] hsv = ColorUtil.toHsv(value);
        hue = hsv[0];
        saturation = hsv[1];
        brightness = hsv[2];
    }

    public int alpha() {
        return (value >>> 24) & 0xFF;
    }

    public float getHue() {
        return hue;
    }

    public float getSaturation() {
        return saturation;
    }

    public float getBrightness() {
        return brightness;
    }

    public void setHsv(float h, float s, float v) {
        hue = h;
        saturation = s;
        brightness = v;
        value = ColorUtil.fromHsv(h, s, v, alpha());
    }

    public void setAlpha(int a) {
        value = (value & 0x00FFFFFF) | ((a & 0xFF) << 24);
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(String.format("#%08X", value));
    }

    @Override
    public void fromJson(JsonElement element) {
        if (!element.isJsonPrimitive()) return;
        try {
            String s = element.getAsString().replace("#", "");
            set((int) Long.parseLong(s, 16));
        } catch (NumberFormatException ignored) {
        }
    }
}
