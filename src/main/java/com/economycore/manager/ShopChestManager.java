package com.economycore.manager;

import com.economycore.compat.NumberFormatUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import com.economycore.model.PlayerProfile;
import com.economycore.model.ShopChestData;
import com.economycore.storage.StorageProvider;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ShopChestManager {

    private final StorageProvider storage;
    private final EconomyManager economyManager;
    private final ProfileManager profileManager;
    private final LanguageManager languageManager;
    private final SoundManager soundManager;
    private final TaskScheduler scheduler;
    private final Map<String, ShopChestData> byLocation = new ConcurrentHashMap<>();

    public ShopChestManager(StorageProvider storage, EconomyManager economyManager,
                            ProfileManager profileManager, LanguageManager languageManager,
                            SoundManager soundManager, TaskScheduler scheduler) {
        this.storage = storage;
        this.economyManager = economyManager;
        this.profileManager = profileManager;
        this.languageManager = languageManager;
        this.soundManager = soundManager;
        this.scheduler = scheduler;
    }

    public void load() {
        byLocation.clear();
        for (ShopChestData data : storage.loadAllShopChests()) {
            byLocation.put(data.locationKey(), data);
        }
    }

    public ShopChestData create(Location loc, ItemStack item, double price, String currency) {
        String id = "sc_" + System.currentTimeMillis();
        String normCur = (currency != null && currency.equalsIgnoreCase("SHARD")) ? "SHARD" : "MONEY";
        ItemStack single = item.clone();
        single.setAmount(1);
        ShopChestData data = new ShopChestData(id, loc.getWorld().getName(),
                loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(), single, Math.max(0.01, price), normCur);
        byLocation.put(data.locationKey(), data);
        scheduler.runAsync(() -> storage.saveShopChest(data));
        return data;
    }

    public boolean deleteAt(Location loc) {
        String key = ShopChestData.makeKey(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        ShopChestData removed = byLocation.remove(key);
        if (removed != null) {
            scheduler.runAsync(() -> storage.deleteShopChest(removed.getId()));
            return true;
        }
        return false;
    }

    public ShopChestData getAt(Location loc) {
        if (loc == null || loc.getWorld() == null) return null;
        return byLocation.get(ShopChestData.makeKey(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ()));
    }

    public Collection<ShopChestData> getAll() {
        return byLocation.values();
    }

    public boolean purchase(Player player, ShopChestData chest, int quantity) {
        int qty = Math.max(1, Math.min(64, quantity));
        double total = chest.getPrice() * qty;
        boolean isShard = chest.getCurrency().equalsIgnoreCase("SHARD");
        if (player.getInventory().firstEmpty() == -1) {
            soundManager.play(player, "SHOP.NO-MONEY");
            languageManager.send(player, "PURCHASE.FULL-INVENTORY");
            return false;
        }
        if (isShard) {
            long shardCost = (long) Math.ceil(total);
            if (!economyManager.takeShards(player.getUniqueId(), shardCost, "SHOPCHEST_BUY", "SHOPCHEST", chest.getItem().getType().name() + " x" + qty)) {
                soundManager.play(player, "SHOP.NO-MONEY");
                languageManager.send(player, "PURCHASE.NO-SHARDS");
                return false;
            }
            soundManager.play(player, "SHOP.BUY-SUCCESS");
            soundManager.play(player, "SHARDS.EARN");
            languageManager.send(player, "PURCHASE.SUCCESS-SHARDS", "item", chest.getItem().getType().name() + " x" + qty, "amount", shardCost);
        } else {
            if (!economyManager.takeMoney(player.getUniqueId(), total, "SHOPCHEST_BUY", "SHOPCHEST", chest.getItem().getType().name() + " x" + qty)) {
                soundManager.play(player, "SHOP.NO-MONEY");
                languageManager.send(player, "PURCHASE.NO-MONEY");
                return false;
            }
            PlayerProfile prof = profileManager.getProfile(player);
            if (prof != null) prof.addMoneySpent(total);
            soundManager.play(player, "SHOP.BUY-SUCCESS");
            soundManager.play(player, "SELL.AMETHYST-CHIME");
            languageManager.send(player, "PURCHASE.SUCCESS-MONEY",
                    "quantity", qty,
                    "item", chest.getItem().getType().name(),
                    "amount", NumberFormatUtil.formatCommas(total));
        }
        int remaining = qty;
        while (remaining > 0) {
            ItemStack give = chest.getItem();
            int stackSize = Math.min(Math.max(1, give.getMaxStackSize()), remaining);
            give.setAmount(stackSize);
            player.getInventory().addItem(give).values()
                    .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
            remaining -= stackSize;
        }
        return true;
    }
}
