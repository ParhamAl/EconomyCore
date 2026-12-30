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
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import org.bson.Document;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

/**
 * MongoDB storage provider for servers that prefer MongoDB over SQLite/MySQL.
 */
public final class MongoStorageProvider implements StorageProvider {

    private final FileConfiguration dbConfig;
    private final Logger logger;
    private MongoClient client;
    private MongoDatabase db;
    private final AtomicLong idSeq = new AtomicLong(System.currentTimeMillis());

    public MongoStorageProvider(FileConfiguration dbConfig, Logger logger) {
        this.dbConfig = dbConfig;
        this.logger = logger;
    }

    @Override
    public void init() {
        String uri = dbConfig.getString("MONGODB.URI", "mongodb://localhost:27017");
        String dbName = dbConfig.getString("MONGODB.DATABASE", "economycore");
        client = MongoClients.create(uri);
        db = client.getDatabase(dbName);
        logger.info("Connected to MongoDB database: " + dbName);
    }

    @Override
    public void close() {
        if (client != null) {
            client.close();
        }
    }

    private MongoCollection<Document> col(String name) {
        return db.getCollection(name);
    }

    @Override
    public PlayerProfile loadProfile(UUID uuid) {
        Document doc = col("profiles").find(Filters.eq("_id", uuid.toString())).first();
        return doc != null ? docToProfile(doc) : null;
    }

    @Override
    public PlayerProfile loadProfileByName(String username) {
        Document doc = col("profiles").find(Filters.regex("username", "^" + username + "$", "i")).first();
        return doc != null ? docToProfile(doc) : null;
    }

    @SuppressWarnings("unchecked")
    private PlayerProfile docToProfile(Document d) {
        PlayerProfile p = new PlayerProfile(UUID.fromString(d.getString("_id")), d.getString("username"));
        p.setMoney(d.getDouble("money") != null ? d.getDouble("money") : 0.0);
        Number shards = d.get("shards", Number.class);
        p.setShards(shards != null ? shards.longValue() : 0L);
        p.setKills(d.getInteger("kills", 0));
        p.setDeaths(d.getInteger("deaths", 0));
        Number pt = d.get("playtime", Number.class);
        p.setPlaytimeSeconds(pt != null ? pt.longValue() : 0L);
        Number bp = d.get("blocksPlaced", Number.class);
        p.setBlocksPlaced(bp != null ? bp.longValue() : 0L);
        Number bb = d.get("blocksBroken", Number.class);
        p.setBlocksBroken(bb != null ? bb.longValue() : 0L);
        Number mk = d.get("mobsKilled", Number.class);
        p.setMobsKilled(mk != null ? mk.longValue() : 0L);
        p.setKillStreak(d.getInteger("killStreak", 0));
        p.setHighestKillStreak(d.getInteger("highestKillStreak", 0));
        p.setMoneySpent(d.getDouble("moneySpent") != null ? d.getDouble("moneySpent") : 0.0);
        p.setMoneyMade(d.getDouble("moneyMade") != null ? d.getDouble("moneyMade") : 0.0);
        p.setLanguage(d.getString("language"));
        Number boost = d.get("boosterExpiresAt", Number.class);
        p.setBoosterExpiresAt(boost != null ? boost.longValue() : 0L);
        p.setTeamName(d.getString("teamName"));

        Document homes = d.get("homes", Document.class);
        if (homes != null) {
            for (String k : homes.keySet()) {
                Location loc = ItemSerializer.locationFromString(homes.getString(k));
                if (loc != null) p.getHomes().put(k, loc);
            }
        }
        Document homeNamesDoc = d.get("homeNames", Document.class);
        if (homeNamesDoc != null) {
            for (String k : homeNamesDoc.keySet()) {
                String n = homeNamesDoc.getString(k);
                if (n != null && !n.isBlank()) p.getHomeNames().put(k, n);
            }
        }
        Document settings = d.get("settings", Document.class);
        if (settings != null) {
            for (String k : settings.keySet()) {
                p.getSettings().put(k, settings.getBoolean(k, true));
            }
        }
        Document prog = d.get("sellProgress", Document.class);
        if (prog != null) {
            for (String k : prog.keySet()) {
                Number n = prog.get(k, Number.class);
                p.getSellCategoryEarned().put(k, n != null ? n.doubleValue() : 0.0);
            }
        }
        p.clearDirty();
        return p;
    }

