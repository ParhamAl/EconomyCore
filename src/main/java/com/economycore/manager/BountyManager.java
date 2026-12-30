package com.economycore.manager;

import com.economycore.compat.NumberFormatUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.model.BountyData;
import com.economycore.model.PlayerProfile;
import com.economycore.storage.StorageProvider;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BountyManager {

    private final ConfigManager configManager;
    private final StorageProvider storage;
    private final EconomyManager economyManager;
    private final ProfileManager profileManager;
    private final LanguageManager languageManager;
    private final TaskScheduler scheduler;
    private final Map<UUID, BountyData> bounties = new ConcurrentHashMap<>();

    public BountyManager(ConfigManager configManager, StorageProvider storage, EconomyManager economyManager,
                         ProfileManager profileManager, LanguageManager languageManager, TaskScheduler scheduler) {
        this.configManager = configManager;
        this.storage = storage;
        this.economyManager = economyManager;
        this.profileManager = profileManager;
        this.languageManager = languageManager;
        this.scheduler = scheduler;
    }

    public void load() {
        bounties.clear();
        for (BountyData b : storage.loadAllBounties()) {
            bounties.put(b.getTargetUuid(), b);
        }
    }

    public BountyData getBounty(UUID uuid) {
        return bounties.get(uuid);
    }

    public double getBountyAmount(UUID uuid) {
        BountyData b = bounties.get(uuid);
        return b != null ? b.getAmount() : 0.0;
    }

    public List<BountyData> getAllSorted() {
        List<BountyData> list = new ArrayList<>(bounties.values());
        list.sort(Comparator.comparingDouble(BountyData::getAmount).reversed());
        return list;
    }

    public boolean addBounty(Player setter, PlayerProfile target, double amount) {
        double min = configManager.config().getDouble("BOUNTY.MIN-PRICE", 1.0);
        if (amount < min) {
            languageManager.send(setter, "BOUNTY.MINIMUM-PRICE");
            return false;
        }
        if (setter.getUniqueId().equals(target.getUuid())) {
            languageManager.send(setter, "BOUNTY.CANT-SELF-BOUNTY");
            return false;
        }
        if (!economyManager.takeMoney(setter.getUniqueId(), amount, "BOUNTY_SET", target.getUsername(), "Placed bounty")) {
            languageManager.send(setter, "PURCHASE.NO-MONEY");
            return false;
        }

        BountyData existing = bounties.get(target.getUuid());
        boolean isNew = (existing == null);
        if (isNew) {
            existing = new BountyData(target.getUuid(), target.getUsername(), amount, setter.getUniqueId(), setter.getName(), System.currentTimeMillis());
            bounties.put(target.getUuid(), existing);
        } else {
            existing.addAmount(amount);
            existing.setTargetName(target.getUsername());
            existing.setLastSetterUuid(setter.getUniqueId());
            existing.setLastSetterName(setter.getName());
            existing.setUpdatedAt(System.currentTimeMillis());
        }
        BountyData toSave = existing;
        scheduler.runAsync(() -> storage.saveBounty(toSave));

        String priceStr = NumberFormatUtil.formatCommas(amount);
        String msgKey = isNew ? "BOUNTY.NEW" : "BOUNTY.INCREASED";
        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerProfile pp = profileManager.getProfile(p);
            if (pp.getSetting("BOUNTY_ALERTS")) {
                languageManager.send(p, msgKey, "price", priceStr, "player", target.getUsername());
            }
        }
        Player targetOnline = Bukkit.getPlayer(target.getUuid());
        if (targetOnline != null) {
            languageManager.send(targetOnline, "BOUNTY.ALERT", "who", setter.getName(), "price", priceStr);
        }
        return true;
    }

    public double claimBounty(Player killer, UUID victimUuid, String victimName) {
        BountyData b = bounties.remove(victimUuid);
        if (b == null || b.getAmount() <= 0) {
            return 0.0;
        }
        double payout = b.getAmount();
        economyManager.addMoney(killer.getUniqueId(), payout, "BOUNTY_CLAIM", victimName, "Claimed bounty");
        scheduler.runAsync(() -> storage.deleteBounty(victimUuid));
        languageManager.send(killer, "BOUNTY.CLAIM-SUCCESS",
                "amount", NumberFormatUtil.formatCommas(payout),
                "player", victimName);
        return payout;
    }

    public void removeBounty(UUID targetUuid) {
        if (bounties.remove(targetUuid) != null) {
            scheduler.runAsync(() -> storage.deleteBounty(targetUuid));
        }
    }

    public void wipeBounties() {
        bounties.clear();
        scheduler.runAsync(storage::wipeBounties);
    }
}
