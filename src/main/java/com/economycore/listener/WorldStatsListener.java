package com.economycore.listener;

import com.economycore.compat.ColorUtil;
import com.economycore.config.ConfigManager;
import com.economycore.config.SoundManager;
import com.economycore.gui.MarketGuis;
import com.economycore.manager.CuboidManager;
import com.economycore.manager.ProfileManager;
import com.economycore.manager.ShardAfkManager;
import com.economycore.manager.SpawnStashManager;
import com.economycore.manager.TeleportManager;
import com.economycore.model.CuboidArea;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class WorldStatsListener implements Listener {

    private final ProfileManager profileManager;
    private final CuboidManager cuboidManager;
    private final TeleportManager teleportManager;
    private final SpawnStashManager spawnStashManager;
    private ConfigManager configManager;
    private ShardAfkManager shardAfkManager;
    private MarketGuis marketGuis;
    private SoundManager soundManager;
    private final NamespacedKey spawnerTypeKey;
    private final NamespacedKey npcTypeKey;
    private final Map<UUID, Long> portalCooldowns = new ConcurrentHashMap<>();

    public WorldStatsListener(Plugin plugin, ProfileManager profileManager, CuboidManager cuboidManager,
                              TeleportManager teleportManager, SpawnStashManager spawnStashManager) {
        this.profileManager = profileManager;
        this.cuboidManager = cuboidManager;
        this.teleportManager = teleportManager;
        this.spawnStashManager = spawnStashManager;
        this.spawnerTypeKey = new NamespacedKey(plugin, "ec_spawner_type");
        this.npcTypeKey = new NamespacedKey(plugin, "ec_npc_type");
    }

    public void setExtras(ConfigManager configManager, ShardAfkManager shardAfkManager,
                          MarketGuis marketGuis, SoundManager soundManager) {
        this.configManager = configManager;
        this.shardAfkManager = shardAfkManager;
        this.marketGuis = marketGuis;
        this.soundManager = soundManager;
    }

    public NamespacedKey getNpcTypeKey() {
        return npcTypeKey;
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        profileManager.getProfile(event.getPlayer()).incrementBlocksPlaced();
        if (event.getBlockPlaced().getType() == Material.SPAWNER) {
            ItemStack item = event.getItemInHand();
            ItemMeta meta = item != null ? item.getItemMeta() : null;
            if (meta != null && meta.getPersistentDataContainer().has(spawnerTypeKey, PersistentDataType.STRING)) {
                String typeName = meta.getPersistentDataContainer().get(spawnerTypeKey, PersistentDataType.STRING);
                if (typeName != null && event.getBlockPlaced().getState() instanceof CreatureSpawner cs) {
                    try {
                        cs.setSpawnedType(EntityType.valueOf(typeName.toUpperCase()));
                        cs.update(true);
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        profileManager.getProfile(event.getPlayer()).incrementBlocksBroken();
    }

    @EventHandler
    public void onMobDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer != null && !(event.getEntity() instanceof Player)) {
            profileManager.getProfile(killer).incrementMobsKilled();
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) return;
        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }
        Player player = event.getPlayer();
        if (shardAfkManager != null) {
            shardAfkManager.recordActivity(player.getUniqueId());
        }

        // Spawn End Portal -> AFK Area shortcut
        if (configManager != null && configManager.config().getBoolean("AFK-SYSTEM.END-PORTAL-TO-AFK", true)
                && event.getTo().getBlock().getType() == Material.END_PORTAL
                && cuboidManager.isInType(event.getTo(), CuboidArea.AreaType.SPAWN)) {
            List<CuboidArea> afks = cuboidManager.getByType(CuboidArea.AreaType.AFK);
            if (!afks.isEmpty()) {
                long now = System.currentTimeMillis();
                long last = portalCooldowns.getOrDefault(player.getUniqueId(), 0L);
                if (now - last > 5000L) {
                    portalCooldowns.put(player.getUniqueId(), now);
                    teleportManager.teleportWithWarmup(player, afks.get(0).getTeleportPoint(), true);
                    return;
                }
            }
        }

        CuboidArea portal = cuboidManager.findAreaAt(event.getTo(), CuboidArea.AreaType.RTP_PORTAL);
        if (portal != null) {
            long now = System.currentTimeMillis();
            long last = portalCooldowns.getOrDefault(player.getUniqueId(), 0L);
            if (now - last > 5000L) {
                portalCooldowns.put(player.getUniqueId(), now);
                World w = Bukkit.getWorld(portal.getTargetWorld());
                if (w != null) teleportManager.randomTeleport(player, w, false);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        Block clicked = event.getClickedBlock();
        if (clicked == null) return;

        // Selection wand for cuboids & portals
        if (cuboidManager.isWand(event.getItem()) && player.hasPermission("economy.admin")) {
            event.setCancelled(true);
            if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
                cuboidManager.setPos1(player.getUniqueId(), clicked.getLocation());
                if (soundManager != null) soundManager.play(player, "MENUS.BUTTON-CLICK");
                player.sendMessage(ColorUtil.colorize("&aYou have selected first location (&b"
                        + clicked.getX() + ", " + clicked.getY() + ", " + clicked.getZ() + "&a)."));
            } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                cuboidManager.setPos2(player.getUniqueId(), clicked.getLocation());
                if (soundManager != null) soundManager.play(player, "MENUS.BUTTON-CLICK");
                player.sendMessage(ColorUtil.colorize("&aYou have selected second location (&b"
                        + clicked.getX() + ", " + clicked.getY() + ", " + clicked.getZ() + "&a)."));
            }
            return;
        }

        if (!event.isCancelled()) {
            spawnStashManager.checkContainerOpen(player, clicked.getLocation());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onNpcInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Entity clicked = event.getRightClicked();
        String npcType = clicked.getPersistentDataContainer().get(npcTypeKey, PersistentDataType.STRING);
        if ("BILLFORD".equalsIgnoreCase(npcType)) {
            event.setCancelled(true);
            if (marketGuis != null) {
                marketGuis.openBillford(event.getPlayer());
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onNpcDamage(EntityDamageEvent event) {
        if (event.getEntity().getPersistentDataContainer().has(npcTypeKey, PersistentDataType.STRING)) {
            event.setCancelled(true);
        }
    }
}
