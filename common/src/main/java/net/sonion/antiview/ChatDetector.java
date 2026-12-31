package net.sonion.antiview;

import java.util.regex.Pattern;

/** Matches server notices like "Steve is now spectating you". Player chat starts differently and is ignored. */
public final class ChatDetector {
    public static final String DEFAULT =
            "^[^\\w<\\[]*(\\w{3,16} (is now |has started |started |is )(spectating|viewing|watching) you\\b"
            + "|you are (now )?being (spectated|viewed|watched)\\b)";

    private ChatDetector() {}

    public static boolean matches(Pattern pattern, String message) {
        return pattern.matcher(SpectatorParser.normalize(message)).find();
    }
}
