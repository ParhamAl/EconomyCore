package com.economycore.model;

import org.bukkit.inventory.ItemStack;

/**
 * Admin-created buyable shop chest / barrel backed by Money or Shards.
 */
public final class ShopChestData {
    private final String id;
    private final String worldName;
    private final int x;
    private final int y;
    private final int z;
    private final ItemStack item;
    private final double price;
    private final String currency; // MONEY or SHARD

    public ShopChestData(String id, String worldName, int x, int y, int z,
                         ItemStack item, double price, String currency) {
        this.id = id;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.item = item != null ? item.clone() : null;
        this.price = price;
        this.currency = currency != null ? currency.toUpperCase() : "MONEY";
    }

    public String getId() { return id; }
    public String getWorldName() { return worldName; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getZ() { return z; }
    public ItemStack getItem() { return item != null ? item.clone() : null; }
    public double getPrice() { return price; }
    public String getCurrency() { return currency; }

    public String locationKey() {
        return worldName + ":" + x + ":" + y + ":" + z;
    }

    public static String makeKey(String world, int x, int y, int z) {
        return world + ":" + x + ":" + y + ":" + z;
    }
}
