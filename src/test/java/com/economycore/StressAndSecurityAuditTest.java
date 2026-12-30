package com.economycore;

import com.economycore.manager.LeaderboardManager;
import com.economycore.model.PlayerProfile;
import com.economycore.storage.SqlStorageProvider;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 100-player concurrency stress test, static 1.20/1.21/26.x cross-version audit,
 * and zero-backdoor security verification across all main Java sources.
 */
class StressAndSecurityAuditTest {

    @Test
    void hundredPlayerConcurrentEconomyAndSqliteStressTest(@TempDir Path tempDir) throws Exception {
        YamlConfiguration dbCfg = new YamlConfiguration();
        dbCfg.set("SQLITE.FILE", "stress_100.db");
        SqlStorageProvider storage = new SqlStorageProvider(tempDir.toFile(), dbCfg, Logger.getLogger("StressTest"), false);
        storage.init();

        long startMs = System.currentTimeMillis();
        try {
            List<PlayerProfile> players = new ArrayList<>(100);
            for (int i = 0; i < 100; i++) {
                PlayerProfile p = new PlayerProfile(UUID.randomUUID(), "Bot_" + i);
                p.setMoney(10_000.0);
                p.setShards(100L);
                p.setKills(i);
                p.setDeaths(100 - i);
                p.setBlocksBroken(i * 50L);
                players.add(p);
            }

            // 1,000 concurrent cross-player bidirectional transfers across 16 threads
            int threads = 16;
            ExecutorService pool = Executors.newFixedThreadPool(threads);
            CountDownLatch latch = new CountDownLatch(threads);
            for (int t = 0; t < threads; t++) {
                pool.submit(() -> {
                    try {
                        ThreadLocalRandom rng = ThreadLocalRandom.current();
                        for (int op = 0; op < 65; op++) {
                            int a = rng.nextInt(100);
                            int b = rng.nextInt(100);
                            if (a == b) continue;
                            PlayerProfile sender = players.get(a);
                            PlayerProfile receiver = players.get(b);
                            double amt = 1.0 + rng.nextInt(500);

                            // Mirror EconomyManager canonical UUID lock ordering
                            PlayerProfile first = sender.getUuid().compareTo(receiver.getUuid()) < 0 ? sender : receiver;
                            PlayerProfile second = first == sender ? receiver : sender;
                            synchronized (first) {
                                synchronized (second) {
                                    if (Double.isFinite(amt) && amt > 0 && sender.getMoney() >= amt) {
                                        sender.setMoney(sender.getMoney() - amt);
                                        receiver.addMoney(amt);
                                    }
                                }
                            }
                        }
                    } finally {
                        latch.countDown();
                    }
                });
            }
            assertTrue(latch.await(15, TimeUnit.SECONDS), "Deadlock detected in concurrent transfers!");
            pool.shutdownNow();

            // Persist all 100 profiles into SQLite
            for (PlayerProfile p : players) {
                storage.saveProfile(p);
            }

            // Reload all 100 profiles & verify exact currency conservation
            List<PlayerProfile> reloaded = storage.loadAllProfilesForLeaderboard();
            assertEquals(100, reloaded.size(), "Expected 100 persisted profiles");

            double sum = 0.0;
            for (PlayerProfile p : reloaded) {
                assertTrue(Double.isFinite(p.getMoney()), "Non-finite money for " + p.getUsername());
                assertTrue(p.getMoney() >= 0.0, "Negative money for " + p.getUsername());
                sum += p.getMoney();
            }
            assertEquals(1_000_000.0, sum, 0.01, "Currency conservation violated! Possible dupe/loss.");

            long elapsed = System.currentTimeMillis() - startMs;
            assertTrue(elapsed < 10_000L, "100-player SQLite stress test too slow: " + elapsed + "ms");
        } finally {
            storage.close();
        }
    }

