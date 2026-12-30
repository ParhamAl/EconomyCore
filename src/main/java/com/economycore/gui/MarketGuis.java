package com.economycore.gui;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import com.economycore.manager.BillfordManager;
import com.economycore.manager.DynamicPricingManager;
import com.economycore.manager.ProfileManager;
import com.economycore.manager.SellManager;
import com.economycore.manager.ShopManager;
import com.economycore.manager.WorthManager;
import com.economycore.model.PlayerProfile;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Market & Economy GUIs matching exact EconomySMP Core aesthetics:
 * Sell, Sell Multipliers, 20-Level Progress, Sell History, Worth, Shop, Purchase Confirm, Billford.
 */
public final class MarketGuis {

    private final ConfigManager configManager;
    private final LanguageManager lang;
    private final SoundManager sound;
    private final ProfileManager profileManager;
    private final WorthManager worthManager;
    private final DynamicPricingManager pricingManager;
    private final SellManager sellManager;
    private final ShopManager shopManager;
    private final BillfordManager billfordManager;

    public MarketGuis(ConfigManager configManager, LanguageManager lang, SoundManager sound,
                      ProfileManager profileManager, WorthManager worthManager,
                      DynamicPricingManager pricingManager, SellManager sellManager,
                      ShopManager shopManager, BillfordManager billfordManager) {
        this.configManager = configManager;
        this.lang = lang;
        this.sound = sound;
        this.profileManager = profileManager;
        this.worthManager = worthManager;
        this.pricingManager = pricingManager;
        this.sellManager = sellManager;
        this.shopManager = shopManager;
        this.billfordManager = billfordManager;
    }

    public void openSell(Player player) {
        sound.play(player, "MENUS.OPEN");
        EconomyGui gui = new EconomyGui(36, lang.get(player, "GUI.SELL-TITLE"));
        gui.setAllowPlayerItemInteraction(true);
        java.util.concurrent.atomic.AtomicBoolean processed = new java.util.concurrent.atomic.AtomicBoolean(false);
        gui.setOnClose(event -> {
            if (!processed.compareAndSet(false, true)) return;
            ItemStack[] contents = event.getInventory().getContents().clone();
            event.getInventory().clear();
            SellManager.SellResult res = sellManager.sellItems(player, contents);
            // Return unsold items safely
            for (ItemStack rem : res.remainingItems()) {
                if (rem != null && !rem.getType().isAir()) {
                    player.getInventory().addItem(rem).values()
                            .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
                }
            }
            if (res.totalEarned() > 0) {
                sound.play(player, "SHOP.BUY-SUCCESS");
            }
        });
        gui.open(player);
    }

    public void openSellMultipliers(Player player) {
        sound.play(player, "MENUS.OPEN");
        PlayerProfile profile = profileManager.getProfile(player);
        double[] goals = sellManager.getLevelGoals();
        EconomyGui gui = new EconomyGui(27, lang.get(player, "GUI.SELL-MULTI-TITLE"));

        String[] cats = {"CROPS", "ORES", "MOBS", "NATURAL", "ARMOR_AND_TOOLS", "FISH", "BOOK", "POTIONS", "BLOCKS"};
        Material[] mats = {
                Material.WHEAT, Material.DIAMOND, Material.BONE, Material.OAK_LEAVES,
                CompatUtil.matchMaterial("NETHERITE_HELMET", Material.DIAMOND_HELMET),
                Material.TROPICAL_FISH, Material.BOOK, Material.BREWING_STAND, Material.BRICK
        };
        int[] slots = {9, 10, 11, 12, 13, 14, 15, 16, 17};

        for (int i = 0; i < cats.length; i++) {
            String cat = cats[i];
            double earned = profile.getCategoryEarned(cat);
            int level = SellManager.computeLevel(earned, goals);
            double nextGoal = level < goals.length ? goals[level] : goals[goals.length - 1];
            double pct = Math.min(100.0, (earned / Math.max(1.0, nextGoal)) * 100.0);
            String bar = NumberFormatUtil.buildProgressBar(pct, 10, "■", "&a", "&7");
            double nextMult = SellManager.computeMultiplierForLevel(Math.min(goals.length, level + 1));

            gui.setItem(slots[i], new ItemBuilder(mats[i])
                    .name("&#6BF18D" + ColorUtil.toSmallCaps(cat.replace('_', ' ')))
                    .lore(
                            "&7Level: &#6BF18D" + level + "/" + goals.length + " &8(&f" + String.format("%.1fx", SellManager.computeMultiplierForLevel(level)) + "&8)",
                            "&7Progress to &f" + String.format("%.1fx", nextMult),
                            bar + " &#6BF18D" + String.format("%.1f%%", pct),
                            "&8" + NumberFormatUtil.formatShort(earned) + " / " + NumberFormatUtil.formatShort(nextGoal)
                    ).hideFlags().build(), e -> {
                sound.play(player, "MENUS.BUTTON-CLICK");
                openProgress(player, cat);
            });
        }
        gui.open(player);
    }

