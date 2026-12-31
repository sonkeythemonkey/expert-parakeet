package net.sonion.modules;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.GameType;
import net.sonion.Category;
import net.sonion.Module;
import net.sonion.PacketProbe;
import net.sonion.Setting;
import net.sonion.SonionClient;
import net.sonion.antiview.ChatDetector;
import net.sonion.antiview.ScoreboardReader;
import net.sonion.antiview.Sequencer;
import net.sonion.antiview.SpectatorParser;
import net.sonion.antiview.ViewerFilter;
import net.sonion.compat.Compat;
import net.sonion.event.Events;

/** On a spectator notification: /roll, wait for the new world to load, /is. */
public final class AntiView extends Module {
    private static final String SCOREBOARD = "Scoreboard (confirmed)", CHAT = "Server message (confirmed)",
            TAB = "Tab list (estimate)";

    private final Setting detection = add(Setting.header("Detection"));
    private final Setting scoreboard = add(Setting.toggle("Scoreboard", true));
    private final Setting chat = add(Setting.toggle("Server messages", true));
    private final Setting tabList = add(Setting.toggle("Tab list (estimate)", false));
    private final Setting actOnEstimate = add(Setting.toggle("Act on estimates", false));
    private final Setting spectatorMatch = add(Setting.toggle("Filter by spectator mode", false)); // estimate
    private final Setting behaviour = add(Setting.header("Behaviour"));
    private final Setting mergeOnly = add(Setting.toggle("MergeMC only", true));
    private final Setting cooldown = add(Setting.slider("Cooldown (seconds)", 0, 0, 120, 5));
    private final Setting delay = add(Setting.slider("Delay after load (ticks)", 10, 1, 60, 1));
    private final Setting debug = add(Setting.toggle("Debug log", false));
    private final Setting capture = add(Setting.toggle("Capture viewer packets", false));

    public final ViewerFilter filter = new ViewerFilter();
    private static final Pattern STOPPED = Pattern.compile("(stopped|no longer) (spectating|viewing|watching)");
    private int lastRaw = -1, grace, ignored;

    private final Sequencer sequencer = new Sequencer(10, 10, 400, 200, 1);
    private Pattern chatPattern = Pattern.compile(ChatDetector.DEFAULT);
    private String chatRegex = ChatDetector.DEFAULT;
    private boolean messagePending;
    private List<String> lastLines;
    private String lastDetection;
    private long lastDetectionAt;
    private int sidebarCount = -1, tabCount;
    private boolean waitingForServer;

    public AntiView() {
        super("AntiView", "/roll then /is when viewed", Category.MISC);
        enabled = true;
        on(Events.Tick.class, e -> tick(e.mc()));
        on(Events.ServerMessage.class, e -> {
            if (STOPPED.matcher(SpectatorParser.normalize(e.text())).find()) {
                filter.left(e.text());
            } else if (ChatDetector.matches(chatPattern, e.text())) {
                if (!filter.notice(e.text()) && chat.on()) messagePending = true;
            }
        });
    }

    @Override protected void onEnable(Minecraft mc) { reset(); }
    @Override protected void onDisable(Minecraft mc) {
        PacketProbe.active = false;
        reset();
    }

    private void reset() {
        sequencer.reset();
        messagePending = false;
    }