    @Override
    public void saveProfile(PlayerProfile p) {
        Document homes = new Document();
        for (Map.Entry<String, Location> e : p.getHomes().entrySet()) {
            homes.put(e.getKey(), ItemSerializer.locationToString(e.getValue()));
        }
        Document homeNamesDoc = new Document();
        p.getHomeNames().forEach(homeNamesDoc::put);
        Document settings = new Document();
        p.getSettings().forEach(settings::put);
        Document prog = new Document();
        p.getSellCategoryEarned().forEach(prog::put);

        Document doc = new Document("_id", p.getUuid().toString())
                .append("username", p.getUsername())
                .append("money", p.getMoney())
                .append("shards", p.getShards())
                .append("kills", p.getKills())
                .append("deaths", p.getDeaths())
                .append("playtime", p.getPlaytimeSeconds())
                .append("blocksPlaced", p.getBlocksPlaced())
                .append("blocksBroken", p.getBlocksBroken())
                .append("mobsKilled", p.getMobsKilled())
                .append("killStreak", p.getKillStreak())
                .append("highestKillStreak", p.getHighestKillStreak())
                .append("moneySpent", p.getMoneySpent())
                .append("moneyMade", p.getMoneyMade())
                .append("language", p.getLanguage())
                .append("boosterExpiresAt", p.getBoosterExpiresAt())
                .append("teamName", p.getTeamName())
                .append("homes", homes)
                .append("homeNames", homeNamesDoc)
                .append("settings", settings)
                .append("sellProgress", prog);
        col("profiles").replaceOne(Filters.eq("_id", p.getUuid().toString()), doc, new ReplaceOptions().upsert(true));
        p.clearDirty();
    }

    @Override
    public List<PlayerProfile> loadAllProfilesForLeaderboard() {
        List<PlayerProfile> out = new ArrayList<>();
        for (Document d : col("profiles").find()) {
            out.add(docToProfile(d));
        }
        return out;
    }

    @Override
    public void wipeProfiles(boolean resetMoney, boolean resetShards, boolean resetHomes, boolean resetSellProgress) {
        List<org.bson.conversions.Bson> updates = new ArrayList<>();
        updates.add(Updates.set("kills", 0));
        updates.add(Updates.set("deaths", 0));
        updates.add(Updates.set("playtime", 0L));
        updates.add(Updates.set("blocksPlaced", 0L));
        updates.add(Updates.set("blocksBroken", 0L));
        updates.add(Updates.set("mobsKilled", 0L));
        updates.add(Updates.set("killStreak", 0));
        updates.add(Updates.set("highestKillStreak", 0));
        updates.add(Updates.set("moneySpent", 0.0));
        updates.add(Updates.set("moneyMade", 0.0));
        if (resetMoney) updates.add(Updates.set("money", 0.0));
        if (resetShards) updates.add(Updates.set("shards", 0L));
        if (resetHomes) updates.add(Updates.set("homes", new Document()));
        if (resetSellProgress) updates.add(Updates.set("sellProgress", new Document()));
        col("profiles").updateMany(new Document(), Updates.combine(updates));
    }

    @Override
    public List<TeamData> loadAllTeams() {
        List<TeamData> out = new ArrayList<>();
        for (Document d : col("teams").find()) {
            TeamData td = new TeamData(d.getString("_id"), UUID.fromString(d.getString("leader")), "Unknown");
            td.setPvpEnabled(d.getBoolean("pvp", false));
            td.setTeamHome(ItemSerializer.locationFromString(d.getString("home")));
            Document members = d.get("members", Document.class);
            if (members != null) {
                for (String key : members.keySet()) {
                    Document md = members.get(key, Document.class);
                    Set<TeamData.TeamPermission> perms = EnumSet.noneOf(TeamData.TeamPermission.class);
                    List<String> permList = md.getList("perms", String.class, List.of());
                    for (String ps : permList) {
                        try {
                            perms.add(TeamData.TeamPermission.valueOf(ps));
                        } catch (IllegalArgumentException ignored) {
                        }
                    }
                    UUID uid = UUID.fromString(key);
                    td.getMembers().put(uid, perms);
                    td.getMemberNames().put(uid, md.getString("name"));
                }
            }
            out.add(td);
        }
        return out;
    }

