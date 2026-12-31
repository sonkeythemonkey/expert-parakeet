package net.sonion.ui;

import static net.sonion.ui.Theme.*;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.sonion.Category;
import net.sonion.Module;
import net.sonion.Setting;
import net.sonion.SonionClient;
import net.sonion.modules.AntiView;
import net.sonion.modules.ModuleDistribution;

/**
 * The Right Shift menu: categories, module list, settings page. Each frame records the clickable
 * areas as it draws them, so what you see and what you can click never drift apart.
 */
public final class ClickGui {
    private interface Action { void run(int mouseX, int button); }
    private record Hit(int x1, int y1, int x2, int y2, Action action) {}
    private enum Focus { NONE, SEARCH, NAME, BIND }

    private final List<Hit> hits = new ArrayList<>();
    private final Map<Object, Double> animations = new HashMap<>();
    private Canvas c;
    private Module selected = SonionClient.MODULES.get(0);
    private Category category; // null shows every module
    private Focus focus = Focus.SEARCH;
    private String query = "", draft = "", renaming;
    private Setting dragging;
    private int dragFrom, dragTo, mx, my;
    private double open, ease, scroll, maxScroll;
    private long last = System.nanoTime();

    public void render(Canvas canvas, int screenW, int screenH, int mouseX, int mouseY) {
        c = canvas;
        mx = mouseX;
        my = mouseY;
        hits.clear();
        long now = System.nanoTime();
        ease = 1 - Math.exp(-Math.min(0.1, (now - last) / 1e9) * 16); // frame-rate independent
        last = now;
        open += (1 - open) * ease;

        int w = Math.min(440, screenW - 10), h = Math.min(260, screenH - 10);
        int x = (screenW - w) / 2, y = (screenH - h) / 2 + (int) Math.round((1 - open) * 10);
        c.fill(0, 0, screenW, screenH, Canvas.mix(0x00000000, 0xA0000000, open));
        c.panel(x, y, x + w, y + h, BG, BORDER);
        header(x, y, w);
        sidebar(x, y + 29, y + h);
        moduleList(x + 76, y + 29, y + h);
        settingsPage(x + 222, y + 29, x + w, y + h);
    }

    private void header(int x, int y, int w) {
        c.round(x + 10, y + 8, x + 22, y + 20, ACCENT); // the onion rings
        c.round(x + 12, y + 10, x + 20, y + 18, BG);
        c.round(x + 14, y + 12, x + 18, y + 16, ACCENT);
        c.text("SONION CLIENT", x + 28, y + 10, TEXT);
        int left = x + w - 140, right = x + w - 8;
        c.panel(left, y + 6, right, y + 22, CHARCOAL, focus == Focus.SEARCH ? ACCENT_DARK : BORDER);
        String shown = query.isEmpty() ? "Search modules" : query;
        c.text(c.fit(shown, right - left - 18), left + 6, y + 10, query.isEmpty() ? MUTED : TEXT);
        if (focus == Focus.SEARCH && !query.isEmpty() && blink()) {
            c.text("_", left + 6 + c.width(c.fit(query, right - left - 18)), y + 10, ACCENT);
        }
        hit(left, y + 6, right, y + 22, (m, b) -> focus = Focus.SEARCH);
        c.fill(x + 1, y + 28, x + w - 1, y + 29, BORDER);
    }

    private void sidebar(int x, int top, int bottom) {
        c.fill(x + 1, top, x + 76, bottom - 2, SIDE);
        int index = category == null ? 0 : category.ordinal() + 1;
        int barY = (int) Math.round(animate("category", top + 6 + index * 20));
        c.round(x + 6, barY, x + 70, barY + 17, SELECTED);
        c.fill(x + 6, barY + 4, x + 8, barY + 13, ACCENT);
        for (int i = 0; i <= Category.values().length; i++) {
            Category value = i == 0 ? null : Category.values()[i - 1];
            int y = top + 6 + i * 20;
            boolean active = category == value;
            c.text(value == null ? "All" : value.title, x + 14, y + 5,
                    active || inside(x + 6, y, x + 70, y + 17) ? TEXT : MUTED);
            hit(x + 6, y, x + 70, y + 17, (m, b) -> {
                category = value;
                query = "";
            });
        }
    }

