package com.economycore.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

/**
 * Loads, caches, saves, and auto-migrates all YAML configuration files.
 * Fixes one of EconomySMP Core's biggest weaknesses: missing keys from updates
 * are automatically merged into existing user configs without overwriting user edits.
 */
public final class ConfigManager {

    public static final List<String> MANAGED_FILES = List.of(
            "config.yml",
            "database.yml",
            "scoreboard.yml",
            "sounds.yml",
            "menus.yml",
            "shop.yml",
            "worth.yml",
            "billford.yml",
            "rtp.yml",
            "death-messages.yml",
            "auction.yml",
            "orders.yml"
    );

    private final Plugin plugin;
    private final Map<String, FileConfiguration> configs = new LinkedHashMap<>();
    private final Map<String, File> files = new LinkedHashMap<>();

    public ConfigManager(Plugin plugin) {
        this.plugin = plugin;
    }

    public void loadAll() {
        configs.clear();
        files.clear();
        if (!plugin.getDataFolder().exists()) {
            //noinspection ResultOfMethodCallIgnored
            plugin.getDataFolder().mkdirs();
        }
        for (String name : MANAGED_FILES) {
            load(name);
        }
    }

    public FileConfiguration load(String fileName) {
        File file = new File(plugin.getDataFolder(), fileName);
        if (!file.exists()) {
            try {
                plugin.saveResource(fileName, false);
            } catch (IllegalArgumentException ignored) {
                try {
                    //noinspection ResultOfMethodCallIgnored
                    file.createNewFile();
                } catch (IOException e) {
                    plugin.getLogger().log(Level.SEVERE, "Could not create config file: " + fileName, e);
                }
            }
        }

        // Auto-migrate missing keys from bundled defaults
        try (InputStream is = plugin.getResource(fileName)) {
            if (is != null) {
                int added = migrateYaml(file, is);
                if (added > 0) {
                    plugin.getLogger().info("[Auto-Migrate] Added " + added + " new default key(s) to " + fileName);
                }
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to migrate config file: " + fileName, e);
        }

        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        configs.put(fileName, cfg);
        files.put(fileName, file);
        return cfg;
    }

    /**
     * Merges missing keys from defaultStream into targetFile without modifying any existing user values.
     * Returns the number of newly added leaf keys.
     */
    public static int migrateYaml(File targetFile, InputStream defaultStream) throws IOException {
        YamlConfiguration existing = YamlConfiguration.loadConfiguration(targetFile);
        YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                new InputStreamReader(defaultStream, StandardCharsets.UTF_8));
        int added = mergeMissingKeys(existing, defaults);
        if (added > 0) {
            existing.save(targetFile);
        }
        return added;
    }

    public static int mergeMissingKeys(ConfigurationSection target, ConfigurationSection defaults) {
        int added = 0;
        Set<String> keys = defaults.getKeys(false);
        for (String key : keys) {
            Object defVal = defaults.get(key);
            if (defVal instanceof ConfigurationSection defSection) {
                if (!target.isConfigurationSection(key)) {
                    if (!target.contains(key)) {
                        target.createSection(key);
                        added += mergeMissingKeys(target.getConfigurationSection(key), defSection);
                    }
                } else {
                    added += mergeMissingKeys(target.getConfigurationSection(key), defSection);
                }
            } else {
                if (!target.contains(key)) {
                    target.set(key, defVal);
                    added++;
                }
            }
        }
        return added;
    }

    public FileConfiguration get(String fileName) {
        return configs.computeIfAbsent(fileName, this::load);
    }

    public FileConfiguration config() {
        return get("config.yml");
    }

    public FileConfiguration database() {
        return get("database.yml");
    }

    public FileConfiguration scoreboard() {
        return get("scoreboard.yml");
    }

    public FileConfiguration sounds() {
        return get("sounds.yml");
    }

    public FileConfiguration menus() {
        return get("menus.yml");
    }

    public FileConfiguration shop() {
        return get("shop.yml");
    }

    public FileConfiguration worth() {
        return get("worth.yml");
    }

    public FileConfiguration billford() {
        return get("billford.yml");
    }

    public FileConfiguration rtp() {
        return get("rtp.yml");
    }

    public FileConfiguration deathMessages() {
        return get("death-messages.yml");
    }

    public FileConfiguration auction() {
        return get("auction.yml");
    }

    public FileConfiguration orders() {
        return get("orders.yml");
    }

    public void save(String fileName) {
        FileConfiguration cfg = configs.get(fileName);
        File file = files.get(fileName);
        if (cfg == null || file == null) {
            return;
        }
        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save config file: " + fileName, e);
        }
    }
}
