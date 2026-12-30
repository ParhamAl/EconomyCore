package com.economycore.listener;

import com.economycore.compat.CompatUtil;
import com.economycore.config.ConfigManager;
import com.economycore.config.SoundManager;
import com.economycore.manager.AmethystToolManager;
import com.economycore.manager.SellManager;
import com.economycore.manager.ShardAfkManager;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Container;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Goat;
import org.bukkit.entity.MushroomCow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Powers all 6 Amethyst tools: Drill 3x3, Tree Chopper, Sell Axe, Shovel 3x3,
 * 27-water-draining Bucket (cow-milk safe!), and 4x Shard Booster.
 */
public final class AmethystToolListener implements Listener {

    private final AmethystToolManager toolManager;
    private final SellManager sellManager;
    private final ShardAfkManager shardAfkManager;
    private final SoundManager soundManager;
    private ConfigManager configManager;
    private final Set<UUID> activeBreaking = ConcurrentHashMap.newKeySet();

    public AmethystToolListener(AmethystToolManager toolManager, SellManager sellManager,
                                ShardAfkManager shardAfkManager, SoundManager soundManager) {
        this.toolManager = toolManager;
        this.sellManager = sellManager;
        this.shardAfkManager = shardAfkManager;
        this.soundManager = soundManager;
    }

    public void setConfigManager(ConfigManager configManager) {
        this.configManager = configManager;
    }

    private boolean isExcludedWorld(Player player) {
        if (configManager == null) return false;
        return configManager.config().getStringList("AMETHYST-TOOLS.EXCLUDED-WORLDS").stream()
                .anyMatch(w -> w.equalsIgnoreCase(player.getWorld().getName()));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (activeBreaking.contains(player.getUniqueId())) return;
        ItemStack hand = player.getInventory().getItemInMainHand();
        String type = toolManager.getToolType(hand);
        if (type == null || isExcludedWorld(player)) return;

        long expire = toolManager.getExpireAt(hand);
        if (expire > 0 && System.currentTimeMillis() >= expire) {
            event.setCancelled(true);
            player.getInventory().setItemInMainHand(null);
            soundManager.play(player, "AMETHYST.EXPIRED");
            return;
        }

        Block origin = event.getBlock();
        activeBreaking.add(player.getUniqueId());
        try {
            if (type.equals("PICKAXE")) {
                break3x3(player, origin, hand, true);
                spawnAmethystParticle(origin);
                soundManager.play(player, "DRILL.AMETHYST-BREAK");
            } else if (type.equals("SHOVEL")) {
                break3x3(player, origin, hand, false);
                spawnAmethystParticle(origin);
                soundManager.play(player, "DRILL.AMETHYST-BREAK");
            } else if (type.equals("AXE") && isLog(origin.getType())) {
                chopTree(origin, hand);
                spawnAmethystParticle(origin);
                soundManager.play(player, "AMETHYST.BREAK");
            }
        } finally {
            activeBreaking.remove(player.getUniqueId());
        }
    }

    // v4.1.7 fix: prevent milking cows/mooshrooms/goats with Amethyst Bucket
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();
        String type = toolManager.getToolType(hand);
        if (!"BUCKET".equals(type)) return;
        Entity entity = event.getRightClicked();
        if (entity instanceof Cow || entity instanceof MushroomCow || entity instanceof Goat) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        ItemStack hand = event.getItem();
        String type = toolManager.getToolType(hand);
        if (type == null || isExcludedWorld(player)) return;

        long expire = toolManager.getExpireAt(hand);
        if (expire > 0 && System.currentTimeMillis() >= expire) {
            event.setCancelled(true);
            player.getInventory().setItemInMainHand(null);
            soundManager.play(player, "AMETHYST.EXPIRED");
            return;
        }

        if (type.equals("BOOSTER") && (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK)) {
            event.setCancelled(true);
            if (shardAfkManager.activateBooster(player)) {
                hand.setAmount(hand.getAmount() - 1);
            }
            return;
        }

        if (type.equals("SELLAXE") && event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null) {
            if (event.getClickedBlock().getState() instanceof Container container) {
                event.setCancelled(true);
                Inventory inv = container.getInventory();
                if (!inv.getViewers().isEmpty()) {
                    soundManager.play(player, "COMMANDS.ERROR");
                    return;
                }
                SellManager.SellResult res;
                synchronized (inv) {
                    ItemStack[] snapshot = inv.getContents().clone();
                    inv.clear();
                    res = sellManager.sellItems(player, snapshot);
                    inv.setContents(res.remainingItems());
                }
                if (res.totalEarned() > 0) {
                    soundManager.play(player, "SHOP.BUY-SUCCESS");
                }
            }
            return;
        }

