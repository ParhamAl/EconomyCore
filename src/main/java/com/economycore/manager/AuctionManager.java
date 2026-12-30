package com.economycore.manager;

import com.economycore.compat.NumberFormatUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import com.economycore.model.AuctionListing;
import com.economycore.storage.RedisSyncService;
import com.economycore.storage.StorageProvider;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Full Auction House (/ah) — fixes one of the most requested missing features in EconomySMP Core.
 */
public final class AuctionManager {

    public static final String CLAIM_SOURCE = "AUCTION";

    private final ConfigManager configManager;
    private final StorageProvider storage;
    private final EconomyManager economyManager;
    private final LanguageManager languageManager;
    private final SoundManager soundManager;
    private final TaskScheduler scheduler;
    private final RedisSyncService redis;
    private final Map<Long, AuctionListing> listings = new ConcurrentHashMap<>();
    private final Set<Long> claimedIds = ConcurrentHashMap.newKeySet();

    public AuctionManager(ConfigManager configManager, StorageProvider storage,
                          EconomyManager economyManager, LanguageManager languageManager,
                          SoundManager soundManager, TaskScheduler scheduler, RedisSyncService redis) {
        this.configManager = configManager;
        this.storage = storage;
        this.economyManager = economyManager;
        this.languageManager = languageManager;
        this.soundManager = soundManager;
        this.scheduler = scheduler;
        this.redis = redis;
    }

    public void load() {
        listings.clear();
        for (AuctionListing l : storage.loadActiveAuctions()) {
            if (l.isExpired()) {
                storage.deleteAuction(l.getId());
                storage.addClaimableItem(l.getSellerUuid(), CLAIM_SOURCE, l.getItem());
            } else {
                listings.put(l.getId(), l);
            }
        }
    }

    public void startExpirationTask() {
        scheduler.runAsyncTimer(this::sweepExpired, 1200L, 1200L);
    }

    public void sweepExpired() {
        for (AuctionListing l : new ArrayList<>(listings.values())) {
            if (l.isExpired() && listings.remove(l.getId()) != null) {
                storage.deleteAuction(l.getId());
                storage.addClaimableItem(l.getSellerUuid(), CLAIM_SOURCE, l.getItem());
            }
        }
    }

    public int getListingLimit(Player player) {
        int max = configManager.auction().getInt("AUCTION.DEFAULT-LISTING-LIMIT", 5);
        for (int i = 50; i >= 1; i--) {
            if (player.hasPermission("economy.ah.limit." + i)) {
                return Math.max(max, i);
            }
        }
        return max;
    }

    public int countPlayerListings(UUID uuid) {
        int count = 0;
        for (AuctionListing l : listings.values()) {
            if (l.getSellerUuid().equals(uuid)) count++;
        }
        return count;
    }

    public int getActiveCount() {
        return listings.size();
    }

    public double getTaxPercent() {
        return Math.max(0.0, Math.min(99.0, configManager.auction().getDouble("AUCTION.TAX-PERCENT", 5.0)));
    }

    public double getListingFee() {
        return Math.max(0.0, configManager.auction().getDouble("AUCTION.LISTING-FEE", 0.0));
    }

    public static double computeNetPayout(double price, double taxPercent) {
        double clamped = Math.max(0.0, Math.min(99.0, taxPercent));
        return Math.max(0.0, price * (1.0 - clamped / 100.0));
    }

