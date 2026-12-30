package com.economycore;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.manager.LeaderboardManager;
import com.economycore.manager.SellManager;
import com.economycore.manager.WorthManager;
import com.economycore.model.BountyData;
import com.economycore.model.CuboidArea;
import com.economycore.model.KillDeathRecord;
import com.economycore.model.MarketPriceState;
import com.economycore.model.PlayerProfile;
import com.economycore.model.ShopChestData;
import com.economycore.model.TeamData;
import com.economycore.model.TransactionRecord;
import com.economycore.storage.SqlStorageProvider;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive class-by-class smoke test exercising storage (real SQLite + HikariCP),
 * models, compatibility utilities, YAML resources, languages, and pure manager logic.
 */
class ComprehensiveSmokeTest {

    @Test
    void allBundledYamlResourcesAndLanguagesParseCleanly() {
        List<String> resources = List.of(
                "/plugin.yml",
                "/config.yml",
                "/database.yml",
                "/auction.yml",
                "/billford.yml",
                "/death-messages.yml",
                "/menus.yml",
                "/orders.yml",
                "/rtp.yml",
                "/scoreboard.yml",
                "/shop.yml",
                "/sounds.yml",
                "/worth.yml",
                "/languages/en.yml",
                "/languages/fa.yml",
                "/languages/ru.yml",
                "/languages/zh.yml",
                "/languages/es.yml",
                "/languages/de.yml",
                "/languages/tr.yml",
                "/languages/ar.yml"
        );
        for (String path : resources) {
            try (var is = getClass().getResourceAsStream(path)) {
                assertNotNull(is, "Missing resource: " + path);
                YamlConfiguration cfg = YamlConfiguration.loadConfiguration(new InputStreamReader(is, StandardCharsets.UTF_8));
                assertFalse(cfg.getKeys(false).isEmpty(), "Empty YAML resource: " + path);
            } catch (Exception e) {
                fail("Failed parsing " + path + ": " + e.getMessage());
            }
        }
    }

    @Test
    void compatAndFormattingSmokeTest() {
        // ColorUtil
        String hex = ColorUtil.colorize("&#6BF18Dhello");
        assertNotNull(hex);
        assertTrue(hex.contains("hello"));
        assertFalse(ColorUtil.toSmallCaps("shop").isEmpty());

        // NumberFormatUtil
        assertEquals(1500.0, NumberFormatUtil.parseAmount("1.5k"), 0.001);
        assertEquals(2_000_000.0, NumberFormatUtil.parseAmount("2m"), 0.001);
        assertEquals(1_000_000_000.0, NumberFormatUtil.parseAmount("1b"), 0.001);
        assertNotNull(NumberFormatUtil.formatShort(12500));
        assertNotNull(NumberFormatUtil.formatCommas(123456.78));
        assertNotNull(NumberFormatUtil.formatDuration(3661));
        assertTrue(NumberFormatUtil.buildProgressBar(50.0, 10, "■", "&a", "&7").contains("■"));

        // CompatUtil
        assertEquals(Material.END_STONE, CompatUtil.matchMaterial("END_STONE", Material.STONE));
        assertEquals(Material.STONE, CompatUtil.matchMaterial("DOES_NOT_EXIST_XYZ", Material.STONE));
        assertTrue(CompatUtil.isShulkerBox(Material.SHULKER_BOX));
        assertFalse(CompatUtil.isShulkerBox(Material.CHEST));
    }

    @Test
    void modelsAndManagerPureLogicSmokeTest() {
        // CuboidArea
        CuboidArea area = new CuboidArea("afk_main", CuboidArea.AreaType.AFK, "world", 10, 60, 20, -10, 80, -20, "world", null);
        assertTrue(area.contains("world", 0, 70, 0));
        assertTrue(area.contains("WORLD", -10, 60, -20));
        assertFalse(area.contains("world_nether", 0, 70, 0));
        assertFalse(area.contains("world", 11, 70, 0));

        // ShopChestData key
        assertEquals("world:10:64:-5", ShopChestData.makeKey("world", 10, 64, -5));

        // BountyData
        UUID target = UUID.randomUUID();
        UUID setter = UUID.randomUUID();
        BountyData bounty = new BountyData(target, "Steve", 500.0, setter, "Alex", System.currentTimeMillis());
        bounty.addAmount(250.0);
        assertEquals(750.0, bounty.getAmount(), 0.001);
        bounty.setAmount(-100.0);
        assertEquals(0.0, bounty.getAmount(), 0.001);

        // MarketPriceState
        MarketPriceState mps = new MarketPriceState("DIAMOND", 1.25, 1000L);
        mps.setMultiplier(0.85);
        assertEquals(0.85, mps.getMultiplier(), 0.001);
        assertTrue(mps.getLastUpdated() >= 1000L);

        // LeaderboardManager normalization
        assertEquals("MONEY", LeaderboardManager.normalizeStatType("money"));
        assertEquals("BLOCKS_BROKEN", LeaderboardManager.normalizeStatType("blocksBroken"));
        assertEquals("HIGHEST_KILL_STREAK", LeaderboardManager.normalizeStatType("highestKillStreak"));

        // SellManager levels & multipliers
        double[] goals = {100, 500, 2000, 10000};
        assertEquals(0, SellManager.computeLevel(0, goals));
        assertEquals(2, SellManager.computeLevel(600, goals));
        assertEquals(4, SellManager.computeLevel(50000, goals));
        assertTrue(SellManager.computeMultiplierForLevel(4) > SellManager.computeMultiplierForLevel(0));

        // WorthManager fallback
        assertEquals(1500.0, WorthManager.computeFallbackWorth(Material.NETHERITE_SCRAP), 0.001);
        assertEquals(200.0, WorthManager.computeFallbackWorth(Material.DIAMOND_BLOCK), 0.001);
        assertTrue(WorthManager.computeFallbackWorth(Material.OAK_LOG) > 0);
    }

