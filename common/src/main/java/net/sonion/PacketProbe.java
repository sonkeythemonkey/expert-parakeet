package net.sonion;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedDeque;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;

/**
 * Diagnostic: logs packets that mention another player (or come from a server plugin) around the
 * moment a viewer appears, to find out whether the server leaks who it is.
 */
public final class PacketProbe {
    private record Seen(long time, String text) {}

    private static final ConcurrentLinkedDeque<Seen> RECENT = new ConcurrentLinkedDeque<>();
    public static volatile boolean active;
    /** Names and UUIDs of the other players, refreshed on the client thread. */
    public static volatile Set<String> players = Set.of();
    private static volatile long liveUntil;

    private PacketProbe() {}

    /** Called on the network thread. */
    public static void record(Object packet) {
        if (!active) return;
        if (packet instanceof BundlePacket<?> bundle) {
            bundle.subPackets().forEach(PacketProbe::record);
            return;
        }
        try {
            String text = describe(packet, 0);
            if (!(packet instanceof ClientboundCustomPayloadPacket) && players.stream().noneMatch(text::contains)) return;
            if (text.length() > 600) text = text.substring(0, 600);
            if (System.currentTimeMillis() < liveUntil) {
                SonionClient.LOG.info("[probe] {}", text);
            } else {
                RECENT.add(new Seen(System.currentTimeMillis(), text));
                while (RECENT.size() > 100) RECENT.pollFirst();
            }
        } catch (RuntimeException e) {
            SonionClient.LOG.warn("[probe] could not read a packet", e);
        }
    }

    /** Dumps the last three seconds and keeps logging for two more. */
    public static void viewerArrived(int count) {
        long now = System.currentTimeMillis();
        SonionClient.LOG.info("[probe] viewer count is now {}", count);
        for (Seen seen : RECENT) {
            if (now - seen.time < 3000) SonionClient.LOG.info("[probe] {}", seen.text);
        }
        RECENT.clear();
        liveUntil = now + 2000;
    }

    private static String describe(Object value, int depth) {
        if (value == null || value instanceof String || value instanceof Number || value instanceof Boolean
                || value instanceof Enum<?> || value instanceof UUID) return String.valueOf(value);
        if (value instanceof Component component) return component.getString();
        if (value instanceof Optional<?> optional) return describe(optional.orElse(null), depth);
        if (value instanceof Map<?, ?> map) value = map.entrySet();
        if (depth > 3) return "..";
        StringBuilder out = new StringBuilder();
        if (value instanceof Collection<?> many) {
            int n = 0;
            for (Object item : many) {
                out.append(describe(item, depth + 1)).append(' ');
                if (++n == 100) break;
            }
            return "[" + out + "]";
        }
        Class<?> type = value.getClass();
        String name = type.getName();
        if (name.startsWith("java.") || name.startsWith("io.netty") || name.startsWith("it.unimi")) return type.getSimpleName();
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) continue;
                try {
                    field.setAccessible(true);
                    out.append(field.getName()).append('=').append(describe(field.get(value), depth + 1)).append(' ');
                } catch (ReflectiveOperationException | RuntimeException e) {
                    out.append(field.getName()).append("=? ");
                }
            }
        }
        return type.getSimpleName() + "{" + out + "}";
    }
}