    private void tick(Minecraft mc) {
        waitingForServer = mergeOnly.on() && !onMergeMc(mc);
        if (waitingForServer) {
            PacketProbe.active = false;
            reset();
            return;
        }
        sequencer.settleTicks = delay.getInt();
        sequencer.cooldownTicks = cooldown.getInt() * 20;
        LocalPlayer player = mc.player;
        if (player != null && player.isDeadOrDying()) { // a respawn is not a /roll world change
            sequencer.abort();
            return;
        }
        // loading screens cannot be closed with Escape, so the world only counts once they are gone
        boolean loaded = player != null && mc.level != null
                && (Compat.screen(mc) == null || Compat.screen(mc).shouldCloseOnEsc());
        sidebarCount = -1;
        tabCount = 0;
        List<String> lines = List.of();
        if (loaded && scoreboard.on()) {
            lines = ScoreboardReader.read(mc.level.getScoreboard());
            sidebarCount = SpectatorParser.count(lines);
            if (debug.on() && !lines.equals(lastLines)) SonionClient.LOG.info("Sidebar: {}", lines);
            lastLines = lines;
        }
        List<String> spectators = loaded && (tabList.on() || spectatorMatch.on()) ? spectatorsInTab(mc) : List.of();
        if (tabList.on()) tabCount = (int) spectators.stream().filter(name -> !filter.contains(name)).count();
        probe(mc, loaded);

        ignored = filter.count(sidebarCount, lines, spectatorMatch.on() ? spectators : List.of());
        int count = sidebarCount < 0 ? -1 : sidebarCount - ignored;
        // give the server a moment to say who it is before deciding the new viewer is a stranger
        if (!filter.names.isEmpty() && sidebarCount > lastRaw) grace = 5;
        lastRaw = sidebarCount;
        String method = SCOREBOARD;
        if (actOnEstimate.on() && tabCount > Math.max(0, count)) {
            count = tabCount;
            method = TAB;
        }
        if (grace > 0) {
            grace--;
            count = -1;
        }
        Object world = loaded ? player : null;
        Sequencer.Action action = sequencer.tick(count, world);
        if (messagePending && action == Sequencer.Action.NONE) {
            action = sequencer.pulse(world);
            method = CHAT;
        }
        messagePending = false;
        if (player == null) return;
        switch (action) {
            case SEND_ROLL -> {
                lastDetection = method;
                lastDetectionAt = System.currentTimeMillis();
                SonionClient.LOG.info("AntiView triggered by {}", method);
                player.connection.sendCommand("roll");
            }
            case SEND_RETURN -> player.connection.sendCommand("is");
            case ROLL_FAILED -> SonionClient.say("No world change after /roll, so /is was not sent.");
            case RETURN_FAILED -> SonionClient.say("/is did not change worlds. Run it yourself.");
            default -> { }
        }
    }

    private static List<String> spectatorsInTab(Minecraft mc) {
        List<String> names = new ArrayList<>();
        if (mc.getConnection() == null) return names;
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            if (info.getGameMode() == GameType.SPECTATOR && !info.getProfile().id().equals(mc.player.getUUID())) {
                names.add(info.getProfile().name());
            }
        }
        return names;
    }

    private void probe(Minecraft mc, boolean loaded) {
        PacketProbe.active = capture.on() && mc.getConnection() != null;
        if (!PacketProbe.active || !loaded) return;
        Set<String> others = new HashSet<>();
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            if (info.getProfile().id().equals(mc.player.getUUID()) || info.getProfile().name().length() < 3) continue;
            others.add(info.getProfile().name());
            others.add(info.getProfile().id().toString());
        }
        PacketProbe.players = others;
        if (sidebarCount > Math.max(0, lastRaw)) PacketProbe.viewerArrived(sidebarCount);
    }

    private static boolean onMergeMc(Minecraft mc) {
        ServerData data = mc.getCurrentServer();
        if (data == null) return false;
        String host = data.ip.trim().toLowerCase(Locale.ROOT).replaceFirst(":\\d+$", "").replaceFirst("\\.$", "");
        return host.equals("mergemc.net") || host.endsWith(".mergemc.net");
    }

    @Override
    public List<String> info() {
        String status = !enabled ? "Off" : waitingForServer ? "Waiting for MergeMC" : switch (sequencer.state()) {
            case IDLE -> sequencer.cooldownLeft() > 0 ? "Cooldown " + (sequencer.cooldownLeft() + 19) / 20 + "s" : "Watching";
            case WAIT_ROLL -> "Rolling...";
            case SETTLE -> "World loading...";
            case WAIT_RETURN -> "Returning...";
        };
        String last = lastDetection == null ? "none yet"
                : (System.currentTimeMillis() - lastDetectionAt) / 1000 + "s ago";
        return List.of("Status: " + status,
                ignored > 0 ? "Filtered players viewing: " + ignored : "",
                "Sidebar: " + (sidebarCount < 0 ? "no data" : sidebarCount) + (tabList.on() ? "  Tab: " + tabCount : ""),
                "Last: " + last, lastDetection == null ? "" : lastDetection);
    }

    @Override
    public void save(JsonObject out) {
        out.addProperty("chatPattern", chatRegex);
        JsonArray names = new JsonArray();
        filter.names.forEach(names::add);
        out.add("filtered", names);
    }

    @Override
    public void load(JsonObject in) {
        if (in.has("filtered")) {
            filter.names.clear();
            in.getAsJsonArray("filtered").forEach(e -> filter.add(e.getAsString()));
        }
        if (!in.has("chatPattern")) return;
        String regex = in.get("chatPattern").getAsString();
        chatPattern = Pattern.compile(regex);
        chatRegex = regex;
    }
}
