package com.economycore.manager;

import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.model.PlayerProfile;
import com.economycore.model.TransactionRecord;
import com.economycore.storage.RedisSyncService;
import com.economycore.storage.StorageProvider;

import java.util.UUID;

public final class EconomyManager {

    private final ProfileManager profileManager;
    private final StorageProvider storage;
    private final TaskScheduler scheduler;
    private final ConfigManager configManager;
    private final RedisSyncService redis;

    public EconomyManager(ProfileManager profileManager, StorageProvider storage,
                          TaskScheduler scheduler, ConfigManager configManager, RedisSyncService redis) {
        this.profileManager = profileManager;
        this.storage = storage;
        this.scheduler = scheduler;
        this.configManager = configManager;
        this.redis = redis;
    }

    public double getBalance(UUID uuid) {
        PlayerProfile p = profileManager.loadOffline(uuid);
        return p != null ? p.getMoney() : 0.0;
    }

    public boolean hasMoney(UUID uuid, double amount) {
        return getBalance(uuid) >= amount;
    }

    public double addMoney(UUID uuid, double amount, String type, String related, String description) {
        if (amount <= 0 || !Double.isFinite(amount)) return getBalance(uuid);
        PlayerProfile p = profileManager.loadOffline(uuid);
        if (p == null) return 0.0;
        p.addMoney(amount);
        double after = p.getMoney();
        if (profileManager.getProfile(uuid) == null) {
            profileManager.saveProfileSync(p);
        }
        logTx(uuid, "MONEY", type, amount, after, related, description);
        redis.publish("BAL", uuid + ";" + after);
        return after;
    }

    public boolean takeMoney(UUID uuid, double amount, String type, String related, String description) {
        if (amount < 0 || !Double.isFinite(amount)) return false;
        PlayerProfile p = profileManager.loadOffline(uuid);
        if (p == null) return false;
        synchronized (p) {
            if (p.getMoney() < amount) return false;
            p.setMoney(p.getMoney() - amount);
            double after = p.getMoney();
            if (profileManager.getProfile(uuid) == null) {
                profileManager.saveProfileSync(p);
            }
            logTx(uuid, "MONEY", type, -amount, after, related, description);
            redis.publish("BAL", uuid + ";" + after);
            return true;
        }
    }

    public void setMoney(UUID uuid, double amount, String reason) {
        if (!Double.isFinite(amount)) return;
        PlayerProfile p = profileManager.loadOffline(uuid);
        if (p == null) return;
        p.setMoney(Math.max(0.0, amount));
        if (profileManager.getProfile(uuid) == null) {
            profileManager.saveProfileSync(p);
        }
        logTx(uuid, "MONEY", "ADMIN_SET", p.getMoney(), p.getMoney(), "CONSOLE", reason);
        redis.publish("BAL", uuid + ";" + p.getMoney());
    }

    public long getShards(UUID uuid) {
        PlayerProfile p = profileManager.loadOffline(uuid);
        return p != null ? p.getShards() : 0L;
    }

    public void addShards(UUID uuid, long amount, String type, String related, String description) {
        if (amount <= 0) return;
        PlayerProfile p = profileManager.loadOffline(uuid);
        if (p == null) return;
        p.addShards(amount);
        long after = p.getShards();
        if (profileManager.getProfile(uuid) == null) {
            profileManager.saveProfileSync(p);
        }
        logTx(uuid, "SHARDS", type, amount, after, related, description);
        redis.publish("SHARDS", uuid + ";" + after);
    }

    public boolean takeShards(UUID uuid, long amount, String type, String related, String description) {
        if (amount < 0) return false;
        PlayerProfile p = profileManager.loadOffline(uuid);
        if (p == null) return false;
        synchronized (p) {
            if (p.getShards() < amount) return false;
            p.setShards(p.getShards() - amount);
            long after = p.getShards();
            if (profileManager.getProfile(uuid) == null) {
                profileManager.saveProfileSync(p);
            }
            logTx(uuid, "SHARDS", type, -amount, after, related, description);
            redis.publish("SHARDS", uuid + ";" + after);
            return true;
        }
    }

