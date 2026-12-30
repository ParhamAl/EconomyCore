package com.economycore.manager;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CombatManager {

    private final ConfigManager configManager;
    private final TaskScheduler scheduler;
    private final Map<UUID, Long> combatExpiry = new ConcurrentHashMap<>();
    private final Map<UUID, Set<EnderPearl>> activePearls = new ConcurrentHashMap<>();

    public CombatManager(ConfigManager configManager, TaskScheduler scheduler) {
        this.configManager = configManager;
        this.scheduler = scheduler;
    }

    public void startTask() {
        scheduler.runAsyncTimer(() -> {
            long now = System.currentTimeMillis();
            String fmt = configManager.config().getString("COMBAT-MANAGER.ACTION-BAR", "&fCombat: &b${time}s");
            for (Map.Entry<UUID, Long> e : combatExpiry.entrySet()) {
                long remMs = e.getValue() - now;
                if (remMs <= 0) {
                    combatExpiry.remove(e.getKey());
                    continue;
                }
                Player p = Bukkit.getPlayer(e.getKey());
                if (p != null && p.isOnline()) {
                    long secs = (long) Math.ceil(remMs / 1000.0);
                    ColorUtil.sendActionBar(p, fmt.replace("${time}", String.valueOf(secs)).replace("{time}", String.valueOf(secs)));
                }
            }
        }, 10L, 10L);
    }

    public boolean isEnabled() {
        return configManager.config().getBoolean("COMBAT-MANAGER.ENABLED", true);
    }

    public void tag(Player player) {
        if (!isEnabled() || player == null || player.hasPermission("economy.combat.bypass")) {
            return;
        }
        long durationMs = Math.max(1L, configManager.config().getLong("COMBAT-MANAGER.COOLDOWN-SECONDS", 16L)) * 1000L;
        combatExpiry.put(player.getUniqueId(), System.currentTimeMillis() + durationMs);
    }

    public boolean isInCombat(UUID uuid) {
        Long exp = combatExpiry.get(uuid);
        if (exp == null) return false;
        if (exp <= System.currentTimeMillis()) {
            combatExpiry.remove(uuid);
            return false;
        }
        return true;
    }

    public long getRemainingSeconds(UUID uuid) {
        Long exp = combatExpiry.get(uuid);
        if (exp == null) return 0L;
        return Math.max(0L, (long) Math.ceil((exp - System.currentTimeMillis()) / 1000.0));
    }

    public void untag(UUID uuid) {
        combatExpiry.remove(uuid);
    }

    public boolean isCommandBlocked(String cmdLine) {
        if (cmdLine == null || cmdLine.isBlank()) return false;
        String base = cmdLine.trim().toLowerCase();
        if (base.startsWith("/")) base = base.substring(1);
        int sp = base.indexOf(' ');
        if (sp >= 0) base = base.substring(0, sp);
        List<String> blocked = configManager.config().getStringList("COMBAT-MANAGER.BLOCKED-COMMANDS");
        for (String b : blocked) {
            if (b.equalsIgnoreCase(base) || b.equalsIgnoreCase("/" + base)) {
                return true;
            }
        }
        return false;
    }

    public void trackPearl(Player owner, EnderPearl pearl) {
        activePearls.computeIfAbsent(owner.getUniqueId(), k -> Collections.newSetFromMap(new ConcurrentHashMap<>())).add(pearl);
    }

    public void destroyPearls(UUID ownerUuid) {
        Set<EnderPearl> set = activePearls.remove(ownerUuid);
        if (set == null) return;
        for (EnderPearl pearl : set) {
            if (pearl != null && pearl.isValid()) {
                scheduler.runEntity(pearl, pearl::remove);
            }
        }
    }
}
