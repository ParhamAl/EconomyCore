package com.economycore.manager;

import com.economycore.compat.CompatUtil;
import com.economycore.config.ConfigManager;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads item prices from worth.yml across all 9 categories (including enchanted books,
 * potions, and recursive Shulker Box valuation).
 */
public final class WorthManager {

    private final ConfigManager configManager;
    private final Map<Material, Double> itemPrices = new ConcurrentHashMap<>();
    private final Map<Material, String> itemCategories = new ConcurrentHashMap<>();
    private final Map<String, Double> bookPrices = new ConcurrentHashMap<>();
    private final Map<String, Double> potionPrices = new ConcurrentHashMap<>();
    private final Map<String, Double> amethystPrices = new ConcurrentHashMap<>();
    private final java.util.Set<Material> fallbackBlacklist = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private boolean fallbackEnabled = true;
    private AmethystToolManager amethystToolManager;

    public WorthManager(ConfigManager configManager) {
        this.configManager = configManager;
    }

    public void setAmethystToolManager(AmethystToolManager amethystToolManager) {
        this.amethystToolManager = amethystToolManager;
    }

    public void reload() {
        itemPrices.clear();
        itemCategories.clear();
        bookPrices.clear();
        potionPrices.clear();
        amethystPrices.clear();
        fallbackBlacklist.clear();

        FileConfiguration cfg = configManager.worth();
        this.fallbackEnabled = cfg.getBoolean("DEFAULT-FALLBACK-WORTH.ENABLED", true);
        for (String bl : cfg.getStringList("DEFAULT-FALLBACK-WORTH.BLACKLIST")) {
            Material bm = CompatUtil.matchMaterial(bl, null);
            if (bm != null) fallbackBlacklist.add(bm);
        }
        ConfigurationSection worthRoot = cfg.getConfigurationSection("WORTH");
        if (worthRoot == null) {
            return;
        }
        for (String category : worthRoot.getKeys(false)) {
            ConfigurationSection sec = worthRoot.getConfigurationSection(category);
            if (sec == null) continue;
            String catUpper = category.toUpperCase(Locale.ROOT);
            if (catUpper.equals("AMETHYST")) {
                for (String toolKey : sec.getKeys(false)) {
                    amethystPrices.put(toolKey.toUpperCase(Locale.ROOT), sec.getDouble(toolKey));
                }
            } else if (catUpper.equals("BOOK")) {
                for (String enchKey : sec.getKeys(false)) {
                    ConfigurationSection enchSec = sec.getConfigurationSection(enchKey);
                    if (enchSec != null) {
                        for (String lvl : enchSec.getKeys(false)) {
                            bookPrices.put(enchKey.toUpperCase(Locale.ROOT) + ":" + lvl, enchSec.getDouble(lvl));
                        }
                    } else {
                        bookPrices.put(enchKey.toUpperCase(Locale.ROOT) + ":1", sec.getDouble(enchKey));
                    }
                }
            } else if (catUpper.equals("POTION")) {
                for (String potKey : sec.getKeys(false)) {
                    potionPrices.put(potKey.toUpperCase(Locale.ROOT), sec.getDouble(potKey));
                }
            } else {
                for (String matName : sec.getKeys(false)) {
                    Material mat = CompatUtil.matchMaterial(matName, null);
                    if (mat != null) {
                        double price = sec.getDouble(matName);
                        if (price > 0) {
                            itemPrices.put(mat, price);
                            itemCategories.put(mat, catUpper.equals("POTION") ? "POTIONS" : catUpper);
                        }
                    }
                }
            }
        }
    }