    private void moduleList(int x, int top, int bottom) {
        c.fill(x + 145, top, x + 146, bottom - 1, BORDER);
        String needle = query.toLowerCase(Locale.ROOT);
        List<Module> shown = SonionClient.MODULES.stream()
                .filter(m -> needle.isEmpty()
                        ? category == null || m.category == category
                        : (m.name + " " + m.description).toLowerCase(Locale.ROOT).contains(needle))
                .toList();
        if (shown.isEmpty()) c.text("Nothing found", x + 10, top + 10, MUTED);
        int rowH = Math.min(26, (bottom - top - 8) / Math.max(1, SonionClient.MODULES.size()));
        for (int i = 0; i < shown.size(); i++) {
            Module m = shown.get(i);
            int y = top + 5 + i * rowH;
            boolean hover = inside(x + 4, y, x + 142, y + rowH - 2);
            int fill = m == selected ? SELECTED : hover ? HOVER : CHARCOAL;
            c.round(x + 4, y, x + 142, y + rowH - 2, fill);
            int textY = y + (rowH - 10) / 2;
            c.text(c.fit(m.name, 104), x + 11, textY, m.enabled ? TEXT : MUTED);
            hit(x + 4, y, x + 142, y + rowH - 2, (px, button) -> {
                select(m);
                if (button == 1) SonionClient.toggle(m);
            });
            toggleSwitch(m, x + 118, textY - 1, m.enabled);
            hit(x + 116, y, x + 142, y + rowH - 2, (px, button) -> {
                select(m);
                SonionClient.toggle(m);
            });
        }
    }

    private void select(Module m) {
        if (selected != m) scroll = 0;
        selected = m;
    }

    private void settingsPage(int x, int top, int right, int bottom) {
        int left = x + 10, end = right - 12;
        c.text(c.fit(selected.name, end - left - 28), left, top + 8, TEXT);
        toggleSwitch(selected, end - 20, top + 7, selected.enabled);
        hit(end - 22, top + 4, end + 2, top + 20, (m, b) -> SonionClient.toggle(selected));
        c.text(c.fit(selected.description, end - left), left, top + 20, MUTED);
        c.fill(left, top + 33, end, top + 34, BORDER);

        int viewTop = top + 38, viewBottom = bottom - 24;
        int y = viewTop - (int) scroll;
        for (String line : selected.info()) {
            if (line.isEmpty()) continue;
            if (y >= viewTop && y + 11 <= viewBottom) c.text(c.fit(line, end - left), left, y + 1, ACCENT);
            y += 11;
        }
        if (selected instanceof ModuleDistribution distribution) y = cardList(distribution, left, y + 2, end, viewTop, viewBottom);

        if (selected instanceof AntiView antiView) y = filterList(antiView, left, y + 2, end, viewTop, viewBottom);

        boolean visible = true;
        for (Setting s : selected.settings) {
            if (s.kind == Setting.Kind.HEADER) visible = true;
            else if (!visible) continue;
            int height = s.kind == Setting.Kind.SLIDER ? 22 : 16;
            if (y >= viewTop && y + height <= viewBottom) row(s, left, y, end);
            y += height;
            if (s.kind == Setting.Kind.HEADER) visible = s.open;
        }
        maxScroll = Math.max(0, y + (int) scroll - viewBottom);
        scroll = Math.min(scroll, maxScroll);
        if (maxScroll > 0) {
            int view = viewBottom - viewTop;
            int thumb = Math.max(12, (int) (view * view / (view + maxScroll)));
            int thumbY = viewTop + (int) ((view - thumb) * scroll / maxScroll);
            c.fill(right - 6, thumbY, right - 4, thumbY + thumb, TRACK);
        }

        String bind = focus == Focus.BIND ? "Press a key (Del clears)" : "Keybind: " + keyName(selected.key);
        button(left, bottom - 20, end, c.fit(bind, end - left - 8), focus == Focus.BIND);
        hit(left, bottom - 20, end, bottom - 6, (m, b) -> focus = Focus.BIND);
    }