    public boolean listItem(Player player, ItemStack item, double price) {
        if (item == null || item.getType().isAir()) {
            languageManager.send(player, "AUCTION.HOLD-ITEM");
            return false;
        }
        double min = configManager.auction().getDouble("AUCTION.MIN-PRICE", 1.0);
        double max = configManager.auction().getDouble("AUCTION.MAX-PRICE", 100_000_000_000.0);
        if (price < min || price > max) {
            languageManager.send(player, "AUCTION.INVALID-PRICE", "min", NumberFormatUtil.formatCommas(min), "max", NumberFormatUtil.formatCommas(max));
            return false;
        }
        int limit = getListingLimit(player);
        if (countPlayerListings(player.getUniqueId()) >= limit) {
            languageManager.send(player, "AUCTION.LIMIT-REACHED", "limit", limit);
            return false;
        }
        double fee = getListingFee();
        if (fee > 0 && !economyManager.takeMoney(player.getUniqueId(), fee, "AH_FEE", "AUCTION", "Listing fee")) {
            languageManager.send(player, "PURCHASE.NO-MONEY");
            return false;
        }

        ItemStack clone = item.clone();
        player.getInventory().setItemInMainHand(null);

        long now = System.currentTimeMillis();
        long durationMs = Math.max(1L, configManager.auction().getLong("AUCTION.DURATION-HOURS", 48L)) * 3_600_000L;
        String category = categorize(clone.getType());

        scheduler.runAsync(() -> {
            long id = storage.createAuction(player.getUniqueId(), player.getName(), clone, category, price, now, now + durationMs);
            if (id > 0) {
                listings.put(id, new AuctionListing(id, player.getUniqueId(), player.getName(), clone, category, price, now, now + durationMs));
                redis.publish("AH_REFRESH", String.valueOf(id));
            }
        });

        soundManager.play(player, "AUCTION.LIST");
        languageManager.send(player, "AUCTION.LISTED", "price", NumberFormatUtil.formatCommas(price));
        return true;
    }

    public boolean buyListing(Player buyer, long listingId) {
        AuctionListing listing = listings.get(listingId);
        if (listing == null || listing.isExpired()) {
            languageManager.send(buyer, "AUCTION.NOT-FOUND");
            return false;
        }
        if (listing.getSellerUuid().equals(buyer.getUniqueId())) {
            return cancelListing(buyer, listingId);
        }
        if (buyer.getInventory().firstEmpty() == -1) {
            languageManager.send(buyer, "PURCHASE.FULL-INVENTORY");
            return false;
        }

        synchronized (this) {
            listing = listings.remove(listingId);
            if (listing == null) {
                languageManager.send(buyer, "AUCTION.NOT-FOUND");
                return false;
            }
            if (!economyManager.takeMoney(buyer.getUniqueId(), listing.getPrice(), "AH_BUY", listing.getSellerName(), listing.getItem().getType().name())) {
                listings.put(listingId, listing);
                soundManager.play(buyer, "SHOP.NO-MONEY");
                languageManager.send(buyer, "PURCHASE.NO-MONEY");
                return false;
            }
        }

        double net = computeNetPayout(listing.getPrice(), getTaxPercent());
        economyManager.addMoney(listing.getSellerUuid(), net, "AH_SELL", buyer.getName(), listing.getItem().getType().name());
        buyer.getInventory().addItem(listing.getItem()).values().forEach(left -> buyer.getWorld().dropItemNaturally(buyer.getLocation(), left));

        AuctionListing finalListing = listing;
        scheduler.runAsync(() -> storage.deleteAuction(finalListing.getId()));
        redis.publish("AH_REFRESH", String.valueOf(listingId));

        soundManager.play(buyer, "SHOP.BUY-SUCCESS");
        languageManager.send(buyer, "AUCTION.BOUGHT",
                "item", finalListing.getItem().getType().name(),
                "price", NumberFormatUtil.formatCommas(finalListing.getPrice()),
                "seller", finalListing.getSellerName());

        Player seller = Bukkit.getPlayer(finalListing.getSellerUuid());
        if (seller != null && seller.isOnline()) {
            soundManager.play(seller, "PAY.SUCCESS-RECEIVER");
            languageManager.send(seller, "AUCTION.SOLD",
                    "item", finalListing.getItem().getType().name(),
                    "buyer", buyer.getName(),
                    "price", NumberFormatUtil.formatCommas(net));
        }
        return true;
    }

