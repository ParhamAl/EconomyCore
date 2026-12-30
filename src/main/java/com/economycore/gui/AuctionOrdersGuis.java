package com.economycore.gui;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import com.economycore.manager.AuctionManager;
import com.economycore.manager.OrderManager;
import com.economycore.model.AuctionListing;
import com.economycore.model.BuyOrder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fully localized GUIs for Auction House (/ah) and Buy Orders (/orders).
 * Includes working My Orders toggle, Create Order helper, AH Search chat prompt,
 * empty-state indicators, and sound effects on every interaction.
 */
public final class AuctionOrdersGuis {

    private final LanguageManager lang;
    private final SoundManager sound;
    private final AuctionManager auctionManager;
    private final OrderManager orderManager;
    private final Map<UUID, Boolean> searchPrompts = new ConcurrentHashMap<>();

    public AuctionOrdersGuis(LanguageManager lang, SoundManager sound,
                             AuctionManager auctionManager, OrderManager orderManager) {
        this.lang = lang;
        this.sound = sound;
        this.auctionManager = auctionManager;
        this.orderManager = orderManager;
    }

    public boolean consumeAhSearchPrompt(UUID uuid) {
        return searchPrompts.remove(uuid) != null;
    }

    public void openAuction(Player player, String category, String sortMode, String search, int page, UUID onlySeller) {
        if (page == 1 && onlySeller == null && (search == null || search.isEmpty()) && "ALL".equals(category)) {
            sound.play(player, "MENUS.OPEN");
        }
        List<AuctionListing> list = auctionManager.queryListings(category, search, sortMode, onlySeller);
        int maxPage = Math.max(1, (int) Math.ceil(list.size() / 45.0));
        int safePage = Math.max(1, Math.min(page, maxPage));
        String title = (onlySeller != null ? lang.get(player, "GUI.AH-MINE-TITLE") : lang.get(player, "GUI.AUCTION-TITLE")) + " &8- " + safePage + "/" + maxPage;
        EconomyGui gui = new EconomyGui(54, title);

        if (list.isEmpty()) {
            gui.setItem(22, new ItemBuilder(Material.PAPER)
                    .name(lang.get(player, "GUI.AH-EMPTY"))
                    .lore(lang.get(player, "GUI.AH-EMPTY-LORE")).build());
        } else {
            int start = (safePage - 1) * 45;
            for (int i = 0; i < 45 && start + i < list.size(); i++) {
                AuctionListing l = list.get(start + i);
                long remSec = Math.max(0L, (l.getExpiresAt() - System.currentTimeMillis()) / 1000L);
                boolean isMine = l.getSellerUuid().equals(player.getUniqueId());
                ItemStack display = new ItemBuilder(l.getItem())
                        .addLore(
                                "",
                                lang.get(player, "GUI.AH-PRICE", "price", NumberFormatUtil.formatCommas(l.getPrice())),
                                lang.get(player, "GUI.AH-SELLER", "seller", l.getSellerName()),
                                lang.get(player, "GUI.AH-EXPIRES", "time", NumberFormatUtil.formatDuration(remSec)),
                                isMine ? lang.get(player, "GUI.AH-CLICK-CANCEL") : lang.get(player, "GUI.AH-CLICK-BUY")
                        ).build();
                gui.setItem(i, display, e -> {
                    sound.play(player, "MENUS.BUTTON-CLICK");
                    if (isMine) {
                        auctionManager.cancelListing(player, l.getId());
                        openAuction(player, category, sortMode, search, safePage, onlySeller);
                    } else {
                        ConfirmGui.open(player, lang.get(player, "GUI.CONFIRM-TITLE"), display, lang, sound,
                                () -> {
                                    auctionManager.buyListing(player, l.getId());
                                    openAuction(player, category, sortMode, search, safePage, onlySeller);
                                },
                                () -> openAuction(player, category, sortMode, search, safePage, onlySeller));
                    }
                });
            }
        }

        if (safePage > 1) {
            gui.setItem(45, new ItemBuilder(Material.ARROW).name("&a" + lang.get(player, "GUI.BACK")).build(), e -> {
                sound.play(player, "MENUS.PAGE-TURN");
                openAuction(player, category, sortMode, search, safePage - 1, onlySeller);
            });
        }
        boolean viewingMine = onlySeller != null;
        gui.setItem(47, new ItemBuilder(viewingMine ? Material.LIME_CONCRETE : Material.CHEST)
                .name(lang.get(player, viewingMine ? "GUI.AH-ALL-LISTINGS" : "GUI.AH-MY-LISTINGS"))
                .lore(lang.get(player, "GUI.AH-ACTIVE-COUNT", "count", auctionManager.countPlayerListings(player.getUniqueId()))).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openAuction(player, "ALL", sortMode, "", 1, viewingMine ? null : player.getUniqueId());
        });
        gui.setItem(48, new ItemBuilder(Material.ENDER_CHEST)
                .name(lang.get(player, "GUI.AH-CLAIM-BOX"))
                .lore(lang.get(player, "GUI.AH-CLAIM-LORE")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openAuctionClaim(player);
        });
        gui.setItem(49, new ItemBuilder(Material.HOPPER)
                .name(lang.get(player, "GUI.SORT", "mode", sortMode))
                .lore(lang.get(player, "GUI.CLICK-SORT")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            String next = switch (sortMode.toUpperCase()) {
                case "NEWEST" -> "LOWEST";
                case "LOWEST" -> "HIGHEST";
                case "HIGHEST" -> "ENDING";
                default -> "NEWEST";
            };
            openAuction(player, category, next, search, 1, onlySeller);
        });
        gui.setItem(50, new ItemBuilder(Material.COMPASS)
                .name(lang.get(player, "GUI.CATEGORY", "category", category))
                .lore(lang.get(player, "GUI.CLICK-CATEGORY")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            String next = switch (category.toUpperCase()) {
                case "ALL" -> "WEAPONS";
                case "WEAPONS" -> "ARMOR";
                case "ARMOR" -> "TOOLS";
                case "TOOLS" -> "BLOCKS";
                case "BLOCKS" -> "FOOD";
                case "FOOD" -> "MISC";
                default -> "ALL";
            };
            openAuction(player, next, sortMode, search, 1, onlySeller);
        });
        gui.setItem(51, new ItemBuilder(Material.OAK_SIGN)
                .name(lang.get(player, "GUI.SEARCH"))
                .lore(search == null || search.isEmpty() ? lang.get(player, "GUI.SEARCH-ALL") : lang.get(player, "GUI.SEARCH-FILTER", "filter", search)).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            searchPrompts.put(player.getUniqueId(), Boolean.TRUE);
            player.closeInventory();
            lang.send(player, "AUCTION.SEARCH-PROMPT");
        });
        if (safePage < maxPage) {
            gui.setItem(53, new ItemBuilder(Material.ARROW).name("&a" + lang.get(player, "GUI.NEXT")).build(), e -> {
                sound.play(player, "MENUS.PAGE-TURN");
                openAuction(player, category, sortMode, search, safePage + 1, onlySeller);
            });
        }
        gui.open(player);
    }

    public void openAuctionClaim(Player player) {
        sound.play(player, "MENUS.OPEN");
        Map<Long, ItemStack> items = auctionManager.getClaimable(player.getUniqueId());
        EconomyGui gui = new EconomyGui(54, lang.get(player, "GUI.CLAIM-TITLE"));
        if (items.isEmpty()) {
            gui.setItem(22, new ItemBuilder(Material.PAPER).name(lang.get(player, "GUI.CLAIM-EMPTY")).build());
        } else {
            int slot = 0;
            for (Map.Entry<Long, ItemStack> entry : items.entrySet()) {
                if (slot >= 45) break;
                gui.setItem(slot++, new ItemBuilder(entry.getValue()).addLore("", lang.get(player, "GUI.CLICK-CLAIM")).build(), e -> {
                    auctionManager.claimItem(player, entry.getKey(), entry.getValue());
                    openAuctionClaim(player);
                });
            }
        }
        gui.setItem(49, new ItemBuilder(Material.RED_STAINED_GLASS_PANE).name("&c" + lang.get(player, "GUI.BACK")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openAuction(player, "ALL", "NEWEST", "", 1, null);
        });
        gui.open(player);
    }

    public void openOrders(Player player, int page, UUID onlyBuyer) {
        if (page == 1 && onlyBuyer == null) {
            sound.play(player, "MENUS.OPEN");
        }
        boolean viewingMine = onlyBuyer != null;
        List<BuyOrder> list = orderManager.getOrders(onlyBuyer);
        int maxPage = Math.max(1, (int) Math.ceil(list.size() / 45.0));
        int safePage = Math.max(1, Math.min(page, maxPage));
        String title = lang.get(player, viewingMine ? "GUI.MY-ORDERS-TITLE" : "GUI.ORDERS-TITLE") + " &8- " + safePage + "/" + maxPage;
        EconomyGui gui = new EconomyGui(54, title);

        if (list.isEmpty()) {
            gui.setItem(22, new ItemBuilder(Material.PAPER)
                    .name(lang.get(player, viewingMine ? "GUI.MY-ORDERS-EMPTY" : "GUI.ORDERS-EMPTY"))
                    .lore(lang.get(player, "GUI.ORDERS-CREATE-LORE")).build());
        } else {
            int start = (safePage - 1) * 45;
            for (int i = 0; i < 45 && start + i < list.size(); i++) {
                BuyOrder o = list.get(start + i);
                Material mat = CompatUtil.matchMaterial(o.getMaterialName(), Material.PAPER);
                boolean isMine = o.getBuyerUuid().equals(player.getUniqueId());
                double pct = o.getTotalAmount() > 0 ? (o.getDeliveredAmount() * 100.0) / o.getTotalAmount() : 0.0;
                String bar = NumberFormatUtil.buildProgressBar(pct, 10, "■", "&a", "&7");
                long remSec = Math.max(0L, (o.getExpiresAt() - System.currentTimeMillis()) / 1000L);

                ItemStack icon;
                if (viewingMine || isMine) {
                    icon = new ItemBuilder(mat)
                            .name("&#6BF18D" + o.getMaterialName() + " &8(&f" + o.getDeliveredAmount() + "/" + o.getTotalAmount() + "&8)")
                            .lore(
                                    bar + " &f" + String.format("%.0f%%", pct),
                                    lang.get(player, "GUI.ORDERS-FILLED", "filled", o.getDeliveredAmount(), "total", o.getTotalAmount()),
                                    lang.get(player, "GUI.ORDERS-REMAINING", "remaining", o.getRemainingAmount()),
                                    lang.get(player, "GUI.ORDERS-PRICE", "price", NumberFormatUtil.formatCommas(o.getPricePerItem())),
                                    lang.get(player, "GUI.ORDERS-REFUNDABLE", "amount", NumberFormatUtil.formatCommas(o.getRemainingEscrow())),
                                    lang.get(player, "GUI.AH-EXPIRES", "time", NumberFormatUtil.formatDuration(remSec)),
                                    "",
                                    lang.get(player, "GUI.ORDERS-CLICK-CANCEL"),
                                    lang.get(player, "GUI.ORDERS-RIGHT-CLAIM")
                            ).hideFlags().build();
                } else {
                    icon = new ItemBuilder(mat)
                            .name("&#6BF18D" + o.getMaterialName() + " &8(&f" + o.getDeliveredAmount() + "/" + o.getTotalAmount() + "&8)")
                            .lore(
                                    bar + " &f" + String.format("%.0f%%", pct),
                                    lang.get(player, "GUI.ORDERS-BUYER", "buyer", o.getBuyerName()),
                                    lang.get(player, "GUI.ORDERS-PRICE", "price", NumberFormatUtil.formatCommas(o.getPricePerItem())),
                                    lang.get(player, "GUI.ORDERS-REMAINING", "remaining", o.getRemainingAmount()),
                                    lang.get(player, "GUI.AH-EXPIRES", "time", NumberFormatUtil.formatDuration(remSec)),
                                    "",
                                    lang.get(player, "GUI.ORDERS-CLICK-DELIVER")
                            ).hideFlags().build();
                }
                gui.setItem(i, icon, e -> {
                    sound.play(player, "MENUS.BUTTON-CLICK");
                    if (isMine) {
                        if (e.isRightClick()) {
                            openOrderClaim(player);
                        } else {
                            ConfirmGui.open(player, lang.get(player, "GUI.CONFIRM-TITLE"), icon, lang, sound,
                                    () -> {
                                        orderManager.cancelOrder(player, o.getId());
                                        openOrders(player, safePage, onlyBuyer);
                                    },
                                    () -> openOrders(player, safePage, onlyBuyer));
                        }
                    } else {
                        orderManager.deliverToOrder(player, o.getId());
                        openOrders(player, safePage, onlyBuyer);
                    }
                });
            }
        }

        if (safePage > 1) {
            gui.setItem(45, new ItemBuilder(Material.ARROW).name("&a" + lang.get(player, "GUI.BACK")).build(), e -> {
                sound.play(player, "MENUS.PAGE-TURN");
                openOrders(player, safePage - 1, onlyBuyer);
            });
        }
        gui.setItem(48, new ItemBuilder(viewingMine ? Material.LIME_CONCRETE : Material.CHEST)
                .name(lang.get(player, viewingMine ? "GUI.ORDERS-ALL" : "GUI.ORDERS-MINE"))
                .lore(lang.get(player, "GUI.ORDERS-ACTIVE-COUNT", "count", orderManager.countPlayerOrders(player.getUniqueId()))).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openOrders(player, 1, viewingMine ? null : player.getUniqueId());
        });
        gui.setItem(49, new ItemBuilder(Material.EMERALD)
                .name(lang.get(player, "GUI.ORDERS-CREATE"))
                .lore(lang.get(player, "GUI.ORDERS-CREATE-LORE")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            player.closeInventory();
            ColorUtil.sendSuggestHoverMessage(player,
                    lang.get(player, "ORDERS.CREATE-SUGGEST"),
                    lang.get(player, "GUI.ORDERS-CREATE-LORE"),
                    "/orders create DIAMOND 64 150");
        });
        gui.setItem(50, new ItemBuilder(Material.ENDER_CHEST)
                .name(lang.get(player, "GUI.ORDERS-CLAIM"))
                .lore(lang.get(player, "GUI.ORDERS-CLAIM-LORE")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openOrderClaim(player);
        });
        if (safePage < maxPage) {
            gui.setItem(53, new ItemBuilder(Material.ARROW).name("&a" + lang.get(player, "GUI.NEXT")).build(), e -> {
                sound.play(player, "MENUS.PAGE-TURN");
                openOrders(player, safePage + 1, onlyBuyer);
            });
        }
        gui.open(player);
    }

    public void openOrderClaim(Player player) {
        sound.play(player, "MENUS.OPEN");
        Map<Long, ItemStack> items = orderManager.getClaimable(player.getUniqueId());
        EconomyGui gui = new EconomyGui(54, lang.get(player, "GUI.CLAIM-TITLE"));
        if (items.isEmpty()) {
            gui.setItem(22, new ItemBuilder(Material.PAPER).name(lang.get(player, "GUI.CLAIM-EMPTY")).build());
        } else {
            int slot = 0;
            for (Map.Entry<Long, ItemStack> entry : items.entrySet()) {
                if (slot >= 45) break;
                gui.setItem(slot++, new ItemBuilder(entry.getValue()).addLore("", lang.get(player, "GUI.CLICK-CLAIM")).build(), e -> {
                    orderManager.claimItem(player, entry.getKey(), entry.getValue());
                    openOrderClaim(player);
                });
            }
        }
        gui.setItem(49, new ItemBuilder(Material.RED_STAINED_GLASS_PANE).name("&c" + lang.get(player, "GUI.BACK")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openOrders(player, 1, null);
        });
        gui.open(player);
    }
}
