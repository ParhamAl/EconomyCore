package com.economycore.model;

import org.bukkit.Location;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Core player profile storing economy, shards, stats, homes, all 22 DonutSMP settings,
 * sell multiplier progress across 9 categories, sell history, booster, and language.
 */
public final class PlayerProfile {

    public static final List<String> SELL_CATEGORIES = List.of(
            "CROPS", "ORES", "MOBS", "NATURAL", "ARMOR_AND_TOOLS", "FISH", "BOOK", "POTIONS", "BLOCKS"
    );

    public static final List<String> DEFAULT_SETTINGS = List.of(
            "PAY_ALERTS",
            "HOTBAR_MESSAGES",
            "CLEAR_ENTITIES_MESSAGES",
            "BOUNTY_ALERTS",
            "CHAINMAIL_ON_RESPAWN",
            "SCOREBOARD_VISIBILITY",
            "TPA_CONFIRM_MENUS",
            "LUNAR_TEAMMATES",
            "TPA_REQUESTS",
            "TPA_HERE_REQUESTS",
            "TEAM_INVITES",
            "PAYMENTS",
            "TEAM_CHAT",
            "DISABLE_MOB_SPAWN",
            "DISABLE_PHANTOM_SPAWN",
            "PAY_CONFIRM_MENUS",
            "TP_AUTO",
            "FAST_CRYSTALS",
            "WORTH_DISPLAY",
            "TOTEM_PARTICLES",
            "DESTROY_PEARL_ON_DEATH",
            "SELL_SHULKERS"
    );

    private final UUID uuid;
    private volatile String username;
    private volatile double money;
    private volatile long shards;
    private volatile int kills;
    private volatile int deaths;
    private volatile long playtimeSeconds;
    private volatile long blocksPlaced;
    private volatile long blocksBroken;
    private volatile long mobsKilled;
    private volatile int killStreak;
    private volatile int highestKillStreak;
    private volatile double moneySpent;
    private volatile double moneyMade;
    private volatile String language;
    private volatile long boosterExpiresAt;
    private volatile String teamName;
    private volatile boolean dirty;

    private final Map<String, Location> homes = new ConcurrentHashMap<>();
    private final Map<String, String> homeNames = new ConcurrentHashMap<>();
    private final Map<String, Boolean> settings = new ConcurrentHashMap<>();
    private final Map<String, Double> sellCategoryEarned = new ConcurrentHashMap<>();
    private final Map<String, SellHistoryEntry> sellHistory = new ConcurrentHashMap<>();
    private final Map<UUID, Long> shardKillCooldowns = new ConcurrentHashMap<>();

    public PlayerProfile(UUID uuid, String username) {
        this.uuid = uuid;
        this.username = username != null ? username : "Unknown";
        this.language = "";
        initDefaults();
    }

    private void initDefaults() {
        for (String key : DEFAULT_SETTINGS) {
            boolean def = switch (key) {
                case "TEAM_CHAT", "DISABLE_MOB_SPAWN", "DISABLE_PHANTOM_SPAWN", "TP_AUTO" -> false;
                default -> true;
            };
            settings.put(key, def);
        }
        for (String cat : SELL_CATEGORIES) {
            sellCategoryEarned.put(cat, 0.0);
        }
    }

    public UUID getUuid() { return uuid; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; markDirty(); }

    public double getMoney() { return money; }
    public void setMoney(double money) { this.money = Math.max(0.0, money); markDirty(); }
    public synchronized void addMoney(double amount) { this.money = Math.max(0.0, this.money + amount); markDirty(); }

    public long getShards() { return shards; }
    public void setShards(long shards) { this.shards = Math.max(0L, shards); markDirty(); }
    public synchronized void addShards(long amount) { this.shards = Math.max(0L, this.shards + amount); markDirty(); }

    public int getKills() { return kills; }
    public void setKills(int kills) { this.kills = Math.max(0, kills); markDirty(); }
    public void incrementKills() { this.kills++; this.killStreak++; if (this.killStreak > this.highestKillStreak) this.highestKillStreak = this.killStreak; markDirty(); }

