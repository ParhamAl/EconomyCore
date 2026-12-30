package com.economycore.listener;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.config.SoundManager;
import com.economycore.manager.CombatManager;
import com.economycore.manager.CuboidManager;
import com.economycore.manager.EnderChestManager;
import com.economycore.manager.ProfileManager;
import com.economycore.manager.ScoreboardTabManager;
import com.economycore.manager.ShardAfkManager;
import com.economycore.manager.TeleportManager;
import com.economycore.model.CuboidArea;
import com.economycore.model.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.Map;

public final class PlayerLifecycleListener implements Listener {

    private final ConfigManager configManager;
    private final ProfileManager profileManager;
    private final ScoreboardTabManager scoreboardTabManager;
    private final CombatManager combatManager;
    private final TeleportManager teleportManager;
    private final CuboidManager cuboidManager;
    private final SoundManager soundManager;
    private final TaskScheduler scheduler;
    private EnderChestManager enderChestManager;
    private ShardAfkManager shardAfkManager;

    public PlayerLifecycleListener(ConfigManager configManager, ProfileManager profileManager,
                                   ScoreboardTabManager scoreboardTabManager, CombatManager combatManager,
                                   TeleportManager teleportManager, CuboidManager cuboidManager,
                                   SoundManager soundManager, TaskScheduler scheduler) {
        this.configManager = configManager;
        this.profileManager = profileManager;
        this.scoreboardTabManager = scoreboardTabManager;
        this.combatManager = combatManager;
        this.teleportManager = teleportManager;
        this.cuboidManager = cuboidManager;
        this.soundManager = soundManager;
        this.scheduler = scheduler;
    }

    public void setEnderChestManager(EnderChestManager enderChestManager) {
        this.enderChestManager = enderChestManager;
    }

