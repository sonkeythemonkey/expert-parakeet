package net.sonion;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** config/sonion.json */
final class Config {
    private Config() {}

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("sonion.json"); }

    static void load() {
        try {
            if (!Files.exists(file())) return;
            JsonObject root = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            for (Module m : SonionClient.MODULES) {
                if (!root.has(m.name)) continue;
                try {
                    JsonObject o = root.getAsJsonObject(m.name);
                    if (o.has("key")) m.key = o.get("key").getAsInt();
                    if (m.persistent() && o.has("enabled")) m.enabled = o.get("enabled").getAsBoolean();
                    for (Setting s : m.settings) if (o.has(s.name)) s.set(o.get(s.name).getAsDouble());
                    m.load(o);
                } catch (RuntimeException e) {
                    SonionClient.LOG.warn("Bad settings for {}", m.name, e);
                }
            }
        } catch (Exception e) {
            SonionClient.LOG.warn("Could not read {}", file(), e);
        }
    }

    static void save() {
        JsonObject root = new JsonObject();
        for (Module m : SonionClient.MODULES) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.persistent() && m.enabled);
            o.addProperty("key", m.key);
            for (Setting s : m.settings) if (s.kind != Setting.Kind.HEADER) o.addProperty(s.name, s.get());
            m.save(o);
            root.add(m.name, o);
        }
        try {
            Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(root));
        } catch (Exception e) {
            SonionClient.LOG.warn("Could not save {}", file(), e);
        }
    }
}
