package com.economycore.manager;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import com.economycore.model.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ShopManager {

    private final ConfigManager configManager;
    private final EconomyManager economyManager;
    private final ProfileManager profileManager;
    private final LanguageManager languageManager;
    private final SoundManager soundManager;
    private final TaskScheduler scheduler;
    private final Map<String, ShopCategory> categories = new LinkedHashMap<>();

    public ShopManager(ConfigManager configManager, EconomyManager economyManager,
                       ProfileManager profileManager, LanguageManager languageManager,
                       SoundManager soundManager, TaskScheduler scheduler) {
        this.configManager = configManager;
        this.economyManager = economyManager;
        this.profileManager = profileManager;
        this.languageManager = languageManager;
        this.soundManager = soundManager;
        this.scheduler = scheduler;
    }

    public void reload() {
        categories.clear();
        FileConfiguration cfg = configManager.shop();
        ConfigurationSection catRoot = cfg.getConfigurationSection("CATEGORIES");
        if (catRoot == null) return;

        for (String key : catRoot.getKeys(false)) {
            if (key.equalsIgnoreCase("MENU-TITLE") || key.equalsIgnoreCase("MENU-SIZE")) continue;
            ConfigurationSection sec = catRoot.getConfigurationSection(key);
            if (sec == null) continue;

            String upper = key.toUpperCase(Locale.ROOT);
            boolean enabled = sec.getBoolean("ENABLED", true);
            Material mat = CompatUtil.matchMaterial(sec.getString("MATERIAL", "CHEST"), Material.CHEST);
            String name = sec.getString("DISPLAY-NAME", "&#6BF18D" + key);
            String title = sec.getString("TITLE", "&8ѕʜᴏᴘ - " + key.toLowerCase(Locale.ROOT));
            int rawSize = sec.getInt("SIZE", 27);
            int size = Math.max(27, Math.min(54, ((rawSize + 8) / 9) * 9));
            int backSlot = Math.max(0, Math.min(size - 1, sec.getInt("BACK-BUTTON-SLOT", size - 9)));
            int slot = sec.getInt("SLOT", 10);
            String perm = sec.getString("PERMISSION", "");
            List<String> lore = sec.getStringList("LORE");

            List<ShopItem> items = new ArrayList<>();
            ConfigurationSection itemsSec = cfg.getConfigurationSection("ITEMS." + upper);
            if (itemsSec != null) {
                for (String ik : itemsSec.getKeys(false)) {
                    ConfigurationSection is = itemsSec.getConfigurationSection(ik);
                    if (is == null) continue;
                    Material imat = CompatUtil.matchMaterial(is.getString("MATERIAL", "STONE"), Material.STONE);
                    double price = is.contains("PRICE") ? is.getDouble("PRICE", 100.0) : is.getDouble("PRICE-PER-UNIT", 100.0);
                    String currency = is.getString("CURRENCY", upper.equals("SHARD") ? "SHARD" : "MONEY").toUpperCase(Locale.ROOT);
                    int amount = Math.max(1, is.getInt("AMOUNT", 1));
                    boolean giveItem = is.getBoolean("GIVE-ITEM", true);
                    String displayName = is.getString("DISPLAY-NAME", "");
                    List<String> ilore = is.getStringList("LORE");
                    List<String> commands = new ArrayList<>(is.getStringList("COMMANDS"));
                    if (commands.isEmpty() && is.isString("COMMAND")) {
                        String singleCmd = is.getString("COMMAND", "").trim();
                        if (!singleCmd.isEmpty()) commands.add(singleCmd);
                    }
                    int islot = is.getInt("SLOT", -1);
                    int page = Math.max(1, is.getInt("PAGE", 1));
                    List<String> enchantments = is.getStringList("ENCHANTMENTS");
                    String potionType = is.getString("POTION-TYPE", "");
                    int defaultMax = (imat == Material.TOTEM_OF_UNDYING || CompatUtil.isShulkerBox(imat)) ? 1 : (imat == Material.ENDER_PEARL ? 16 : 64);
                    int maxQty = Math.max(1, Math.min(64, is.getInt("MAX-QUANTITY", defaultMax)));
                    items.add(new ShopItem(ik, imat, price, currency, amount, giveItem, displayName, ilore, commands, islot, page, enchantments, potionType, maxQty));
                }
            }
            categories.put(upper, new ShopCategory(upper, enabled, mat, name, title, size, backSlot, slot, perm, lore, items));
        }
    }

    public Map<String, ShopCategory> getCategories() {
        return Collections.unmodifiableMap(categories);
    }

    public ShopCategory getCategory(String id) {
        return id == null ? null : categories.get(id.toUpperCase(Locale.ROOT));
    }

    public boolean purchase(Player player, ShopItem item, int quantity) {
        int qty = Math.max(1, Math.min(64, quantity));
        double totalCost = item.price() * qty;
        if (qty <= 0 || !Double.isFinite(totalCost) || totalCost < 0) {
            return false;
        }
        boolean isShard = item.currency().equalsIgnoreCase("SHARD") || item.currency().equalsIgnoreCase("SHARDS");
        PlayerProfile profile = profileManager.getProfile(player);

        if (item.giveItem() && player.getInventory().firstEmpty() == -1) {
            soundManager.play(player, "SHOP.NO-MONEY");
            languageManager.send(player, "PURCHASE.FULL-INVENTORY");
            return false;
        }

        if (isShard) {
            long shardCost = (long) Math.ceil(totalCost);
            if (!economyManager.takeShards(player.getUniqueId(), shardCost, "SHOP_BUY", "SHOP", item.material().name() + " x" + (item.amount() * qty))) {
                soundManager.play(player, "SHOP.NO-MONEY");
                languageManager.send(player, "PURCHASE.NO-SHARDS");
                return false;
            }
            soundManager.play(player, "SHOP.BUY-SUCCESS");
            languageManager.send(player, "PURCHASE.SUCCESS-SHARDS",
                    "item", item.displayName().isEmpty() ? item.material().name() : item.displayName(),
                    "amount", shardCost);
        } else {
            if (!economyManager.takeMoney(player.getUniqueId(), totalCost, "SHOP_BUY", "SHOP", item.material().name() + " x" + (item.amount() * qty))) {
                soundManager.play(player, "SHOP.NO-MONEY");
                languageManager.send(player, "PURCHASE.NO-MONEY");
                return false;
            }
            profile.addMoneySpent(totalCost);
            soundManager.play(player, "SHOP.BUY-SUCCESS");
            languageManager.send(player, "PURCHASE.SUCCESS-MONEY",
                    "quantity", item.amount() * qty,
                    "item", item.displayName().isEmpty() ? item.material().name() : item.displayName(),
                    "amount", NumberFormatUtil.formatCommas(totalCost));
        }

        if (item.giveItem()) {
            int remaining = item.amount() * qty;
            while (remaining > 0) {
                int stackSize = Math.min(remaining, item.material().getMaxStackSize());
                ItemStack stack = new ItemStack(item.material(), stackSize);
                if (!item.displayName().isEmpty() || !item.lore().isEmpty() || !item.enchantments().isEmpty() || !item.potionType().isEmpty()) {
                    ItemMeta meta = stack.getItemMeta();
                    if (meta != null) {
                        if (!item.displayName().isEmpty()) meta.setDisplayName(ColorUtil.colorize(item.displayName()));
                        if (!item.lore().isEmpty()) meta.setLore(ColorUtil.colorize(item.lore()));
                        if (!item.enchantments().isEmpty()) {
                            for (String enchRaw : item.enchantments()) {
                                String[] parts = enchRaw.split(":");
                                org.bukkit.enchantments.Enchantment ench = CompatUtil.resolveEnchantment(parts[0]);
                                int lvl = 1;
                                if (parts.length > 1) {
                                    try { lvl = Integer.parseInt(parts[1]); } catch (NumberFormatException ignored) {}
                                }
                                if (ench != null) {
                                    if (meta instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta esm) {
                                        esm.addStoredEnchant(ench, lvl, true);
                                    } else {
                                        meta.addEnchant(ench, lvl, true);
                                    }
                                }
                            }
                        }
                        if (!item.potionType().isEmpty() && meta instanceof org.bukkit.inventory.meta.PotionMeta pm) {
                            CompatUtil.applyBasePotionType(pm, item.potionType());
                        }
                        stack.setItemMeta(meta);
                    }
                }
                player.getInventory().addItem(stack).values().forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
                remaining -= stackSize;
            }
        }

        if (!item.commands().isEmpty()) {
            for (String cmd : item.commands()) {
                String parsed = cmd.replace("{player}", player.getName())
                        .replace("{username}", player.getName())
                        .replace("%player%", player.getName())
                        .replace("{amount}", String.valueOf(qty));
                scheduler.runGlobal(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed));
            }
        }
        return true;
    }

    public record ShopCategory(String id, boolean enabled, Material material, String displayName, String title,
                               int size, int backSlot, int slot, String permission, List<String> lore, List<ShopItem> items) {}

    public record ShopItem(String id, Material material, double price, String currency, int amount,
                           boolean giveItem, String displayName, List<String> lore,
                           List<String> commands, int slot, int page,
                           List<String> enchantments, String potionType, int maxQuantity) {}
}
