package com.economycore.model;

public final class MarketPriceState {
    private final String key;
    private volatile double multiplier;
    private volatile long lastUpdated;

    public MarketPriceState(String key, double multiplier, long lastUpdated) {
        this.key = key;
        this.multiplier = multiplier;
        this.lastUpdated = lastUpdated;
    }

    public String getKey() { return key; }
    public double getMultiplier() { return multiplier; }
    public void setMultiplier(double multiplier) { this.multiplier = multiplier; this.lastUpdated = System.currentTimeMillis(); }
    public long getLastUpdated() { return lastUpdated; }
}
