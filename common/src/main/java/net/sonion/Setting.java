package net.sonion;

/** A switch, a slider, or a collapsible heading that groups the settings after it. */
public final class Setting {
    public enum Kind { TOGGLE, SLIDER, HEADER }

    public final Kind kind;
    public final String name;
    public final double min, max, step;
    public boolean open = true; // headings only
    private double value;

    private Setting(Kind kind, String name, double value, double min, double max, double step) {
        this.kind = kind;
        this.name = name;
        this.min = min;
        this.max = max;
        this.step = step;
        set(value);
    }

    public static Setting toggle(String name, boolean value) {
        return new Setting(Kind.TOGGLE, name, value ? 1 : 0, 0, 1, 1);
    }

    public static Setting slider(String name, double value, double min, double max, double step) {
        return new Setting(Kind.SLIDER, name, value, min, max, step);
    }

    public static Setting header(String name) { return new Setting(Kind.HEADER, name, 0, 0, 1, 1); }

    public double get() { return value; }
    public int getInt() { return (int) Math.round(value); }
    public boolean on() { return value > 0.5; }
    public void flip() { value = on() ? 0 : 1; }
    public double fraction() { return (value - min) / Math.max(1e-9, max - min); }

    public void set(double v) {
        if (Double.isNaN(v)) return;
        v = min + Math.round((v - min) / step) * step;
        value = Math.max(min, Math.min(max, v));
    }

    public String display() {
        return step >= 1 ? String.valueOf(getInt()) : String.format(java.util.Locale.ROOT, "%.1f", value);
    }
}