    private void row(Setting s, int left, int y, int end) {
        switch (s.kind) {
            case HEADER -> {
                c.text(s.name.toUpperCase(Locale.ROOT), left, y + 5, ACCENT_DARK);
                c.text(s.open ? "-" : "+", end - 6, y + 5, MUTED);
                hit(left, y, end, y + 16, (m, b) -> s.open = !s.open);
            }
            case TOGGLE -> {
                c.text(c.fit(s.name, end - left - 26), left, y + 4, TEXT);
                toggleSwitch(s, end - 20, y + 3, s.on());
                hit(left, y, end, y + 16, (m, b) -> s.flip());
            }
            case SLIDER -> {
                String value = s.display();
                c.text(c.fit(s.name, end - left - c.width(value) - 8), left, y + 3, TEXT);
                c.text(value, end - c.width(value), y + 3, MUTED);
                int filled = left + (int) Math.round((end - left) * s.fraction());
                c.fill(left, y + 15, end, y + 17, TRACK);
                c.fill(left, y + 15, filled, y + 17, ACCENT);
                c.round(filled - 3, y + 13, filled + 3, y + 19, TEXT);
                hit(left - 3, y + 11, end + 3, y + 21, (px, b) -> {
                    dragging = s;
                    dragFrom = left;
                    dragTo = end;
                    drag(px);
                });
            }
        }
    }

    /** The module card picker: built-in presets, your own names, rename and remove. */
    private int cardList(ModuleDistribution d, int left, int y, int end, int viewTop, int viewBottom) {
        List<String> names = new ArrayList<>(ModuleDistribution.PRESETS);
        names.addAll(d.custom);
        names.add(null); // the "add" row
        for (String name : names) {
            if (y >= viewTop && y + 14 <= viewBottom) {
                boolean editing = focus == Focus.NAME && java.util.Objects.equals(renaming, name);
                boolean own = name != null && d.custom.contains(name);
                if (editing) {
                    c.panel(left, y, end, y + 13, CHARCOAL, ACCENT_DARK);
                    c.text(c.fit(draft + (blink() ? "_" : ""), end - left - 10), left + 5, y + 3, TEXT);
                } else if (name == null) {
                    c.text("+ Add module", left, y + 3, inside(left, y, end, y + 14) ? TEXT : MUTED);
                    hit(left, y, end, y + 14, (m, b) -> edit(null));
                } else {
                    boolean active = name.equals(d.selected);
                    if (active) c.round(left - 3, y, end + 3, y + 13, SELECTED);
                    c.round(left, y + 4, left + 5, y + 9, active ? ACCENT : TRACK);
                    c.text(c.fit(name, end - left - (own ? 50 : 12)), left + 10, y + 3, active ? TEXT : MUTED);
                    hit(left, y, end, y + 14, (m, b) -> d.selected = name);
                    if (own) {
                        c.text("edit", end - 36, y + 3, MUTED);
                        c.text("x", end - 6, y + 3, MUTED);
                        hit(end - 38, y, end - 12, y + 14, (m, b) -> edit(name));
                        hit(end - 10, y, end + 2, y + 14, (m, b) -> d.remove(name));
                    }
                }
            }
            y += 14;
        }
        return y + 4;
    }

    /** Players AntiView ignores. */
    private int filterList(AntiView antiView, int left, int y, int end, int viewTop, int viewBottom) {
        if (y >= viewTop && y + 14 <= viewBottom) c.text("FILTERED PLAYERS", left, y + 3, ACCENT_DARK);
        y += 14;
        for (String name : List.copyOf(antiView.filter.names)) {
            if (y >= viewTop && y + 14 <= viewBottom) {
                c.text(c.fit(name, end - left - 14), left, y + 3, TEXT);
                c.text("x", end - 6, y + 3, MUTED);
                hit(end - 10, y, end + 2, y + 14, (m, b) -> antiView.filter.remove(name));
            }
            y += 14;
        }
        if (y >= viewTop && y + 14 <= viewBottom) {
            if (focus == Focus.NAME) {
                c.panel(left, y, end, y + 13, CHARCOAL, ACCENT_DARK);
                c.text(c.fit(draft + (blink() ? "_" : ""), end - left - 10), left + 5, y + 3, TEXT);
            } else {
                c.text("+ Add player", left, y + 3, inside(left, y, end, y + 14) ? TEXT : MUTED);
                hit(left, y, end, y + 14, (m, b) -> edit(null));
            }
        }
        return y + 18;
    }

