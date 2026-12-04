package dev.lumen.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Пиксельный рисунок size×size (для своего прицела). Хранится строкой из 0 и 1. */
public class GridSetting extends Setting<boolean[]> {
    public final int size;
    private int version;

    public GridSetting(String name, int size, boolean[] initial) {
        super(name, initial.clone());
        this.size = size;
    }

    public boolean get(int x, int y) {
        if (x < 0 || y < 0 || x >= size || y >= size) return false;
        return value[y * size + x];
    }

    public void set(int x, int y, boolean on) {
        if (x < 0 || y < 0 || x >= size || y >= size) return;
        if (value[y * size + x] != on) {
            value[y * size + x] = on;
            version++;
        }
    }

    public void clear() {
        value = new boolean[size * size];
        version++;
    }

    public void load(boolean[] pattern) {
        value = pattern.clone();
        version++;
    }

    /** Меняется при каждом изменении рисунка — чтобы знать, когда обновить текстуру. */
    public int version() {
        return version;
    }

    @Override
    public void set(boolean[] v) {
        if (v != null && v.length == size * size) {
            value = v.clone();
            version++;
        }
    }

    @Override
    public JsonElement toJson() {
        StringBuilder sb = new StringBuilder(value.length);
        for (boolean b : value) sb.append(b ? '1' : '0');
        return new JsonPrimitive(sb.toString());
    }

    @Override
    public void fromJson(JsonElement element) {
        if (!element.isJsonPrimitive()) return;
        String s = element.getAsString();
        if (s.length() != size * size) return;
        boolean[] v = new boolean[size * size];
        for (int i = 0; i < v.length; i++) v[i] = s.charAt(i) == '1';
        value = v;
        version++;
    }

    /** Классический крест 15×15 как в Minecraft. */
    public static boolean[] vanillaCross(int size) {
        boolean[] v = new boolean[size * size];
        int c = size / 2;
        for (int i = 0; i < size; i++) {
            v[c * size + i] = true;
            v[i * size + c] = true;
        }
        return v;
    }

    public static boolean[] dot(int size) {
        boolean[] v = new boolean[size * size];
        int c = size / 2;
        v[c * size + c] = true;
        v[c * size + c + 1] = true;
        v[(c + 1) * size + c] = true;
        v[(c + 1) * size + c + 1] = true;
        return v;
    }

    public static boolean[] gapCross(int size) {
        boolean[] v = new boolean[size * size];
        int c = size / 2;
        for (int i = 0; i < size; i++) {
            if (Math.abs(i - c) < 3) continue;
            v[c * size + i] = true;
            v[i * size + c] = true;
        }
        v[c * size + c] = true;
        return v;
    }

    public static boolean[] circle(int size) {
        boolean[] v = new boolean[size * size];
        double c = (size - 1) / 2.0, rad = size / 2.0 - 1.5;
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            double d = Math.sqrt((x - c) * (x - c) + (y - c) * (y - c));
            if (Math.abs(d - rad) < 0.6) v[y * size + x] = true;
        }
        v[(size / 2) * size + size / 2] = true;
        return v;
    }
}