    @Override
    public void saveTeam(TeamData team) {
        Document members = new Document();
        for (Map.Entry<UUID, Set<TeamData.TeamPermission>> e : team.getMembers().entrySet()) {
            members.put(e.getKey().toString(), new Document("name", team.getMemberNames().getOrDefault(e.getKey(), "Unknown"))
                    .append("perms", e.getValue().stream().map(Enum::name).toList()));
        }
        Document doc = new Document("_id", team.getName())
                .append("leader", team.getLeader().toString())
                .append("home", ItemSerializer.locationToString(team.getTeamHome()))
                .append("pvp", team.isPvpEnabled())
                .append("members", members);
        col("teams").replaceOne(Filters.eq("_id", team.getName()), doc, new ReplaceOptions().upsert(true));
    }

    @Override
    public void deleteTeam(String name) {
        col("teams").deleteOne(Filters.eq("_id", name));
    }

    @Override
    public void wipeTeams() {
        col("teams").deleteMany(new Document());
        col("profiles").updateMany(new Document(), Updates.unset("teamName"));
    }

    @Override
    public List<BountyData> loadAllBounties() {
        List<BountyData> out = new ArrayList<>();
        for (Document d : col("bounties").find()) {
            String sUuid = d.getString("setterUuid");
            out.add(new BountyData(UUID.fromString(d.getString("_id")), d.getString("targetName"),
                    d.getDouble("amount"), sUuid != null && !sUuid.isBlank() ? UUID.fromString(sUuid) : null,
                    d.getString("setterName"), d.getLong("updatedAt")));
        }
        return out;
    }

    @Override
    public void saveBounty(BountyData b) {
        Document doc = new Document("_id", b.getTargetUuid().toString())
                .append("targetName", b.getTargetName())
                .append("amount", b.getAmount())
                .append("setterUuid", b.getLastSetterUuid() != null ? b.getLastSetterUuid().toString() : "")
                .append("setterName", b.getLastSetterName() != null ? b.getLastSetterName() : "")
                .append("updatedAt", b.getUpdatedAt());
        col("bounties").replaceOne(Filters.eq("_id", b.getTargetUuid().toString()), doc, new ReplaceOptions().upsert(true));
    }

    @Override
    public void deleteBounty(UUID targetUuid) {
        col("bounties").deleteOne(Filters.eq("_id", targetUuid.toString()));
    }

    @Override
    public void wipeBounties() {
        col("bounties").deleteMany(new Document());
    }

    @Override
    public List<WarpData> loadAllWarps() {
        List<WarpData> out = new ArrayList<>();
        for (Document d : col("warps").find()) {
            Location loc = ItemSerializer.locationFromString(d.getString("location"));
            if (loc != null) out.add(new WarpData(d.getString("_id"), loc));
        }
        return out;
    }

    @Override
    public void saveWarp(WarpData warp) {
        col("warps").replaceOne(Filters.eq("_id", warp.name()),
                new Document("_id", warp.name()).append("location", ItemSerializer.locationToString(warp.location())),
                new ReplaceOptions().upsert(true));
    }

    @Override
    public void deleteWarp(String name) {
        col("warps").deleteOne(Filters.eq("_id", name));
    }

    @Override
    public List<CuboidArea> loadAllCuboids() {
        List<CuboidArea> out = new ArrayList<>();
        for (Document d : col("cuboids").find()) {
            out.add(new CuboidArea(d.getString("_id"), CuboidArea.AreaType.valueOf(d.getString("type")),
                    d.getString("world"), d.getInteger("x1"), d.getInteger("y1"), d.getInteger("z1"),
                    d.getInteger("x2"), d.getInteger("y2"), d.getInteger("z2"),
                    d.getString("targetWorld"), ItemSerializer.locationFromString(d.getString("tp"))));
        }
        return out;
    }

    @Override
    public void saveCuboid(CuboidArea a) {
        Document doc = new Document("_id", a.getId()).append("type", a.getType().name()).append("world", a.getWorldName())
                .append("x1", a.getMinX()).append("y1", a.getMinY()).append("z1", a.getMinZ())
                .append("x2", a.getMaxX()).append("y2", a.getMaxY()).append("z2", a.getMaxZ())
                .append("targetWorld", a.getTargetWorld()).append("tp", ItemSerializer.locationToString(a.getTeleportPoint()));
        col("cuboids").replaceOne(Filters.eq("_id", a.getId()), doc, new ReplaceOptions().upsert(true));
    }