        if (type.equals("BUCKET") && event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null) {
            Block center = event.getClickedBlock();
            int drained = 0;
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        Block b = center.getRelative(x, y, z);
                        if (b.getType() == Material.WATER) {
                            b.setType(Material.AIR, false);
                            drained++;
                        } else if (b.getBlockData() instanceof Waterlogged wl && wl.isWaterlogged()) {
                            wl.setWaterlogged(false);
                            b.setBlockData(wl, false);
                            drained++;
                        }
                    }
                }
            }
            if (drained > 0) {
                event.setCancelled(true);
                soundManager.play(player, "BUCKET.FILL");
                spawnAmethystParticle(center);
            }
        }
    }

    private void break3x3(Player player, Block center, ItemStack tool, boolean isPickaxe) {
        List<String> pickDisabled = configManager != null
                ? configManager.config().getStringList("AMETHYST-TOOLS.PICKAXE.DISABLED-BLOCKS")
                : List.of("GRASS_BLOCK", "DIRT_PATH", "DIRT", "COARSE_DIRT", "ROOTED_DIRT", "CLAY", "FARMLAND", "SAND", "RED_SAND", "GRAVEL", "SPAWNER");
        List<String> shovelAllowed = configManager != null
                ? configManager.config().getStringList("AMETHYST-TOOLS.SHOVEL.ALLOWED-BLOCKS")
                : List.of("GRASS_BLOCK", "DIRT_PATH", "DIRT", "COARSE_DIRT", "ROOTED_DIRT", "CLAY", "FARMLAND", "SAND", "RED_SAND", "GRAVEL");

        float pitch = player.getLocation().getPitch();
        boolean horizontal = Math.abs(pitch) > 55f;
        BlockFace facing = player.getFacing();
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                if (a == 0 && b == 0) continue;
                Block target;
                if (horizontal) {
                    target = center.getRelative(a, 0, b);
                } else if (facing == BlockFace.EAST || facing == BlockFace.WEST) {
                    target = center.getRelative(0, a, b);
                } else {
                    target = center.getRelative(a, b, 0);
                }
                Material m = target.getType();
                if (m.isAir() || m == Material.BEDROCK || m == Material.BARRIER || m == Material.SPAWNER) continue;
                String name = m.name().toUpperCase(Locale.ROOT);
                if (isPickaxe) {
                    if (!pickDisabled.isEmpty() && pickDisabled.stream().anyMatch(s -> s.equalsIgnoreCase(name))) continue;
                } else {
                    if (!shovelAllowed.isEmpty() && shovelAllowed.stream().noneMatch(s -> s.equalsIgnoreCase(name))) continue;
                }
                target.breakNaturally(tool);
            }
        }
    }

    private void chopTree(Block origin, ItemStack tool) {
        int max = configManager != null ? Math.max(8, configManager.config().getInt("AMETHYST-TOOLS.AXE.BLOCKS-LIMIT", 64)) : 64;
        boolean breakLeaves = configManager == null || configManager.config().getBoolean("AMETHYST-TOOLS.AXE.BREAK-LEAVES", true);
        Queue<Block> queue = new ArrayDeque<>();
        Set<Block> visited = new HashSet<>();
        queue.add(origin);
        visited.add(origin);
        while (!queue.isEmpty() && visited.size() <= max) {
            Block b = queue.poll();
            if (!b.equals(origin)) {
                b.breakNaturally(tool);
            }
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        Block rel = b.getRelative(x, y, z);
                        if (visited.contains(rel)) continue;
                        if (isLog(rel.getType()) || (breakLeaves && isLeaf(rel.getType()))) {
                            visited.add(rel);
                            queue.add(rel);
                        }
                    }
                }
            }
        }
    }

    private boolean isLog(Material mat) {
        String n = mat.name();
        return n.endsWith("_LOG") || n.endsWith("_STEM") || n.endsWith("_WOOD");
    }

    private boolean isLeaf(Material mat) {
        return mat.name().endsWith("_LEAVES");
    }

    private void spawnAmethystParticle(Block block) {
        try {
            Particle dust = CompatUtil.resolveParticle("FALLING_DUST");
            Material powder = CompatUtil.matchMaterial("PURPLE_CONCRETE_POWDER", null);
            if (dust != null && powder != null) {
                block.getWorld().spawnParticle(dust, block.getLocation().add(0.5, 0.5, 0.5), 10, 0.3, 0.3, 0.3, powder.createBlockData());
                return;
            }
        } catch (Throwable ignored) {
        }
        Particle p = CompatUtil.resolveParticle("PORTAL");
        if (p != null) {
            block.getWorld().spawnParticle(p, block.getLocation().add(0.5, 0.5, 0.5), 10, 0.3, 0.3, 0.3, 0.1);
        }
    }
}
