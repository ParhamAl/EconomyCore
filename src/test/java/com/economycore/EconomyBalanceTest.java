package com.economycore;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EconomyBalanceTest {

    private YamlConfiguration loadResource(String path) {
        try (var is = getClass().getResourceAsStream(path)) {
            assertNotNull(is, "Missing resource: " + path);
            return YamlConfiguration.loadConfiguration(new InputStreamReader(is, StandardCharsets.UTF_8));
        } catch (Exception e) {
            fail("Failed to load " + path + ": " + e.getMessage());
            return null;
        }
    }

    private Map<String, Double> extractWorthMap(YamlConfiguration worthCfg) {
        Map<String, Double> map = new HashMap<>();
        ConfigurationSection root = worthCfg.getConfigurationSection("WORTH");
        assertNotNull(root);
        for (String cat : root.getKeys(false)) {
            if (cat.equalsIgnoreCase("BOOK") || cat.equalsIgnoreCase("POTION")) continue;
            ConfigurationSection sec = root.getConfigurationSection(cat);
            if (sec == null) continue;
            for (String mat : sec.getKeys(false)) {
                map.put(mat.toUpperCase(Locale.ROOT), sec.getDouble(mat));
            }
        }
        return map;
    }

    @Test
    void commonItemsHaveRealisticPositiveWorth() {
        Map<String, Double> worth = extractWorthMap(loadResource("/worth.yml"));
        assertTrue(worth.size() >= 140, "Expected 140+ priced items, got " + worth.size());
        for (String mat : List.of("DIRT", "GRASS_BLOCK", "COBBLESTONE", "STONE", "OAK_LOG",
                "WHEAT", "IRON_INGOT", "GOLD_INGOT", "DIAMOND", "NETHERITE_INGOT", "TOTEM_OF_UNDYING")) {
            assertTrue(worth.containsKey(mat) && worth.get(mat) > 0, "Missing or non-positive worth for " + mat);
        }
        assertTrue(worth.get("DIRT") < worth.get("IRON_INGOT"));
        assertTrue(worth.get("IRON_INGOT") < worth.get("DIAMOND"));
        assertTrue(worth.get("DIAMOND") < worth.get("NETHERITE_INGOT"));
    }

    @Test
    void noShopBuySellArbitrageExploitPossible() {
        Map<String, Double> worth = extractWorthMap(loadResource("/worth.yml"));
        YamlConfiguration shop = loadResource("/shop.yml");
        ConfigurationSection itemsRoot = shop.getConfigurationSection("ITEMS");
        assertNotNull(itemsRoot);
        for (String cat : itemsRoot.getKeys(false)) {
            ConfigurationSection catSec = itemsRoot.getConfigurationSection(cat);
            if (catSec == null) continue;
            for (String itemId : catSec.getKeys(false)) {
                ConfigurationSection s = catSec.getConfigurationSection(itemId);
                if (s == null) continue;
                String currency = s.getString("CURRENCY", cat.equalsIgnoreCase("SHARD") ? "SHARD" : "MONEY");
                if (!currency.equalsIgnoreCase("MONEY")) continue;
                String mat = s.getString("MATERIAL", "").toUpperCase(Locale.ROOT);
                double buyPrice = s.getDouble("PRICE");
                int amount = Math.max(1, s.getInt("AMOUNT", 1));
                double unitBuy = buyPrice / amount;
                double unitSell;
                if (worth.containsKey(mat)) {
                    unitSell = worth.get(mat);
                } else {
                    org.bukkit.Material m = org.bukkit.Material.matchMaterial(mat);
                    unitSell = m != null ? com.economycore.manager.WorthManager.computeFallbackWorth(m) : 0.0;
                }
                // Max theoretical sell multiplier: 3.0 (level 20) * 1.6 (max dynamic swing) = 4.8x
                assertTrue(unitBuy > unitSell * 4.8,
                        "Arbitrage detected for " + cat + "." + itemId + " (" + mat + "): unitBuy=" + unitBuy + " vs unitSell*4.8=" + (unitSell * 4.8));
            }
        }
    }

    @Test
    void allSoundsAreValidNamespacedSpecs() {
        YamlConfiguration sounds = loadResource("/sounds.yml");
        int count = 0;
        for (String key : sounds.getKeys(true)) {
            if (sounds.isConfigurationSection(key)) continue;
            String spec = sounds.getString(key);
            assertNotNull(spec, "Null sound at " + key);
            String[] parts = spec.split("\\|");
            assertEquals(3, parts.length, "Expected sound|vol|pitch at " + key + " -> " + spec);
            assertTrue(parts[0].contains(":"), "Sound must be namespaced at " + key + " -> " + parts[0]);
            float vol = Float.parseFloat(parts[1]);
            float pitch = Float.parseFloat(parts[2]);
            assertTrue(Float.isFinite(vol) && vol > 0, "Invalid volume at " + key);
            assertTrue(Float.isFinite(pitch) && pitch > 0, "Invalid pitch at " + key);
            count++;
        }
        assertTrue(count >= 25, "Expected 25+ sound entries, got " + count);
    }

    @Test
    void shopLayoutIsSymmetricAndShardShopHasSpawners() {
        YamlConfiguration shop = loadResource("/shop.yml");
        assertEquals(27, shop.getInt("CATEGORIES.MENU-SIZE"));
        assertEquals(11, shop.getInt("CATEGORIES.END.SLOT"));
        assertEquals(12, shop.getInt("CATEGORIES.NETHER.SLOT"));
        assertEquals(13, shop.getInt("CATEGORIES.GEAR.SLOT"));
        assertEquals(14, shop.getInt("CATEGORIES.FOOD.SLOT"));
        assertEquals(15, shop.getInt("CATEGORIES.SHARD.SLOT"));
        assertEquals(16, shop.getInt("CATEGORIES.BLOCKS.SLOT"));
        assertFalse(shop.getBoolean("CATEGORIES.BLOCKS.ENABLED", true));

        for (String cat : List.of("END", "NETHER", "GEAR", "FOOD", "SHARD")) {
            assertTrue(shop.getBoolean("CATEGORIES." + cat + ".ENABLED", true), cat + " should be enabled");
            assertEquals(27, shop.getInt("CATEGORIES." + cat + ".SIZE"), cat + " should be 27 slots");
            assertEquals(18, shop.getInt("CATEGORIES." + cat + ".BACK-BUTTON-SLOT"), cat + " back button should be slot 18");
        }

        // Verify exact 9 items in row 2 (slots 9..17) for End, Nether, Gear, Food
        for (String cat : List.of("END", "NETHER", "GEAR", "FOOD")) {
            ConfigurationSection sec = shop.getConfigurationSection("ITEMS." + cat);
            assertNotNull(sec, "Missing ITEMS." + cat);
            assertEquals(9, sec.getKeys(false).size(), cat + " must have exactly 9 items");
            for (int slot = 9; slot <= 17; slot++) {
                final int expectedSlot = slot;
                boolean found = sec.getKeys(false).stream().anyMatch(k -> sec.getInt(k + ".SLOT") == expectedSlot);
                assertTrue(found, cat + " missing item in slot " + expectedSlot);
            }
        }

        // Verify Shard Shop Page 1 = 9 Spawners in slots 9..17, Page 2 = 6 Amethyst Tools in slots 10..15
        ConfigurationSection shardItems = shop.getConfigurationSection("ITEMS.SHARD");
        assertNotNull(shardItems);
        for (String spawner : List.of("PIG_SPAWNER", "COW_SPAWNER", "ZOMBIE_SPAWNER", "SPIDER_SPAWNER",
                "SKELETON_SPAWNER", "CREEPER_SPAWNER", "ZOMBIFIED_PIGLIN_SPAWNER", "BLAZE_SPAWNER", "IRON_GOLEM_SPAWNER")) {
            assertTrue(shardItems.contains(spawner), "Missing spawner: " + spawner);
            assertEquals(1, shardItems.getInt(spawner + ".PAGE"));
            int slot = shardItems.getInt(spawner + ".SLOT");
            assertTrue(slot >= 9 && slot <= 17, spawner + " slot out of row 2: " + slot);
        }
        for (String tool : List.of("DRILL", "AXE", "SELLAXE", "SHOVEL", "BUCKET", "BOOSTER")) {
            assertTrue(shardItems.contains(tool), "Missing amethyst tool: " + tool);
            assertEquals(2, shardItems.getInt(tool + ".PAGE"));
            int slot = shardItems.getInt(tool + ".SLOT");
            assertTrue(slot >= 10 && slot <= 15, tool + " slot out of center row 2: " + slot);
        }

        YamlConfiguration worth = loadResource("/worth.yml");
        assertTrue(worth.getDouble("WORTH.AMETHYST.PICKAXE") > 0);
        assertTrue(worth.getDouble("WORTH.AMETHYST.SELLAXE") > 0);
    }

    @Test
    void fallbackWorthPricesUnconfiguredSurvivalItems() {
        assertTrue(com.economycore.manager.WorthManager.computeFallbackWorth(org.bukkit.Material.OAK_STAIRS) > 0);
        assertTrue(com.economycore.manager.WorthManager.computeFallbackWorth(org.bukkit.Material.POPPY) > 0);
        assertTrue(com.economycore.manager.WorthManager.computeFallbackWorth(org.bukkit.Material.REDSTONE_LAMP) > 0);
        assertTrue(com.economycore.manager.WorthManager.computeFallbackWorth(org.bukkit.Material.WHITE_CONCRETE) > 0);
        assertTrue(com.economycore.manager.WorthManager.computeFallbackWorth(org.bukkit.Material.IRON_DOOR) > 0);
    }
}
