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
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * HikariCP-backed SQL storage provider supporting both SQLite and MySQL/MariaDB.
 */
public final class SqlStorageProvider implements StorageProvider {

    public enum SqlDialect {
        SQLITE,
        MYSQL,
        MARIADB
    }

    private final File dataFolder;
    private final FileConfiguration dbConfig;
    private final Logger logger;
    private final SqlDialect dialect;
    private final boolean mysql;
    private HikariDataSource dataSource;

    public SqlStorageProvider(File dataFolder, FileConfiguration dbConfig, Logger logger, boolean mysql) {
        this(dataFolder, dbConfig, logger, mysql ? SqlDialect.MYSQL : SqlDialect.SQLITE);
    }

    public SqlStorageProvider(File dataFolder, FileConfiguration dbConfig, Logger logger, SqlDialect dialect) {
        this.dataFolder = dataFolder;
        this.dbConfig = dbConfig;
        this.logger = logger;
        this.dialect = dialect != null ? dialect : SqlDialect.SQLITE;
        this.mysql = (this.dialect == SqlDialect.MYSQL || this.dialect == SqlDialect.MARIADB);
    }

    public SqlDialect getDialect() {
        return dialect;
    }

    @Override
    public void init() throws Exception {
        HikariConfig hc = new HikariConfig();
        if (mysql) {
            String section = (dialect == SqlDialect.MARIADB && dbConfig.isConfigurationSection("MARIADB")) ? "MARIADB" : "MYSQL";
            String host = dbConfig.getString(section + ".HOST", dbConfig.getString("MYSQL.HOST", "localhost"));
            int port = dbConfig.getInt(section + ".PORT", dbConfig.getInt("MYSQL.PORT", 3306));
            String database = dbConfig.getString(section + ".DATABASE", dbConfig.getString("MYSQL.DATABASE", "economycore"));
            String user = dbConfig.getString(section + ".USERNAME", dbConfig.getString("MYSQL.USERNAME", "root"));
            String pass = dbConfig.getString(section + ".PASSWORD", dbConfig.getString("MYSQL.PASSWORD", ""));
            boolean ssl = dbConfig.getBoolean(section + ".SSL", dbConfig.getBoolean("MYSQL.SSL", false));
            int poolSize = dbConfig.getInt(section + ".POOL-SIZE", dbConfig.getInt("MYSQL.POOL-SIZE", 10));

            boolean useMariaDriver = false;
            if (dialect == SqlDialect.MARIADB) {
                try {
                    Class.forName("org.mariadb.jdbc.Driver");
                    useMariaDriver = true;
                } catch (ClassNotFoundException ignored) {
                    logger.warning("MariaDB JDBC driver not found; falling back to MySQL JDBC driver for MariaDB connection.");
                }
            }

            if (useMariaDriver) {
                hc.setDriverClassName("org.mariadb.jdbc.Driver");
                hc.setJdbcUrl("jdbc:mariadb://" + host + ":" + port + "/" + database
                        + "?useSsl=" + ssl + "&characterEncoding=utf8&autoReconnect=true");
            } else {
                hc.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + database
                        + "?useSSL=" + ssl + "&allowPublicKeyRetrieval=true&autoReconnect=true&useUnicode=true&characterEncoding=utf8");
            }
            hc.setUsername(user);
            hc.setPassword(pass);
            hc.setMaximumPoolSize(Math.max(2, poolSize));
            hc.setMaxLifetime(1_800_000L);
            hc.addDataSourceProperty("cachePrepStmts", "true");
            hc.addDataSourceProperty("prepStmtCacheSize", "250");
            hc.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
            hc.addDataSourceProperty("useServerPrepStmts", "true");
        } else {
            if (!dataFolder.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dataFolder.mkdirs();
            }
            String fileName = dbConfig.getString("SQLITE.FILE", "database.db");
            File dbFile = new File(dataFolder, fileName);
            hc.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
            hc.setMaximumPoolSize(1);
            hc.addDataSourceProperty("foreign_keys", "true");
        }
        hc.setPoolName("EconomyCore-Pool");
        hc.setConnectionTimeout(15_000L);
        dataSource = new HikariDataSource(hc);
        if (dialect == SqlDialect.SQLITE) {
            try (Connection c = dataSource.getConnection(); Statement st = c.createStatement()) {
                st.execute("PRAGMA journal_mode=WAL;");
                st.execute("PRAGMA synchronous=NORMAL;");
                st.execute("PRAGMA busy_timeout=5000;");
            } catch (SQLException ignored) {
            }
        }
        createTables();
    }

    private void createTables() throws SQLException {
        String autoInc = mysql ? "BIGINT AUTO_INCREMENT PRIMARY KEY" : "INTEGER PRIMARY KEY AUTOINCREMENT";
        String textType = mysql ? "MEDIUMTEXT" : "TEXT";

        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_profiles (" +
                    "uuid VARCHAR(36) PRIMARY KEY," +
                    "username VARCHAR(32) NOT NULL," +
                    "money DOUBLE NOT NULL DEFAULT 0," +
                    "shards BIGINT NOT NULL DEFAULT 0," +
                    "kills INT NOT NULL DEFAULT 0," +
                    "deaths INT NOT NULL DEFAULT 0," +
                    "playtime BIGINT NOT NULL DEFAULT 0," +
                    "blocks_placed BIGINT NOT NULL DEFAULT 0," +
                    "blocks_broken BIGINT NOT NULL DEFAULT 0," +
                    "mobs_killed BIGINT NOT NULL DEFAULT 0," +
                    "kill_streak INT NOT NULL DEFAULT 0," +
                    "highest_kill_streak INT NOT NULL DEFAULT 0," +
                    "money_spent DOUBLE NOT NULL DEFAULT 0," +
                    "money_made DOUBLE NOT NULL DEFAULT 0," +
                    "language VARCHAR(16) NOT NULL DEFAULT ''," +
                    "booster_expires_at BIGINT NOT NULL DEFAULT 0," +
                    "team_name VARCHAR(64) NULL" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_homes (" +
                    "uuid VARCHAR(36) NOT NULL," +
                    "home_name VARCHAR(64) NOT NULL," +
                    "location VARCHAR(255) NOT NULL," +
                    "display_name VARCHAR(64) NULL," +
                    "PRIMARY KEY (uuid, home_name)" +
                    ")");
            try {
                st.executeUpdate("ALTER TABLE ec_homes ADD COLUMN display_name VARCHAR(64) NULL");
            } catch (SQLException ignored) {
                // Column already exists
            }

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_settings (" +
                    "uuid VARCHAR(36) NOT NULL," +
                    "setting_key VARCHAR(64) NOT NULL," +
                    "enabled INT NOT NULL DEFAULT 1," +
                    "PRIMARY KEY (uuid, setting_key)" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_sell_progress (" +
                    "uuid VARCHAR(36) NOT NULL," +
                    "category VARCHAR(64) NOT NULL," +
                    "earned DOUBLE NOT NULL DEFAULT 0," +
                    "PRIMARY KEY (uuid, category)" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_sell_history (" +
                    "uuid VARCHAR(36) NOT NULL," +
                    "material_key VARCHAR(128) NOT NULL," +
                    "total_amount BIGINT NOT NULL DEFAULT 0," +
                    "total_price DOUBLE NOT NULL DEFAULT 0," +
                    "PRIMARY KEY (uuid, material_key)" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_teams (" +
                    "name VARCHAR(64) PRIMARY KEY," +
                    "leader VARCHAR(36) NOT NULL," +
                    "team_home VARCHAR(255) NULL," +
                    "pvp_enabled INT NOT NULL DEFAULT 0" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_team_members (" +
                    "team_name VARCHAR(64) NOT NULL," +
                    "uuid VARCHAR(36) NOT NULL," +
                    "username VARCHAR(32) NOT NULL," +
                    "permissions VARCHAR(255) NOT NULL," +
                    "PRIMARY KEY (team_name, uuid)" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_bounties (" +
                    "target_uuid VARCHAR(36) PRIMARY KEY," +
                    "target_name VARCHAR(32) NOT NULL," +
                    "amount DOUBLE NOT NULL," +
                    "setter_uuid VARCHAR(36) NULL," +
                    "setter_name VARCHAR(32) NULL," +
                    "updated_at BIGINT NOT NULL" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_warps (" +
                    "name VARCHAR(64) PRIMARY KEY," +
                    "location VARCHAR(255) NOT NULL" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_cuboids (" +
                    "id VARCHAR(64) PRIMARY KEY," +
                    "area_type VARCHAR(32) NOT NULL," +
                    "world_name VARCHAR(64) NOT NULL," +
                    "min_x INT, min_y INT, min_z INT," +
                    "max_x INT, max_y INT, max_z INT," +
                    "target_world VARCHAR(64)," +
                    "tp_point VARCHAR(255)" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_transactions (" +
                    "id " + autoInc + "," +
                    "player_uuid VARCHAR(36) NOT NULL," +
                    "currency VARCHAR(16) NOT NULL," +
                    "tx_type VARCHAR(32) NOT NULL," +
                    "amount DOUBLE NOT NULL," +
                    "balance_after DOUBLE NOT NULL," +
                    "related_player VARCHAR(64)," +
                    "description VARCHAR(255)," +
                    "timestamp BIGINT NOT NULL" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_killdeath (" +
                    "id " + autoInc + "," +
                    "player_uuid VARCHAR(36) NOT NULL," +
                    "is_kill INT NOT NULL," +
                    "other_name VARCHAR(64)," +
                    "cause VARCHAR(64)," +
                    "weapon VARCHAR(128)," +
                    "coords VARCHAR(128)," +
                    "death_message VARCHAR(255)," +
                    "timestamp BIGINT NOT NULL" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_auctions (" +
                    "id " + autoInc + "," +
                    "seller_uuid VARCHAR(36) NOT NULL," +
                    "seller_name VARCHAR(32) NOT NULL," +
                    "item_data " + textType + " NOT NULL," +
                    "category VARCHAR(32) NOT NULL," +
                    "price DOUBLE NOT NULL," +
                    "created_at BIGINT NOT NULL," +
                    "expires_at BIGINT NOT NULL" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_claim_items (" +
                    "id " + autoInc + "," +
                    "player_uuid VARCHAR(36) NOT NULL," +
                    "source VARCHAR(32) NOT NULL," +
                    "item_data " + textType + " NOT NULL," +
                    "created_at BIGINT NOT NULL" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_orders (" +
                    "id " + autoInc + "," +
                    "buyer_uuid VARCHAR(36) NOT NULL," +
                    "buyer_name VARCHAR(32) NOT NULL," +
                    "material_name VARCHAR(64) NOT NULL," +
                    "total_amount INT NOT NULL," +
                    "delivered_amount INT NOT NULL DEFAULT 0," +
                    "price_per_item DOUBLE NOT NULL," +
                    "created_at BIGINT NOT NULL," +
                    "expires_at BIGINT NOT NULL" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_market_prices (" +
                    "price_key VARCHAR(128) PRIMARY KEY," +
                    "multiplier DOUBLE NOT NULL DEFAULT 1.0," +
                    "last_updated BIGINT NOT NULL" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_shop_chests (" +
                    "id VARCHAR(64) PRIMARY KEY," +
                    "world_name VARCHAR(64) NOT NULL," +
                    "x INT NOT NULL, y INT NOT NULL, z INT NOT NULL," +
                    "item_data " + textType + " NOT NULL," +
                    "price DOUBLE NOT NULL," +
                    "currency VARCHAR(16) NOT NULL" +
                    ")");

            st.executeUpdate("CREATE TABLE IF NOT EXISTS ec_enderchests (" +
                    "uuid VARCHAR(36) PRIMARY KEY," +
                    "contents " + textType + " NOT NULL" +
                    ")");
        }
    }

    @Override
    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    @Override
    public PlayerProfile loadProfile(UUID uuid) {
        try (Connection c = dataSource.getConnection()) {
            PlayerProfile p = null;
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM ec_profiles WHERE uuid = ?")) {
                ps.setString(1, uuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        p = mapProfile(rs);
                    }
                }
            }
            if (p == null) {
                return null;
            }
            loadProfileRelations(c, p);
            p.clearDirty();
            return p;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to load profile " + uuid, e);
            return null;
        }
    }

    @Override
    public PlayerProfile loadProfileByName(String username) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ec_profiles WHERE LOWER(username) = LOWER(?) LIMIT 1")) {
            ps.setString(1, username);
            PlayerProfile p = null;
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    p = mapProfile(rs);
                }
            }
            if (p != null) {
                loadProfileRelations(c, p);
                p.clearDirty();
            }
            return p;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to load profile by name " + username, e);
            return null;
        }
    }

    private PlayerProfile mapProfile(ResultSet rs) throws SQLException {
        PlayerProfile p = new PlayerProfile(UUID.fromString(rs.getString("uuid")), rs.getString("username"));
        p.setMoney(rs.getDouble("money"));
        p.setShards(rs.getLong("shards"));
        p.setKills(rs.getInt("kills"));
        p.setDeaths(rs.getInt("deaths"));
        p.setPlaytimeSeconds(rs.getLong("playtime"));
        p.setBlocksPlaced(rs.getLong("blocks_placed"));
        p.setBlocksBroken(rs.getLong("blocks_broken"));
        p.setMobsKilled(rs.getLong("mobs_killed"));
        p.setKillStreak(rs.getInt("kill_streak"));
        p.setHighestKillStreak(rs.getInt("highest_kill_streak"));
        p.setMoneySpent(rs.getDouble("money_spent"));
        p.setMoneyMade(rs.getDouble("money_made"));
        p.setLanguage(rs.getString("language"));
        p.setBoosterExpiresAt(rs.getLong("booster_expires_at"));
        p.setTeamName(rs.getString("team_name"));
        return p;
    }

    private void loadProfileRelations(Connection c, PlayerProfile p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT home_name, location, display_name FROM ec_homes WHERE uuid = ?")) {
            ps.setString(1, p.getUuid().toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String hKey = rs.getString("home_name");
                    Location loc = ItemSerializer.locationFromString(rs.getString("location"));
                    if (loc != null) {
                        p.getHomes().put(hKey, loc);
                    }
                    String dName = rs.getString("display_name");
                    if (dName != null && !dName.isBlank()) {
                        p.getHomeNames().put(hKey, dName);
                    }
                }
            }
        }
        try (PreparedStatement ps = c.prepareStatement("SELECT setting_key, enabled FROM ec_settings WHERE uuid = ?")) {
            ps.setString(1, p.getUuid().toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    p.getSettings().put(rs.getString("setting_key"), rs.getInt("enabled") == 1);
                }
            }
        }
        try (PreparedStatement ps = c.prepareStatement("SELECT category, earned FROM ec_sell_progress WHERE uuid = ?")) {
            ps.setString(1, p.getUuid().toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    p.getSellCategoryEarned().put(rs.getString("category"), rs.getDouble("earned"));
                }
            }
        }
        try (PreparedStatement ps = c.prepareStatement("SELECT material_key, total_amount, total_price FROM ec_sell_history WHERE uuid = ?")) {
            ps.setString(1, p.getUuid().toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String mk = rs.getString("material_key");
                    p.getSellHistory().put(mk, new PlayerProfile.SellHistoryEntry(mk, rs.getLong("total_amount"), rs.getDouble("total_price")));
                }
            }
        }
    }

    @Override
    public void saveProfile(PlayerProfile p) {
        String upsert = mysql
                ? "INSERT INTO ec_profiles (uuid, username, money, shards, kills, deaths, playtime, blocks_placed, blocks_broken, mobs_killed, kill_streak, highest_kill_streak, money_spent, money_made, language, booster_expires_at, team_name) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE " +
                "username=VALUES(username), money=VALUES(money), shards=VALUES(shards), kills=VALUES(kills), deaths=VALUES(deaths), playtime=VALUES(playtime), " +
                "blocks_placed=VALUES(blocks_placed), blocks_broken=VALUES(blocks_broken), mobs_killed=VALUES(mobs_killed), kill_streak=VALUES(kill_streak), " +
                "highest_kill_streak=VALUES(highest_kill_streak), money_spent=VALUES(money_spent), money_made=VALUES(money_made), language=VALUES(language), " +
                "booster_expires_at=VALUES(booster_expires_at), team_name=VALUES(team_name)"
                : "INSERT OR REPLACE INTO ec_profiles (uuid, username, money, shards, kills, deaths, playtime, blocks_placed, blocks_broken, mobs_killed, kill_streak, highest_kill_streak, money_spent, money_made, language, booster_expires_at, team_name) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

        try (Connection c = dataSource.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(upsert)) {
                ps.setString(1, p.getUuid().toString());
                ps.setString(2, p.getUsername());
                ps.setDouble(3, p.getMoney());
                ps.setLong(4, p.getShards());
                ps.setInt(5, p.getKills());
                ps.setInt(6, p.getDeaths());
                ps.setLong(7, p.getPlaytimeSeconds());
                ps.setLong(8, p.getBlocksPlaced());
                ps.setLong(9, p.getBlocksBroken());
                ps.setLong(10, p.getMobsKilled());
                ps.setInt(11, p.getKillStreak());
                ps.setInt(12, p.getHighestKillStreak());
                ps.setDouble(13, p.getMoneySpent());
                ps.setDouble(14, p.getMoneyMade());
                ps.setString(15, p.getLanguage() == null ? "" : p.getLanguage());
                ps.setLong(16, p.getBoosterExpiresAt());
                ps.setString(17, p.getTeamName());
                ps.executeUpdate();
            }

            try (PreparedStatement del = c.prepareStatement("DELETE FROM ec_homes WHERE uuid = ?")) {
                del.setString(1, p.getUuid().toString());
                del.executeUpdate();
            }
            if (!p.getHomes().isEmpty()) {
                try (PreparedStatement ins = c.prepareStatement("INSERT INTO ec_homes (uuid, home_name, location, display_name) VALUES (?,?,?,?)")) {
                    for (Map.Entry<String, Location> e : p.getHomes().entrySet()) {
                        String locStr = ItemSerializer.locationToString(e.getValue());
                        if (!locStr.isEmpty()) {
                            ins.setString(1, p.getUuid().toString());
                            ins.setString(2, e.getKey());
                            ins.setString(3, locStr);
                            String dName = p.getHomeNames().get(e.getKey());
                            ins.setString(4, (dName != null && !dName.isBlank()) ? dName : null);
                            ins.addBatch();
                        }
                    }
                    ins.executeBatch();
                }
            }

            String setSql = mysql
                    ? "INSERT INTO ec_settings (uuid, setting_key, enabled) VALUES (?,?,?) ON DUPLICATE KEY UPDATE enabled=VALUES(enabled)"
                    : "INSERT OR REPLACE INTO ec_settings (uuid, setting_key, enabled) VALUES (?,?,?)";
            try (PreparedStatement ins = c.prepareStatement(setSql)) {
                for (Map.Entry<String, Boolean> e : p.getSettings().entrySet()) {
                    ins.setString(1, p.getUuid().toString());
                    ins.setString(2, e.getKey());
                    ins.setInt(3, Boolean.TRUE.equals(e.getValue()) ? 1 : 0);
                    ins.addBatch();
                }
                ins.executeBatch();
            }

            String progSql = mysql
                    ? "INSERT INTO ec_sell_progress (uuid, category, earned) VALUES (?,?,?) ON DUPLICATE KEY UPDATE earned=VALUES(earned)"
                    : "INSERT OR REPLACE INTO ec_sell_progress (uuid, category, earned) VALUES (?,?,?)";
            try (PreparedStatement ins = c.prepareStatement(progSql)) {
                for (Map.Entry<String, Double> e : p.getSellCategoryEarned().entrySet()) {
                    ins.setString(1, p.getUuid().toString());
                    ins.setString(2, e.getKey());
                    ins.setDouble(3, e.getValue());
                    ins.addBatch();
                }
                ins.executeBatch();
            }

            String histSql = mysql
                    ? "INSERT INTO ec_sell_history (uuid, material_key, total_amount, total_price) VALUES (?,?,?,?) ON DUPLICATE KEY UPDATE total_amount=VALUES(total_amount), total_price=VALUES(total_price)"
                    : "INSERT OR REPLACE INTO ec_sell_history (uuid, material_key, total_amount, total_price) VALUES (?,?,?,?)";
            if (!p.getSellHistory().isEmpty()) {
                try (PreparedStatement ins = c.prepareStatement(histSql)) {
                    for (PlayerProfile.SellHistoryEntry e : p.getSellHistory().values()) {
                        ins.setString(1, p.getUuid().toString());
                        ins.setString(2, e.materialKey());
                        ins.setLong(3, e.totalAmount());
                        ins.setDouble(4, e.totalPrice());
                        ins.addBatch();
                    }
                    ins.executeBatch();
                }
            }
            c.commit();
            p.clearDirty();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to save profile " + p.getUuid(), e);
        }
    }

    @Override
    public List<PlayerProfile> loadAllProfilesForLeaderboard() {
        List<PlayerProfile> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ec_profiles");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapProfile(rs));
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to load profiles for leaderboard", e);
        }
        return list;
    }

    @Override
    public void wipeProfiles(boolean resetMoney, boolean resetShards, boolean resetHomes, boolean resetSellProgress) {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement()) {
            StringBuilder sql = new StringBuilder("UPDATE ec_profiles SET kills=0, deaths=0, playtime=0, blocks_placed=0, blocks_broken=0, mobs_killed=0, kill_streak=0, highest_kill_streak=0, money_spent=0, money_made=0");
            if (resetMoney) sql.append(", money=0");
            if (resetShards) sql.append(", shards=0");
            st.executeUpdate(sql.toString());
            if (resetHomes) st.executeUpdate("DELETE FROM ec_homes");
            if (resetSellProgress) {
                st.executeUpdate("DELETE FROM ec_sell_progress");
                st.executeUpdate("DELETE FROM ec_sell_history");
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to wipe profiles", e);
        }
    }

    @Override
    public List<TeamData> loadAllTeams() {
        Map<String, TeamData> map = new LinkedHashMap<>();
        try (Connection c = dataSource.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM ec_teams");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String name = rs.getString("name");
                    UUID leader = UUID.fromString(rs.getString("leader"));
                    TeamData td = new TeamData(name, leader, "Unknown");
                    td.setPvpEnabled(rs.getInt("pvp_enabled") == 1);
                    String homeStr = rs.getString("team_home");
                    if (homeStr != null && !homeStr.isBlank()) {
                        td.setTeamHome(ItemSerializer.locationFromString(homeStr));
                    }
                    map.put(name.toLowerCase(), td);
                }
            }
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM ec_team_members");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TeamData td = map.get(rs.getString("team_name").toLowerCase());
                    if (td == null) continue;
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    String uname = rs.getString("username");
                    String permStr = rs.getString("permissions");
                    Set<TeamData.TeamPermission> perms = EnumSet.noneOf(TeamData.TeamPermission.class);
                    if (permStr != null && !permStr.isBlank()) {
                        for (String part : permStr.split(",")) {
                            try {
                                perms.add(TeamData.TeamPermission.valueOf(part.trim()));
                            } catch (IllegalArgumentException ignored) {
                            }
                        }
                    }
                    td.getMembers().put(uuid, perms);
                    td.getMemberNames().put(uuid, uname);
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to load teams", e);
        }
        return new ArrayList<>(map.values());
    }

    @Override
    public void saveTeam(TeamData team) {
        String upsert = mysql
                ? "INSERT INTO ec_teams (name, leader, team_home, pvp_enabled) VALUES (?,?,?,?) ON DUPLICATE KEY UPDATE leader=VALUES(leader), team_home=VALUES(team_home), pvp_enabled=VALUES(pvp_enabled)"
                : "INSERT OR REPLACE INTO ec_teams (name, leader, team_home, pvp_enabled) VALUES (?,?,?,?)";
        try (Connection c = dataSource.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(upsert)) {
                ps.setString(1, team.getName());
                ps.setString(2, team.getLeader().toString());
                ps.setString(3, ItemSerializer.locationToString(team.getTeamHome()));
                ps.setInt(4, team.isPvpEnabled() ? 1 : 0);
                ps.executeUpdate();
            }
            try (PreparedStatement del = c.prepareStatement("DELETE FROM ec_team_members WHERE team_name = ?")) {
                del.setString(1, team.getName());
                del.executeUpdate();
            }
            try (PreparedStatement ins = c.prepareStatement("INSERT INTO ec_team_members (team_name, uuid, username, permissions) VALUES (?,?,?,?)")) {
                for (Map.Entry<UUID, Set<TeamData.TeamPermission>> e : team.getMembers().entrySet()) {
                    ins.setString(1, team.getName());
                    ins.setString(2, e.getKey().toString());
                    ins.setString(3, team.getMemberNames().getOrDefault(e.getKey(), "Unknown"));
                    ins.setString(4, String.join(",", e.getValue().stream().map(Enum::name).toList()));
                    ins.addBatch();
                }
                ins.executeBatch();
            }
            c.commit();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to save team " + team.getName(), e);
        }
    }

    @Override
    public void deleteTeam(String name) {
        try (Connection c = dataSource.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM ec_team_members WHERE team_name = ?")) {
                ps.setString(1, name);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM ec_teams WHERE name = ?")) {
                ps.setString(1, name);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to delete team " + name, e);
        }
    }

    @Override
    public void wipeTeams() {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM ec_team_members");
            st.executeUpdate("DELETE FROM ec_teams");
            st.executeUpdate("UPDATE ec_profiles SET team_name = NULL");
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to wipe teams", e);
        }
    }

    @Override
    public List<BountyData> loadAllBounties() {
        List<BountyData> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ec_bounties");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String setter = rs.getString("setter_uuid");
                list.add(new BountyData(
                        UUID.fromString(rs.getString("target_uuid")),
                        rs.getString("target_name"),
                        rs.getDouble("amount"),
                        setter != null && !setter.isBlank() ? UUID.fromString(setter) : null,
                        rs.getString("setter_name"),
                        rs.getLong("updated_at")
                ));
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to load bounties", e);
        }
        return list;
    }

    @Override
    public void saveBounty(BountyData b) {
        String sql = mysql
                ? "INSERT INTO ec_bounties (target_uuid, target_name, amount, setter_uuid, setter_name, updated_at) VALUES (?,?,?,?,?,?) ON DUPLICATE KEY UPDATE target_name=VALUES(target_name), amount=VALUES(amount), setter_uuid=VALUES(setter_uuid), setter_name=VALUES(setter_name), updated_at=VALUES(updated_at)"
                : "INSERT OR REPLACE INTO ec_bounties (target_uuid, target_name, amount, setter_uuid, setter_name, updated_at) VALUES (?,?,?,?,?,?)";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, b.getTargetUuid().toString());
            ps.setString(2, b.getTargetName());
            ps.setDouble(3, b.getAmount());
            ps.setString(4, b.getLastSetterUuid() != null ? b.getLastSetterUuid().toString() : "");
            ps.setString(5, b.getLastSetterName() != null ? b.getLastSetterName() : "");
            ps.setLong(6, b.getUpdatedAt());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to save bounty", e);
        }
    }

    @Override
    public void deleteBounty(UUID targetUuid) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM ec_bounties WHERE target_uuid = ?")) {
            ps.setString(1, targetUuid.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to delete bounty", e);
        }
    }

    @Override
    public void wipeBounties() {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM ec_bounties");
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to wipe bounties", e);
        }
    }

    @Override
    public List<WarpData> loadAllWarps() {
        List<WarpData> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ec_warps");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Location loc = ItemSerializer.locationFromString(rs.getString("location"));
                if (loc != null) {
                    list.add(new WarpData(rs.getString("name"), loc));
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to load warps", e);
        }
        return list;
    }

    @Override
    public void saveWarp(WarpData warp) {
        String sql = mysql
                ? "INSERT INTO ec_warps (name, location) VALUES (?,?) ON DUPLICATE KEY UPDATE location=VALUES(location)"
                : "INSERT OR REPLACE INTO ec_warps (name, location) VALUES (?,?)";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, warp.name());
            ps.setString(2, ItemSerializer.locationToString(warp.location()));
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to save warp", e);
        }
    }

    @Override
    public void deleteWarp(String name) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM ec_warps WHERE LOWER(name) = LOWER(?)")) {
            ps.setString(1, name);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to delete warp", e);
        }
    }

    @Override
    public List<CuboidArea> loadAllCuboids() {
        List<CuboidArea> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ec_cuboids");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CuboidArea.AreaType type = CuboidArea.AreaType.valueOf(rs.getString("area_type"));
                Location tp = ItemSerializer.locationFromString(rs.getString("tp_point"));
                list.add(new CuboidArea(
                        rs.getString("id"), type, rs.getString("world_name"),
                        rs.getInt("min_x"), rs.getInt("min_y"), rs.getInt("min_z"),
                        rs.getInt("max_x"), rs.getInt("max_y"), rs.getInt("max_z"),
                        rs.getString("target_world"), tp
                ));
            }
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Failed to load cuboids", e);
        }
        return list;
    }

    @Override
    public void saveCuboid(CuboidArea a) {
        String sql = mysql
                ? "INSERT INTO ec_cuboids (id, area_type, world_name, min_x, min_y, min_z, max_x, max_y, max_z, target_world, tp_point) VALUES (?,?,?,?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE area_type=VALUES(area_type), world_name=VALUES(world_name), min_x=VALUES(min_x), min_y=VALUES(min_y), min_z=VALUES(min_z), max_x=VALUES(max_x), max_y=VALUES(max_y), max_z=VALUES(max_z), target_world=VALUES(target_world), tp_point=VALUES(tp_point)"
                : "INSERT OR REPLACE INTO ec_cuboids (id, area_type, world_name, min_x, min_y, min_z, max_x, max_y, max_z, target_world, tp_point) VALUES (?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, a.getId());
            ps.setString(2, a.getType().name());
            ps.setString(3, a.getWorldName());
            ps.setInt(4, a.getMinX());
            ps.setInt(5, a.getMinY());
            ps.setInt(6, a.getMinZ());
            ps.setInt(7, a.getMaxX());
            ps.setInt(8, a.getMaxY());
            ps.setInt(9, a.getMaxZ());
            ps.setString(10, a.getTargetWorld());
            ps.setString(11, ItemSerializer.locationToString(a.getTeleportPoint()));
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to save cuboid", e);
        }
    }

    @Override
    public void deleteCuboid(String id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM ec_cuboids WHERE id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to delete cuboid", e);
        }
    }

    @Override
    public void logTransaction(TransactionRecord r) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO ec_transactions (player_uuid, currency, tx_type, amount, balance_after, related_player, description, timestamp) VALUES (?,?,?,?,?,?,?,?)")) {
            ps.setString(1, r.playerUuid().toString());
            ps.setString(2, r.currency());
            ps.setString(3, r.type());
            ps.setDouble(4, r.amount());
            ps.setDouble(5, r.balanceAfter());
            ps.setString(6, r.relatedPlayer() == null ? "" : r.relatedPlayer());
            ps.setString(7, r.description() == null ? "" : r.description());
            ps.setLong(8, r.timestamp());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to log transaction", e);
        }
    }

    @Override
    public List<TransactionRecord> getTransactions(UUID playerUuid, String currency, int limit) {
        List<TransactionRecord> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ec_transactions WHERE player_uuid = ? AND currency = ? ORDER BY timestamp DESC LIMIT ?")) {
            ps.setString(1, playerUuid.toString());
            ps.setString(2, currency);
            ps.setInt(3, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new TransactionRecord(
                            rs.getLong("id"), UUID.fromString(rs.getString("player_uuid")),
                            rs.getString("currency"), rs.getString("tx_type"),
                            rs.getDouble("amount"), rs.getDouble("balance_after"),
                            rs.getString("related_player"), rs.getString("description"),
                            rs.getLong("timestamp")
                    ));
                }
            }
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to fetch transactions", e);
        }
        return list;
    }

    @Override
    public void logKillDeath(KillDeathRecord r) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO ec_killdeath (player_uuid, is_kill, other_name, cause, weapon, coords, death_message, timestamp) VALUES (?,?,?,?,?,?,?,?)")) {
            ps.setString(1, r.playerUuid().toString());
            ps.setInt(2, r.isKill() ? 1 : 0);
            ps.setString(3, r.otherName() == null ? "" : r.otherName());
            ps.setString(4, r.cause() == null ? "" : r.cause());
            ps.setString(5, r.weapon() == null ? "" : r.weapon());
            ps.setString(6, r.coords() == null ? "" : r.coords());
            ps.setString(7, r.deathMessage() == null ? "" : r.deathMessage());
            ps.setLong(8, r.timestamp());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to log kill/death", e);
        }
    }

    @Override
    public List<KillDeathRecord> getKillDeathHistory(UUID playerUuid, int limit) {
        List<KillDeathRecord> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ec_killdeath WHERE player_uuid = ? ORDER BY timestamp DESC LIMIT ?")) {
            ps.setString(1, playerUuid.toString());
            ps.setInt(2, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new KillDeathRecord(
                            rs.getLong("id"), UUID.fromString(rs.getString("player_uuid")),
                            rs.getInt("is_kill") == 1, rs.getString("other_name"),
                            rs.getString("cause"), rs.getString("weapon"),
                            rs.getString("coords"), rs.getString("death_message"),
                            rs.getLong("timestamp")
                    ));
                }
            }
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to fetch kill/death history", e);
        }
        return list;
    }

    @Override
    public List<AuctionListing> loadActiveAuctions() {
        List<AuctionListing> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ec_auctions ORDER BY created_at DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ItemStack item = ItemSerializer.itemFromBase64(rs.getString("item_data"));
                if (item == null) continue;
                list.add(new AuctionListing(
                        rs.getLong("id"), UUID.fromString(rs.getString("seller_uuid")),
                        rs.getString("seller_name"), item, rs.getString("category"),
                        rs.getDouble("price"), rs.getLong("created_at"), rs.getLong("expires_at")
                ));
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to load auctions", e);
        }
        return list;
    }

    @Override
    public long createAuction(UUID sellerUuid, String sellerName, ItemStack item, String category, double price, long createdAt, long expiresAt) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO ec_auctions (seller_uuid, seller_name, item_data, category, price, created_at, expires_at) VALUES (?,?,?,?,?,?,?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, sellerUuid.toString());
            ps.setString(2, sellerName);
            ps.setString(3, ItemSerializer.itemToBase64(item));
            ps.setString(4, category);
            ps.setDouble(5, price);
            ps.setLong(6, createdAt);
            ps.setLong(7, expiresAt);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to create auction", e);
        }
        return -1L;
    }

    @Override
    public void deleteAuction(long id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM ec_auctions WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to delete auction " + id, e);
        }
    }

    @Override
    public void addClaimableItem(UUID playerUuid, String source, ItemStack item) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO ec_claim_items (player_uuid, source, item_data, created_at) VALUES (?,?,?,?)")) {
            ps.setString(1, playerUuid.toString());
            ps.setString(2, source);
            ps.setString(3, ItemSerializer.itemToBase64(item));
            ps.setLong(4, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to store claimable item", e);
        }
    }

    @Override
    public Map<Long, ItemStack> getClaimableItems(UUID playerUuid, String source) {
        Map<Long, ItemStack> map = new LinkedHashMap<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT id, item_data FROM ec_claim_items WHERE player_uuid = ? AND source = ? ORDER BY created_at ASC")) {
            ps.setString(1, playerUuid.toString());
            ps.setString(2, source);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ItemStack item = ItemSerializer.itemFromBase64(rs.getString("item_data"));
                    if (item != null) map.put(rs.getLong("id"), item);
                }
            }
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to load claimable items", e);
        }
        return map;
    }

    @Override
    public void deleteClaimableItem(long id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM ec_claim_items WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to delete claimable item " + id, e);
        }
    }

    @Override
    public List<BuyOrder> loadActiveOrders() {
        List<BuyOrder> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ec_orders ORDER BY created_at DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new BuyOrder(
                        rs.getLong("id"), UUID.fromString(rs.getString("buyer_uuid")),
                        rs.getString("buyer_name"), rs.getString("material_name"),
                        rs.getInt("total_amount"), rs.getInt("delivered_amount"),
                        rs.getDouble("price_per_item"), rs.getLong("created_at"), rs.getLong("expires_at")
                ));
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to load buy orders", e);
        }
        return list;
    }

    @Override
    public long createOrder(UUID buyerUuid, String buyerName, String materialName, int totalAmount, double pricePerItem, long createdAt, long expiresAt) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO ec_orders (buyer_uuid, buyer_name, material_name, total_amount, delivered_amount, price_per_item, created_at, expires_at) VALUES (?,?,?,?,0,?,?,?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, buyerUuid.toString());
            ps.setString(2, buyerName);
            ps.setString(3, materialName);
            ps.setInt(4, totalAmount);
            ps.setDouble(5, pricePerItem);
            ps.setLong(6, createdAt);
            ps.setLong(7, expiresAt);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Failed to create order", e);
        }
        return -1L;
    }

    @Override
    public void updateOrderDelivered(long id, int deliveredAmount) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE ec_orders SET delivered_amount = ? WHERE id = ?")) {
            ps.setInt(1, deliveredAmount);
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to update order " + id, e);
        }
    }

    @Override
    public void deleteOrder(long id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM ec_orders WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to delete order " + id, e);
        }
    }

    @Override
    public List<MarketPriceState> loadMarketPrices() {
        List<MarketPriceState> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ec_market_prices");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new MarketPriceState(rs.getString("price_key"), rs.getDouble("multiplier"), rs.getLong("last_updated")));
            }
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to load market prices", e);
        }
        return list;
    }

    @Override
    public void saveMarketPrice(MarketPriceState state) {
        String sql = mysql
                ? "INSERT INTO ec_market_prices (price_key, multiplier, last_updated) VALUES (?,?,?) ON DUPLICATE KEY UPDATE multiplier=VALUES(multiplier), last_updated=VALUES(last_updated)"
                : "INSERT OR REPLACE INTO ec_market_prices (price_key, multiplier, last_updated) VALUES (?,?,?)";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, state.getKey());
            ps.setDouble(2, state.getMultiplier());
            ps.setLong(3, state.getLastUpdated());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to save market price", e);
        }
    }

    @Override
    public List<ShopChestData> loadAllShopChests() {
        List<ShopChestData> list = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ec_shop_chests");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ItemStack item = ItemSerializer.itemFromBase64(rs.getString("item_data"));
                if (item == null) continue;
                list.add(new ShopChestData(
                        rs.getString("id"), rs.getString("world_name"),
                        rs.getInt("x"), rs.getInt("y"), rs.getInt("z"),
                        item, rs.getDouble("price"), rs.getString("currency")
                ));
            }
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to load shop chests", e);
        }
        return list;
    }

    @Override
    public void saveShopChest(ShopChestData sc) {
        String sql = mysql
                ? "INSERT INTO ec_shop_chests (id, world_name, x, y, z, item_data, price, currency) VALUES (?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE world_name=VALUES(world_name), x=VALUES(x), y=VALUES(y), z=VALUES(z), item_data=VALUES(item_data), price=VALUES(price), currency=VALUES(currency)"
                : "INSERT OR REPLACE INTO ec_shop_chests (id, world_name, x, y, z, item_data, price, currency) VALUES (?,?,?,?,?,?,?,?)";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, sc.getId());
            ps.setString(2, sc.getWorldName());
            ps.setInt(3, sc.getX());
            ps.setInt(4, sc.getY());
            ps.setInt(5, sc.getZ());
            ps.setString(6, ItemSerializer.itemToBase64(sc.getItem()));
            ps.setDouble(7, sc.getPrice());
            ps.setString(8, sc.getCurrency());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to save shop chest " + sc.getId(), e);
        }
    }

    @Override
    public void deleteShopChest(String id) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM ec_shop_chests WHERE id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to delete shop chest " + id, e);
        }
    }

    @Override
    public ItemStack[] loadEnderChest(UUID uuid) {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT contents FROM ec_enderchests WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return ItemSerializer.itemsFromBase64(rs.getString("contents"), 54);
                }
            }
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to load enderchest for " + uuid, e);
        }
        return null;
    }

    @Override
    public void saveEnderChest(UUID uuid, ItemStack[] contents) {
        String encoded = ItemSerializer.itemsToBase64(contents);
        String sql = mysql
                ? "INSERT INTO ec_enderchests (uuid, contents) VALUES (?,?) ON DUPLICATE KEY UPDATE contents=VALUES(contents)"
                : "INSERT OR REPLACE INTO ec_enderchests (uuid, contents) VALUES (?,?)";
        try (Connection c = dataSource.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, encoded);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to save enderchest for " + uuid, e);
        }
    }
}
