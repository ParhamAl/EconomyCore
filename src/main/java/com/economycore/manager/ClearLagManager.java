package com.economycore.manager;

import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.model.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Folia-safe ClearLag manager: on Folia, sweeps entities around online players via EntityScheduler
 * instead of calling world.getEntities() on the GlobalRegionScheduler.
 */
public final class ClearLagManager {

    private final ConfigManager configManager;
    private final ProfileManager profileManager;
    private final LanguageManager languageManager;
    private final TaskScheduler scheduler;
    private volatile int countdown;

    public ClearLagManager(ConfigManager configManager, ProfileManager profileManager,
                           LanguageManager languageManager, TaskScheduler scheduler) {
        this.configManager = configManager;
        this.profileManager = profileManager;
        this.languageManager = languageManager;
        this.scheduler = scheduler;
    }

    public void startTask() {
        countdown = Math.max(30, configManager.config().getInt("CLEAR-LAG.INTERVAL-SECONDS", 300));
        scheduler.runGlobalTimer(() -> {
            if (!configManager.config().getBoolean("CLEAR-LAG.ENABLED", true)) return;
            countdown--;
            if (countdown == 60 || countdown == 30 || countdown == 15 || countdown == 10 || (countdown <= 5 && countdown > 0)) {
                broadcastCountdown(countdown);
            }
            if (countdown <= 0) {
                countdown = Math.max(30, configManager.config().getInt("CLEAR-LAG.INTERVAL-SECONDS", 300));
                clearNow();
            }
        }, 20L, 20L);
    }

    private void broadcastCountdown(int seconds) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerProfile prof = profileManager.getProfile(p);
            if (prof.getSetting("CLEAR_ENTITIES_MESSAGES")) {
                languageManager.send(p, "CLEAR-LAG.COUNTDOWN", "seconds", seconds);
            }
        }
    }

    public void clearNow() {
        boolean clearItems = configManager.config().getBoolean("CLEAR-LAG.ITEMS", true);
        boolean clearMonsters = configManager.config().getBoolean("CLEAR-LAG.MONSTERS", false);
        boolean clearAnimals = configManager.config().getBoolean("CLEAR-LAG.ANIMALS", false);
        boolean clearMinecarts = configManager.config().getBoolean("CLEAR-LAG.MINECARTS", false);
        List<String> excludedWorlds = configManager.config().getStringList("CLEAR-LAG.EXCLUDED-WORLDS");

        if (TaskScheduler.isFolia()) {
            // Folia-safe: sweep around each online player on their own region thread
            AtomicInteger total = new AtomicInteger(0);
            Set<UUID> visited = java.util.concurrent.ConcurrentHashMap.newKeySet();
            for (Player p : Bukkit.getOnlinePlayers()) {
                scheduler.runEntity(p, () -> {
                    if (!p.isOnline()) return;
                    if (excludedWorlds.stream().anyMatch(w -> w.equalsIgnoreCase(p.getWorld().getName()))) return;
                    for (Entity e : p.getNearbyEntities(96, 96, 96)) {
                        if (shouldRemove(e, clearItems, clearMonsters, clearAnimals, clearMinecarts) && visited.add(e.getUniqueId())) {
                            e.remove();
                            total.incrementAndGet();
                        }
                    }
                });
            }
            scheduler.runGlobalLater(() -> broadcastCleared(total.get()), 20L);
            return;
        }

        int removed = 0;
        for (World w : Bukkit.getWorlds()) {
            if (excludedWorlds.stream().anyMatch(ex -> ex.equalsIgnoreCase(w.getName()))) continue;
            for (Entity e : w.getEntities()) {
                if (shouldRemove(e, clearItems, clearMonsters, clearAnimals, clearMinecarts)) {
                    e.remove();
                    removed++;
                }
            }
        }
        broadcastCleared(removed);
    }

    private boolean shouldRemove(Entity e, boolean items, boolean monsters, boolean animals, boolean minecarts) {
        if (e instanceof Player || e.getCustomName() != null) return false;
        if (items && e instanceof Item) return true;
        if (monsters && e instanceof Monster) return true;
        if (animals && e instanceof Animals) return true;
        return minecarts && e instanceof Minecart;
    }

    private void broadcastCleared(int total) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerProfile prof = profileManager.getProfile(p);
            if (prof.getSetting("CLEAR_ENTITIES_MESSAGES")) {
                languageManager.send(p, "CLEAR-LAG.SUCCESS", "total", total);
            }
        }
    }
}
