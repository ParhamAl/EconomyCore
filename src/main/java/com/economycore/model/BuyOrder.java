package com.economycore.model;

import java.util.UUID;

public final class BuyOrder {
    private final long id;
    private final UUID buyerUuid;
    private final String buyerName;
    private final String materialName;
    private final int totalAmount;
    private volatile int deliveredAmount;
    private final double pricePerItem;
    private final long createdAt;
    private final long expiresAt;

    public BuyOrder(long id, UUID buyerUuid, String buyerName, String materialName,
                    int totalAmount, int deliveredAmount, double pricePerItem,
                    long createdAt, long expiresAt) {
        this.id = id;
        this.buyerUuid = buyerUuid;
        this.buyerName = buyerName;
        this.materialName = materialName;
        this.totalAmount = totalAmount;
        this.deliveredAmount = deliveredAmount;
        this.pricePerItem = pricePerItem;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public long getId() { return id; }
    public UUID getBuyerUuid() { return buyerUuid; }
    public String getBuyerName() { return buyerName; }
    public String getMaterialName() { return materialName; }
    public int getTotalAmount() { return totalAmount; }
    public int getDeliveredAmount() { return deliveredAmount; }
    public void addDeliveredAmount(int delta) { this.deliveredAmount = Math.min(totalAmount, this.deliveredAmount + delta); }
    public int getRemainingAmount() { return Math.max(0, totalAmount - deliveredAmount); }
    public double getPricePerItem() { return pricePerItem; }
    public double getRemainingEscrow() { return getRemainingAmount() * pricePerItem; }
    public long getCreatedAt() { return createdAt; }
    public long getExpiresAt() { return expiresAt; }
    public boolean isCompleted() { return deliveredAmount >= totalAmount; }
    public boolean isExpired() { return System.currentTimeMillis() >= expiresAt; }
}
