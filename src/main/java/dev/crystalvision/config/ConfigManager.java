package dev.crystalvision.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.crystalvision.CrystalVisionClient;
import dev.crystalvision.module.Module;
import dev.crystalvision.module.ModuleManager;
import dev.crystalvision.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Auto-saving JSON config (config/crystalvision.json). Saves are debounced. */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static boolean dirty, loading;
    private static long dirtyAt;

    private ConfigManager() { }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("crystalvision.json");
    }

    public static void markDirty() {
        if (loading) return;
        dirty = true;
        dirtyAt = System.currentTimeMillis();
    }

    /** Called every client tick: writes the file ~0.75s after the last change. */
    public static void tick() {
        if (dirty && System.currentTimeMillis() - dirtyAt > 750) save();
    }

    public static void save() {
        if (loading) return;
        dirty = false;
        JsonObject root = new JsonObject();
        JsonObject mods = new JsonObject();
        for (Module m : ModuleManager.all()) {
            JsonObject o = new JsonObject();
            if (!m.alwaysOn) o.addProperty("enabled", m.enabled);
            if (m.hasHud) {
                o.addProperty("hudX", m.hudX);
                o.addProperty("hudY", m.hudY);
            }
            JsonObject so = new JsonObject();
            for (Setting s : m.settings) {
                JsonElement e = s.save();
                if (e != null) so.add(s.key(), e);
            }
            o.add("settings", so);
            mods.add(m.id, o);
        }
        root.addProperty("configVersion", 1);
        root.add("modules", mods);
        try {
            Path p = path();
            Files.createDirectories(p.getParent());
            Path tmp = p.resolveSibling("crystalvision.json.tmp");
            Files.writeString(tmp, GSON.toJson(root));
            Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            CrystalVisionClient.LOGGER.error("Could not save config", ex);
        }
    }

    public static void load() {
        Path p = path();
        if (!Files.exists(p)) return;
        loading = true;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
            JsonObject mods = root.getAsJsonObject("modules");
            if (mods == null) return;
            for (Module m : ModuleManager.all()) {
                if (!mods.has(m.id)) continue;
                JsonObject o = mods.getAsJsonObject(m.id);
                if (o.has("enabled") && !m.alwaysOn) m.setEnabled(o.get("enabled").getAsBoolean());
                if (o.has("hudX")) m.hudX = o.get("hudX").getAsInt();
                if (o.has("hudY")) m.hudY = o.get("hudY").getAsInt();
                if (o.has("settings")) {
                    JsonObject so = o.getAsJsonObject("settings");
                    for (Setting s : m.settings) if (so.has(s.key())) s.load(so.get(s.key()));
                }
            }
        } catch (Exception ex) {
            CrystalVisionClient.LOGGER.error("Could not read config, using defaults", ex);
        } finally {
            loading = false;
        }
    }

    public static void resetAll() {
        ModuleManager.resetAll();
        markDirty();
    }
}