    public int getDeaths() { return deaths; }
    public void setDeaths(int deaths) { this.deaths = Math.max(0, deaths); markDirty(); }
    public void incrementDeaths() { this.deaths++; this.killStreak = 0; markDirty(); }

    public long getPlaytimeSeconds() { return playtimeSeconds; }
    public void setPlaytimeSeconds(long playtimeSeconds) { this.playtimeSeconds = Math.max(0L, playtimeSeconds); markDirty(); }
    public void incrementPlaytime(long seconds) { this.playtimeSeconds += Math.max(0L, seconds); markDirty(); }

    public long getBlocksPlaced() { return blocksPlaced; }
    public void setBlocksPlaced(long blocksPlaced) { this.blocksPlaced = Math.max(0L, blocksPlaced); markDirty(); }
    public void incrementBlocksPlaced() { this.blocksPlaced++; markDirty(); }

    public long getBlocksBroken() { return blocksBroken; }
    public void setBlocksBroken(long blocksBroken) { this.blocksBroken = Math.max(0L, blocksBroken); markDirty(); }
    public void incrementBlocksBroken() { this.blocksBroken++; markDirty(); }

    public long getMobsKilled() { return mobsKilled; }
    public void setMobsKilled(long mobsKilled) { this.mobsKilled = Math.max(0L, mobsKilled); markDirty(); }
    public void incrementMobsKilled() { this.mobsKilled++; markDirty(); }

    public int getKillStreak() { return killStreak; }
    public void setKillStreak(int killStreak) { this.killStreak = Math.max(0, killStreak); markDirty(); }

    public int getHighestKillStreak() { return highestKillStreak; }
    public void setHighestKillStreak(int highestKillStreak) { this.highestKillStreak = Math.max(0, highestKillStreak); markDirty(); }

    public double getMoneySpent() { return moneySpent; }
    public void setMoneySpent(double moneySpent) { this.moneySpent = Math.max(0.0, moneySpent); markDirty(); }
    public void addMoneySpent(double amount) { this.moneySpent += Math.max(0.0, amount); markDirty(); }

