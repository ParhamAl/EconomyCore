package com.economycore.manager;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.storage.StorageProvider;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Persistent 6-row (54-slot) EnderChest manager supporting both online and offline
 * /enderchestsee inspection & editing. Uses a dedicated InventoryHolder so it never
 * calls InventoryView.getTitle().
 */
public final class EnderChestManager implements Listener {

    private final ConfigManager configManager;
    private final StorageProvider storage;
    private final TaskScheduler scheduler;
    private final Map<UUID, Inventory> cache = new ConcurrentHashMap<>();

    public EnderChestManager(ConfigManager configManager, StorageProvider storage, TaskScheduler scheduler) {
        this.configManager = configManager;
        this.storage = storage;
        this.scheduler = scheduler;
    }

    public boolean isSixRowEnabled() {
        return configManager.config().getBoolean("ENDERCHEST.SIX-ROWS", true);
    }

    public void openEnderChest(Player viewer, UUID targetUuid, String targetName) {
        if (viewer == null || targetUuid == null) return;
        String safeName = targetName != null ? targetName : "Player";
        if (!isSixRowEnabled()) {
            Player onlineTarget = Bukkit.getPlayer(targetUuid);
            if (onlineTarget != null) {
                viewer.openInventory(onlineTarget.getEnderChest());
                return;
            }
            Inventory offlineView = getOrLoadInventory(targetUuid, safeName, 27);
            viewer.openInventory(offlineView);
            return;
        }
        Inventory inv = getOrLoadInventory(targetUuid, safeName, 54);
        viewer.openInventory(inv);
    }

    private Inventory getOrLoadInventory(UUID targetUuid, String targetName, int size) {
        Inventory existing = cache.get(targetUuid);
        if (existing != null && existing.getSize() == size) {
            return existing;
        }
        EnderChestHolder holder = new EnderChestHolder(targetUuid, targetName);
        Inventory inv = Bukkit.createInventory(holder, size,
                ColorUtil.colorize("&8" + ColorUtil.toSmallCaps(targetName.toLowerCase() + "'s ender chest")));
        holder.inventory = inv;

        ItemStack[] loaded = storage.loadEnderChest(targetUuid);
        if (loaded != null) {
            for (int i = 0; i < Math.min(loaded.length, size); i++) {
                inv.setItem(i, loaded[i]);
            }
        } else {
            // First time opening: migrate existing vanilla 27-slot EnderChest contents if online
            Player online = Bukkit.getPlayer(targetUuid);
            if (online != null) {
                ItemStack[] vanilla = online.getEnderChest().getContents();
                for (int i = 0; i < Math.min(vanilla.length, size); i++) {
                    inv.setItem(i, vanilla[i]);
                }
            }
        }
        cache.put(targetUuid, inv);
        return inv;
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof EnderChestHolder ech)) return;
        ItemStack[] contents = event.getInventory().getContents();
        syncToVanillaIfOnline(ech.ownerUuid, contents);
        ItemStack[] copy = cloneContents(contents);
        scheduler.runAsync(() -> storage.saveEnderChest(ech.ownerUuid, copy));
    }

    public boolean sweepExpiredAmethyst(AmethystToolManager toolManager, long now) {
        boolean any = false;
        for (Map.Entry<UUID, Inventory> entry : cache.entrySet()) {
            Inventory inv = entry.getValue();
            ItemStack[] contents = inv.getContents();
            boolean changed = false;
            for (int i = 0; i < contents.length; i++) {
                ItemStack item = contents[i];
                if (item == null || item.getType().isAir()) continue;
                long exp = toolManager.getExpireAt(item);
                if (exp > 0 && now >= exp) {
                    contents[i] = null;
                    changed = true;
                }
            }
            if (changed) {
                inv.setContents(contents);
                syncToVanillaIfOnline(entry.getKey(), contents);
                ItemStack[] copy = cloneContents(contents);
                UUID uid = entry.getKey();
                scheduler.runAsync(() -> storage.saveEnderChest(uid, copy));
                any = true;
            }
        }
        return any;
    }

    public void saveAllSync() {
        for (Map.Entry<UUID, Inventory> entry : cache.entrySet()) {
            storage.saveEnderChest(entry.getKey(), entry.getValue().getContents());
        }
    }

    private void syncToVanillaIfOnline(UUID ownerUuid, ItemStack[] contents) {
        Player owner = Bukkit.getPlayer(ownerUuid);
        if (owner == null) return;
        Runnable syncTask = () -> {
            try {
                Inventory vanilla = owner.getEnderChest();
                int len = Math.min(vanilla.getSize(), contents.length);
                for (int i = 0; i < len; i++) {
                    vanilla.setItem(i, contents[i]);
                }
            } catch (Throwable ignored) {
            }
        };
        if (TaskScheduler.isFolia()) {
            scheduler.runEntity(owner, syncTask);
        } else {
            syncTask.run();
        }
    }

    private static ItemStack[] cloneContents(ItemStack[] src) {
        ItemStack[] copy = new ItemStack[src.length];
        for (int i = 0; i < src.length; i++) {
            copy[i] = src[i] != null ? src[i].clone() : null;
        }
        return copy;
    }

    public static final class EnderChestHolder implements InventoryHolder {
        private final UUID ownerUuid;
        private final String ownerName;
        private Inventory inventory;

        public EnderChestHolder(UUID ownerUuid, String ownerName) {
            this.ownerUuid = ownerUuid;
            this.ownerName = ownerName;
        }

        public UUID getOwnerUuid() { return ownerUuid; }
        public String getOwnerName() { return ownerName; }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }
}
