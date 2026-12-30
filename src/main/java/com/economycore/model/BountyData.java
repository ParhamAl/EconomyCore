package com.economycore.model;

import java.util.UUID;

public final class BountyData {
    private final UUID targetUuid;
    private volatile String targetName;
    private volatile double amount;
    private volatile UUID lastSetterUuid;
    private volatile String lastSetterName;
    private volatile long updatedAt;

    public BountyData(UUID targetUuid, String targetName, double amount, UUID lastSetterUuid, String lastSetterName, long updatedAt) {
        this.targetUuid = targetUuid;
        this.targetName = targetName;
        this.amount = amount;
        this.lastSetterUuid = lastSetterUuid;
        this.lastSetterName = lastSetterName;
        this.updatedAt = updatedAt;
    }

    public UUID getTargetUuid() { return targetUuid; }
    public String getTargetName() { return targetName; }
    public void setTargetName(String targetName) { this.targetName = targetName; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = Math.max(0, amount); }
    public void addAmount(double delta) { this.amount = Math.max(0, this.amount + delta); }
    public UUID getLastSetterUuid() { return lastSetterUuid; }
    public void setLastSetterUuid(UUID lastSetterUuid) { this.lastSetterUuid = lastSetterUuid; }
    public String getLastSetterName() { return lastSetterName; }
    public void setLastSetterName(String lastSetterName) { this.lastSetterName = lastSetterName; }
    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
