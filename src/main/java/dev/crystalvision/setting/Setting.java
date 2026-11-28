package dev.crystalvision.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.crystalvision.config.ConfigManager;
import net.minecraft.item.Item;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Supplier;

/** Base class of every configurable option. Subclasses are nested for compactness. */
public abstract class Setting {
    public final String name;
    public Supplier<Boolean> visible = () -> true;
    /** Animation helpers used by the GUI. */
    public float anim, hover;

    protected Setting(String name) {
        this.name = name;
    }

    public String key() {
        return name.toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    public Setting showIf(Supplier<Boolean> v) {
        this.visible = v;
        return this;
    }

    public abstract JsonElement save();

    public abstract void load(JsonElement e);

    public abstract void reset();

    protected static void dirty() {
        ConfigManager.markDirty();
    }

    // ------------------------------------------------------------------ Bool
    public static final class Bool extends Setting {
        private final boolean def;
        private boolean value;

        public Bool(String name, boolean def) {
            super(name);
            this.def = def;
            this.value = def;
            this.anim = def ? 1f : 0f;
        }

        public boolean get() { return value; }

        public void set(boolean v) {
            if (v != value) { value = v; dirty(); }
        }

        public void toggle() { set(!value); }

        @Override public JsonElement save() { return new JsonPrimitive(value); }

        @Override public void load(JsonElement e) {
            try { value = e.getAsBoolean(); } catch (Exception ignored) { }
            anim = value ? 1f : 0f;
        }

        @Override public void reset() { value = def; anim = def ? 1f : 0f; }
    }

    // ------------------------------------------------------------------- Num
    public static final class Num extends Setting {
        public final double min, max, step;
        public final String unit;
        private final double def;
        private double value;

        public Num(String name, double def, double min, double max, double step, String unit) {
            super(name);
            this.def = def;
            this.min = min;
            this.max = max;
            this.step = step;
            this.unit = unit;
            this.value = def;
        }

        public double get() { return value; }
        public int getInt() { return (int) Math.round(value); }
        public float getF() { return (float) value; }

        public void set(double v) {
            v = Math.max(min, Math.min(max, v));
            v = Math.round((v - min) / step) * step + min;
            v = Math.round(v * 10000.0) / 10000.0;
            v = Math.max(min, Math.min(max, v));
            if (v != value) { value = v; dirty(); }
        }

        public float fraction() { return (float) ((value - min) / (max - min)); }

        public String display() {
            String t;
            if (step >= 1) t = Integer.toString((int) Math.round(value));
            else if (step >= 0.1) t = String.format(Locale.ROOT, "%.1f", value);
            else t = String.format(Locale.ROOT, "%.2f", value);
            return t + unit;
        }

        @Override public JsonElement save() { return new JsonPrimitive(value); }

        @Override public void load(JsonElement e) {
            try { value = Math.max(min, Math.min(max, e.getAsDouble())); } catch (Exception ignored) { }
        }

        @Override public void reset() { value = def; }
    }

    // ------------------------------------------------------------------- Col
    public static final class Col extends Setting {
        private final int def;
        public float h, s, b;

        public Col(String name, int rgb) {
            super(name);
            this.def = rgb;
            fromRgb(rgb);
        }

        public int rgb() { return hsb(h, s, b); }

        public void set(float h, float s, float b) {
            this.h = clamp(h); this.s = clamp(s); this.b = clamp(b);
            dirty();
        }

        private static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }

        public void fromRgb(int rgb) {
            float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, bl = (rgb & 255) / 255f;
            float max = Math.max(r, Math.max(g, bl)), min = Math.min(r, Math.min(g, bl));
            float d = max - min;
            float hue;
            if (d == 0) hue = 0;
            else if (max == r) hue = ((g - bl) / d) % 6f;
            else if (max == g) hue = (bl - r) / d + 2f;
            else hue = (r - g) / d + 4f;
            hue /= 6f;
            if (hue < 0) hue += 1f;
            this.h = hue;
            this.s = max == 0 ? 0 : d / max;
            this.b = max;
        }

        public static int hsb(float h, float s, float v) {
            float hh = (h - (float) Math.floor(h)) * 6f;
            int i = (int) hh;
            float f = hh - i;
            float p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
            float r, g, b;
            switch (i % 6) {
                case 0 -> { r = v; g = t; b = p; }
                case 1 -> { r = q; g = v; b = p; }
                case 2 -> { r = p; g = v; b = t; }
                case 3 -> { r = p; g = q; b = v; }
                case 4 -> { r = t; g = p; b = v; }
                default -> { r = v; g = p; b = q; }
            }
            return 0xFF000000 | ((int) (r * 255f + 0.5f) << 16) | ((int) (g * 255f + 0.5f) << 8) | (int) (b * 255f + 0.5f);
        }

        @Override public JsonElement save() {
            return new JsonPrimitive(String.format(Locale.ROOT, "#%06X", rgb() & 0xFFFFFF));
        }

        @Override public void load(JsonElement e) {
            try {
                String t = e.getAsString();
                if (t.startsWith("#")) t = t.substring(1);
                fromRgb(0xFF000000 | Integer.parseInt(t, 16));
            } catch (Exception ignored) { }
        }

        @Override public void reset() { fromRgb(def); }
    }