    private void edit(String name) {
        renaming = name;
        draft = name == null ? "" : name;
        focus = Focus.NAME;
    }

    private void toggleSwitch(Object key, int x, int y, boolean on) {
        double t = animate(key, on ? 1 : 0);
        c.round(x, y, x + 20, y + 10, Canvas.mix(TRACK, ACCENT, t));
        int knob = x + 1 + (int) Math.round(10 * t);
        c.round(knob, y + 1, knob + 8, y + 9, TEXT);
    }

    private void button(int x1, int y, int x2, String label, boolean active) {
        boolean lit = active || inside(x1, y, x2, y + 14);
        c.panel(x1, y, x2, y + 14, lit ? HOVER : CHARCOAL, active ? ACCENT_DARK : BORDER);
        c.text(label, x1 + (x2 - x1 - c.width(label)) / 2, y + 3, TEXT);
    }

    private double animate(Object key, double target) {
        double value = animations.getOrDefault(key, target);
        value += (target - value) * ease;
        animations.put(key, value);
        return value;
    }

    private void hit(int x1, int y1, int x2, int y2, Action action) { hits.add(new Hit(x1, y1, x2, y2, action)); }
    private boolean inside(int x1, int y1, int x2, int y2) { return mx >= x1 && mx < x2 && my >= y1 && my < y2; }
    private static boolean blink() { return System.currentTimeMillis() / 500 % 2 == 0; }

    private static String keyName(int key) {
        return key < 0 ? "None" : InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
    }

    public void click(int x, int y, int button) {
        if (button != 0 && button != 1) return;
        focus = Focus.NONE;
        for (int i = hits.size() - 1; i >= 0; i--) { // last drawn is on top
            Hit h = hits.get(i);
            if (x >= h.x1 && x < h.x2 && y >= h.y1 && y < h.y2) {
                h.action.run(x, button);
                return;
            }
        }
    }

    public void drag(int x) {
        if (dragging == null) return;
        dragging.set(dragging.min + (dragging.max - dragging.min) * (x - dragFrom) / Math.max(1, dragTo - dragFrom));
    }

    public void release() { dragging = null; }

    public void scroll(double amount) { scroll = Math.max(0, Math.min(maxScroll, scroll - amount * 16)); }

    public void type(String typed) {
        if (focus == Focus.SEARCH && query.length() < 24) query += typed;
        else if (focus == Focus.NAME && draft.length() < 32) draft += typed;
    }

    /** True if the key was used by the menu itself. */
    public boolean key(int key) {
        boolean backspace = key == InputConstants.KEY_BACKSPACE, escape = key == InputConstants.KEY_ESCAPE;
        switch (focus) {
            case BIND -> {
                if (backspace || key == InputConstants.KEY_DELETE) selected.key = -1;
                else if (!escape && key != InputConstants.KEY_RSHIFT) selected.key = key;
                focus = Focus.NONE;
                return true;
            }
            case NAME -> {
                if (backspace && !draft.isEmpty()) draft = draft.substring(0, draft.length() - 1);
                boolean enter = key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER;
                if (enter && selected instanceof ModuleDistribution d) d.put(renaming, draft);
                if (enter && selected instanceof AntiView a) a.filter.add(draft);
                if (enter || escape) focus = Focus.NONE;
                return true;
            }
            case SEARCH -> {
                if (backspace && !query.isEmpty()) query = query.substring(0, query.length() - 1);
                else if (escape && !query.isEmpty()) query = "";
                else return false;
                return true;
            }
            default -> {
                return false;
            }
        }
    }
}
