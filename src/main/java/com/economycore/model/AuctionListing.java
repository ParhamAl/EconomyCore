package com.economycore.model;

import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public final class AuctionListing {
    private final long id;
    private final UUID sellerUuid;
    private final String sellerName;
    private final ItemStack item;
    private final String category;
    private final double price;
    private final long createdAt;
    private final long expiresAt;

    public AuctionListing(long id, UUID sellerUuid, String sellerName, ItemStack item,
                          String category, double price, long createdAt, long expiresAt) {
        this.id = id;
        this.sellerUuid = sellerUuid;
        this.sellerName = sellerName;
        this.item = item != null ? item.clone() : null;
        this.category = category != null ? category : "MISC";
        this.price = price;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public long getId() { return id; }
    public UUID getSellerUuid() { return sellerUuid; }
    public String getSellerName() { return sellerName; }
    public ItemStack getItem() { return item != null ? item.clone() : null; }
    public String getCategory() { return category; }
    public double getPrice() { return price; }
    public long getCreatedAt() { return createdAt; }
    public long getExpiresAt() { return expiresAt; }
    public boolean isExpired() { return System.currentTimeMillis() >= expiresAt; }
}
