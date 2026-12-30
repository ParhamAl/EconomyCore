package com.economycore.manager;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import com.economycore.model.CuboidArea;
import com.economycore.model.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ShardAfkManager {

    private final ConfigManager configManager;
    private final CuboidManager cuboidManager;
    private final EconomyManager economyManager;
    private final ProfileManager profileManager;
    private final LanguageManager languageManager;
    private final SoundManager soundManager;
    private final TaskScheduler scheduler;

    private final Map<UUID, Integer> afkTimers = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> everywhereTimers = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastActivity = new ConcurrentHashMap<>();
    private volatile long nextKeyallAt;

    public void recordActivity(UUID uuid) {
        if (uuid != null) {
            lastActivity.put(uuid, System.currentTimeMillis());
        }
    }

    public void removePlayer(UUID uuid) {
        if (uuid != null) {
            afkTimers.remove(uuid);
            everywhereTimers.remove(uuid);
            lastActivity.remove(uuid);
        }
    }

    public ShardAfkManager(ConfigManager configManager, CuboidManager cuboidManager,
                           EconomyManager economyManager, ProfileManager profileManager,
                           LanguageManager languageManager, SoundManager soundManager, TaskScheduler scheduler) {
        this.configManager = configManager;
        this.cuboidManager = cuboidManager;
        this.economyManager = economyManager;
        this.profileManager = profileManager;
        this.languageManager = languageManager;
        this.soundManager = soundManager;
        this.scheduler = scheduler;
    }

    public void startTasks() {
        long keyallInterval = Math.max(60L, configManager.config().getLong("KEYALL.INTERVAL-SECONDS", 3600L));
        nextKeyallAt = System.currentTimeMillis() + keyallInterval * 1000L;

        scheduler.runGlobalTimer(this::tickSecond, 20L, 20L);
    }

    private void tickSecond() {
        int afkInterval = Math.max(10, configManager.config().getInt("AFK.INTERVAL-SECONDS", 60));
        long afkBaseAmount = Math.max(1L, configManager.config().getLong("AFK.SHARDS-PER-INTERVAL", 1L));
        int everywhereInterval = Math.max(10, configManager.config().getInt("SHARDS.EVERYWHERE-INTERVAL-SECONDS", 300));
        List<String> excludedWorlds = configManager.config().getStringList("SHARDS.EXCLUDED-WORLDS");
        boolean autoAfkEnabled = configManager.config().getBoolean("AFK-SYSTEM.ENABLED", true);
        long autoAfkMs = Math.max(30L, configManager.config().getLong("AFK-SYSTEM.TIME", 180L)) * 1000L;
        List<CuboidArea> afkAreas = cuboidManager.getByType(CuboidArea.AreaType.AFK);
        long now = System.currentTimeMillis();

        for (Player p : Bukkit.getOnlinePlayers()) {
            scheduler.runEntity(p, () -> {
                if (!p.isOnline()) return;
                PlayerProfile prof = profileManager.getProfile(p);
                lastActivity.putIfAbsent(p.getUniqueId(), now);

                // Check booster expiration
                if (prof.getBoosterExpiresAt() > 0 && !prof.hasActiveBooster()) {
                    prof.setBoosterExpiresAt(0L);
                    languageManager.send(p, "SHARD-BOOSTER.EXPIRED");
                }

                long boosterMult = prof.hasActiveBooster() ? Math.max(1L, configManager.config().getLong("SHARDS.BOOSTER-MULTIPLIER", 4L)) : 1L;

                // AFK Cuboid Shard earning
                if (cuboidManager.isInType(p.getLocation(), CuboidArea.AreaType.AFK)) {
                    int left = afkTimers.compute(p.getUniqueId(), (k, v) -> v == null ? afkInterval - 1 : v - 1);
                    if (left <= 0) {
                        long reward = afkBaseAmount * boosterMult;
                        economyManager.addShards(p.getUniqueId(), reward, "AFK_SHARD", "AFK", "AFK zone reward");
                        soundManager.play(p, "SHARDS.EARN");
                        if (prof.getSetting("HOTBAR_MESSAGES")) {
                            String msg = configManager.config().getString("SHARDS.RECEIVED", "&#A303F9+%amount% Shard")
                                    .replace("%amount%", String.valueOf(reward));
                            ColorUtil.sendActionBar(p, msg);
                        }
                        afkTimers.put(p.getUniqueId(), afkInterval);
                    } else if (prof.getSetting("HOTBAR_MESSAGES")) {
                        String msg = configManager.config().getString("SHARDS.COUNTDOWN", "&7Next shard in &#A303F9%time%s")
                                .replace("%time%", String.valueOf(left));
                        ColorUtil.sendActionBar(p, msg);
                    }
                } else {
                    afkTimers.remove(p.getUniqueId());
                    // Auto-move inactive players inside SPAWN cuboid to AFK area
                    if (autoAfkEnabled && !afkAreas.isEmpty()
                            && cuboidManager.isInType(p.getLocation(), CuboidArea.AreaType.SPAWN)) {
                        long idleMs = now - lastActivity.getOrDefault(p.getUniqueId(), now);
                        if (idleMs >= autoAfkMs) {
                            lastActivity.put(p.getUniqueId(), now);
                            org.bukkit.Location targetAfk = afkAreas.get(0).getTeleportPoint();
                            if (targetAfk != null) {
                                scheduler.teleportSafe(p, targetAfk).thenAccept(ok -> {
                                    if (ok) {
                                        soundManager.play(p, "TELEPORT.SUCCESS");
                                        languageManager.send(p, "AFK.MOVED-FROM-SPAWN");
                                    }
                                });
                            }
                            return;
                        }
                    }
                    // Shards Everywhere permission-based earning
                    if (excludedWorlds.stream().noneMatch(w -> w.equalsIgnoreCase(p.getWorld().getName()))) {
                        long everyAmt = getEverywhereShardAmount(p);
                        if (everyAmt > 0) {
                            int left = everywhereTimers.compute(p.getUniqueId(), (k, v) -> v == null ? everywhereInterval - 1 : v - 1);
                            if (left <= 0) {
                                long reward = everyAmt * boosterMult;
                                economyManager.addShards(p.getUniqueId(), reward, "EVERYWHERE_SHARD", "SERVER", "Shards everywhere");
                                soundManager.play(p, "SHARDS.EARN");
                                everywhereTimers.put(p.getUniqueId(), everywhereInterval);
                            }
                        }
                    }
                }
            });
        }

        // Key-All Timer
        if (configManager.config().getBoolean("KEYALL.ENABLED", true) && System.currentTimeMillis() >= nextKeyallAt) {
            triggerKeyall();
        }
    }

    public void triggerKeyall() {
        long intervalSec = Math.max(60L, configManager.config().getLong("KEYALL.INTERVAL-SECONDS", 3600L));
        nextKeyallAt = System.currentTimeMillis() + intervalSec * 1000L;
        List<String> commands = configManager.config().getStringList("KEYALL.COMMANDS");
        String broadcast = configManager.config().getString("KEYALL.BROADCAST", "&#00A4FC⌛ &fKeyall rewards have been distributed!");
        if (!broadcast.isBlank()) {
            Bukkit.broadcastMessage(ColorUtil.colorize(broadcast));
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            for (String cmd : commands) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("{player}", p.getName()).replace("%player%", p.getName()));
            }
        }
    }

    public String getKeyallCountdownFormatted() {
        long rem = Math.max(0L, (nextKeyallAt - System.currentTimeMillis()) / 1000L);
        return NumberFormatUtil.formatDuration(rem);
    }

    public long getEverywhereShardAmount(Player player) {
        for (long i = 20; i >= 1; i--) {
            String perm = "economy.shards.everywhere." + i;
            if (player.isPermissionSet(perm) && player.hasPermission(perm)) {
                return i;
            }
        }
        return 0L;
    }

    public long getKillShardAmount(Player killer) {
        long base = configManager.config().getLong("SHARDS.KILL-REWARD", 1L);
        for (long i = 50; i >= 1; i--) {
            String perm = "economy.shards.kill." + i;
            if (killer.isPermissionSet(perm) && killer.hasPermission(perm)) {
                base = i;
                break;
            }
        }
        return base;
    }

    public boolean activateBooster(Player player) {
        PlayerProfile prof = profileManager.getProfile(player);
        if (prof.hasActiveBooster()) {
            soundManager.play(player, "BOOSTER.ERROR");
            languageManager.send(player, "SHARD-BOOSTER.ALREADY-ACTIVATED");
            return false;
        }
        long hours = Math.max(1L, configManager.config().getLong("SHARDS.BOOSTER-HOURS", 24L));
        prof.setBoosterExpiresAt(System.currentTimeMillis() + hours * 3_600_000L);
        prof.markDirty();
        soundManager.play(player, "BOOSTER.SUCCESS");
        languageManager.send(player, "SHARD-BOOSTER.ACTIVATED");
        return true;
    }
}
