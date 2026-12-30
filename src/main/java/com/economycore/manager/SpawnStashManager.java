package com.economycore.manager;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import com.economycore.compat.TaskScheduler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Staff anti-cheater utility (/spawnstash 1-5) that spawns realistic bait stashes
 * underground and alerts online staff when a player opens a tracked bait container.
 */
public final class SpawnStashManager {

    private final TaskScheduler scheduler;
    private final Set<String> trackedContainers = ConcurrentHashMap.newKeySet();

    public SpawnStashManager(TaskScheduler scheduler) {
        this.scheduler = scheduler;
    }

    public void spawnStash(Location center, int type) {
        if (center == null || center.getWorld() == null) return;
        int clamped = Math.max(1, Math.min(5, type));
        scheduler.runLocation(center, () -> {
            World w = center.getWorld();
            int bx = center.getBlockX();
            int by = center.getBlockY();
            int bz = center.getBlockZ();

            Material wall = switch (clamped) {
                case 2 -> Material.COBBLESTONE;
                case 3 -> Material.STONE_BRICKS;
                case 4 -> Material.OAK_PLANKS;
                case 5 -> Material.OBSIDIAN;
                default -> CompatUtil.matchMaterial("DEEPSLATE", Material.STONE);
            };

            // Carve small 5x4x5 underground room
            for (int x = -2; x <= 2; x++) {
                for (int y = -1; y <= 3; y++) {
                    for (int z = -2; z <= 2; z++) {
                        Block b = w.getBlockAt(bx + x, by + y, bz + z);
                        boolean isShell = (x == -2 || x == 2 || y == -1 || y == 3 || z == -2 || z == 2);
                        b.setType(isShell ? wall : Material.AIR, false);
                    }
                }
            }

            // Place bait chests
            Block chestBlock = w.getBlockAt(bx, by, bz - 1);
            chestBlock.setType(Material.CHEST, false);
            track(chestBlock.getLocation());
            if (chestBlock.getState() instanceof Chest chest) {
                populateBait(chest.getInventory(), clamped);
            }

            if (clamped >= 2) {
                Block chest2 = w.getBlockAt(bx + 1, by, bz - 1);
                chest2.setType(Material.CHEST, false);
                track(chest2.getLocation());
                if (chest2.getState() instanceof Chest c2) {
                    populateBait(c2.getInventory(), clamped);
                }
            }

            if (clamped >= 3) {
                Block shulker = w.getBlockAt(bx - 1, by, bz - 1);
                shulker.setType(CompatUtil.matchMaterial("PURPLE_SHULKER_BOX", Material.CHEST), false);
                track(shulker.getLocation());
            }

            w.getBlockAt(bx, by, bz + 1).setType(Material.TORCH, false);
            if (clamped == 4) {
                w.getBlockAt(bx - 1, by, bz).setType(Material.HOPPER, false);
                w.getBlockAt(bx + 1, by, bz).setType(Material.CRAFTING_TABLE, false);
            }
        });
    }

    private void populateBait(Inventory inv, int type) {
        inv.addItem(new ItemStack(Material.DIAMOND, type * 4));
        inv.addItem(new ItemStack(Material.GOLDEN_APPLE, type * 2));
        if (type >= 3) {
            inv.addItem(new ItemStack(CompatUtil.matchMaterial("NETHERITE_INGOT", Material.DIAMOND), 2));
            inv.addItem(new ItemStack(Material.TOTEM_OF_UNDYING, 1));
        }
        if (type >= 4) {
            inv.addItem(new ItemStack(Material.SUGAR_CANE, 32));
        }
        if (type == 5) {
            inv.addItem(new ItemStack(Material.END_CRYSTAL, 16));
            inv.addItem(new ItemStack(Material.RESPAWN_ANCHOR, 4));
        }
    }

    private void track(Location loc) {
        trackedContainers.add(key(loc));
    }

    public void checkContainerOpen(Player player, Location loc) {
        if (loc == null || player.hasPermission("economy.admin")) return;
        String k = key(loc);
        if (trackedContainers.remove(k)) {
            String msg = ColorUtil.colorize("&#FC0000[Anti-Cheater] &e" + player.getName()
                    + " &fopened a bait stash at &b" + loc.getWorld().getName()
                    + " " + loc.getBlockX() + " " + loc.getBlockY() + " " + loc.getBlockZ());
            for (Player staff : Bukkit.getOnlinePlayers()) {
                if (staff.hasPermission("economy.admin")) {
                    staff.sendMessage(msg);
                }
            }
            Bukkit.getLogger().warning("[EconomyCore] Bait stash opened by " + player.getName() + " at " + k);
        }
    }

    private String key(Location loc) {
        return loc.getWorld().getName() + ":" + loc.getBlockX() + ":" + loc.getBlockY() + ":" + loc.getBlockZ();
    }
}
