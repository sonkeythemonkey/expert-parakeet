package net.sonion.antiview;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/** Turns the sidebar (including team-coloured sidebars) into plain text lines. */
public final class ScoreboardReader {
    private ScoreboardReader() {}

    public static List<String> read(Scoreboard board) {
        List<String> lines = new ArrayList<>();
        for (DisplaySlot slot : DisplaySlot.values()) {
            if (slot == DisplaySlot.LIST || slot == DisplaySlot.BELOW_NAME) continue;
            Objective objective = board.getDisplayObjective(slot);
            if (objective == null) continue;
            lines.add(objective.getDisplayName().getString());
            var entries = board.listPlayerScores(objective).stream() // same order as on screen
                    .sorted(Comparator.comparingInt(PlayerScoreEntry::value).reversed()
                            .thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER))
                    .toList();
            for (PlayerScoreEntry entry : entries) {
                if (entry.isHidden()) continue;
                String name;
                if (entry.display() != null) {
                    name = entry.display().getString();
                } else {
                    PlayerTeam team = board.getPlayersTeam(entry.owner());
                    name = team == null ? entry.owner()
                            : team.getPlayerPrefix().getString() + entry.owner() + team.getPlayerSuffix().getString();
                }
                String right = entry.formatValue(objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT)).getString();
                lines.add(name + " " + right);
            }
        }
        return lines;
    }
}
