package com.economycore.manager;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Rotating Billford trader supporting BOTH vanilla/custom item rewards AND command rewards
 * (fixing the EconomySMP Core limitation where Billford couldn't run reward commands).
 */
public final class BillfordManager {

    private final ConfigManager configManager;
    private final LanguageManager languageManager;
    private final SoundManager soundManager;
    private final TaskScheduler scheduler;
    private final List<BillfordTrade> trades = new ArrayList<>();
    private final java.util.Set<java.util.UUID> activeTrades = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private int activeIndex;
    private long nextRotateAt;

    public BillfordManager(ConfigManager configManager, LanguageManager languageManager,
                           SoundManager soundManager, TaskScheduler scheduler) {
        this.configManager = configManager;
        this.languageManager = languageManager;
        this.soundManager = soundManager;
        this.scheduler = scheduler;
    }

    public void reload() {
        trades.clear();
        FileConfiguration cfg = configManager.billford();
        activeIndex = cfg.getInt("ACTIVE-INDEX", 0);
        long intervalMs = Math.max(1L, cfg.getLong("INTERVAL-DAYS", 3L)) * 86_400_000L;
        nextRotateAt = cfg.getLong("NEXT-ROTATE-AT", System.currentTimeMillis() + intervalMs);

        ConfigurationSection root = cfg.getConfigurationSection("TRADES");
        if (root != null) {
            for (String key : root.getKeys(false)) {
                ConfigurationSection s = root.getConfigurationSection(key);
                if (s == null) continue;
                List<BillfordReq> reqs = new ArrayList<>();
                for (String reqRaw : s.getStringList("REQUIRED")) {
                    String[] parts = reqRaw.split(":");
                    Material m = CompatUtil.matchMaterial(parts[0], null);
                    int amt = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
                    if (m != null && amt > 0) reqs.add(new BillfordReq(m, amt));
                }
                Material rewardMat = CompatUtil.matchMaterial(s.getString("REWARD.MATERIAL", "EMERALD"), Material.EMERALD);
                int rewardAmt = Math.max(1, s.getInt("REWARD.AMOUNT", 1));
                String rewardName = s.getString("REWARD.NAME", "");
                List<String> rewardLore = s.getStringList("REWARD.LORE");
                List<String> rewardCommands = s.getStringList("REWARD.COMMANDS");
                boolean giveItem = s.getBoolean("REWARD.GIVE-ITEM", true);
                trades.add(new BillfordTrade(key, reqs, rewardMat, rewardAmt, rewardName, rewardLore, rewardCommands, giveItem));
            }
        }
        if (!trades.isEmpty() && (activeIndex < 0 || activeIndex >= trades.size())) {
            activeIndex = 0;
        }
    }

    public void startTask() {
        scheduler.runGlobalTimer(() -> {
            if (System.currentTimeMillis() >= nextRotateAt) {
                nextTrade();
            }
        }, 1200L, 1200L);
    }

    public BillfordTrade getActiveTrade() {
        if (trades.isEmpty()) return null;
        return trades.get(activeIndex % trades.size());
    }

    public String getCountdownFormatted() {
        long rem = Math.max(0L, (nextRotateAt - System.currentTimeMillis()) / 1000L);
        return NumberFormatUtil.formatDuration(rem);
    }

    public void nextTrade() {
        if (trades.isEmpty()) return;
        activeIndex = (activeIndex + 1) % trades.size();
        long intervalMs = Math.max(1L, configManager.billford().getLong("INTERVAL-DAYS", 3L)) * 86_400_000L;
        nextRotateAt = System.currentTimeMillis() + intervalMs;
        configManager.billford().set("ACTIVE-INDEX", activeIndex);
        configManager.billford().set("NEXT-ROTATE-AT", nextRotateAt);
        configManager.save("billford.yml");
    }

    public boolean executeTrade(Player player) {
        if (!activeTrades.add(player.getUniqueId())) return false;
        try {
            BillfordTrade trade = getActiveTrade();
            if (trade == null) return false;
            if (trade.giveItem() && player.getInventory().firstEmpty() == -1) {
                soundManager.play(player, "COMMANDS.ERROR");
                languageManager.send(player, "BILLFORD.FULL-INVENTORY");
                return false;
            }

            // Verify fresh items
            for (BillfordReq req : trade.required()) {
                int found = countFresh(player, req.material());
                if (found < req.amount()) {
                    soundManager.play(player, "COMMANDS.ERROR");
                    languageManager.send(player, "BILLFORD.REQUIRED-CONTENTS");
                    return false;
                }
            }

            // Remove items atomically before granting rewards
            for (BillfordReq req : trade.required()) {
                if (!removeFresh(player, req.material(), req.amount())) {
                    soundManager.play(player, "COMMANDS.ERROR");
                    languageManager.send(player, "BILLFORD.REQUIRED-CONTENTS");
                    return false;
                }
            }

            // Give item reward
            if (trade.giveItem()) {
                ItemStack reward = new ItemStack(trade.rewardMaterial(), trade.rewardAmount());
                if (!trade.rewardName().isEmpty() || !trade.rewardLore().isEmpty()) {
                    ItemMeta meta = reward.getItemMeta();
                    if (meta != null) {
                        if (!trade.rewardName().isEmpty()) meta.setDisplayName(ColorUtil.colorize(trade.rewardName()));
                        if (!trade.rewardLore().isEmpty()) meta.setLore(ColorUtil.colorize(trade.rewardLore()));
                        reward.setItemMeta(meta);
                    }
                }
                player.getInventory().addItem(reward).values().forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
            }

            // Run command rewards (fixes EconomySMP Core limitation)
            for (String cmd : trade.rewardCommands()) {
                String parsed = cmd.replace("{player}", player.getName()).replace("%player%", player.getName());
                scheduler.runGlobal(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed));
            }

            soundManager.play(player, "SHOP.BUY-SUCCESS");
            languageManager.send(player, "BILLFORD.TRADE-COMPLETED");
            return true;
        } finally {
            activeTrades.remove(player.getUniqueId());
        }
    }

    private int countFresh(Player player, Material mat) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (isFresh(item, mat)) count += item.getAmount();
        }
        return count;
    }

    private boolean removeFresh(Player player, Material mat, int amount) {
        int left = amount;
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length && left > 0; i++) {
            ItemStack item = contents[i];
            if (!isFresh(item, mat)) continue;
            if (item.getAmount() <= left) {
                left -= item.getAmount();
                contents[i] = null;
            } else {
                item.setAmount(item.getAmount() - left);
                left = 0;
            }
        }
        player.getInventory().setContents(contents);
        return left == 0;
    }

    private boolean isFresh(ItemStack item, Material expected) {
        if (item == null || item.getType() != expected) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof Damageable dmg && dmg.getDamage() > 0) return false;
        return meta == null || !meta.hasDisplayName();
    }

    public record BillfordReq(Material material, int amount) {}

    public record BillfordTrade(String id, List<BillfordReq> required, Material rewardMaterial,
                                int rewardAmount, String rewardName, List<String> rewardLore,
                                List<String> rewardCommands, boolean giveItem) {}
}
