package com.economycore;

import com.economycore.manager.LeaderboardManager;
import com.economycore.manager.ProfileManager;
import com.economycore.model.PlayerProfile;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ParityGapFeaturesTest {

    @Test
    void leaderboardNormalizeStatTypeHandlesCamelAndSnakeCase() {
        assertEquals("MONEY_MADE", LeaderboardManager.normalizeStatType("moneyMade"));
        assertEquals("MONEY_SPENT", LeaderboardManager.normalizeStatType("moneySpent"));
        assertEquals("BLOCKS_PLACED", LeaderboardManager.normalizeStatType("blocksPlaced"));
        assertEquals("BLOCKS_BROKEN", LeaderboardManager.normalizeStatType("blocksBroken"));
        assertEquals("MOBS_KILLED", LeaderboardManager.normalizeStatType("mobsKilled"));
        assertEquals("KILL_STREAK", LeaderboardManager.normalizeStatType("killStreak"));
        assertEquals("HIGHEST_KILL_STREAK", LeaderboardManager.normalizeStatType("highestKillStreak"));
        assertEquals("MONEY", LeaderboardManager.normalizeStatType("bal"));
        assertEquals("SHARDS", LeaderboardManager.normalizeStatType("shards"));
    }

    @Test
    void playerProfileHomeNamesSupportRenameAndLookup() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID(), "Tester");
        profile.setHomeDisplayName("1", "MyBase");
        assertEquals("MyBase", profile.getHomeDisplayName("1"));
        assertNull(profile.findHomeKeyByNameOrSlot("MyBase")); // no location stored yet
        profile.setHomeDisplayName("1", "");
        assertEquals("", profile.getHomeDisplayName("1"));
    }

    @Test
    void playerProfileResetClearsHomeNames() {
        PlayerProfile profile = new PlayerProfile(UUID.randomUUID(), "ResetTester");
        profile.setHomeDisplayName("2", "Farm");
        profile.setMoney(500);
        profile.setShards(25);
        profile.resetStats(true, true, true, true);
        assertEquals(0.0, profile.getMoney());
        assertEquals(0L, profile.getShards());
        assertEquals("", profile.getHomeDisplayName("2"));
    }

    @Test
    void allEightLanguageFilesParseCleanlyWithRequiredKeys() {
        List<String> langs = List.of("en", "fa", "ru", "zh", "es", "de", "tr", "ar");
        for (String code : langs) {
            File file = new File("src/main/resources/languages/" + code + ".yml");
            assertTrue(file.exists(), "Missing language file: " + code);
            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
            assertNotNull(cfg.getString("META.NAME"), "Missing META.NAME in " + code);
            assertNotNull(cfg.getString("SCOREBOARD.MONEY"), "Missing SCOREBOARD.MONEY in " + code);
            assertNotNull(cfg.getString("GUI.SHOP-TITLE"), "Missing GUI.SHOP-TITLE in " + code);
        }
    }

    @Test
    void configDefaultsStartWithZeroMoneyAndZeroShards() {
        File cfgFile = new File("src/main/resources/config.yml");
        assertTrue(cfgFile.exists());
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(cfgFile);
        assertEquals(0.0, cfg.getDouble("ECONOMY.STARTING-BALANCE", -1.0));
        assertEquals(0L, cfg.getLong("SHARDS.STARTING-SHARDS", -1L));
        assertTrue(cfg.getBoolean("AFK-SYSTEM.ENABLED", false));
        assertTrue(cfg.getBoolean("COMBAT-MANAGER.ANTI-STASIS-CHAMBER.ENABLED", false));
        assertTrue(cfg.getBoolean("COMMANDS.PORTAL.ENABLED", false));
        assertTrue(cfg.getBoolean("COMMANDS.PROFILEMANAGER.ENABLED", false));
        assertTrue(cfg.getBoolean("COMMANDS.TEAMMANAGER.ENABLED", false));
        assertTrue(cfg.getBoolean("COMMANDS.BOUNTYMANAGER.ENABLED", false));
    }
}