    public void openProgress(Player player, String category) {
        PlayerProfile profile = profileManager.getProfile(player);
        double[] goals = sellManager.getLevelGoals();
        double earned = profile.getCategoryEarned(category);
        EconomyGui gui = new EconomyGui(54, "&8" + ColorUtil.toSmallCaps(category.replace('_', ' ') + " progress"));

        for (int i = 0; i < goals.length && i < 20; i++) {
            double goal = goals[i];
            boolean completed = earned >= goal;
            double pct = Math.min(100.0, (earned / Math.max(1.0, goal)) * 100.0);
            String bar = NumberFormatUtil.buildProgressBar(pct, 10, "■", "&a", "&7");
            int slot = (i < 7 ? 10 + i : (i < 14 ? 19 + (i - 7) : 28 + (i - 14)));
            gui.setItem(slot, new ItemBuilder(completed ? Material.LIME_STAINED_GLASS_PANE : Material.YELLOW_STAINED_GLASS_PANE)
                    .name(completed ? "&a" + ColorUtil.toSmallCaps("completed #" + (i + 1)) : "&e" + ColorUtil.toSmallCaps("working #" + (i + 1)))
                    .lore(
                            bar + " &f" + String.format("%.1fx", SellManager.computeMultiplierForLevel(i + 1)) + " " + String.format("%.0f%%", pct),
                            "&7" + NumberFormatUtil.formatShort(Math.min(earned, goal)) + "/" + NumberFormatUtil.formatShort(goal)
                    ).build());
        }
        gui.setItem(49, new ItemBuilder(Material.RED_STAINED_GLASS_PANE).name("&c" + lang.get(player, "GUI.BACK")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openSellMultipliers(player);
        });
        gui.open(player);
    }

    public void openSellHistory(Player player, int page, boolean sortByPrice) {
        openSellHistory(player, profileManager.getProfile(player), page, sortByPrice);
    }

    public void openSellHistory(Player viewer, PlayerProfile target, int page, boolean sortByPrice) {
        if (page == 1) sound.play(viewer, "MENUS.OPEN");
        List<PlayerProfile.SellHistoryEntry> entries = new ArrayList<>(target.getSellHistory().values());
        entries.sort(sortByPrice
                ? Comparator.comparingDouble(PlayerProfile.SellHistoryEntry::totalPrice).reversed()
                : Comparator.comparingLong(PlayerProfile.SellHistoryEntry::totalAmount).reversed());

        int maxPage = Math.max(1, (int) Math.ceil(entries.size() / 45.0));
        int safePage = Math.max(1, Math.min(page, maxPage));
        EconomyGui gui = new EconomyGui(54, lang.get(viewer, "GUI.SELL-HISTORY-TITLE") + " &8- " + safePage + "/" + maxPage);

        if (entries.isEmpty()) {
            gui.setItem(22, new ItemBuilder(Material.PAPER).name("&7No sell history yet.").build());
        } else {
            int start = (safePage - 1) * 45;
            for (int i = 0; i < 45 && start + i < entries.size(); i++) {
                PlayerProfile.SellHistoryEntry entry = entries.get(start + i);
                Material mat = CompatUtil.matchMaterial(entry.materialKey(), Material.PAPER);
                gui.setItem(i, new ItemBuilder(mat)
                        .name("&#6BF18D" + entry.materialKey())
                        .lore(
                                "&fTotal price: &a$" + NumberFormatUtil.formatCommas(entry.totalPrice()),
                                "&fTotal amount: &b" + NumberFormatUtil.formatCommas(entry.totalAmount())
                        ).hideFlags().build());
            }
        }

        if (safePage > 1) {
            gui.setItem(48, new ItemBuilder(Material.ARROW).name("&a" + lang.get(viewer, "GUI.BACK")).build(), e -> {
                sound.play(viewer, "MENUS.PAGE-TURN");
                openSellHistory(viewer, target, safePage - 1, sortByPrice);
            });
        }
        gui.setItem(49, new ItemBuilder(Material.HOPPER).name("&aSort")
                .lore("&fClick to sort", "", "&7(" + (sortByPrice ? "Price" : "Amount") + ")").build(), e -> {
            sound.play(viewer, "MENUS.BUTTON-CLICK");
            openSellHistory(viewer, target, 1, !sortByPrice);
        });
        if (safePage < maxPage) {
            gui.setItem(50, new ItemBuilder(Material.ARROW).name("&a" + lang.get(viewer, "GUI.NEXT")).build(), e -> {
                sound.play(viewer, "MENUS.PAGE-TURN");
                openSellHistory(viewer, target, safePage + 1, sortByPrice);
            });
        }
        gui.open(viewer);
    }

