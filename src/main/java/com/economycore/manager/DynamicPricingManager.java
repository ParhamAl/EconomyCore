package com.economycore.manager;

import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.model.MarketPriceState;
import com.economycore.storage.StorageProvider;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Dynamic Pricing / Live Market Decay engine.
 * High sell volume drives prices down toward MIN-MULTIPLIER (0.20x);
 * prices gradually recover toward 1.0x (or fluctuate up to MAX-MULTIPLIER 1.60x).
 */
public final class DynamicPricingManager {

    private final ConfigManager configManager;
    private final StorageProvider storage;
    private final TaskScheduler scheduler;
    private final Map<String, MarketPriceState> states = new ConcurrentHashMap<>();

    public DynamicPricingManager(ConfigManager configManager, StorageProvider storage, TaskScheduler scheduler) {
        this.configManager = configManager;
        this.storage = storage;
        this.scheduler = scheduler;
    }

    public void load() {
        states.clear();
        if (storage != null) {
            for (MarketPriceState s : storage.loadMarketPrices()) {
                states.put(s.getKey().toUpperCase(), s);
            }
        }
    }

    public void startRecoveryTask() {
        if (scheduler == null) return;
        scheduler.runAsyncTimer(this::tickRecovery, 1200L, 1200L); // every 60 seconds
    }

    public boolean isEnabled() {
        return configManager == null || configManager.config().getBoolean("DYNAMIC-PRICING.ENABLED", true);
    }

    public double getMinMultiplier() {
        return configManager != null ? configManager.config().getDouble("DYNAMIC-PRICING.MIN-MULTIPLIER", 0.20) : 0.20;
    }

    public double getMaxMultiplier() {
        return configManager != null ? configManager.config().getDouble("DYNAMIC-PRICING.MAX-MULTIPLIER", 1.60) : 1.60;
    }

    public double getSellImpact() {
        return configManager != null ? configManager.config().getDouble("DYNAMIC-PRICING.SELL-IMPACT", 0.00005) : 0.00005;
    }

    public double getRecoveryPerMinute() {
        return configManager != null ? configManager.config().getDouble("DYNAMIC-PRICING.RECOVERY-PER-MINUTE", 0.015) : 0.015;
    }

    public double getNoiseAmplitude() {
        return configManager != null ? configManager.config().getDouble("DYNAMIC-PRICING.NOISE", 0.01) : 0.0;
    }

    public double getMultiplier(String priceKey) {
        if (!isEnabled() || priceKey == null) return 1.0;
        MarketPriceState st = states.get(priceKey.toUpperCase());
        return st != null ? st.getMultiplier() : 1.0;
    }

    public double recordSaleAndGetNewMultiplier(String priceKey, int amount) {
        if (!isEnabled() || priceKey == null || amount <= 0) return 1.0;
        String key = priceKey.toUpperCase();
        double min = getMinMultiplier();
        double max = getMaxMultiplier();
        double impact = getSellImpact() * amount;
        MarketPriceState state = states.computeIfAbsent(key, k -> new MarketPriceState(k, 1.0, System.currentTimeMillis()));
        double updated = Math.max(min, Math.min(max, state.getMultiplier() - impact));
        state.setMultiplier(updated);
        return updated;
    }

    public void tickRecovery() {
        if (!isEnabled() || states.isEmpty()) return;
        double recovery = getRecoveryPerMinute();
        double min = getMinMultiplier();
        double max = getMaxMultiplier();
        double noiseAmp = getNoiseAmplitude();

        for (MarketPriceState st : states.values()) {
            double cur = st.getMultiplier();
            if (cur < 1.0) {
                cur = Math.min(1.0, cur + recovery);
            } else if (cur > 1.0) {
                cur = Math.max(1.0, cur - recovery);
            }
            if (noiseAmp > 0) {
                cur += (ThreadLocalRandom.current().nextDouble() * 2.0 - 1.0) * noiseAmp;
            }
            cur = Math.max(min, Math.min(max, cur));
            st.setMultiplier(cur);
            if (storage != null) {
                storage.saveMarketPrice(st);
            }
        }
    }

    /**
     * Pure calculation helper (also used by unit tests).
     */
    public static double computeDecay(double current, int amount, double sellImpact, double min, double max) {
        return Math.max(min, Math.min(max, current - (sellImpact * Math.max(0, amount))));
    }

    public static double computeRecovery(double current, double recoveryPerMinute, double min, double max) {
        double next = current;
        if (next < 1.0) {
            next = Math.min(1.0, next + recoveryPerMinute);
        } else if (next > 1.0) {
            next = Math.max(1.0, next - recoveryPerMinute);
        }
        return Math.max(min, Math.min(max, next));
    }

    public void resetAll() {
        for (MarketPriceState st : states.values()) {
            st.setMultiplier(1.0);
            if (storage != null) {
                storage.saveMarketPrice(st);
            }
        }
    }
}
