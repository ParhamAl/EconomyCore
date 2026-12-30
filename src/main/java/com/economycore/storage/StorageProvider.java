package com.economycore.storage;

import com.economycore.model.AuctionListing;
import com.economycore.model.BountyData;
import com.economycore.model.BuyOrder;
import com.economycore.model.CuboidArea;
import com.economycore.model.KillDeathRecord;
import com.economycore.model.MarketPriceState;
import com.economycore.model.PlayerProfile;
import com.economycore.model.ShopChestData;
import com.economycore.model.TeamData;
import com.economycore.model.TransactionRecord;
import com.economycore.model.WarpData;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface StorageProvider {

    void init() throws Exception;

    void close();

    // Profiles
    PlayerProfile loadProfile(UUID uuid);

    PlayerProfile loadProfileByName(String username);

    void saveProfile(PlayerProfile profile);

    List<PlayerProfile> loadAllProfilesForLeaderboard();

    void wipeProfiles(boolean resetMoney, boolean resetShards, boolean resetHomes, boolean resetSellProgress);

    // Teams
    List<TeamData> loadAllTeams();

    void saveTeam(TeamData team);

    void deleteTeam(String name);

    void wipeTeams();

    // Bounties
    List<BountyData> loadAllBounties();

    void saveBounty(BountyData bounty);

    void deleteBounty(UUID targetUuid);

    void wipeBounties();

    // Warps
    List<WarpData> loadAllWarps();

    void saveWarp(WarpData warp);

    void deleteWarp(String name);

    // Cuboids
    List<CuboidArea> loadAllCuboids();

    void saveCuboid(CuboidArea area);

    void deleteCuboid(String id);

    // Transactions & Kill/Death History
    void logTransaction(TransactionRecord record);

    List<TransactionRecord> getTransactions(UUID playerUuid, String currency, int limit);

    void logKillDeath(KillDeathRecord record);

    List<KillDeathRecord> getKillDeathHistory(UUID playerUuid, int limit);

    // Auction House
    List<AuctionListing> loadActiveAuctions();

    long createAuction(UUID sellerUuid, String sellerName, ItemStack item, String category, double price, long createdAt, long expiresAt);

    void deleteAuction(long id);

    void addClaimableItem(UUID playerUuid, String source, ItemStack item);

    Map<Long, ItemStack> getClaimableItems(UUID playerUuid, String source);

    void deleteClaimableItem(long id);

    // Buy Orders
    List<BuyOrder> loadActiveOrders();

    long createOrder(UUID buyerUuid, String buyerName, String materialName, int totalAmount, double pricePerItem, long createdAt, long expiresAt);

    void updateOrderDelivered(long id, int deliveredAmount);

    void deleteOrder(long id);

    // Dynamic Pricing
    List<MarketPriceState> loadMarketPrices();

    void saveMarketPrice(MarketPriceState state);

    // Shop Chests
    List<ShopChestData> loadAllShopChests();

    void saveShopChest(ShopChestData chest);

    void deleteShopChest(String id);

    // 6-Row EnderChests
    ItemStack[] loadEnderChest(UUID uuid);

    void saveEnderChest(UUID uuid, ItemStack[] contents);
}