    // ------------------------------------------------------------------ Mode
    public static final class Mode extends Setting {
        public final String[] options;
        private int index;

        public Mode(String name, String... options) {
            super(name);
            this.options = options;
        }

        public String get() { return options[index]; }
        public boolean is(String o) { return options[index].equals(o); }

        public void next() { index = (index + 1) % options.length; dirty(); }
        public void prev() { index = (index + options.length - 1) % options.length; dirty(); }

        @Override public JsonElement save() { return new JsonPrimitive(get()); }

        @Override public void load(JsonElement e) {
            try {
                String t = e.getAsString();
                for (int i = 0; i < options.length; i++) if (options[i].equals(t)) index = i;
            } catch (Exception ignored) { }
        }

        @Override public void reset() { index = 0; }
    }

    // ----------------------------------------------------------------- Multi
    /** An editable ordered list: the player can add and remove entries from the GUI. */
    public static final class Multi extends Setting {
        public final List<String> all;
        private final List<String> defaults;
        private final List<String> selected = new ArrayList<>();
        private final Function<String, Item> icon;
        private final Function<String, String> label;

        public Multi(String name, List<String> all, List<String> defaults,
                     Function<String, Item> icon, Function<String, String> label) {
            super(name);
            this.all = all;
            this.defaults = defaults;
            this.icon = icon;
            this.label = label;
            this.selected.addAll(defaults);
        }

        public List<String> selected() { return selected; }
        public boolean has(String k) { return selected.contains(k); }

        public void add(String k) {
            if (all.contains(k) && !selected.contains(k)) { selected.add(k); dirty(); }
        }

        public void remove(String k) {
            if (selected.remove(k)) dirty();
        }

        public Item iconOf(String k) { return icon == null ? null : icon.apply(k); }
        public String labelOf(String k) { return label.apply(k); }

        @Override public JsonElement save() {
            JsonArray arr = new JsonArray();
            for (String s : selected) arr.add(s);
            return arr;
        }

        @Override public void load(JsonElement e) {
            if (!e.isJsonArray()) return;
            selected.clear();
            for (JsonElement el : e.getAsJsonArray()) {
                try {
                    String k = el.getAsString();
                    if (all.contains(k) && !selected.contains(k)) selected.add(k);
                } catch (Exception ignored) { }
            }
        }

        @Override public void reset() {
            selected.clear();
            selected.addAll(defaults);
        }
    }

    // ---------------------------------------------------------------- Action
    public static final class Action extends Setting {
        public final Runnable run;
        public final boolean confirm;

        public Action(String name, boolean confirm, Runnable run) {
            super(name);
            this.confirm = confirm;
            this.run = run;
        }

        @Override public JsonElement save() { return null; }
        @Override public void load(JsonElement e) { }
        @Override public void reset() { }
    }
}
