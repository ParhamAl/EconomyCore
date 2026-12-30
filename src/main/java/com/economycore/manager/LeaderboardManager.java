package com.economycore.manager;

import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.model.PlayerProfile;
import com.economycore.storage.StorageProvider;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class LeaderboardManager {

    public static final List<String> STAT_TYPES = List.of(
            "MONEY", "SHARDS", "KILLS", "DEATHS", "PLAYTIME",
            "BLOCKS_PLACED", "BLOCKS_BROKEN", "MOBS_KILLED",
            "KILL_STREAK", "HIGHEST_KILL_STREAK", "MONEY_SPENT", "MONEY_MADE"
    );

    private final StorageProvider storage;
    private final ConfigManager configManager;
    private final TaskScheduler scheduler;
    private final Map<String, List<LeaderboardEntry>> cached = new ConcurrentHashMap<>();
    private final Map<String, Map<UUID, Integer>> ranks = new ConcurrentHashMap<>();

    public LeaderboardManager(StorageProvider storage, ConfigManager configManager, TaskScheduler scheduler) {
        this.storage = storage;
        this.configManager = configManager;
        this.scheduler = scheduler;
    }

    public void startTask() {
        long intervalTicks = Math.max(30L, configManager.config().getLong("LEADERBOARDS.REFRESH-SECONDS", 120L)) * 20L;
        scheduler.runAsyncTimer(this::refreshAll, 40L, intervalTicks);
    }

    public void refreshAll() {
        List<PlayerProfile> profiles = storage.loadAllProfilesForLeaderboard();
        for (String type : STAT_TYPES) {
            List<PlayerProfile> copy = new ArrayList<>(profiles);
            copy.sort(Comparator.comparingDouble((PlayerProfile p) -> p.getStatValue(type)).reversed());
            List<LeaderboardEntry> entries = new ArrayList<>();
            Map<UUID, Integer> rankMap = new ConcurrentHashMap<>();
            for (int i = 0; i < copy.size(); i++) {
                PlayerProfile p = copy.get(i);
                int pos = i + 1;
                rankMap.put(p.getUuid(), pos);
                if (pos <= 50) {
                    entries.add(new LeaderboardEntry(p.getUuid(), p.getUsername(), p.getStatValue(type), pos));
                }
            }
            cached.put(type, entries);
            ranks.put(type, rankMap);
        }
    }

    public static String normalizeStatType(String raw) {
        if (raw == null || raw.isBlank()) return "MONEY";
        String clean = raw.replaceAll("([a-z])([A-Z])", "$1_$2").toUpperCase(Locale.ROOT);
        return switch (clean) {
            case "BAL", "BALANCE", "MONEY" -> "MONEY";
            case "SHARD", "SHARDS" -> "SHARDS";
            case "KILL", "KILLS" -> "KILLS";
            case "DEATH", "DEATHS" -> "DEATHS";
            case "PLAYTIME", "PLAY_TIME" -> "PLAYTIME";
            case "BLOCKSPLACED", "BLOCKS_PLACED" -> "BLOCKS_PLACED";
            case "BLOCKSBROKEN", "BLOCKS_BROKEN" -> "BLOCKS_BROKEN";
            case "MOBSKILLED", "MOBS_KILLED" -> "MOBS_KILLED";
            case "KILLSTREAK", "KILL_STREAK" -> "KILL_STREAK";
            case "HIGHESTKILLSTREAK", "HIGHEST_KILL_STREAK" -> "HIGHEST_KILL_STREAK";
            case "MONEYSPENT", "MONEY_SPENT" -> "MONEY_SPENT";
            case "MONEYMADE", "MONEY_MADE" -> "MONEY_MADE";
            default -> clean;
        };
    }

    public List<LeaderboardEntry> getTop(String statType) {
        return cached.getOrDefault(normalizeStatType(statType), Collections.emptyList());
    }

    public LeaderboardEntry getEntry(String statType, int position) {
        List<LeaderboardEntry> list = getTop(statType);
        if (position < 1 || position > list.size()) return null;
        return list.get(position - 1);
    }

    public int getRank(String statType, UUID uuid) {
        Map<UUID, Integer> map = ranks.get(normalizeStatType(statType));
        if (map == null) return 0;
        return map.getOrDefault(uuid, 0);
    }

    public record LeaderboardEntry(UUID uuid, String username, double value, int position) {}
}