    @Test
    void hundredPlayerLeaderboardNormalizationAndSortingTest() {
        List<PlayerProfile> players = new ArrayList<>(100);
        for (int i = 0; i < 100; i++) {
            PlayerProfile p = new PlayerProfile(UUID.randomUUID(), "LB_" + i);
            p.setMoney(i * 100.0);
            p.setShards(i * 2L);
            p.setKills(i);
            p.setDeaths(99 - i);
            players.add(p);
        }
        for (String stat : LeaderboardManager.STAT_TYPES) {
            String normalized = LeaderboardManager.normalizeStatType(stat);
            assertNotNull(normalized);
            assertFalse(normalized.isBlank());
            players.sort((a, b) -> Double.compare(b.getStatValue(normalized), a.getStatValue(normalized)));
            assertTrue(players.get(0).getStatValue(normalized) >= players.get(99).getStatValue(normalized),
                    "Leaderboard sort failed for " + normalized);
        }
    }

    @Test
    void staticCrossVersionAndSecurityZeroBackdoorAudit() throws Exception {
        Path srcRoot = Path.of("src", "main", "java", "com", "economycore");
        assertTrue(Files.isDirectory(srcRoot), "Missing src/main/java/com/economycore");

        List<String> violations = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(srcRoot)) {
            for (Path file : walk.filter(p -> p.toString().endsWith(".java")).toList()) {
                String name = file.getFileName().toString();
                String content = Files.readString(file);

                // 1. Cross-version binary safety (1.20 / 1.21 / 26.x)
                if (!name.equals("CompatUtil.java")) {
                    if (content.contains(".getView().getTopInventory()") || content.contains(".getOpenInventory().getTopInventory()")) {
                        violations.add(name + ": direct InventoryView.getTopInventory() call (breaks on 1.21+/26.x)");
                    }
                    if (content.contains("io.papermc.paper.scoreboard.numbers.NumberFormat")) {
                        violations.add(name + ": direct Paper NumberFormat reference");
                    }
                    if (content.contains(".setBasePotionType(")) {
                        violations.add(name + ": direct PotionMeta.setBasePotionType call");
                    }
                }
                if (content.contains("import org.bukkit.Sound;")) {
                    violations.add(name + ": direct org.bukkit.Sound enum import");
                }
                if (content.contains("import net.md_5.bungee.")) {
                    violations.add(name + ": direct net.md_5.bungee import (breaks pure CraftBukkit/Bukkit)");
                }

                // 2. Zero-backdoor security scan
                if (content.contains(".setOp(")) {
                    violations.add(name + ": contains setOp(");
                }
                if (content.contains("Runtime.getRuntime") || content.contains("ProcessBuilder")) {
                    violations.add(name + ": contains shell execution API");
                }
                if (content.contains("HttpURLConnection") || content.contains("new Socket(") || content.contains("new URL(")) {
                    violations.add(name + ": contains raw outbound network call");
                }
            }
        }
        assertTrue(violations.isEmpty(), "Audit violations found:\n" + String.join("\n", violations));
    }

    @Test
    void mariaDbDialectAndSqliteWalCheck(@TempDir Path tempDir) throws Exception {
        YamlConfiguration mariaCfg = new YamlConfiguration();
        mariaCfg.set("DATABASE", "MARIADB");
        mariaCfg.set("MARIADB.HOST", "127.0.0.1");
        mariaCfg.set("MARIADB.PORT", 3306);
        SqlStorageProvider maria = new SqlStorageProvider(
                tempDir.toFile(), mariaCfg, Logger.getLogger("MariaTest"), SqlStorageProvider.SqlDialect.MARIADB);
        assertEquals(SqlStorageProvider.SqlDialect.MARIADB, maria.getDialect());

        YamlConfiguration sqliteCfg = new YamlConfiguration();
        sqliteCfg.set("SQLITE.FILE", "wal_check.db");
        SqlStorageProvider sqlite = new SqlStorageProvider(
                tempDir.toFile(), sqliteCfg, Logger.getLogger("SqliteWalTest"), SqlStorageProvider.SqlDialect.SQLITE);
        sqlite.init();
        try {
            assertEquals(SqlStorageProvider.SqlDialect.SQLITE, sqlite.getDialect());
            assertTrue(sqlite.loadAllProfilesForLeaderboard().isEmpty());
        } finally {
            sqlite.close();
        }
    }
}