    public double getUnitWorth(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return 0.0;
        }
        if (amethystToolManager != null) {
            String toolType = amethystToolManager.getToolType(item);
            if (toolType != null) {
                return amethystPrices.getOrDefault(toolType.toUpperCase(Locale.ROOT), 3000.0);
            }
        }
        Material mat = item.getType();
        if (mat == Material.ENCHANTED_BOOK && item.getItemMeta() instanceof EnchantmentStorageMeta esm) {
            double total = itemPrices.getOrDefault(mat, 0.0);
            for (Map.Entry<Enchantment, Integer> e : esm.getStoredEnchants().entrySet()) {
                String k = e.getKey().getKey().getKey().toUpperCase(Locale.ROOT) + ":" + e.getValue();
                total += bookPrices.getOrDefault(k, bookPrices.getOrDefault(e.getKey().getName().toUpperCase(Locale.ROOT) + ":" + e.getValue(), 0.0));
            }
            return total;
        }
        if ((mat == Material.POTION || mat == Material.SPLASH_POTION || mat == Material.LINGERING_POTION)
                && item.getItemMeta() instanceof PotionMeta pm) {
            String key = pm.getBasePotionData().getType().name().toUpperCase(Locale.ROOT);
            if (pm.getBasePotionData().isUpgraded()) {
                double upgraded = potionPrices.getOrDefault(key + "_2", -1.0);
                if (upgraded > 0) return upgraded;
            }
            if (pm.getBasePotionData().isExtended()) {
                double ext = potionPrices.getOrDefault(key + "_LONG", -1.0);
                if (ext > 0) return ext;
            }
            return potionPrices.getOrDefault(key, itemPrices.getOrDefault(mat, fallbackEnabled ? 25.0 : 0.0));
        }
        Double explicit = itemPrices.get(mat);
        if (explicit != null) {
            return explicit;
        }
        if (fallbackEnabled && mat.isItem() && !mat.isAir() && !fallbackBlacklist.contains(mat)) {
            return computeFallbackWorth(mat);
        }
        return 0.0;
    }

    public static double computeFallbackWorth(Material mat) {
        String n = mat.name();
        if (n.contains("NETHERITE")) return 1500.0;
        if (n.contains("DIAMOND")) return 200.0;
        if (n.contains("EMERALD")) return 100.0;
        if (n.contains("GOLD") && !n.contains("GOLDEN_APPLE") && !n.contains("GOLDEN_CARROT")) return 40.0;
        if (n.contains("IRON") || n.contains("ANVIL") || n.contains("HOPPER") || n.contains("CAULDRON")) return 25.0;
        if (n.contains("COPPER")) return 10.0;
        if (n.contains("REDSTONE") || n.contains("PISTON") || n.contains("OBSERVER")
                || n.contains("COMPARATOR") || n.contains("REPEATER") || n.endsWith("RAIL")) return 12.0;
        if (n.startsWith("MUSIC_DISC_") || n.contains("SMITHING_TEMPLATE") || n.contains("BANNER_PATTERN")
                || n.contains("DRAGON") || n.contains("WITHER") || n.contains("SHULKER") || n.contains("ECHO_SHARD")) return 80.0;
        if (n.contains("BOOK") || n.contains("POTION")) return 25.0;
        if (mat.isEdible()) return 6.0;
        if (n.endsWith("_STAIRS") || n.endsWith("_SLAB") || n.endsWith("_FENCE") || n.endsWith("_FENCE_GATE")
                || n.endsWith("_DOOR") || n.endsWith("_TRAPDOOR") || n.endsWith("_SIGN") || n.endsWith("_WALL")
                || n.endsWith("_WOOL") || n.endsWith("_CONCRETE") || n.endsWith("_TERRACOTTA") || n.endsWith("_CARPET")
                || n.endsWith("_GLASS") || n.endsWith("_GLASS_PANE") || n.endsWith("_BANNER") || n.endsWith("_BED")) return 3.0;
        if (n.endsWith("_LEAVES") || n.endsWith("_SAPLING") || n.endsWith("_SEEDS") || n.endsWith("_DYE")
                || n.contains("FLOWER") || n.contains("TULIP") || n.contains("ORCHID") || n.equals("POPPY")
                || n.equals("DANDELION") || n.equals("CORNFLOWER") || n.equals("LILY_OF_THE_VALLEY")) return 2.0;
        if (mat.isBlock()) return 2.0;
        return 5.0;
    }

    /**
     * Returns total worth of the ItemStack (amount * unitPrice), including recursive Shulker contents when enabled.
     */
    public double getStackWorth(ItemStack item, boolean includeShulkerContents) {
        if (item == null || item.getType().isAir()) {
            return 0.0;
        }
        double total = getUnitWorth(item) * item.getAmount();
        if (includeShulkerContents && CompatUtil.isShulkerBox(item.getType())) {
            List<ItemStack> contents = CompatUtil.getShulkerContents(item);
            for (ItemStack inner : contents) {
                total += getStackWorth(inner, true);
            }
        }
        return total;
    }

    public String getCategory(ItemStack item) {
        if (item == null || item.getType().isAir()) return "BLOCKS";
        Material mat = item.getType();
        if (mat == Material.ENCHANTED_BOOK) return "BOOK";
        if (mat == Material.POTION || mat == Material.SPLASH_POTION || mat == Material.LINGERING_POTION) return "POTIONS";
        return itemCategories.getOrDefault(mat, "BLOCKS");
    }

    public String getPriceKey(ItemStack item) {
        if (item == null || item.getType().isAir()) return "AIR";
        return item.getType().name().toUpperCase(Locale.ROOT);
    }

    public void setWorth(Material material, String category, double price) {
        String cat = category == null || category.isBlank() ? itemCategories.getOrDefault(material, "BLOCKS") : category.toUpperCase(Locale.ROOT);
        if (price <= 0) {
            itemPrices.remove(material);
            itemCategories.remove(material);
            configManager.worth().set("WORTH." + cat + "." + material.name(), null);
        } else {
            itemPrices.put(material, price);
            itemCategories.put(material, cat);
            configManager.worth().set("WORTH." + cat + "." + material.name(), price);
        }
        configManager.save("worth.yml");
    }

    public Map<Material, Double> getAllItemPrices() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(itemPrices));
    }

    public int count() {
        return itemPrices.size() + bookPrices.size() + potionPrices.size() + amethystPrices.size();
    }

    public boolean isShulkerBox(ItemStack item) {
        return item != null && CompatUtil.isShulkerBox(item.getType());
    }

    public ItemMeta safeMeta(ItemStack item) {
        return item != null ? item.getItemMeta() : null;
    }
}
