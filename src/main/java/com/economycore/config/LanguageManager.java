package com.economycore.config;

import com.economycore.compat.ColorUtil;
import com.economycore.model.PlayerProfile;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.logging.Level;

/**
 * Multi-language localization engine supporting 8 built-in languages:
 * English (en), Persian (fa), Russian (ru), Chinese (zh), Spanish (es),
 * German (de), Turkish (tr), and Arabic (ar).
 * Supports per-player language selection with fallback chain:
 * player language -> server default -> English (en).
 */
public final class LanguageManager {

    public static final List<String> BUILT_IN_LANGUAGES = List.of(
            "en", "fa", "ru", "zh", "es", "de", "tr", "ar"
    );

    private final Plugin plugin;
    private final ConfigManager configManager;
    private final Map<String, FileConfiguration> languages = new LinkedHashMap<>();
    private final Map<String, String> languageDisplayNames = new LinkedHashMap<>();
    private Function<UUID, PlayerProfile> profileLookup = uuid -> null;
    private String defaultLanguage = "en";

    public LanguageManager(Plugin plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        languageDisplayNames.put("en", "English");
        languageDisplayNames.put("fa", "فارسی (Persian)");
        languageDisplayNames.put("ru", "Русский (Russian)");
        languageDisplayNames.put("zh", "中文 (Chinese)");
        languageDisplayNames.put("es", "Español (Spanish)");
        languageDisplayNames.put("de", "Deutsch (German)");
        languageDisplayNames.put("tr", "Türkçe (Turkish)");
        languageDisplayNames.put("ar", "العربية (Arabic)");
    }

    public void setProfileLookup(Function<UUID, PlayerProfile> profileLookup) {
        this.profileLookup = profileLookup != null ? profileLookup : (uuid -> null);
    }

    public void loadAll() {
        languages.clear();
        defaultLanguage = normalizeCode(configManager.config().getString("LANGUAGE.DEFAULT", "en"));
        File langDir = new File(plugin.getDataFolder(), "languages");
        if (!langDir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            langDir.mkdirs();
        }
        for (String code : BUILT_IN_LANGUAGES) {
            String resPath = "languages/" + code + ".yml";
            File file = new File(langDir, code + ".yml");
            if (!file.exists()) {
                try {
                    plugin.saveResource(resPath, false);
                } catch (IllegalArgumentException ignored) {
                    plugin.getLogger().warning("Missing bundled language resource: " + resPath);
                    continue;
                }
            }
            try (InputStream is = plugin.getResource(resPath)) {
                if (is != null) {
                    int added = ConfigManager.migrateYaml(file, is);
                    if (added > 0) {
                        plugin.getLogger().info("[Language] Migrated " + added + " key(s) into languages/" + code + ".yml");
                    }
                }
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Failed to migrate language file: " + code, e);
            }
            languages.put(code, YamlConfiguration.loadConfiguration(file));
        }

        // Also load any custom user-added language YAML files
        File[] files = langDir.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".yml"));
        if (files != null) {
            for (File f : files) {
                String code = normalizeCode(f.getName().substring(0, f.getName().length() - 4));
                if (!languages.containsKey(code)) {
                    YamlConfiguration cfg = YamlConfiguration.loadConfiguration(f);
                    languages.put(code, cfg);
                    languageDisplayNames.put(code, cfg.getString("META.NAME", code.toUpperCase(Locale.ROOT)));
                }
            }
        }
    }

    public String getDefaultLanguage() {
        return defaultLanguage;
    }

    public List<String> getAvailableLanguages() {
        return new ArrayList<>(languages.keySet());
    }

    public String getDisplayName(String code) {
        String norm = normalizeCode(code);
        FileConfiguration cfg = languages.get(norm);
        if (cfg != null && cfg.contains("META.NAME")) {
            return cfg.getString("META.NAME");
        }
        return languageDisplayNames.getOrDefault(norm, norm.toUpperCase(Locale.ROOT));
    }

    public String resolveLanguage(CommandSender sender) {
        if (sender instanceof Player player) {
            PlayerProfile profile = profileLookup.apply(player.getUniqueId());
            if (profile != null && profile.getLanguage() != null && !profile.getLanguage().isBlank()) {
                String norm = normalizeCode(profile.getLanguage());
                if (languages.containsKey(norm)) {
                    return norm;
                }
            }
            if (configManager.config().getBoolean("LANGUAGE.AUTO-DETECT-CLIENT", false)) {
                try {
                    String clientLocale = player.getLocale();
                    if (clientLocale != null && clientLocale.length() >= 2) {
                        String shortCode = normalizeCode(clientLocale.substring(0, 2));
                        if (languages.containsKey(shortCode)) {
                            return shortCode;
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return languages.containsKey(defaultLanguage) ? defaultLanguage : "en";
    }

    public String getRaw(String langCode, String key) {
        String norm = normalizeCode(langCode);
        FileConfiguration target = languages.get(norm);
        if (target != null && target.contains(key)) {
            return target.getString(key, key);
        }
        FileConfiguration def = languages.get(defaultLanguage);
        if (def != null && def.contains(key)) {
            return def.getString(key, key);
        }
        FileConfiguration en = languages.get("en");
        if (en != null && en.contains(key)) {
            return en.getString(key, key);
        }
        return key;
    }

    public List<String> getRawList(String langCode, String key) {
        String norm = normalizeCode(langCode);
        FileConfiguration target = languages.get(norm);
        if (target != null && target.contains(key)) {
            return target.getStringList(key);
        }
        FileConfiguration def = languages.get(defaultLanguage);
        if (def != null && def.contains(key)) {
            return def.getStringList(key);
        }
        FileConfiguration en = languages.get("en");
        if (en != null && en.contains(key)) {
            return en.getStringList(key);
        }
        return Collections.emptyList();
    }

    public String get(String langCode, String key, Object... placeholders) {
        String raw = getRaw(langCode, key);
        return ColorUtil.colorize(ColorUtil.replacePlaceholders(raw, placeholders));
    }

    public String get(CommandSender sender, String key, Object... placeholders) {
        return get(resolveLanguage(sender), key, placeholders);
    }

    public List<String> getList(String langCode, String key, Object... placeholders) {
        List<String> raw = getRawList(langCode, key);
        List<String> out = new ArrayList<>(raw.size());
        for (String line : raw) {
            out.add(ColorUtil.colorize(ColorUtil.replacePlaceholders(line, placeholders)));
        }
        return out;
    }

    public List<String> getList(CommandSender sender, String key, Object... placeholders) {
        return getList(resolveLanguage(sender), key, placeholders);
    }

    public void send(CommandSender sender, String key, Object... placeholders) {
        String msg = get(sender, key, placeholders);
        if (!msg.isEmpty()) {
            sender.sendMessage(msg);
        }
    }

    public void sendList(CommandSender sender, String key, Object... placeholders) {
        for (String line : getList(sender, key, placeholders)) {
            sender.sendMessage(line);
        }
    }

    public boolean isValidLanguage(String code) {
        return code != null && languages.containsKey(normalizeCode(code));
    }

    public static String normalizeCode(String code) {
        if (code == null || code.isBlank()) {
            return "en";
        }
        return code.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Loads language map directly from FileConfigurations (used by unit tests).
     */
    public void registerForTest(String code, FileConfiguration cfg) {
        languages.put(normalizeCode(code), cfg);
    }
}
