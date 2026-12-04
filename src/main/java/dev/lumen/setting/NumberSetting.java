package dev.lumen.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumberSetting extends Setting<Double> {
    private final double min;
    private final double max;
    private final double step;
    private final String suffix;

    public NumberSetting(String name, double value, double min, double max, double step) {
        this(name, value, min, max, step, "");
    }

    public NumberSetting(String name, double value, double min, double max, double step, String suffix) {
        super(name, value);
        this.min = min;
        this.max = max;
        this.step = step;
        this.suffix = suffix;
    }

    @Override
    public void set(Double v) {
        double clamped = Math.max(min, Math.min(max, v));
        if (step > 0) clamped = Math.round(clamped / step) * step;
        this.value = Math.max(min, Math.min(max, clamped));
    }

    public double getMin() {
        return min;
    }

    public double getMax() {
        return max;
    }

    public double getStep() {
        return step;
    }

    public float getFloat() {
        return value.floatValue();
    }

    public int getInt() {
        return (int) Math.round(value);
    }

    /** 0..1 положение ползунка */
    public double percent() {
        return (value - min) / (max - min);
    }

    public String display() {
        String s;
        if (step >= 1) s = String.valueOf((long) Math.round(value));
        else if (step >= 0.1) s = String.format(java.util.Locale.ROOT, "%.1f", value);
        else s = String.format(java.util.Locale.ROOT, "%.2f", value);
        return s + suffix;
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(value);
    }

    @Override
    public void fromJson(JsonElement element) {
        if (element.isJsonPrimitive()) set(element.getAsDouble());
    }
}