    public double getMoneyMade() { return moneyMade; }
    public void setMoneyMade(double moneyMade) { this.moneyMade = Math.max(0.0, moneyMade); markDirty(); }
    public void addMoneyMade(double amount) { this.moneyMade += Math.max(0.0, amount); markDirty(); }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language == null ? "" : language; markDirty(); }

    public long getBoosterExpiresAt() { return boosterExpiresAt; }
    public void setBoosterExpiresAt(long boosterExpiresAt) { this.boosterExpiresAt = boosterExpiresAt; markDirty(); }
    public boolean hasActiveBooster() { return boosterExpiresAt > System.currentTimeMillis(); }
    public long getBoosterRemainingSeconds() {
        long rem = (boosterExpiresAt - System.currentTimeMillis()) / 1000L;
        return Math.max(0L, rem);
    }

    public String getTeamName() { return teamName; }
    public void setTeamName(String teamName) { this.teamName = teamName; }

    public boolean isDirty() { return dirty; }
    public void markDirty() { this.dirty = true; }
    public void clearDirty() { this.dirty = false; }

    public Map<String, Location> getHomes() { return homes; }
    public Map<String, String> getHomeNames() { return homeNames; }
    public String getHomeDisplayName(String slotKey) {
        if (slotKey == null) return "";
        String custom = homeNames.get(slotKey);
        return (custom != null && !custom.isBlank()) ? custom : "";
    }
    public void setHomeDisplayName(String slotKey, String displayName) {
        if (slotKey == null) return;
        if (displayName == null || displayName.isBlank()) {
            homeNames.remove(slotKey);
        } else {
            homeNames.put(slotKey, displayName.trim());
        }
        markDirty();
    }
    public String findHomeKeyByNameOrSlot(String query) {
        if (query == null || query.isBlank()) return null;
        String q = query.trim();
        if (homes.containsKey(q)) return q;
        for (Map.Entry<String, String> e : homeNames.entrySet()) {
            if (e.getValue() != null && e.getValue().equalsIgnoreCase(q) && homes.containsKey(e.getKey())) {
                return e.getKey();
            }
        }
        return null;
    }
    public void setHome(String name, Location loc) {
        if (name != null && loc != null) {
            homes.put(name, loc.clone());
            markDirty();
        }
    }
    public Location removeHome(String name) {
        Location removed = homes.remove(name);
        if (name != null) homeNames.remove(name);
        if (removed != null) markDirty();
        return removed;
    }

    public Map<String, Boolean> getSettings() { return settings; }
    public boolean getSetting(String key) {
        return settings.getOrDefault(key, true);
    }
    public void setSetting(String key, boolean value) {
        settings.put(key, value);
        markDirty();
    }
    public boolean toggleSetting(String key) {
        boolean next = !getSetting(key);
        settings.put(key, next);
        markDirty();
        return next;
    }

    public Map<String, Double> getSellCategoryEarned() { return sellCategoryEarned; }
    public double getCategoryEarned(String category) {
        return sellCategoryEarned.getOrDefault(category.toUpperCase(), 0.0);
    }
    public void addCategoryEarned(String category, double amount) {
        String key = category.toUpperCase();
        sellCategoryEarned.merge(key, Math.max(0.0, amount), Double::sum);
        markDirty();
    }

    public Map<String, SellHistoryEntry> getSellHistory() { return sellHistory; }
    public void recordSell(String materialKey, int amount, double totalPrice) {
        sellHistory.compute(materialKey, (k, existing) -> {
            if (existing == null) {
                return new SellHistoryEntry(materialKey, amount, totalPrice);
            }
            return new SellHistoryEntry(materialKey, existing.totalAmount() + amount, existing.totalPrice() + totalPrice);
        });
        markDirty();
    }

    public Map<UUID, Long> getShardKillCooldowns() { return shardKillCooldowns; }

    public double getStatValue(String statType) {
        if (statType == null) return 0;
        return switch (statType.toUpperCase()) {
            case "MONEY" -> money;
            case "SHARDS" -> shards;
            case "KILLS" -> kills;
            case "DEATHS" -> deaths;
            case "PLAYTIME" -> playtimeSeconds;
            case "BLOCKS_PLACED" -> blocksPlaced;
            case "BLOCKS_BROKEN" -> blocksBroken;
            case "MOBS_KILLED" -> mobsKilled;
            case "KILL_STREAK" -> killStreak;
            case "HIGHEST_KILL_STREAK" -> highestKillStreak;
            case "MONEY_SPENT" -> moneySpent;
            case "MONEY_MADE" -> moneyMade;
            default -> 0;
        };
    }

    public void resetStats(boolean resetMoney, boolean resetShards, boolean resetHomes, boolean resetSellProgress) {
        if (resetMoney) this.money = 0;
        if (resetShards) this.shards = 0;
        this.kills = 0;
        this.deaths = 0;
        this.playtimeSeconds = 0;
        this.blocksPlaced = 0;
        this.blocksBroken = 0;
        this.mobsKilled = 0;
        this.killStreak = 0;
        this.highestKillStreak = 0;
        this.moneySpent = 0;
        this.moneyMade = 0;
        if (resetHomes) {
            this.homes.clear();
            this.homeNames.clear();
        }
        if (resetSellProgress) {
            for (String cat : SELL_CATEGORIES) {
                sellCategoryEarned.put(cat, 0.0);
            }
            sellHistory.clear();
        }
        markDirty();
    }

    public Map<String, Object> toFlatMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("uuid", uuid.toString());
        map.put("username", username);
        map.put("money", money);
        map.put("shards", shards);
        return Collections.unmodifiableMap(map);
    }

    public record SellHistoryEntry(String materialKey, long totalAmount, double totalPrice) {}
}