    public void openWorth(Player player, int page, boolean sortHigh) {
        if (page == 1) sound.play(player, "MENUS.OPEN");
        List<Map.Entry<Material, Double>> list = new ArrayList<>(worthManager.getAllItemPrices().entrySet());
        list.sort(sortHigh
                ? Map.Entry.<Material, Double>comparingByValue().reversed()
                : Map.Entry.comparingByValue());

        int maxPage = Math.max(1, (int) Math.ceil(list.size() / 45.0));
        int safePage = Math.max(1, Math.min(page, maxPage));
        EconomyGui gui = new EconomyGui(54, lang.get(player, "GUI.WORTH-TITLE") + " &8- " + safePage + "/" + maxPage);

        int start = (safePage - 1) * 45;
        for (int i = 0; i < 45 && start + i < list.size(); i++) {
            Map.Entry<Material, Double> e = list.get(start + i);
            double mult = pricingManager.getMultiplier(e.getKey().name());
            double effective = e.getValue() * mult;
            gui.setItem(i, new ItemBuilder(e.getKey())
                    .name("&#6BF18D" + e.getKey().name())
                    .lore(
                            "&7Worth: &a$" + NumberFormatUtil.formatPrice(effective),
                            "&8Base: $" + NumberFormatUtil.formatPrice(e.getValue()) + " (" + String.format("%.2fx", mult) + ")"
                    ).hideFlags().build());
        }

        if (safePage > 1) {
            gui.setItem(48, new ItemBuilder(Material.ARROW).name("&a" + lang.get(player, "GUI.BACK")).build(), e -> {
                sound.play(player, "MENUS.PAGE-TURN");
                openWorth(player, safePage - 1, sortHigh);
            });
        }
        gui.setItem(49, new ItemBuilder(Material.CAULDRON).name("&aSort")
                .lore("&7(" + (sortHigh ? "Highest" : "Lowest") + ")").build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openWorth(player, 1, !sortHigh);
        });
        if (safePage < maxPage) {
            gui.setItem(50, new ItemBuilder(Material.ARROW).name("&a" + lang.get(player, "GUI.NEXT")).build(), e -> {
                sound.play(player, "MENUS.PAGE-TURN");
                openWorth(player, safePage + 1, sortHigh);
            });
        }
        gui.open(player);
    }

    public void openShopCategories(Player player) {
        sound.play(player, "MENUS.OPEN");
        EconomyGui gui = new EconomyGui(configManager.shop().getInt("CATEGORIES.MENU-SIZE", 27), lang.get(player, "GUI.SHOP-TITLE"));
        for (ShopManager.ShopCategory cat : shopManager.getCategories().values()) {
            if (!cat.enabled()) continue;
            gui.setItem(cat.slot(), new ItemBuilder(cat.material())
                    .name(cat.displayName())
                    .lore(cat.lore()).hideFlags().build(), e -> {
                if (!cat.permission().isBlank() && !player.hasPermission(cat.permission())) {
                    sound.play(player, "COMMANDS.ERROR");
                    lang.send(player, "GENERAL.NO-PERMISSION");
                    return;
                }
                sound.play(player, "MENUS.BUTTON-CLICK");
                openShopCategory(player, cat, 1);
            });
        }
        gui.open(player);
    }

    public void openShopCategory(Player player, ShopManager.ShopCategory cat, int page) {
        int maxPage = cat.items().stream().mapToInt(ShopManager.ShopItem::page).max().orElse(1);
        int safePage = Math.max(1, Math.min(page, maxPage));
        String title = cat.title().replace("{page}", String.valueOf(safePage)).replace("{max-pages}", String.valueOf(maxPage));
        int size = cat.size();
        EconomyGui gui = new EconomyGui(size, title);

        int itemSlotLimit = Math.max(9, size - 9);
        int autoSlot = 0;
        for (ShopManager.ShopItem item : cat.items()) {
            if (item.page() != safePage) continue;
            int slot = item.slot() >= 0 && item.slot() < itemSlotLimit ? item.slot() : autoSlot++;
            boolean isShard = item.currency().equalsIgnoreCase("SHARD") || item.currency().equalsIgnoreCase("SHARDS");
            String priceLine = isShard
                    ? "&f" + ColorUtil.toSmallCaps("buy price:") + " &5" + NumberFormatUtil.formatCommas(item.price()) + "x &lShards"
                    : "&f" + ColorUtil.toSmallCaps("buy price:") + " &a$" + NumberFormatUtil.formatCommas(item.price());

            List<String> lore = new ArrayList<>(item.lore());
            lore.add("");
            lore.add(priceLine);
            gui.setItem(slot, new ItemBuilder(item.material(), item.amount())
                    .name(item.displayName().isEmpty() ? null : item.displayName())
                    .lore(lore).hideFlags().build(), e -> {
                sound.play(player, "MENUS.BUTTON-CLICK");
                openShopConfirm(player, cat, item, 1);
            });
        }

        gui.setItem(cat.backSlot(), new ItemBuilder(Material.RED_STAINED_GLASS_PANE).name("&c" + lang.get(player, "GUI.BACK")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openShopCategories(player);
        });
        if (safePage > 1) {
            gui.setItem(size - 8, new ItemBuilder(Material.ARROW).name("&a" + lang.get(player, "GUI.BACK")).build(), e -> {
                sound.play(player, "MENUS.PAGE-TURN");
                openShopCategory(player, cat, safePage - 1);
            });
        }
        if (safePage < maxPage) {
            gui.setItem(size - 1, new ItemBuilder(Material.ARROW).name("&a" + lang.get(player, "GUI.NEXT")).build(), e -> {
                sound.play(player, "MENUS.PAGE-TURN");
                openShopCategory(player, cat, safePage + 1);
            });
        }
        gui.open(player);
    }

    public void openShopConfirm(Player player, ShopManager.ShopCategory cat, ShopManager.ShopItem item, int quantity) {
        int maxQty = Math.max(1, Math.min(64, item.maxQuantity()));
        int qty = Math.max(1, Math.min(maxQty, quantity));
        boolean isShard = item.currency().equalsIgnoreCase("SHARD") || item.currency().equalsIgnoreCase("SHARDS");
        double total = item.price() * qty;
        EconomyGui gui = new EconomyGui(27, lang.get(player, "GUI.CONFIRM-TITLE"));

        String priceLine = isShard
                ? "&f" + ColorUtil.toSmallCaps("buy price:") + " &5" + NumberFormatUtil.formatCommas(total) + "x &lShards"
                : "&f" + ColorUtil.toSmallCaps("buy price:") + " &a$" + NumberFormatUtil.formatCommas(total);

        if (maxQty > 1) {
            gui.setItem(9, new ItemBuilder(Material.RED_STAINED_GLASS_PANE, Math.min(64, maxQty)).name("&c" + ColorUtil.toSmallCaps("remove 64")).build(),
                    e -> {
                        sound.play(player, "MENUS.BUTTON-CLICK");
                        openShopConfirm(player, cat, item, 1);
                    });
            gui.setItem(10, new ItemBuilder(Material.RED_STAINED_GLASS_PANE, Math.min(10, maxQty)).name("&c" + ColorUtil.toSmallCaps("remove 10")).build(),
                    e -> {
                        sound.play(player, "MENUS.BUTTON-CLICK");
                        openShopConfirm(player, cat, item, Math.max(1, qty - 10));
                    });
            gui.setItem(11, new ItemBuilder(Material.RED_STAINED_GLASS_PANE, 1).name("&c" + ColorUtil.toSmallCaps("remove 1")).build(),
                    e -> {
                        sound.play(player, "MENUS.BUTTON-CLICK");
                        openShopConfirm(player, cat, item, Math.max(1, qty - 1));
                    });
        }

        gui.setItem(13, new ItemBuilder(item.material(), Math.min(64, item.amount() * qty))
                .name(item.displayName().isEmpty() ? null : item.displayName())
                .lore(priceLine, "&7Quantity: &f" + qty + (maxQty < 64 ? " &8(max " + maxQty + ")" : "")).hideFlags().build());

        if (maxQty > 1) {
            gui.setItem(15, new ItemBuilder(Material.LIME_STAINED_GLASS_PANE, 1).name("&a" + ColorUtil.toSmallCaps("add 1")).build(),
                    e -> {
                        sound.play(player, "MENUS.BUTTON-CLICK");
                        openShopConfirm(player, cat, item, Math.min(maxQty, qty + 1));
                    });
            gui.setItem(16, new ItemBuilder(Material.LIME_STAINED_GLASS_PANE, Math.min(10, maxQty)).name("&a" + ColorUtil.toSmallCaps("add 10")).build(),
                    e -> {
                        sound.play(player, "MENUS.BUTTON-CLICK");
                        openShopConfirm(player, cat, item, Math.min(maxQty, qty + 10));
                    });
            gui.setItem(17, new ItemBuilder(Material.LIME_STAINED_GLASS_PANE, maxQty).name("&a" + ColorUtil.toSmallCaps("set to " + maxQty)).build(),
                    e -> {
                        sound.play(player, "MENUS.BUTTON-CLICK");
                        openShopConfirm(player, cat, item, maxQty);
                    });
        }

        gui.setItem(21, ItemBuilder.cancelPane("&c" + lang.get(player, "GUI.CANCEL"), lang.get(player, "GUI.CLICK-CANCEL")), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openShopCategory(player, cat, item.page());
        });
        gui.setItem(23, ItemBuilder.confirmPane("&a" + lang.get(player, "GUI.CONFIRM"), lang.get(player, "GUI.CLICK-CONFIRM")), e -> {
            shopManager.purchase(player, item, qty);
            openShopConfirm(player, cat, item, qty);
        });
        gui.open(player);
    }

    public void openBillford(Player player) {
        sound.play(player, "MENUS.OPEN");
        BillfordManager.BillfordTrade trade = billfordManager.getActiveTrade();
        EconomyGui gui = new EconomyGui(54, lang.get(player, "GUI.BILLFORD-TITLE"));
        gui.setItem(4, new ItemBuilder(Material.EMERALD)
                .name("&aTrade with Billford")
                .lore("&7Next trade in: &#00A4FC" + billfordManager.getCountdownFormatted()).build());

        if (trade == null) {
            gui.setItem(22, new ItemBuilder(Material.BARRIER).name("&cNo active trade").build());
            gui.open(player);
            return;
        }

        int[] reqSlots = {10, 11, 12, 19, 20, 21, 28, 29, 30};
        for (int i = 0; i < trade.required().size() && i < reqSlots.length; i++) {
            BillfordManager.BillfordReq req = trade.required().get(i);
            gui.setItem(reqSlots[i], new ItemBuilder(req.material(), Math.min(64, req.amount()))
                    .name("&#6BF18D" + req.material().name() + " x" + req.amount())
                    .lore("&7Fresh item required").build());
        }

        List<String> rewardLore = new ArrayList<>(ColorUtil.colorize(trade.rewardLore()));
        rewardLore.add("");
        rewardLore.add(ColorUtil.colorize("&7Next trade in: &#00A4FC" + billfordManager.getCountdownFormatted()));
        gui.setItem(24, new ItemBuilder(trade.rewardMaterial(), Math.min(64, trade.rewardAmount()))
                .name(trade.rewardName().isEmpty() ? "&aTrade Reward" : trade.rewardName())
                .lore(rewardLore).hideFlags().build());

        gui.setItem(49, new ItemBuilder(Material.HOPPER)
                .name("&a" + ColorUtil.toSmallCaps("trade"))
                .lore("&fClick to confirm the trade", "", "&7(you need fresh items in your inventory)").build(), e -> {
            billfordManager.executeTrade(player);
            openBillford(player);
        });
        gui.open(player);
    }
}
