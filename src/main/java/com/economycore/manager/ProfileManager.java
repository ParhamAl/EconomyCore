package com.economycore.manager;

import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.model.PlayerProfile;
import com.economycore.storage.StorageProvider;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ProfileManager {

    private final StorageProvider storage;
    private final TaskScheduler scheduler;
    private final ConfigManager configManager;
    private final Map<UUID, PlayerProfile> onlineProfiles = new ConcurrentHashMap<>();
    private final Map<String, UUID> nameToUuid = new ConcurrentHashMap<>();

    public ProfileManager(StorageProvider storage, TaskScheduler scheduler, ConfigManager configManager) {
        this.storage = storage;
        this.scheduler = scheduler;
        this.configManager = configManager;
    }

    public void startTasks() {
        long saveInterval = Math.max(60L, configManager.config().getLong("PROFILES.AUTO-SAVE-SECONDS", 300L)) * 20L;
        scheduler.runAsyncTimer(this::saveDirtyProfiles, saveInterval, saveInterval);
        scheduler.runAsyncTimer(() -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                PlayerProfile prof = onlineProfiles.get(p.getUniqueId());
                if (prof != null) {
                    prof.incrementPlaytime(1L);
                }
            }
        }, 20L, 20L);
    }

    public PlayerProfile getProfile(UUID uuid) {
        return onlineProfiles.get(uuid);
    }

    public PlayerProfile getProfile(Player player) {
        if (player == null) return null;
        return onlineProfiles.computeIfAbsent(player.getUniqueId(), u -> {
            PlayerProfile p = new PlayerProfile(u, player.getName());
            p.setMoney(configManager.config().getDouble("ECONOMY.STARTING-BALANCE", 0.0));
            return p;
        });
    }

    public PlayerProfile loadOrCreate(UUID uuid, String username) {
        PlayerProfile existing = storage.loadProfile(uuid);
        if (existing == null) {
            existing = new PlayerProfile(uuid, username);
            existing.setMoney(configManager.config().getDouble("ECONOMY.STARTING-BALANCE", 0.0));
            existing.setShards(configManager.config().getLong("SHARDS.STARTING-SHARDS", 0L));
            storage.saveProfile(existing);
        } else if (username != null && !username.equals(existing.getUsername())) {
            existing.setUsername(username);
        }
        onlineProfiles.put(uuid, existing);
        nameToUuid.put(existing.getUsername().toLowerCase(), uuid);
        return existing;
    }

    public PlayerProfile loadOffline(UUID uuid) {
        PlayerProfile online = onlineProfiles.get(uuid);
        if (online != null) {
            return online;
        }
        return storage.loadProfile(uuid);
    }

    public PlayerProfile loadOfflineByName(String name) {
        if (name == null || name.isBlank()) return null;
        UUID cached = nameToUuid.get(name.toLowerCase());
        if (cached != null && onlineProfiles.containsKey(cached)) {
            return onlineProfiles.get(cached);
        }
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return getProfile(online);
        }
        return storage.loadProfileByName(name);
    }

    public void unloadAndSave(UUID uuid) {
        PlayerProfile profile = onlineProfiles.remove(uuid);
        if (profile != null) {
            scheduler.runAsync(() -> storage.saveProfile(profile));
        }
    }

    public void saveProfileAsync(PlayerProfile profile) {
        if (profile != null) {
            scheduler.runAsync(() -> storage.saveProfile(profile));
        }
    }

    public void saveProfileSync(PlayerProfile profile) {
        if (profile != null) {
            storage.saveProfile(profile);
        }
    }

    public void saveDirtyProfiles() {
        for (PlayerProfile p : onlineProfiles.values()) {
            if (p.isDirty()) {
                storage.saveProfile(p);
            }
        }
    }

    public void saveAllSync() {
        for (PlayerProfile p : onlineProfiles.values()) {
            storage.saveProfile(p);
        }
    }

    public Collection<PlayerProfile> getOnlineProfiles() {
        return onlineProfiles.values();
    }

    public void wipeProfiles(boolean resetMoney, boolean resetShards, boolean resetHomes, boolean resetSellProgress) {
        for (PlayerProfile p : onlineProfiles.values()) {
            p.resetStats(resetMoney, resetShards, resetHomes, resetSellProgress);
        }
        scheduler.runAsync(() -> storage.wipeProfiles(resetMoney, resetShards, resetHomes, resetSellProgress));
    }

    public void transferData(PlayerProfile from, PlayerProfile to) {
        if (from == null || to == null || from.getUuid().equals(to.getUuid())) return;
        to.setMoney(to.getMoney() + from.getMoney());
        to.setShards(to.getShards() + from.getShards());
        to.setKills(to.getKills() + from.getKills());
        to.setDeaths(to.getDeaths() + from.getDeaths());
        to.setPlaytimeSeconds(to.getPlaytimeSeconds() + from.getPlaytimeSeconds());
        to.setBlocksPlaced(to.getBlocksPlaced() + from.getBlocksPlaced());
        to.setBlocksBroken(to.getBlocksBroken() + from.getBlocksBroken());
        to.setMobsKilled(to.getMobsKilled() + from.getMobsKilled());
        to.setKillStreak(Math.max(to.getKillStreak(), from.getKillStreak()));
        to.setHighestKillStreak(Math.max(to.getHighestKillStreak(), from.getHighestKillStreak()));
        to.setMoneySpent(to.getMoneySpent() + from.getMoneySpent());
        to.setMoneyMade(to.getMoneyMade() + from.getMoneyMade());
        from.getHomes().forEach((k, loc) -> to.getHomes().putIfAbsent(k, loc.clone()));
        from.getHomeNames().forEach((k, name) -> to.getHomeNames().putIfAbsent(k, name));
        from.getSellCategoryEarned().forEach((cat, val) -> to.addCategoryEarned(cat, val));
        from.getSellHistory().forEach((mat, entry) -> to.recordSell(mat, (int) Math.min(Integer.MAX_VALUE, entry.totalAmount()), entry.totalPrice()));
        to.markDirty();
        from.resetStats(true, true, true, true);
        saveProfileSync(from);
        saveProfileSync(to);
    }
}