    public void setShards(UUID uuid, long amount, String reason) {
        PlayerProfile p = profileManager.loadOffline(uuid);
        if (p == null) return;
        p.setShards(Math.max(0L, amount));
        if (profileManager.getProfile(uuid) == null) {
            profileManager.saveProfileSync(p);
        }
        logTx(uuid, "SHARDS", "ADMIN_SET", p.getShards(), p.getShards(), "CONSOLE", reason);
        redis.publish("SHARDS", uuid + ";" + p.getShards());
    }

    public double getPayTaxPercent() {
        return Math.max(0.0, Math.min(99.0, configManager.config().getDouble("ECONOMY.PAY-TAX-PERCENT", 0.0)));
    }

    public PayResult pay(PlayerProfile sender, PlayerProfile receiver, double amount) {
        if (sender == null || receiver == null || amount <= 0 || !Double.isFinite(amount)) {
            return new PayResult(false, 0, 0);
        }
        if (sender.getUuid().equals(receiver.getUuid())) {
            return new PayResult(false, 0, 0);
        }
        PlayerProfile first = sender.getUuid().compareTo(receiver.getUuid()) < 0 ? sender : receiver;
        PlayerProfile second = first == sender ? receiver : sender;
        synchronized (first) {
            synchronized (second) {
                if (sender.getMoney() < amount) {
                    return new PayResult(false, 0, 0);
                }
                double taxPct = getPayTaxPercent();
                double tax = amount * (taxPct / 100.0);
                double received = Math.max(0.0, amount - tax);

                sender.setMoney(sender.getMoney() - amount);
                receiver.addMoney(received);

                if (profileManager.getProfile(receiver.getUuid()) == null) {
                    profileManager.saveProfileSync(receiver);
                }
                logTx(sender.getUuid(), "MONEY", "PAY_SENT", -amount, sender.getMoney(), receiver.getUsername(),
                        tax > 0 ? "Tax: $" + String.format("%.2f", tax) : "Player payment");
                logTx(receiver.getUuid(), "MONEY", "PAY_RECEIVED", received, receiver.getMoney(), sender.getUsername(),
                        tax > 0 ? "After tax" : "Player payment");
                return new PayResult(true, received, tax);
            }
        }
    }

    public boolean payShards(PlayerProfile sender, PlayerProfile receiver, long amount) {
        if (sender == null || receiver == null || amount <= 0) return false;
        if (sender.getUuid().equals(receiver.getUuid())) return false;
        PlayerProfile first = sender.getUuid().compareTo(receiver.getUuid()) < 0 ? sender : receiver;
        PlayerProfile second = first == sender ? receiver : sender;
        synchronized (first) {
            synchronized (second) {
                if (sender.getShards() < amount) return false;
                sender.setShards(sender.getShards() - amount);
                receiver.addShards(amount);
                if (profileManager.getProfile(receiver.getUuid()) == null) {
                    profileManager.saveProfileSync(receiver);
                }
                logTx(sender.getUuid(), "SHARDS", "SHARD_PAY_SENT", -amount, sender.getShards(), receiver.getUsername(), "Shard transfer");
                logTx(receiver.getUuid(), "SHARDS", "SHARD_PAY_RECEIVED", amount, receiver.getShards(), sender.getUsername(), "Shard transfer");
                return true;
            }
        }
    }

    private void logTx(UUID uuid, String currency, String type, double amount, double after, String related, String desc) {
        TransactionRecord rec = new TransactionRecord(0L, uuid, currency, type, amount, after, related, desc, System.currentTimeMillis());
        scheduler.runAsync(() -> storage.logTransaction(rec));
    }

    public record PayResult(boolean success, double receivedAmount, double taxAmount) {}
}
