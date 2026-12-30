package com.economycore.manager;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import com.economycore.model.PlayerProfile;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * Handles /sell valuation, 20-level category Sell Multipliers, dynamic market pricing,
 * shulker box recursive selling, sell history recording, and level-up notifications.
 */
public final class SellManager {

    public static final double[] DEFAULT_LEVEL_GOALS = {
            25_000, 150_000, 500_000, 1_000_000, 5_000_000,
            25_000_000, 250_000_000, 550_000_000, 850_000_000, 1_000_000_000L,
            2_000_000_000L, 4_000_000_000L, 8_000_000_000L, 10_000_000_000L, 20_000_000_000L,
            40_000_000_000L, 80_000_000_000L, 160_000_000_000L, 320_000_000_000L, 640_000_000_000L
    };

    private final WorthManager worthManager;
    private final DynamicPricingManager dynamicPricingManager;
    private final EconomyManager economyManager;
    private final ProfileManager profileManager;
    private final ConfigManager configManager;
    private final LanguageManager languageManager;
    private final SoundManager soundManager;

    public SellManager(WorthManager worthManager, DynamicPricingManager dynamicPricingManager,
                       EconomyManager economyManager, ProfileManager profileManager,
                       ConfigManager configManager, LanguageManager languageManager, SoundManager soundManager) {
        this.worthManager = worthManager;
        this.dynamicPricingManager = dynamicPricingManager;
        this.economyManager = economyManager;
        this.profileManager = profileManager;
        this.configManager = configManager;
        this.languageManager = languageManager;
        this.soundManager = soundManager;
    }

    public double[] getLevelGoals() {
        List<Double> list = configManager.menus().getDoubleList("PROGRESS-MENU.LEVEL");
        if (list == null || list.isEmpty()) {
            return DEFAULT_LEVEL_GOALS;
        }
        double[] arr = new double[list.size()];
        for (int i = 0; i < list.size(); i++) {
            arr[i] = list.get(i);
        }
        return arr;
    }

    public static int computeLevel(double earned, double[] goals) {
        int lvl = 0;
        for (double goal : goals) {
            if (earned >= goal) lvl++;
            else break;
        }
        return lvl;
    }

    public static double computeMultiplierForLevel(int level) {
        // Level 0 = 1.0x, Level 20 = 3.0x (step +0.1x per level)
        return 1.0 + Math.max(0, level) * 0.1;
    }

    public int getCategoryLevel(PlayerProfile profile, String category) {
        return computeLevel(profile.getCategoryEarned(category), getLevelGoals());
    }

    public double getCategoryMultiplier(PlayerProfile profile, String category) {
        return computeMultiplierForLevel(getCategoryLevel(profile, category));
    }

    /**
     * Sells a list of ItemStacks for the player and returns SellResult(totalEarned, itemsSold, unsoldItems).
     */
    public SellResult sellItems(Player player, ItemStack[] items) {
        PlayerProfile profile = profileManager.getProfile(player);
        boolean sellShulkers = profile.getSetting("SELL_SHULKERS");
        double[] goals = getLevelGoals();

        double totalEarned = 0.0;
        int totalAmount = 0;

        for (int i = 0; i < items.length; i++) {
            ItemStack item = items[i];
            if (item == null || item.getType().isAir()) continue;

            if (sellShulkers && CompatUtil.isShulkerBox(item.getType())) {
                double shulkerWorth = calculateItemTotal(profile, item, true, true);
                if (shulkerWorth > 0) {
                    totalEarned += shulkerWorth;
                    totalAmount += item.getAmount();
                    profile.recordSell(item.getType().name(), item.getAmount(), shulkerWorth);
                    items[i] = null;
                    continue;
                }
            }

            double worth = calculateItemTotal(profile, item, false, true);
            if (worth > 0) {
                String cat = worthManager.getCategory(item);
                int oldLevel = computeLevel(profile.getCategoryEarned(cat), goals);
                profile.addCategoryEarned(cat, worth);
                int newLevel = computeLevel(profile.getCategoryEarned(cat), goals);
                if (newLevel > oldLevel) {
                    notifyLevelUp(player, cat, newLevel, computeMultiplierForLevel(newLevel));
                }
                profile.recordSell(item.getType().name(), item.getAmount(), worth);
                totalEarned += worth;
                totalAmount += item.getAmount();
                items[i] = null;
            }
        }

        if (totalEarned > 0) {
            profile.addMoneyMade(totalEarned);
            economyManager.addMoney(player.getUniqueId(), totalEarned, "SELL", "MARKET", "Sold " + totalAmount + " item(s)");
            soundManager.play(player, "SELL.SUCCESS");
            soundManager.play(player, "SELL.AMETHYST-CHIME");
            if (profile.getSetting("HOTBAR_MESSAGES")) {
                String fmt = configManager.config().getString("SETTINGS.SELL-MESSAGE", "&a+$%price%")
                        .replace("%price%", String.format("%,.2f", totalEarned));
                ColorUtil.sendActionBar(player, fmt);
            }
        }
        return new SellResult(totalEarned, totalAmount, items);
    }

    private double calculateItemTotal(PlayerProfile profile, ItemStack item, boolean includeShulker, boolean mutateMarket) {
        double total = 0.0;
        double unit = worthManager.getUnitWorth(item);
        if (unit > 0) {
            String cat = worthManager.getCategory(item);
            double playerMult = getCategoryMultiplier(profile, cat);
            double marketMult = mutateMarket
                    ? dynamicPricingManager.recordSaleAndGetNewMultiplier(worthManager.getPriceKey(item), item.getAmount())
                    : dynamicPricingManager.getMultiplier(worthManager.getPriceKey(item));
            total += unit * item.getAmount() * playerMult * marketMult;
        }
        if (includeShulker && CompatUtil.isShulkerBox(item.getType())) {
            for (ItemStack inner : CompatUtil.getShulkerContents(item)) {
                total += calculateItemTotal(profile, inner, true, mutateMarket);
            }
        }
        return total;
    }

    private void notifyLevelUp(Player player, String category, int level, double multiplier) {
        soundManager.play(player, "SELL.LEVEL-UP");
        languageManager.sendList(player, "SELL-MULTIPLIER.LEVEL-UP",
                "category", category,
                "level", level,
                "multiplier", String.format("%.1f", multiplier));
    }

    public record SellResult(double totalEarned, int totalItemsSold, ItemStack[] remainingItems) {}
}