    public void setShardAfkManager(ShardAfkManager shardAfkManager) {
        this.shardAfkManager = shardAfkManager;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        scheduler.runAsync(() -> {
            profileManager.loadOrCreate(player.getUniqueId(), player.getName());
            scheduler.runEntity(player, () -> {
                scoreboardTabManager.updateScoreboard(player);
                for (Player online : Bukkit.getOnlinePlayers()) {
                    scheduler.runEntity(online, () -> scoreboardTabManager.updateTablist(online));
                }
                scheduler.runEntityLater(player, () -> {
                    if (player.isOnline()) {
                        scoreboardTabManager.updateScoreboard(player);
                        scoreboardTabManager.updateTablist(player);
                    }
                }, 20L);
                if (shardAfkManager != null) {
                    shardAfkManager.recordActivity(player.getUniqueId());
                }
                if (!player.hasPlayedBefore() && teleportManager.getPrimarySpawn() != null) {
                    scheduler.teleportSafe(player, teleportManager.getPrimarySpawn());
                }
            });
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (combatManager.isInCombat(player.getUniqueId()) && configManager.config().getBoolean("COMBAT-MANAGER.KILL-ON-LOGOUT", true)) {
            player.setHealth(0.0);
        }
        combatManager.untag(player.getUniqueId());
        teleportManager.cancelWarmup(player.getUniqueId());
        teleportManager.clearPlayerRequests(player.getUniqueId());
        scoreboardTabManager.remove(player.getUniqueId());
        if (shardAfkManager != null) shardAfkManager.removePlayer(player.getUniqueId());
        profileManager.unloadAndSave(player.getUniqueId());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        boolean respawnOnBed = configManager.config().getBoolean("RESPAWN.RESPAWN-ON-BED", true);
        if ((!respawnOnBed || (!event.isBedSpawn() && !event.isAnchorSpawn())) && teleportManager.getPrimarySpawn() != null) {
            event.setRespawnLocation(teleportManager.getPrimarySpawn());
        }
        PlayerProfile profile = profileManager.getProfile(player);
        if (configManager.config().getBoolean("RESPAWN.CHAINMAIL-KIT", true) && profile.getSetting("CHAINMAIL_ON_RESPAWN")) {
            scheduler.runEntityLater(player, () -> giveRespawnKit(player), 5L);
        }
    }

    private void giveRespawnKit(Player player) {
        List<Map<?, ?>> items = configManager.config().getMapList("RESPAWN.CHAINMAIL-ITEMS");
        if (items.isEmpty()) {
            player.getInventory().setHelmet(new ItemStack(Material.CHAINMAIL_HELMET));
            player.getInventory().setChestplate(new ItemStack(Material.CHAINMAIL_CHESTPLATE));
            player.getInventory().setLeggings(new ItemStack(Material.CHAINMAIL_LEGGINGS));
            player.getInventory().setBoots(new ItemStack(Material.CHAINMAIL_BOOTS));
            player.getInventory().addItem(new ItemStack(Material.STONE_SWORD), new ItemStack(Material.COOKED_BEEF, 16));
            return;
        }
        for (Map<?, ?> map : items) {
            Object matObj = map.get("MATERIAL");
            if (matObj == null) continue;
            Material mat = CompatUtil.matchMaterial(String.valueOf(matObj), null);
            if (mat == null) continue;
            int amt = map.get("AMOUNT") instanceof Number n ? Math.max(1, Math.min(64, n.intValue())) : 1;
            ItemStack stack = new ItemStack(mat, amt);
            if (map.get("NAME") != null) {
                ItemMeta meta = stack.getItemMeta();
                if (meta != null) {
                    meta.setDisplayName(ColorUtil.colorize(String.valueOf(map.get("NAME"))));
                    stack.setItemMeta(meta);
                }
            }
            String mname = mat.name();
            if (mname.endsWith("_HELMET")) player.getInventory().setHelmet(stack);
            else if (mname.endsWith("_CHESTPLATE")) player.getInventory().setChestplate(stack);
            else if (mname.endsWith("_LEGGINGS")) player.getInventory().setLeggings(stack);
            else if (mname.endsWith("_BOOTS")) player.getInventory().setBoots(stack);
            else player.getInventory().addItem(stack);
        }
    }

    // 6-row (54-slot) persistent Ender Chest support
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onOpenEnderChest(PlayerInteractEvent event) {
        if (!configManager.config().getBoolean("ENDERCHEST.SIX-ROWS", true)) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        if (event.getClickedBlock().getType() != Material.ENDER_CHEST) return;
        Player player = event.getPlayer();
        if (player.isSneaking()) return;
        event.setCancelled(true);
        if (enderChestManager != null) {
            enderChestManager.openEnderChest(player, player.getUniqueId(), player.getName());
        } else {
            player.openInventory(player.getEnderChest());
        }
    }

    // Spawn Double Jump
    @EventHandler
    public void onDoubleJump(PlayerToggleFlightEvent event) {
        if (!configManager.config().getBoolean("SPAWN.DOUBLE-JUMP", true)) return;
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) return;
        if (!cuboidManager.isInType(player.getLocation(), CuboidArea.AreaType.SPAWN)) return;
        event.setCancelled(true);
        player.setAllowFlight(false);
        Vector dir = player.getLocation().getDirection().multiply(1.15).setY(0.7);
        player.setVelocity(dir);
        soundManager.play(player, "SPAWN.SLIME-JUMP");
        scheduler.runEntityLater(player, () -> {
            if (player.isOnline() && cuboidManager.isInType(player.getLocation(), CuboidArea.AreaType.SPAWN)) {
                player.setAllowFlight(true);
            }
        }, 30L);
    }

    // Per-player mob/phantom spawn toggles
    @EventHandler(ignoreCancelled = true)
    public void onMobSpawn(CreatureSpawnEvent event) {
        if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CUSTOM) return;
        Entity entity = event.getEntity();
        boolean isPhantom = entity instanceof Phantom;
        double mobRadius = Math.max(8.0, configManager.config().getDouble("SETTINGS.MOB-SPAWN-RADIUS", 48.0));
        double phantomRadius = Math.max(8.0, configManager.config().getDouble("SETTINGS.PHANTOM-SPAWN-RADIUS", 40.0));
        double maxDistSq = isPhantom ? phantomRadius * phantomRadius : mobRadius * mobRadius;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getWorld() != entity.getWorld()) continue;
            if (p.getLocation().distanceSquared(entity.getLocation()) > maxDistSq) continue;
            PlayerProfile prof = profileManager.getProfile(p);
            if (isPhantom && prof.getSetting("DISABLE_PHANTOM_SPAWN")) {
                event.setCancelled(true);
                return;
            }
            if (!isPhantom && prof.getSetting("DISABLE_MOB_SPAWN") && event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL) {
                event.setCancelled(true);
                return;
            }
        }
    }
}