    @Test
    void sqliteStorageFullCrudSmokeTest(@TempDir Path tempDir) throws Exception {
        YamlConfiguration dbCfg = new YamlConfiguration();
        dbCfg.set("SQLITE.FILE", "smoke_test.db");

        SqlStorageProvider storage = new SqlStorageProvider(tempDir.toFile(), dbCfg, Logger.getLogger("SmokeTest"), false);
        storage.init();
        try {
            // 1. Profile CRUD + custom homeNames + sell progress/history
            UUID u1 = UUID.randomUUID();
            PlayerProfile p1 = new PlayerProfile(u1, "SmokeTester");
            p1.setMoney(0.0);
            p1.setShards(0L);
            p1.setKills(12);
            p1.setDeaths(3);
            p1.setLanguage("fa");
            p1.setHomeDisplayName("1", "MainBase");
            p1.addCategoryEarned("ORES", 1250.0);
            p1.recordSell("DIAMOND", 5, 1000.0);
            storage.saveProfile(p1);

            PlayerProfile loaded = storage.loadProfile(u1);
            assertNotNull(loaded);
            assertEquals("SmokeTester", loaded.getUsername());
            assertEquals(0.0, loaded.getMoney(), 0.001);
            assertEquals(0L, loaded.getShards());
            assertEquals(12, loaded.getKills());
            assertEquals(3, loaded.getDeaths());
            assertEquals("fa", loaded.getLanguage());
            assertEquals(1250.0, loaded.getCategoryEarned("ORES"), 0.001);
            assertEquals(5L, loaded.getSellHistory().get("DIAMOND").totalAmount());

            PlayerProfile byName = storage.loadProfileByName("smoketester");
            assertNotNull(byName);
            assertEquals(u1, byName.getUuid());

            assertEquals(1, storage.loadAllProfilesForLeaderboard().size());

            // 2. Team CRUD
            TeamData team = new TeamData("Alpha", u1, "SmokeTester");
            team.setPvpEnabled(true);
            storage.saveTeam(team);
            List<TeamData> teams = storage.loadAllTeams();
            assertEquals(1, teams.size());
            assertEquals("Alpha", teams.get(0).getName());
            assertTrue(teams.get(0).isPvpEnabled());
            storage.deleteTeam("Alpha");
            assertTrue(storage.loadAllTeams().isEmpty());

            // 3. Bounty CRUD
            UUID targetUuid = UUID.randomUUID();
            storage.saveBounty(new BountyData(targetUuid, "TargetPlayer", 5000.0, u1, "SmokeTester", System.currentTimeMillis()));
            assertEquals(1, storage.loadAllBounties().size());
            assertEquals(5000.0, storage.loadAllBounties().get(0).getAmount(), 0.001);
            storage.deleteBounty(targetUuid);
            assertTrue(storage.loadAllBounties().isEmpty());

            // 4. Cuboid CRUD
            CuboidArea area = new CuboidArea("spawn_portal", CuboidArea.AreaType.RTP_PORTAL, "world", 0, 60, 0, 5, 70, 5, "world", null);
            storage.saveCuboid(area);
            List<CuboidArea> cuboids = storage.loadAllCuboids();
            assertEquals(1, cuboids.size());
            assertEquals("spawn_portal", cuboids.get(0).getId());
            storage.deleteCuboid("spawn_portal");
            assertTrue(storage.loadAllCuboids().isEmpty());

            // 5. Transaction & KillDeath logs
            storage.logTransaction(new TransactionRecord(0, u1, "MONEY", "SHOP_BUY", -500.0, 0.0, "SHOP", "END_STONE", System.currentTimeMillis()));
            assertEquals(1, storage.getTransactions(u1, "MONEY", 10).size());

            storage.logKillDeath(new KillDeathRecord(0, u1, true, "Victim", "ENTITY_ATTACK", "DIAMOND_SWORD", "0,64,0", "slain", System.currentTimeMillis()));
            assertEquals(1, storage.getKillDeathHistory(u1, 10).size());

            // 6. Dynamic Market Price state
            storage.saveMarketPrice(new MarketPriceState("DIAMOND", 0.92, System.currentTimeMillis()));
            List<MarketPriceState> prices = storage.loadMarketPrices();
            assertEquals(1, prices.size());
            assertEquals(0.92, prices.get(0).getMultiplier(), 0.001);

            // 7. Wipe check
            p1.setMoney(999.0);
            p1.setShards(55L);
            storage.saveProfile(p1);
            storage.wipeProfiles(true, true, true, true);
            PlayerProfile wiped = storage.loadProfile(u1);
            assertEquals(0.0, wiped.getMoney(), 0.001);
            assertEquals(0L, wiped.getShards());
        } finally {
            storage.close();
        }
    }
}