    @Override
    public void deleteCuboid(String id) {
        col("cuboids").deleteOne(Filters.eq("_id", id));
    }

    @Override
    public void logTransaction(TransactionRecord r) {
        col("transactions").insertOne(new Document("_id", idSeq.incrementAndGet())
                .append("playerUuid", r.playerUuid().toString()).append("currency", r.currency())
                .append("type", r.type()).append("amount", r.amount()).append("balanceAfter", r.balanceAfter())
                .append("relatedPlayer", r.relatedPlayer()).append("description", r.description()).append("timestamp", r.timestamp()));
    }

    @Override
    public List<TransactionRecord> getTransactions(UUID playerUuid, String currency, int limit) {
        List<TransactionRecord> out = new ArrayList<>();
        for (Document d : col("transactions").find(Filters.and(Filters.eq("playerUuid", playerUuid.toString()), Filters.eq("currency", currency)))
                .sort(Sorts.descending("timestamp")).limit(limit)) {
            out.add(new TransactionRecord(d.getLong("_id"), playerUuid, currency, d.getString("type"),
                    d.getDouble("amount"), d.getDouble("balanceAfter"), d.getString("relatedPlayer"),
                    d.getString("description"), d.getLong("timestamp")));
        }
        return out;
    }

    @Override
    public void logKillDeath(KillDeathRecord r) {
        col("killdeath").insertOne(new Document("_id", idSeq.incrementAndGet())
                .append("playerUuid", r.playerUuid().toString()).append("isKill", r.isKill())
                .append("otherName", r.otherName()).append("cause", r.cause()).append("weapon", r.weapon())
                .append("coords", r.coords()).append("deathMessage", r.deathMessage()).append("timestamp", r.timestamp()));
    }

    @Override
    public List<KillDeathRecord> getKillDeathHistory(UUID playerUuid, int limit) {
        List<KillDeathRecord> out = new ArrayList<>();
        for (Document d : col("killdeath").find(Filters.eq("playerUuid", playerUuid.toString()))
                .sort(Sorts.descending("timestamp")).limit(limit)) {
            out.add(new KillDeathRecord(d.getLong("_id"), playerUuid, d.getBoolean("isKill", false),
                    d.getString("otherName"), d.getString("cause"), d.getString("weapon"),
                    d.getString("coords"), d.getString("deathMessage"), d.getLong("timestamp")));
        }
        return out;
    }

    @Override
    public List<AuctionListing> loadActiveAuctions() {
        List<AuctionListing> out = new ArrayList<>();
        for (Document d : col("auctions").find().sort(Sorts.descending("createdAt"))) {
            ItemStack item = ItemSerializer.itemFromBase64(d.getString("item"));
            if (item == null) continue;
            out.add(new AuctionListing(d.getLong("_id"), UUID.fromString(d.getString("sellerUuid")),
                    d.getString("sellerName"), item, d.getString("category"), d.getDouble("price"),
                    d.getLong("createdAt"), d.getLong("expiresAt")));
        }
        return out;
    }

    @Override
    public long createAuction(UUID sellerUuid, String sellerName, ItemStack item, String category, double price, long createdAt, long expiresAt) {
        long id = idSeq.incrementAndGet();
        col("auctions").insertOne(new Document("_id", id).append("sellerUuid", sellerUuid.toString())
                .append("sellerName", sellerName).append("item", ItemSerializer.itemToBase64(item))
                .append("category", category).append("price", price).append("createdAt", createdAt).append("expiresAt", expiresAt));
        return id;
    }

    @Override
    public void deleteAuction(long id) {
        col("auctions").deleteOne(Filters.eq("_id", id));
    }

    @Override
    public void addClaimableItem(UUID playerUuid, String source, ItemStack item) {
        col("claims").insertOne(new Document("_id", idSeq.incrementAndGet())
                .append("playerUuid", playerUuid.toString()).append("source", source)
                .append("item", ItemSerializer.itemToBase64(item)).append("createdAt", System.currentTimeMillis()));
    }

