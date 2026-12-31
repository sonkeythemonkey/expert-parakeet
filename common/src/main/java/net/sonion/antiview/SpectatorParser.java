package net.sonion.antiview;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds "Spectators N" in sidebar text. No Minecraft imports, so it can be tested alone. */
public final class SpectatorParser {
    private static final Pattern COLOR = Pattern.compile("§.|\\p{Cf}");
    private static final Pattern COUNT = Pattern.compile("\\bspectators?\\b[^\\p{L}\\p{N}]{0,12}(\\d{1,4})");
    // Small-capital letters a-z, often used by server scoreboards.
    private static final String SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";

    private SpectatorParser() {}

    public static String normalize(String s) {
        s = Normalizer.normalize(COLOR.matcher(s).replaceAll(""), Normalizer.Form.NFKC);
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            int small = SMALL.indexOf(c);
            out.append(small >= 0 ? (char) ('a' + small) : c);
        }
        return out.toString().toLowerCase(Locale.ROOT);
    }

    /** -1 = no sidebar (unknown), 0 = sidebar without spectators, otherwise the count. */
    public static int count(List<String> lines) {
        if (lines.isEmpty()) return -1;
        int best = 0;
        for (String line : lines) {
            Matcher m = COUNT.matcher(normalize(line));
            while (m.find()) best = Math.max(best, Integer.parseInt(m.group(1)));
        }
        return best;
    }
}