    public boolean cancelListing(Player player, long listingId) {
        AuctionListing removed;
        synchronized (this) {
            AuctionListing existing = listings.get(listingId);
            if (existing == null || (!existing.getSellerUuid().equals(player.getUniqueId()) && !player.hasPermission("economy.admin"))) {
                languageManager.send(player, "AUCTION.NOT-FOUND");
                return false;
            }
            removed = listings.remove(listingId);
        }
        if (removed == null) return false;

        if (player.getInventory().firstEmpty() != -1 && removed.getSellerUuid().equals(player.getUniqueId())) {
            player.getInventory().addItem(removed.getItem());
            scheduler.runAsync(() -> storage.deleteAuction(removed.getId()));
        } else {
            scheduler.runAsync(() -> {
                storage.deleteAuction(removed.getId());
                storage.addClaimableItem(removed.getSellerUuid(), CLAIM_SOURCE, removed.getItem());
            });
        }
        soundManager.play(player, "AUCTION.CANCEL");
        languageManager.send(player, "AUCTION.CANCELLED");
        return true;
    }

    public List<AuctionListing> queryListings(String category, String search, String sortMode, UUID onlySeller) {
        List<AuctionListing> out = new ArrayList<>();
        String cat = category == null || category.isBlank() ? "ALL" : category.toUpperCase(Locale.ROOT);
        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);

        for (AuctionListing l : listings.values()) {
            if (l.isExpired()) continue;
            if (onlySeller != null && !l.getSellerUuid().equals(onlySeller)) continue;
            if (!cat.equals("ALL") && !l.getCategory().equalsIgnoreCase(cat)) continue;
            if (!q.isEmpty()) {
                String matName = l.getItem().getType().name().toLowerCase(Locale.ROOT);
                String seller = l.getSellerName().toLowerCase(Locale.ROOT);
                if (!matName.contains(q) && !seller.contains(q)) continue;
            }
            out.add(l);
        }

        Comparator<AuctionListing> cmp = switch (sortMode == null ? "NEWEST" : sortMode.toUpperCase(Locale.ROOT)) {
            case "LOWEST" -> Comparator.comparingDouble(AuctionListing::getPrice);
            case "HIGHEST" -> Comparator.comparingDouble(AuctionListing::getPrice).reversed();
            case "ENDING" -> Comparator.comparingLong(AuctionListing::getExpiresAt);
            default -> Comparator.comparingLong(AuctionListing::getCreatedAt).reversed();
        };
        out.sort(cmp);
        return out;
    }

    public Map<Long, ItemStack> getClaimable(UUID uuid) {
        Map<Long, ItemStack> raw = storage.getClaimableItems(uuid, CLAIM_SOURCE);
        raw.keySet().removeAll(claimedIds);
        return raw;
    }

    public void claimItem(Player player, long claimId, ItemStack item) {
        if (player.getInventory().firstEmpty() == -1) {
            languageManager.send(player, "PURCHASE.FULL-INVENTORY");
            return;
        }
        if (!claimedIds.add(claimId)) {
            return;
        }
        scheduler.runAsync(() -> storage.deleteClaimableItem(claimId));
        player.getInventory().addItem(item);
        soundManager.play(player, "PAY.SUCCESS-RECEIVER");
    }

    private String categorize(Material mat) {
        String n = mat.name();
        if (n.endsWith("_SWORD") || n.endsWith("_AXE") || n.equals("BOW") || n.equals("CROSSBOW") || n.equals("TRIDENT") || n.equals("MACE")) return "WEAPONS";
        if (n.endsWith("_HELMET") || n.endsWith("_CHESTPLATE") || n.endsWith("_LEGGINGS") || n.endsWith("_BOOTS") || n.equals("ELYTRA") || n.equals("SHIELD")) return "ARMOR";
        if (n.endsWith("_PICKAXE") || n.endsWith("_SHOVEL") || n.endsWith("_HOE")) return "TOOLS";
        if (mat.isEdible()) return "FOOD";
        if (mat.isBlock()) return "BLOCKS";
        return "MISC";
    }
}