    @Override
    public Map<Long, ItemStack> getClaimableItems(UUID playerUuid, String source) {
        Map<Long, ItemStack> out = new LinkedHashMap<>();
        for (Document d : col("claims").find(Filters.and(Filters.eq("playerUuid", playerUuid.toString()), Filters.eq("source", source)))) {
            ItemStack item = ItemSerializer.itemFromBase64(d.getString("item"));
            if (item != null) out.put(d.getLong("_id"), item);
        }
        return out;
    }

    @Override
    public void deleteClaimableItem(long id) {
        col("claims").deleteOne(Filters.eq("_id", id));
    }

    @Override
    public List<BuyOrder> loadActiveOrders() {
        List<BuyOrder> out = new ArrayList<>();
        for (Document d : col("orders").find().sort(Sorts.descending("createdAt"))) {
            out.add(new BuyOrder(d.getLong("_id"), UUID.fromString(d.getString("buyerUuid")),
                    d.getString("buyerName"), d.getString("material"), d.getInteger("total"),
                    d.getInteger("delivered"), d.getDouble("price"), d.getLong("createdAt"), d.getLong("expiresAt")));
        }
        return out;
    }

    @Override
    public long createOrder(UUID buyerUuid, String buyerName, String materialName, int totalAmount, double pricePerItem, long createdAt, long expiresAt) {
        long id = idSeq.incrementAndGet();
        col("orders").insertOne(new Document("_id", id).append("buyerUuid", buyerUuid.toString())
                .append("buyerName", buyerName).append("material", materialName).append("total", totalAmount)
                .append("delivered", 0).append("price", pricePerItem).append("createdAt", createdAt).append("expiresAt", expiresAt));
        return id;
    }

    @Override
    public void updateOrderDelivered(long id, int deliveredAmount) {
        col("orders").updateOne(Filters.eq("_id", id), Updates.set("delivered", deliveredAmount));
    }

    @Override
    public void deleteOrder(long id) {
        col("orders").deleteOne(Filters.eq("_id", id));
    }

    @Override
    public List<MarketPriceState> loadMarketPrices() {
        List<MarketPriceState> out = new ArrayList<>();
        for (Document d : col("market_prices").find()) {
            out.add(new MarketPriceState(d.getString("_id"), d.getDouble("multiplier"), d.getLong("lastUpdated")));
        }
        return out;
    }

    @Override
    public void saveMarketPrice(MarketPriceState state) {
        col("market_prices").replaceOne(Filters.eq("_id", state.getKey()),
                new Document("_id", state.getKey()).append("multiplier", state.getMultiplier()).append("lastUpdated", state.getLastUpdated()),
                new ReplaceOptions().upsert(true));
    }

    @Override
    public List<ShopChestData> loadAllShopChests() {
        List<ShopChestData> out = new ArrayList<>();
        for (Document d : col("shop_chests").find()) {
            ItemStack item = ItemSerializer.itemFromBase64(d.getString("item"));
            if (item == null) continue;
            out.add(new ShopChestData(d.getString("_id"), d.getString("world"),
                    d.getInteger("x"), d.getInteger("y"), d.getInteger("z"),
                    item, d.getDouble("price"), d.getString("currency")));
        }
        return out;
    }

    @Override
    public void saveShopChest(ShopChestData sc) {
        col("shop_chests").replaceOne(Filters.eq("_id", sc.getId()),
                new Document("_id", sc.getId()).append("world", sc.getWorldName())
                        .append("x", sc.getX()).append("y", sc.getY()).append("z", sc.getZ())
                        .append("item", ItemSerializer.itemToBase64(sc.getItem()))
                        .append("price", sc.getPrice()).append("currency", sc.getCurrency()),
                new ReplaceOptions().upsert(true));
    }

    @Override
    public void deleteShopChest(String id) {
        col("shop_chests").deleteOne(Filters.eq("_id", id));
    }

    @Override
    public ItemStack[] loadEnderChest(UUID uuid) {
        Document doc = col("enderchests").find(Filters.eq("_id", uuid.toString())).first();
        if (doc == null) return null;
        String raw = doc.getString("contents");
        return raw == null ? null : ItemSerializer.itemsFromBase64(raw, 54);
    }

    @Override
    public void saveEnderChest(UUID uuid, ItemStack[] contents) {
        String encoded = ItemSerializer.itemsToBase64(contents);
        col("enderchests").replaceOne(Filters.eq("_id", uuid.toString()),
                new Document("_id", uuid.toString()).append("contents", encoded),
                new ReplaceOptions().upsert(true));
    }
}
