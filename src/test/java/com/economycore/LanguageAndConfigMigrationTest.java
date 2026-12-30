package com.economycore;

import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LanguageAndConfigMigrationTest {

    @Test
    void allEightBundledLanguageFilesParseCleanly() {
        for (String code : LanguageManager.BUILT_IN_LANGUAGES) {
            String path = "/languages/" + code + ".yml";
            try (var is = getClass().getResourceAsStream(path)) {
                assertNotNull(is, "Missing language resource: " + path);
                YamlConfiguration cfg = YamlConfiguration.loadConfiguration(
                        new InputStreamReader(is, StandardCharsets.UTF_8));
                assertNotNull(cfg.getString("META.NAME"), "Missing META.NAME in " + path);
                assertNotNull(cfg.getString("GUI.SELL-TITLE"), "Missing GUI.SELL-TITLE in " + path);
                assertNotNull(cfg.getString("BALANCE.YOUR-BALANCE"), "Missing BALANCE.YOUR-BALANCE in " + path);
            } catch (Exception e) {
                fail("Failed to parse " + path + ": " + e.getMessage());
            }
        }
    }

    @Test
    void yamlMigrationPreservesUserEditsAndAddsMissingKeys(@TempDir Path tempDir) throws Exception {
        File userFile = tempDir.resolve("config.yml").toFile();
        YamlConfiguration initial = new YamlConfiguration();
        initial.set("ECONOMY.STARTING-BALANCE", 500.0);
        initial.save(userFile);

        String defaultYaml = "ECONOMY:\n  STARTING-BALANCE: 0.0\n  PAY-TAX-PERCENT: 2.5\nNEW-FLAG: true\n";
        int added = ConfigManager.migrateYaml(userFile, new ByteArrayInputStream(defaultYaml.getBytes(StandardCharsets.UTF_8)));
        assertEquals(2, added);

        YamlConfiguration migrated = YamlConfiguration.loadConfiguration(userFile);
        assertEquals(500.0, migrated.getDouble("ECONOMY.STARTING-BALANCE"), 0.001);
        assertEquals(2.5, migrated.getDouble("ECONOMY.PAY-TAX-PERCENT"), 0.001);
        assertTrue(migrated.getBoolean("NEW-FLAG"));
    }

    @Test
    void persianTranslationCoversAllEnGuiScoreboardSettingsAndStats() throws Exception {
        YamlConfiguration en = YamlConfiguration.loadConfiguration(
                new InputStreamReader(getClass().getResourceAsStream("/languages/en.yml"), StandardCharsets.UTF_8));
        YamlConfiguration fa = YamlConfiguration.loadConfiguration(
                new InputStreamReader(getClass().getResourceAsStream("/languages/fa.yml"), StandardCharsets.UTF_8));
        for (String section : new String[]{"GUI", "SCOREBOARD", "SETTINGS_NAMES", "STATS_NAMES"}) {
            var enSec = en.getConfigurationSection(section);
            assertNotNull(enSec, "Missing section " + section + " in en.yml");
            for (String key : enSec.getKeys(false)) {
                assertTrue(fa.contains(section + "." + key),
                        "Missing Persian key: " + section + "." + key);
            }
        }
    }
}
