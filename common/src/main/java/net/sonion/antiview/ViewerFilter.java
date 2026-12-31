package net.sonion.antiview;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Players whose viewing is ignored, and how many of the current viewers can be identified as them. */
public final class ViewerFilter {
    public final List<String> names = new ArrayList<>();
    private final Set<String> noticed = new LinkedHashSet<>(); // filtered names from server messages
    private int lastCount, emptyTicks;

    public boolean add(String name) {
        name = name.trim();
        if (!name.matches("\\w{1,16}") || names.stream().anyMatch(name::equalsIgnoreCase)) return false;
        names.add(name);
        return true;
    }

    public void remove(String name) {
        names.removeIf(name::equalsIgnoreCase);
        noticed.remove(name.toLowerCase(Locale.ROOT));
    }

    public boolean contains(String name) { return names.stream().anyMatch(name::equalsIgnoreCase); }

    private static boolean mentions(String normalized, String name) {
        return Pattern.compile("(?<![a-z0-9_])" + Pattern.quote(name.toLowerCase(Locale.ROOT)) + "(?![a-z0-9_])")
                .matcher(normalized).find();
    }

    /** Remembers a "started viewing" message. True if it is about a filtered player. */
    public boolean notice(String message) {
        String text = SpectatorParser.normalize(message);
        boolean found = false;
        for (String name : names) {
            if (mentions(text, name)) {
                noticed.add(name.toLowerCase(Locale.ROOT));
                found = true;
            }
        }
        return found;
    }

    public void left(String message) {
        String text = SpectatorParser.normalize(message);
        noticed.removeIf(name -> mentions(text, name));
    }

    /** Filtered names on the sidebar's Spectators line or below it, up to the next blank line. */
    private Set<String> listed(List<String> lines) {
        Set<String> found = new HashSet<>();
        boolean inBlock = false;
        for (String line : lines) {
            String text = SpectatorParser.normalize(line);
            if (text.contains("spectator")) inBlock = true;
            else if (text.chars().noneMatch(Character::isLetterOrDigit)) inBlock = false;
            if (!inBlock) continue;
            for (String name : names) {
                if (mentions(text, name)) found.add(name.toLowerCase(Locale.ROOT));
            }
        }
        return found;
    }

    /**
     * @param viewers the sidebar count, or -1 when unknown
     * @param others  filtered players identified some other way
     * @return how many of the viewers are filtered players
     */
    public int count(int viewers, List<String> lines, Collection<String> others) {
        if (viewers < 0) return 0;
        if (viewers < lastCount) { // someone left: forget the oldest names that no longer fit
            Iterator<String> oldest = noticed.iterator();
            while (noticed.size() > viewers && oldest.hasNext()) {
                oldest.next();
                oldest.remove();
            }
        }
        lastCount = viewers;
        emptyTicks = viewers == 0 ? emptyTicks + 1 : 0;
        if (emptyTicks > 40) noticed.clear();
        Set<String> found = listed(lines);
        found.addAll(noticed);
        for (String other : others) {
            if (contains(other)) found.add(other.toLowerCase(Locale.ROOT));
        }
        return Math.min(viewers, found.size());
    }
}
