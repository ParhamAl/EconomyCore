package com.economycore;

import com.economycore.command.CommandRegistry;
import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import com.economycore.gui.AuctionOrdersGuis;
import com.economycore.gui.ConfirmGui;
import com.economycore.gui.GuiListener;
import com.economycore.gui.ItemBuilder;
import com.economycore.gui.MarketGuis;
import com.economycore.gui.SocialTeamGuis;
import com.economycore.gui.UtilityAdminGuis;
import com.economycore.hook.LuckPermsHook;
import com.economycore.hook.LunarClientHook;
import com.economycore.hook.PacketEventsWorthHook;
import com.economycore.hook.PlaceholderApiHook;
import com.economycore.hook.VaultEconomyHook;
import com.economycore.listener.AmethystToolListener;
import com.economycore.listener.ChatListener;
import com.economycore.listener.CombatPvpListener;
import com.economycore.listener.PlayerLifecycleListener;
import com.economycore.listener.ShopChestListener;
import com.economycore.listener.WorldStatsListener;
import com.economycore.manager.*;
import com.economycore.model.CuboidArea;
import com.economycore.model.PlayerProfile;
import com.economycore.model.ShopChestData;
import com.economycore.model.TeamData;
import com.economycore.model.WarpData;
import com.economycore.storage.MongoStorageProvider;
import com.economycore.storage.RedisSyncService;
import com.economycore.storage.SqlStorageProvider;
import com.economycore.storage.StorageProvider;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * EconomyCore — Universal, open, DRM-free All-In-One EconomySMP Core plugin.
 * Supports Spigot, Paper, Purpur, Pufferfish, Folia, and Canvas (MC 1.16.5 - 1.21.11+ / 26.x).
 */
public final class EconomyCorePlugin extends JavaPlugin {

    private TaskScheduler scheduler;
    private ConfigManager configManager;
    private LanguageManager languageManager;
    private SoundManager soundManager;
    private StorageProvider storage;
    private RedisSyncService redis;

    private ProfileManager profileManager;
    private EconomyManager economyManager;
    private WorthManager worthManager;
    private DynamicPricingManager pricingManager;
    private SellManager sellManager;
    private ShopManager shopManager;
    private BillfordManager billfordManager;
    private AuctionManager auctionManager;
    private OrderManager orderManager;
    private TeamManager teamManager;
    private BountyManager bountyManager;
    private CombatManager combatManager;
    private CuboidManager cuboidManager;
    private TeleportManager teleportManager;
    private ShardAfkManager shardAfkManager;
    private AmethystToolManager amethystToolManager;
    private ScoreboardTabManager scoreboardTabManager;
    private LeaderboardManager leaderboardManager;
    private ClearLagManager clearLagManager;
    private SpawnStashManager spawnStashManager;
    private ShopChestManager shopChestManager;
    private EnderChestManager enderChestManager;

    private MarketGuis marketGuis;
    private AuctionOrdersGuis auctionOrdersGuis;
    private SocialTeamGuis socialTeamGuis;
    private UtilityAdminGuis utilityAdminGuis;
    private PacketEventsWorthHook packetEventsWorthHook;

    @Override
    public void onEnable() {
        long start = System.currentTimeMillis();
        getLogger().info("Starting EconomyCore v" + getDescription().getVersion()
                + " on " + CompatUtil.getServerSoftwareName() + " (Folia: " + TaskScheduler.isFolia() + ")...");

        this.scheduler = new TaskScheduler(this);
        this.configManager = new ConfigManager(this);
        this.configManager.loadAll();

        this.languageManager = new LanguageManager(this, configManager);
        this.languageManager.loadAll();
        this.soundManager = new SoundManager(configManager);

        // Storage initialization (SQLite default, MariaDB, MySQL, or MongoDB)
        String dbType = configManager.database().getString("DATABASE", "SQLITE").toUpperCase(Locale.ROOT);
        this.storage = switch (dbType) {
            case "MARIADB" -> new SqlStorageProvider(getDataFolder(), configManager.database(), getLogger(), SqlStorageProvider.SqlDialect.MARIADB);
            case "MYSQL" -> new SqlStorageProvider(getDataFolder(), configManager.database(), getLogger(), SqlStorageProvider.SqlDialect.MYSQL);
            case "MONGODB", "MONGO" -> new MongoStorageProvider(configManager.database(), getLogger());
            default -> new SqlStorageProvider(getDataFolder(), configManager.database(), getLogger(), SqlStorageProvider.SqlDialect.SQLITE);
        };
        try {
            this.storage.init();
            getLogger().info("Storage initialized using: " + dbType);
        } catch (Exception e) {
            getLogger().severe("Failed to initialize storage (" + dbType + "): " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // Optional Redis cross-server sync
        this.redis = new RedisSyncService(configManager.database(), getLogger());
        this.redis.init();

        // Managers
        this.profileManager = new ProfileManager(storage, scheduler, configManager);
        this.languageManager.setProfileLookup(profileManager::getProfile);
        this.economyManager = new EconomyManager(profileManager, storage, scheduler, configManager, redis);
        this.worthManager = new WorthManager(configManager);
        this.worthManager.reload();
        this.pricingManager = new DynamicPricingManager(configManager, storage, scheduler);
        this.pricingManager.load();
        this.sellManager = new SellManager(worthManager, pricingManager, economyManager, profileManager, configManager, languageManager, soundManager);
        this.shopManager = new ShopManager(configManager, economyManager, profileManager, languageManager, soundManager, scheduler);
        this.shopManager.reload();
        this.billfordManager = new BillfordManager(configManager, languageManager, soundManager, scheduler);
        this.billfordManager.reload();
        this.auctionManager = new AuctionManager(configManager, storage, economyManager, languageManager, soundManager, scheduler, redis);
        this.auctionManager.load();
        this.orderManager = new OrderManager(configManager, storage, economyManager, languageManager, soundManager, scheduler);
        this.orderManager.load();
        this.teamManager = new TeamManager(configManager, storage, profileManager, languageManager, scheduler);
        this.teamManager.load();
        this.bountyManager = new BountyManager(configManager, storage, economyManager, profileManager, languageManager, scheduler);
        this.bountyManager.load();
        this.combatManager = new CombatManager(configManager, scheduler);
        this.cuboidManager = new CuboidManager(storage, scheduler);
        this.cuboidManager.setPlugin(this);
        this.cuboidManager.load();
        this.teleportManager = new TeleportManager(configManager, storage, cuboidManager, profileManager, languageManager, soundManager, scheduler);
        this.teleportManager.setCombatManager(combatManager);
        this.teleportManager.load();
        this.teleportManager.startTpAutoActionBarTask();
        this.shardAfkManager = new ShardAfkManager(configManager, cuboidManager, economyManager, profileManager, languageManager, soundManager, scheduler);
        this.enderChestManager = new EnderChestManager(configManager, storage, scheduler);
        this.amethystToolManager = new AmethystToolManager(this, configManager, languageManager, soundManager, scheduler);
        this.amethystToolManager.setEnderChestManager(enderChestManager);
        this.worthManager.setAmethystToolManager(amethystToolManager);
        this.scoreboardTabManager = new ScoreboardTabManager(configManager, profileManager, shardAfkManager, scheduler);
        this.scoreboardTabManager.setLanguageManager(languageManager);
        this.leaderboardManager = new LeaderboardManager(storage, configManager, scheduler);
        this.clearLagManager = new ClearLagManager(configManager, profileManager, languageManager, scheduler);
        this.spawnStashManager = new SpawnStashManager(scheduler);
        this.shopChestManager = new ShopChestManager(storage, economyManager, profileManager, languageManager, soundManager, scheduler);
        this.shopChestManager.load();

        // Wire Redis sync handler
        this.redis.setMessageHandler((type, payload) -> {
            if (type.equals("AH_REFRESH")) {
                scheduler.runAsync(auctionManager::load);
            }
        });

        // GUIs
        this.marketGuis = new MarketGuis(configManager, languageManager, soundManager, profileManager, worthManager, pricingManager, sellManager, shopManager, billfordManager);
        this.auctionOrdersGuis = new AuctionOrdersGuis(languageManager, soundManager, auctionManager, orderManager);
        this.socialTeamGuis = new SocialTeamGuis(configManager, languageManager, soundManager, profileManager, teamManager, bountyManager, leaderboardManager, teleportManager, cuboidManager);
        this.socialTeamGuis.setScoreboardTabManager(scoreboardTabManager);
        this.utilityAdminGuis = new UtilityAdminGuis(languageManager, soundManager, teleportManager, cuboidManager, profileManager, teamManager, bountyManager, storage, scheduler);
        this.utilityAdminGuis.setLinkedGuis(marketGuis, socialTeamGuis);

        // Hooks
        if (Bukkit.getPluginManager().getPlugin("Vault") != null) {
            new VaultEconomyHook(this, economyManager).register();
        }
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            PlaceholderApiHook papiHook = new PlaceholderApiHook(profileManager, leaderboardManager, shardAfkManager, teleportManager,
                    billfordManager, bountyManager, auctionManager, orderManager, languageManager);
            papiHook.setExtras(combatManager, teamManager);
            papiHook.register();
        }
        this.packetEventsWorthHook = new PacketEventsWorthHook(this, configManager, profileManager, worthManager, pricingManager);
        this.packetEventsWorthHook.setAmethystToolManager(amethystToolManager);
        this.packetEventsWorthHook.tryRegister();
        LuckPermsHook luckPermsHook = new LuckPermsHook();
        luckPermsHook.tryHook();
        this.scoreboardTabManager.setLuckPermsHook(luckPermsHook);
        LunarClientHook lunarClientHook = new LunarClientHook(this);
        lunarClientHook.tryHook();
        lunarClientHook.startTasks(configManager, profileManager, teamManager, scheduler);

        // Listeners
        PluginManager pm = Bukkit.getPluginManager();
        pm.registerEvents(new GuiListener(), this);
        pm.registerEvents(enderChestManager, this);
        PlayerLifecycleListener lifecycleListener = new PlayerLifecycleListener(configManager, profileManager, scoreboardTabManager, combatManager, teleportManager, cuboidManager, soundManager, scheduler);
        lifecycleListener.setEnderChestManager(enderChestManager);
        lifecycleListener.setShardAfkManager(shardAfkManager);
        pm.registerEvents(lifecycleListener, this);
        ChatListener chatListener = new ChatListener(configManager, profileManager, teamManager, socialTeamGuis, luckPermsHook, scheduler);
        chatListener.setAuctionOrdersGuis(auctionOrdersGuis);
        pm.registerEvents(chatListener, this);
        CombatPvpListener combatListener = new CombatPvpListener(configManager, combatManager, teamManager, profileManager, bountyManager, shardAfkManager, economyManager, storage, scheduler);
        combatListener.setLanguageManager(languageManager);
        pm.registerEvents(combatListener, this);
        AmethystToolListener amethystListener = new AmethystToolListener(amethystToolManager, sellManager, shardAfkManager, soundManager);
        amethystListener.setConfigManager(configManager);
        pm.registerEvents(amethystListener, this);
        WorldStatsListener worldStatsListener = new WorldStatsListener(this, profileManager, cuboidManager, teleportManager, spawnStashManager);
        worldStatsListener.setExtras(configManager, shardAfkManager, marketGuis, soundManager);
        pm.registerEvents(worldStatsListener, this);
        pm.registerEvents(new ShopChestListener(shopChestManager, languageManager, soundManager), this);

        // Start background tasks
        profileManager.startTasks();
        pricingManager.startRecoveryTask();
        billfordManager.startTask();
        auctionManager.startExpirationTask();
        orderManager.startExpirationTask();
        combatManager.startTask();
        teleportManager.startRtpZoneTask();
        shardAfkManager.startTasks();
        amethystToolManager.startExpirationTask();
        scheduler.runGlobalTimer(() -> {
            long now = System.currentTimeMillis();
            for (Player p : Bukkit.getOnlinePlayers()) {
                scheduler.runEntity(p, () -> {
                    if (packetEventsWorthHook != null && packetEventsWorthHook.isActive()) {
                        packetEventsWorthHook.tickNonHeldAmethystTimers(p);
                    }
                    // Show live ActionBar countdown for held Amethyst tool (ZERO hand bobbing!)
                    org.bukkit.inventory.Inventory openTop = CompatUtil.getTopInventory(p);
                    if (!combatManager.isInCombat(p.getUniqueId())
                            && !cuboidManager.isInType(p.getLocation(), CuboidArea.AreaType.AFK)
                            && openTop != null
                            && openTop.getType() == org.bukkit.event.inventory.InventoryType.CRAFTING) {
                        ItemStack hand = p.getInventory().getItemInMainHand();
                        String toolType = amethystToolManager.getToolType(hand);
                        if (toolType != null) {
                            long exp = amethystToolManager.getExpireAt(hand);
                            if (exp > now) {
                                long remSec = (exp - now) / 1000L;
                                String name = hand.hasItemMeta() && hand.getItemMeta().hasDisplayName()
                                        ? hand.getItemMeta().getDisplayName()
                                        : "&#A303F9" + ColorUtil.toSmallCaps("amethyst " + toolType);
                                ColorUtil.sendActionBar(p, name + " &8| &f" + NumberFormatUtil.formatDurationExact(remSec));
                            }
                        }
                    }
                });
            }
        }, 20L, 20L);
        scoreboardTabManager.startTasks();
        leaderboardManager.startTask();
        clearLagManager.startTask();

        // Register dynamic commands
        registerAllCommands();

        // Preload any already-online players (on /reload)
        for (Player p : Bukkit.getOnlinePlayers()) {
            profileManager.loadOrCreate(p.getUniqueId(), p.getName());
        }

        getLogger().info("EconomyCore enabled in " + (System.currentTimeMillis() - start) + "ms! Loaded "
                + languageManager.getAvailableLanguages().size() + " languages, " + worthManager.count() + " worth entries.");
    }

    @Override
    public void onDisable() {
        if (packetEventsWorthHook != null) packetEventsWorthHook.unregister();
        if (scheduler != null) scheduler.cancelAll();
        if (enderChestManager != null) enderChestManager.saveAllSync();
        if (profileManager != null) profileManager.saveAllSync();
        if (teamManager != null) teamManager.saveAllTeamsSync();
        if (redis != null) redis.close();
        if (storage != null) storage.close();
        getLogger().info("EconomyCore disabled cleanly.");
    }

    private void registerAllCommands() {
        CommandRegistry reg = new CommandRegistry(configManager, languageManager, soundManager);

        final List<String> amTools = List.of("PICKAXE", "AXE", "SELLAXE", "SHOVEL", "BUCKET", "BOOSTER");
        final List<String> spawnerTypes = List.of("PIG", "COW", "ZOMBIE", "SPIDER", "SKELETON", "CREEPER", "ZOMBIFIED_PIGLIN", "BLAZE", "ENDERMAN", "IRON_GOLEM");
        final List<String> amountHints = List.of("100", "1000", "5000", "10000", "50000", "100k");

        // --- Economy ---
        reg.register("balance", List.of("bal", "money"), null, (sender, args) -> {
            if (args.length == 0 && sender instanceof Player p) {
                languageManager.send(p, "BALANCE.YOUR-BALANCE", "amount", NumberFormatUtil.formatCommas(economyManager.getBalance(p.getUniqueId())));
            } else if (args.length >= 1) {
                PlayerProfile target = profileManager.loadOfflineByName(args[0]);
                if (target == null) languageManager.send(sender, "COMMANDS.NO-PLAYERS-FOUND");
                else languageManager.send(sender, "BALANCE.OTHER-BALANCE", "player", target.getUsername(), "amount", NumberFormatUtil.formatCommas(target.getMoney()));
            } else {
                sender.sendMessage("§cUsage: /balance <player>");
            }
        }, (s, a) -> a.length == 1 ? CommandRegistry.onlinePlayerNames(a[0]) : List.of());

        reg.register("pay", List.of(), null, (sender, args) -> {
            if (!(sender instanceof Player p)) return;
            if (args.length < 2) {
                soundManager.play(p, "COMMANDS.ERROR");
                p.sendMessage(ColorUtil.colorize("&cUsage: /pay <player> <amount>"));
                return;
            }
            double amount = NumberFormatUtil.parseAmount(args[1]);
            if (Double.isNaN(amount) || amount <= 0) {
                soundManager.play(p, "COMMANDS.ERROR");
                languageManager.send(p, "BALANCE.PAY.INVALID-AMOUNT");
                return;
            }
            PlayerProfile target = profileManager.loadOfflineByName(args[0]);
            if (target == null) {
                soundManager.play(p, "COMMANDS.ERROR");
                languageManager.send(p, "COMMANDS.NO-PLAYERS-FOUND");
                return;
            }
            if (target.getUuid().equals(p.getUniqueId())) {
                soundManager.play(p, "COMMANDS.ERROR");
                languageManager.send(p, "BALANCE.PAY.CANT-PAY-SELF");
                return;
            }
            if (!target.getSetting("PAYMENTS")) {
                soundManager.play(p, "COMMANDS.ERROR");
                languageManager.send(p, "BALANCE.PAY.TARGET-DISABLED-PAYMENTS");
                return;
            }
            Runnable executePay = () -> {
                EconomyManager.PayResult res = economyManager.pay(profileManager.getProfile(p), target, amount);
                if (!res.success()) {
                    soundManager.play(p, "COMMANDS.ERROR");
                    languageManager.send(p, "BALANCE.PAY.NOT-ENOUGH-MONEY");
                    return;
                }
                soundManager.play(p, "PAY.SUCCESS-SENDER");
                languageManager.send(p, "BALANCE.PAY.SUCCESS-SENDER", "player", target.getUsername(), "amount", NumberFormatUtil.formatCommas(amount));
                Player online = Bukkit.getPlayer(target.getUuid());
                if (online != null && target.getSetting("PAY_ALERTS")) {
                    soundManager.play(online, "PAY.SUCCESS-RECEIVER");
                    languageManager.send(online, "BALANCE.PAY.SUCCESS-RECEIVER", "player", p.getName(), "amount", NumberFormatUtil.formatCommas(res.receivedAmount()));
                }
            };
            if (profileManager.getProfile(p).getSetting("PAY_CONFIRM_MENUS")) {
                ConfirmGui.open(p, languageManager.get(p, "GUI.CONFIRM-TITLE"),
                        new ItemBuilder(Material.PLAYER_HEAD).skull(target.getUuid(), target.getUsername())
                                .name("&#00FC00" + target.getUsername()).lore("&7$" + NumberFormatUtil.formatCommas(amount)).build(),
                        languageManager, soundManager, () -> {
                            p.closeInventory();
                            executePay.run();
                        }, p::closeInventory);
            } else {
                executePay.run();
            }
        }, (s, a) -> a.length == 1 ? CommandRegistry.onlinePlayerNames(a[0])
                : (a.length == 2 ? CommandRegistry.filterPrefix(amountHints, a[1]) : List.of()));

        reg.register("baltop", List.of("balancetop"), null, (sender, args) -> {
            if (sender instanceof Player p) socialTeamGuis.openLeaderboardType(p, "MONEY", 1);
        });

        reg.register("shards", List.of(), null, (sender, args) -> {
            if (args.length == 0 && sender instanceof Player p) {
                languageManager.send(p, "BALANCE.YOUR-SHARDS", "amount", NumberFormatUtil.formatCommas(economyManager.getShards(p.getUniqueId())));
            } else if (args.length >= 1) {
                PlayerProfile target = profileManager.loadOfflineByName(args[0]);
                if (target == null) languageManager.send(sender, "COMMANDS.NO-PLAYERS-FOUND");
                else languageManager.send(sender, "BALANCE.OTHER-SHARDS", "player", target.getUsername(), "amount", NumberFormatUtil.formatCommas(target.getShards()));
            } else {
                sender.sendMessage("§cUsage: /shards <player>");
            }
        }, (s, a) -> a.length == 1 ? CommandRegistry.onlinePlayerNames(a[0]) : List.of());

        reg.register("shardpay", List.of(), null, (sender, args) -> {
            if (!(sender instanceof Player p)) return;
            if (args.length < 2) {
                soundManager.play(p, "COMMANDS.ERROR");
                p.sendMessage(ColorUtil.colorize("&cUsage: /shardpay <player> <amount>"));
                return;
            }
            long amt = (long) NumberFormatUtil.parseAmount(args[1]);
            if (amt <= 0) {
                soundManager.play(p, "COMMANDS.ERROR");
                return;
            }
            PlayerProfile target = profileManager.loadOfflineByName(args[0]);
            if (target == null) {
                soundManager.play(p, "COMMANDS.ERROR");
                languageManager.send(p, "COMMANDS.NO-PLAYERS-FOUND");
                return;
            }
            if (economyManager.payShards(profileManager.getProfile(p), target, amt)) {
                soundManager.play(p, "SHARDS.EARN");
                languageManager.send(p, "SHARD_PAY.SUCCESS-SENDER", "player", target.getUsername(), "amount", amt);
            } else {
                soundManager.play(p, "COMMANDS.ERROR");
                languageManager.send(p, "SHARD_PAY.NOT-ENOUGH-SHARDS");
            }
        }, (s, a) -> a.length == 1 ? CommandRegistry.onlinePlayerNames(a[0])
                : (a.length == 2 ? CommandRegistry.filterPrefix(List.of("10", "50", "100", "500"), a[1]) : List.of()));

        // --- Market ---
        reg.register("sell", List.of(), null, (s, a) -> { if (s instanceof Player p) marketGuis.openSell(p); });
        reg.register("sellmulti", List.of("sellmultiplier", "multi"), null, (s, a) -> { if (s instanceof Player p) marketGuis.openSellMultipliers(p); });
        reg.register("sellhistory", List.of(), null, (s, a) -> { if (s instanceof Player p) marketGuis.openSellHistory(p, 1, true); });
        reg.register("worth", List.of("price", "prices"), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            if (a.length > 0 && a[0].equalsIgnoreCase("hand")) {
                ItemStack hand = p.getInventory().getItemInMainHand();
                double total = worthManager.getStackWorth(hand, true) * pricingManager.getMultiplier(worthManager.getPriceKey(hand));
                if (total <= 0) {
                    soundManager.play(p, "COMMANDS.ERROR");
                    languageManager.send(p, "WORTH.NO-SELLABLE");
                } else {
                    languageManager.send(p, "WORTH.HAND-ITEM", "amount", hand.getAmount(), "item", hand.getType().name(), "total", NumberFormatUtil.formatPrice(total));
                }
            } else {
                marketGuis.openWorth(p, 1, true);
            }
        }, (s, a) -> a.length == 1 ? CommandRegistry.filterPrefix(List.of("hand"), a[0]) : List.of());
        reg.register("shop", List.of(), null, (s, a) -> { if (s instanceof Player p) marketGuis.openShopCategories(p); });
        reg.register("store", List.of(), null, (s, a) -> languageManager.sendList(s, "SOCIAL.STORE"));
        reg.register("billford", List.of(), null, (s, a) -> { if (s instanceof Player p) marketGuis.openBillford(p); });

        // --- Auction House & Orders ---
        reg.register("ah", List.of("auction", "auctionhouse"), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            if (a.length >= 2 && a[0].equalsIgnoreCase("sell")) {
                double price = NumberFormatUtil.parseAmount(a[1]);
                if (Double.isNaN(price) || price <= 0) {
                    soundManager.play(p, "COMMANDS.ERROR");
                    languageManager.send(p, "BALANCE.PAY.INVALID-AMOUNT");
                    return;
                }
                auctionManager.listItem(p, p.getInventory().getItemInMainHand(), price);
            } else if (a.length >= 1 && a[0].equalsIgnoreCase("sell")) {
                soundManager.play(p, "COMMANDS.ERROR");
                p.sendMessage(ColorUtil.colorize("&cUsage: /ah sell <price>"));
            } else if (a.length >= 1 && a[0].equalsIgnoreCase("claim")) {
                auctionOrdersGuis.openAuctionClaim(p);
            } else if (a.length >= 1 && a[0].equalsIgnoreCase("search")) {
                String q = a.length >= 2 ? a[1] : "";
                auctionOrdersGuis.openAuction(p, "ALL", "NEWEST", q, 1, null);
            } else {
                auctionOrdersGuis.openAuction(p, "ALL", "NEWEST", "", 1, null);
            }
        }, (s, a) -> a.length == 1 ? CommandRegistry.filterPrefix(List.of("sell", "claim", "search"), a[0])
                : (a.length == 2 && a[0].equalsIgnoreCase("sell") ? CommandRegistry.filterPrefix(amountHints, a[1]) : List.of()));

        reg.register("orders", List.of("order"), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            if (a.length >= 4 && a[0].equalsIgnoreCase("create")) {
                Material mat = CompatUtil.matchMaterial(a[1], null);
                int amt = (int) NumberFormatUtil.parseAmount(a[2]);
                double price = NumberFormatUtil.parseAmount(a[3]);
                orderManager.createOrder(p, mat, amt, price);
            } else if (a.length >= 1 && a[0].equalsIgnoreCase("create")) {
                soundManager.play(p, "COMMANDS.ERROR");
                p.sendMessage(ColorUtil.colorize("&cUsage: /orders create <material> <amount> <pricePerItem>"));
            } else if (a.length >= 1 && a[0].equalsIgnoreCase("claim")) {
                auctionOrdersGuis.openOrderClaim(p);
            } else {
                auctionOrdersGuis.openOrders(p, 1, null);
            }
        }, (s, a) -> {
            if (a.length == 1) return CommandRegistry.filterPrefix(List.of("create", "claim"), a[0]);
            if (a.length == 2 && a[0].equalsIgnoreCase("create")) {
                List<String> mats = new ArrayList<>();
                for (Material m : worthManager.getAllItemPrices().keySet()) mats.add(m.name());
                return CommandRegistry.filterPrefix(mats, a[1]);
            }
            if (a.length == 3 && a[0].equalsIgnoreCase("create")) return CommandRegistry.filterPrefix(List.of("16", "64", "128", "512"), a[2]);
            if (a.length == 4 && a[0].equalsIgnoreCase("create")) return CommandRegistry.filterPrefix(List.of("10", "50", "100", "500"), a[3]);
            return List.of();
        });

        // --- Social, Teams, Bounty, Language ---
        reg.register("team", List.of("teams", "clan"), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            TeamData myTeam = teamManager.getPlayerTeam(p.getUniqueId());
            if (a.length == 0) {
                if (myTeam == null) {
                    soundManager.play(p, "COMMANDS.ERROR");
                    languageManager.send(p, "TEAM.NO-TEAM");
                    p.sendMessage(ColorUtil.colorize("&7Commands: &b/team create <name>&7, &b/team join <team>&7, &b/team info <team>&7, &b/team help"));
                    return;
                }
                socialTeamGuis.openTeam(p, "", true);
                return;
            }
            String sub = a[0].toLowerCase(Locale.ROOT);
            switch (sub) {
                case "help" -> {
                    if (myTeam == null) {
                        p.sendMessage(ColorUtil.colorize("&#00A4FCTeam Commands &7(No Team):"));
                        p.sendMessage(ColorUtil.colorize(" &b/team create <name> &7- Create a new team"));
                        p.sendMessage(ColorUtil.colorize(" &b/team join <team> &7- Join a team you were invited to"));
                        p.sendMessage(ColorUtil.colorize(" &b/team info <team> &7- View team info"));
                    } else {
                        p.sendMessage(ColorUtil.colorize("&#00A4FCTeam Commands &7(" + myTeam.getName() + "):"));
                        p.sendMessage(ColorUtil.colorize(" &b/team &7- Open team menu"));
                        p.sendMessage(ColorUtil.colorize(" &b/team info [team] &7- View team info"));
                        if (myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.TEAM_CHAT)) {
                            p.sendMessage(ColorUtil.colorize(" &b/team chat &7- Toggle team chat"));
                        }
                        if (myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.VISIT_HOME)) {
                            p.sendMessage(ColorUtil.colorize(" &b/team home &7- Teleport to team home"));
                        }
                        if (myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.EDIT_HOME)) {
                            p.sendMessage(ColorUtil.colorize(" &b/team sethome &7- Set team home"));
                        }
                        if (myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.MANAGE_TEAMMATES)) {
                            p.sendMessage(ColorUtil.colorize(" &b/team invite <player> &7- Invite a player"));
                            p.sendMessage(ColorUtil.colorize(" &b/team kick <player> &7- Kick a teammate"));
                        }
                        if (myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.PVP)) {
                            p.sendMessage(ColorUtil.colorize(" &b/team pvp &7- Toggle team PvP"));
                        }
                        p.sendMessage(ColorUtil.colorize(myTeam.isLeader(p.getUniqueId())
                                ? " &b/team disband &7- Disband the team"
                                : " &b/team leave &7- Leave the team"));
                    }
                    return;
                }
                case "info" -> {
                    TeamData targetTeam = a.length >= 2 ? teamManager.getTeamByName(a[1]) : myTeam;
                    if (targetTeam == null) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        languageManager.send(p, a.length >= 2 ? "TEAM.TEAM-NOT-EXIST" : "TEAM.NO-TEAM");
                        return;
                    }
                    String leaderName = targetTeam.getMemberNames().getOrDefault(targetTeam.getLeader(), "Unknown");
                    String memberList = String.join(", ", targetTeam.getMemberNames().values());
                    p.sendMessage(ColorUtil.colorize("&#00A4FCTeam: &b" + targetTeam.getName()));
                    p.sendMessage(ColorUtil.colorize(" &7Leader: &f" + leaderName));
                    p.sendMessage(ColorUtil.colorize(" &7Members (&f" + targetTeam.size() + "/" + teamManager.getMaxMembers() + "&7): &f" + memberList));
                    p.sendMessage(ColorUtil.colorize(" &7Home: " + (targetTeam.getTeamHome() != null ? "&aSet" : "&cNot Set")
                            + " &7| PvP: " + (targetTeam.isPvpEnabled() ? "&aON" : "&cOFF")));
                    return;
                }
                case "create" -> {
                    if (myTeam != null) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        languageManager.send(p, "TEAM.ALREADY-IN-TEAM");
                        return;
                    }
                    if (a.length < 2) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        p.sendMessage(ColorUtil.colorize("&cUsage: /team create <name>"));
                        return;
                    }
                    soundManager.play(p, teamManager.createTeam(p, a[1]) ? "TEAM.ACTION" : "COMMANDS.ERROR");
                    return;
                }
                case "join" -> {
                    if (myTeam != null) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        languageManager.send(p, "TEAM.ALREADY-IN-TEAM");
                        return;
                    }
                    if (a.length < 2) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        p.sendMessage(ColorUtil.colorize("&cUsage: /team join <team>"));
                        return;
                    }
                    soundManager.play(p, teamManager.joinTeam(p, a[1]) ? "TEAM.ACTION" : "COMMANDS.ERROR");
                    return;
                }
                default -> {
                    // All remaining actions strictly require being in a team
                    if (myTeam == null) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        languageManager.send(p, "TEAM.NO-TEAM");
                        return;
                    }
                }
            }

            switch (sub) {
                case "invite" -> {
                    if (!myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.MANAGE_TEAMMATES)) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        languageManager.send(p, "TEAM.NOT-LEADER");
                        return;
                    }
                    Player target = a.length >= 2 ? Bukkit.getPlayerExact(a[1]) : null;
                    if (target == null) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        p.sendMessage(ColorUtil.colorize("&cUsage: /team invite <onlinePlayer>"));
                        return;
                    }
                    soundManager.play(p, teamManager.invite(p, target) ? "TEAM.ACTION" : "COMMANDS.ERROR");
                }
                case "kick" -> {
                    if (!myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.MANAGE_TEAMMATES)) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        languageManager.send(p, "TEAM.NOT-LEADER");
                        return;
                    }
                    if (a.length < 2) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        p.sendMessage(ColorUtil.colorize("&cUsage: /team kick <player>"));
                        return;
                    }
                    UUID targetUuid = null;
                    String targetName = null;
                    for (Map.Entry<UUID, String> e : myTeam.getMemberNames().entrySet()) {
                        if (e.getValue().equalsIgnoreCase(a[1])) {
                            targetUuid = e.getKey();
                            targetName = e.getValue();
                            break;
                        }
                    }
                    if (targetUuid == null) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        languageManager.send(p, "COMMANDS.NO-PLAYERS-FOUND");
                        return;
                    }
                    if (targetUuid.equals(p.getUniqueId())) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        languageManager.send(p, "TEAM.CANT-EDIT-SELF");
                        return;
                    }
                    if (myTeam.isLeader(targetUuid)) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        languageManager.send(p, "TEAM.NOT-LEADER");
                        return;
                    }
                    teamManager.removeMember(myTeam, targetUuid);
                    soundManager.play(p, "TEAM.ACTION");
                    languageManager.send(p, "TEAM.KICK-SUCCESS", "player", targetName);
                }
                case "leave" -> {
                    if (myTeam.isLeader(p.getUniqueId())) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        p.sendMessage(ColorUtil.colorize("&cYou are the team leader. Use &e/team disband &cto disband the team."));
                        return;
                    }
                    String tName = myTeam.getName();
                    teamManager.removeMember(myTeam, p.getUniqueId());
                    soundManager.play(p, "TEAM.ACTION");
                    p.sendMessage(ColorUtil.colorize("&7You left team &b" + tName + "&7."));
                }
                case "disband" -> {
                    if (!myTeam.isLeader(p.getUniqueId())) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        languageManager.send(p, "TEAM.NOT-LEADER");
                        return;
                    }
                    teamManager.disbandTeam(p, myTeam);
                    soundManager.play(p, "TEAM.ACTION");
                }
                case "sethome" -> {
                    if (!myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.EDIT_HOME)) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        languageManager.send(p, "TEAM.NOT-LEADER");
                        return;
                    }
                    if (cuboidManager.isInType(p.getLocation(), CuboidArea.AreaType.NO_HOME)) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        languageManager.send(p, "HOME.RESTRICTED-AREA");
                        return;
                    }
                    teamManager.setTeamHome(myTeam, p.getLocation());
                    soundManager.play(p, "HOME.SET");
                    languageManager.send(p, "TEAM.TEAM-HOME-SET");
                }
                case "home" -> {
                    if (!myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.VISIT_HOME)) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        languageManager.send(p, "TEAM.NOT-LEADER");
                        return;
                    }
                    if (myTeam.getTeamHome() == null) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        p.sendMessage(ColorUtil.colorize("&cYour team has not set a home yet. Use &e/team sethome&c."));
                        return;
                    }
                    teleportManager.teleportWithWarmup(p, myTeam.getTeamHome(), false);
                }
                case "chat" -> {
                    if (!myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.TEAM_CHAT)) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        languageManager.send(p, "TEAM.NOT-LEADER");
                        return;
                    }
                    boolean next = profileManager.getProfile(p).toggleSetting("TEAM_CHAT");
                    soundManager.play(p, next ? "MENUS.TOGGLE-ON" : "MENUS.TOGGLE-OFF");
                    languageManager.send(p, next ? "TEAM.TEAM-CHAT-ENABLED" : "TEAM.TEAM-CHAT-DISABLED");
                }
                case "pvp" -> {
                    if (!myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.PVP)) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        languageManager.send(p, "TEAM.NOT-LEADER");
                        return;
                    }
                    myTeam.setPvpEnabled(!myTeam.isPvpEnabled());
                    teamManager.saveTeamAsync(myTeam);
                    soundManager.play(p, myTeam.isPvpEnabled() ? "MENUS.TOGGLE-ON" : "MENUS.TOGGLE-OFF");
                    p.sendMessage(ColorUtil.colorize("&7Team PvP: " + (myTeam.isPvpEnabled() ? "&a&lON" : "&c&lOFF")));
                }
                default -> socialTeamGuis.openTeam(p, "", true);
            }
        }, (s, a) -> {
            if (!(s instanceof Player p)) return List.of();
            TeamData myTeam = teamManager.getPlayerTeam(p.getUniqueId());
            if (a.length == 1) {
                if (myTeam == null) {
                    return CommandRegistry.filterPrefix(List.of("create", "join", "info", "help"), a[0]);
                }
                List<String> subs = new ArrayList<>();
                subs.add("info");
                subs.add("help");
                if (myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.TEAM_CHAT)) subs.add("chat");
                if (myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.VISIT_HOME)) subs.add("home");
                if (myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.EDIT_HOME)) subs.add("sethome");
                if (myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.MANAGE_TEAMMATES)) {
                    subs.add("invite");
                    subs.add("kick");
                }
                if (myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.PVP)) subs.add("pvp");
                subs.add(myTeam.isLeader(p.getUniqueId()) ? "disband" : "leave");
                return CommandRegistry.filterPrefix(subs, a[0]);
            }
            if (a.length == 2) {
                String sub = a[0].toLowerCase(Locale.ROOT);
                if (sub.equals("invite") && myTeam != null && myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.MANAGE_TEAMMATES)) {
                    List<String> free = new ArrayList<>();
                    for (Player op : Bukkit.getOnlinePlayers()) {
                        if (!op.getUniqueId().equals(p.getUniqueId()) && teamManager.getPlayerTeam(op.getUniqueId()) == null) {
                            free.add(op.getName());
                        }
                    }
                    return CommandRegistry.filterPrefix(free, a[1]);
                }
                if (sub.equals("kick") && myTeam != null && myTeam.hasPermission(p.getUniqueId(), TeamData.TeamPermission.MANAGE_TEAMMATES)) {
                    List<String> kickable = new ArrayList<>();
                    for (Map.Entry<UUID, String> e : myTeam.getMemberNames().entrySet()) {
                        if (!e.getKey().equals(p.getUniqueId()) && !myTeam.isLeader(e.getKey())) {
                            kickable.add(e.getValue());
                        }
                    }
                    return CommandRegistry.filterPrefix(kickable, a[1]);
                }
                if (sub.equals("join") && myTeam == null) {
                    List<String> invited = teamManager.getPendingInvites(p.getUniqueId());
                    if (!invited.isEmpty()) {
                        return CommandRegistry.filterPrefix(invited, a[1]);
                    }
                    List<String> tnames = new ArrayList<>();
                    for (TeamData t : teamManager.getAllTeams()) tnames.add(t.getName());
                    return CommandRegistry.filterPrefix(tnames, a[1]);
                }
                if (sub.equals("info")) {
                    List<String> tnames = new ArrayList<>();
                    for (TeamData t : teamManager.getAllTeams()) tnames.add(t.getName());
                    return CommandRegistry.filterPrefix(tnames, a[1]);
                }
            }
            return List.of();
        });

        reg.register("bounty", List.of("bounties"), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            if (a.length >= 3 && a[0].equalsIgnoreCase("add")) {
                PlayerProfile target = profileManager.loadOfflineByName(a[1]);
                double amt = NumberFormatUtil.parseAmount(a[2]);
                if (target != null && !Double.isNaN(amt) && amt > 0) {
                    socialTeamGuis.openBountyConfirm(p, target, amt);
                } else {
                    soundManager.play(p, "COMMANDS.ERROR");
                    languageManager.send(p, "BOUNTY.PLAYER-NOT-EXIST");
                }
            } else if (a.length >= 1 && a[0].equalsIgnoreCase("add")) {
                soundManager.play(p, "COMMANDS.ERROR");
                p.sendMessage(ColorUtil.colorize("&cUsage: /bounty add <player> <amount>"));
            } else if (a.length == 1) {
                PlayerProfile target = profileManager.loadOfflineByName(a[0]);
                if (target == null) {
                    soundManager.play(p, "COMMANDS.ERROR");
                    languageManager.send(p, "BOUNTY.PLAYER-NOT-EXIST");
                    return;
                }
                double amt = bountyManager.getBountyAmount(target.getUuid());
                if (amt > 0) {
                    languageManager.send(p, "BOUNTY.PLAYER-HAS-BOUNTY", "player", target.getUsername(), "amount", NumberFormatUtil.formatCommas(amt));
                } else {
                    languageManager.send(p, "BOUNTY.NO-BOUNTY", "player", target.getUsername());
                }
            } else {
                socialTeamGuis.openBounties(p, 1);
            }
        }, (s, a) -> {
            if (a.length == 1) {
                List<String> list = new ArrayList<>();
                list.add("add");
                list.addAll(CommandRegistry.onlinePlayerNames(""));
                return CommandRegistry.filterPrefix(list, a[0]);
            }
            if (a.length == 2 && a[0].equalsIgnoreCase("add")) return CommandRegistry.onlinePlayerNames(a[1]);
            if (a.length == 3 && a[0].equalsIgnoreCase("add")) return CommandRegistry.filterPrefix(amountHints, a[2]);
            return List.of();
        });

        reg.register("stats", List.of("profile"), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            PlayerProfile target = a.length >= 1 ? profileManager.loadOfflineByName(a[0]) : profileManager.getProfile(p);
            if (target == null) {
                soundManager.play(p, "COMMANDS.ERROR");
                languageManager.send(p, "COMMANDS.NO-PLAYERS-FOUND");
            } else {
                socialTeamGuis.openStats(p, target);
            }
        }, (s, a) -> a.length == 1 ? CommandRegistry.onlinePlayerNames(a[0]) : List.of());

        reg.register("leaderboards", List.of("lb", "top"), null, (s, a) -> { if (s instanceof Player p) socialTeamGuis.openLeaderboards(p); });
        reg.register("settings", List.of("prefs"), null, (s, a) -> { if (s instanceof Player p) socialTeamGuis.openSettings(p); });
        reg.register("language", List.of("lang", "locale"), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            if (a.length >= 1 && languageManager.isValidLanguage(a[0])) {
                profileManager.getProfile(p).setLanguage(a[0]);
                soundManager.play(p, "LANGUAGE.CHANGED");
                languageManager.send(p, "LANGUAGE.CHANGED", "language", languageManager.getDisplayName(a[0]));
                scoreboardTabManager.updateScoreboard(p);
            } else {
                socialTeamGuis.openLanguageMenu(p);
            }
        }, (s, a) -> a.length == 1 ? CommandRegistry.filterPrefix(languageManager.getAvailableLanguages(), a[0]) : List.of());

        // --- Teleportation & Utility ---
        reg.register("rtp", List.of("randomtp"), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            if (a.length >= 1) {
                World w = Bukkit.getWorld(a[0]);
                if (w != null) teleportManager.randomTeleport(p, w, false);
                else utilityAdminGuis.openRtp(p);
            } else {
                utilityAdminGuis.openRtp(p);
            }
        }, (s, a) -> {
            if (a.length != 1) return List.of();
            List<String> worlds = new ArrayList<>();
            for (World w : Bukkit.getWorlds()) worlds.add(w.getName());
            return CommandRegistry.filterPrefix(worlds, a[0]);
        });

        reg.register("spawn", List.of(), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            if (cuboidManager.getByType(CuboidArea.AreaType.SPAWN).size() > 1) utilityAdminGuis.openAreas(p, CuboidArea.AreaType.SPAWN);
            else teleportManager.teleportWithWarmup(p, teleportManager.getPrimarySpawn(), false);
        });

        reg.register("afk", List.of(), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            List<CuboidArea> areas = cuboidManager.getByType(CuboidArea.AreaType.AFK);
            if (areas.isEmpty()) {
                soundManager.play(p, "COMMANDS.ERROR");
                languageManager.send(p, "AFK.NO-AREAS");
            } else if (a.length >= 1 && a[0].equalsIgnoreCase("go")) {
                teleportManager.teleportWithWarmup(p, areas.get(0).getTeleportPoint(), false);
            } else {
                utilityAdminGuis.openAreas(p, CuboidArea.AreaType.AFK);
            }
        }, (s, a) -> a.length == 1 ? CommandRegistry.filterPrefix(List.of("go"), a[0]) : List.of());

        reg.register("homes", List.of("home"), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            if (a.length >= 1) {
                PlayerProfile prof = profileManager.getProfile(p);
                String key = prof.findHomeKeyByNameOrSlot(a[0]);
                var loc = key != null ? prof.getHomes().get(key) : null;
                if (loc != null) teleportManager.teleportWithWarmup(p, loc, false);
                else socialTeamGuis.openHomes(p);
            } else socialTeamGuis.openHomes(p);
        }, (s, a) -> {
            if (!(s instanceof Player p) || a.length != 1) return List.of();
            PlayerProfile prof = profileManager.getProfile(p);
            List<String> suggestions = new ArrayList<>(prof.getHomes().keySet());
            for (String custom : prof.getHomeNames().values()) {
                if (custom != null && !custom.isBlank()) suggestions.add(custom);
            }
            return CommandRegistry.filterPrefix(suggestions, a[0]);
        });

        reg.register("sethome", List.of(), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            String key = a.length >= 1 ? a[0] : "1";
            profileManager.getProfile(p).setHome(key, p.getLocation());
            soundManager.play(p, "HOME.SET");
            languageManager.send(p, "HOME.SET");
        }, (s, a) -> a.length == 1 ? CommandRegistry.filterPrefix(List.of("1", "2", "3", "4", "5"), a[0]) : List.of());

        reg.register("delhome", List.of(), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            if (a.length < 1) {
                soundManager.play(p, "COMMANDS.ERROR");
                p.sendMessage(ColorUtil.colorize("&cUsage: /delhome <home>"));
                return;
            }
            profileManager.getProfile(p).removeHome(a[0]);
            soundManager.play(p, "HOME.DELETE");
            languageManager.send(p, "HOME.DELETED");
        }, (s, a) -> (s instanceof Player p && a.length == 1)
                ? CommandRegistry.filterPrefix(new ArrayList<>(profileManager.getProfile(p).getHomes().keySet()), a[0]) : List.of());

        reg.register("tpa", List.of(), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            if (a.length < 1) { soundManager.play(p, "COMMANDS.ERROR"); p.sendMessage(ColorUtil.colorize("&cUsage: /tpa <player>")); return; }
            Player t = Bukkit.getPlayerExact(a[0]);
            if (t != null) teleportManager.sendTpaRequest(p, t, false);
            else { soundManager.play(p, "COMMANDS.ERROR"); languageManager.send(p, "COMMANDS.NO-PLAYERS-FOUND"); }
        }, (s, a) -> {
            if (a.length != 1) return List.of();
            List<String> names = new ArrayList<>();
            for (Player op : Bukkit.getOnlinePlayers()) {
                if (!(s instanceof Player p) || !op.getUniqueId().equals(p.getUniqueId())) names.add(op.getName());
            }
            return CommandRegistry.filterPrefix(names, a[0]);
        });

        reg.register("tpahere", List.of(), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            if (a.length < 1) { soundManager.play(p, "COMMANDS.ERROR"); p.sendMessage(ColorUtil.colorize("&cUsage: /tpahere <player>")); return; }
            Player t = Bukkit.getPlayerExact(a[0]);
            if (t != null) teleportManager.sendTpaRequest(p, t, true);
            else { soundManager.play(p, "COMMANDS.ERROR"); languageManager.send(p, "COMMANDS.NO-PLAYERS-FOUND"); }
        }, (s, a) -> {
            if (a.length != 1) return List.of();
            List<String> names = new ArrayList<>();
            for (Player op : Bukkit.getOnlinePlayers()) {
                if (!(s instanceof Player p) || !op.getUniqueId().equals(p.getUniqueId())) names.add(op.getName());
            }
            return CommandRegistry.filterPrefix(names, a[0]);
        });

        reg.register("tpaccept", List.of("tpaaccept"), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            TeleportManager.TpaRequest req = a.length >= 1
                    ? teleportManager.getRequestBySenderName(p.getUniqueId(), a[0])
                    : teleportManager.getRequest(p.getUniqueId(), null);
            if (req == null) {
                soundManager.play(p, "TPA.NO-REQUEST");
                if (a.length >= 1) languageManager.send(p, "TPA.NO-REQUEST", "player", a[0]);
                else languageManager.send(p, "TPA.NO-PENDING-REQUEST");
                return;
            }
            if (profileManager.getProfile(p).getSetting("TPA_CONFIRM_MENUS")) utilityAdminGuis.openTpaConfirm(p, req);
            else teleportManager.acceptRequest(p, req);
        }, (s, a) -> (s instanceof Player p && a.length == 1)
                ? CommandRegistry.filterPrefix(teleportManager.getPendingSenders(p.getUniqueId()), a[0]) : List.of());

        reg.register("tpadeny", List.of("tpdeny"), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            TeleportManager.TpaRequest req = a.length >= 1
                    ? teleportManager.getRequestBySenderName(p.getUniqueId(), a[0])
                    : teleportManager.getRequest(p.getUniqueId(), null);
            if (req == null) {
                soundManager.play(p, "TPA.NO-REQUEST");
                if (a.length >= 1) languageManager.send(p, "TPA.NO-REQUEST", "player", a[0]);
                else languageManager.send(p, "TPA.NO-PENDING-REQUEST");
                return;
            }
            teleportManager.denyRequest(p, req);
        }, (s, a) -> (s instanceof Player p && a.length == 1)
                ? CommandRegistry.filterPrefix(teleportManager.getPendingSenders(p.getUniqueId()), a[0]) : List.of());

        reg.register("tpacancel", List.of(), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            int removed = teleportManager.cancelSentRequest(p, a.length >= 1 ? a[0] : null);
            if (removed == 0) {
                soundManager.play(p, "TPA.NO-REQUEST");
                languageManager.send(p, "TPA.NO-SENT-REQUESTS");
            } else {
                soundManager.play(p, "MENUS.TOGGLE-OFF");
                languageManager.send(p, "TPA.CANCELLED-REQUESTS");
            }
        }, (s, a) -> (s instanceof Player p && a.length == 1)
                ? CommandRegistry.filterPrefix(teleportManager.getSentTargets(p.getUniqueId()), a[0]) : List.of());

        reg.register("tpauto", List.of(), "economy.command.tpauto", (s, a) -> {
            if (s instanceof Player p) {
                boolean on = profileManager.getProfile(p).toggleSetting("TP_AUTO");
                soundManager.play(p, on ? "TPAUTO.ACTIVATE" : "TPAUTO.DEACTIVATE");
                languageManager.send(p, on ? "TPAUTO.ENABLED" : "TPAUTO.DISABLED");
                if (on) {
                    ColorUtil.sendActionBar(p, languageManager.get(p, "TPAUTO.ACTIONBAR"));
                }
            }
        });

        reg.register("warp", List.of("warps"), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            if (a.length == 0) {
                p.sendMessage(ColorUtil.colorize("&7Warps: &b" + String.join(", ", teleportManager.getWarps().stream().map(WarpData::name).toList())));
                return;
            }
            WarpData w = teleportManager.getWarp(a[0]);
            if (w != null) teleportManager.teleportWithWarmup(p, w.location(), false);
            else { soundManager.play(p, "COMMANDS.ERROR"); p.sendMessage(ColorUtil.colorize("&cWarp not found.")); }
        }, (s, a) -> {
            if (a.length != 1) return List.of();
            return CommandRegistry.filterPrefix(teleportManager.getWarps().stream().map(WarpData::name).toList(), a[0]);
        });

        reg.register("findplayer", List.of("fp"), "economy.command.findplayer", (s, a) -> {
            if (a.length < 1) {
                if (s instanceof Player p) soundManager.play(p, "COMMANDS.ERROR");
                s.sendMessage(ColorUtil.colorize("&cUsage: /findplayer <player>"));
                return;
            }
            Player t = Bukkit.getPlayerExact(a[0]);
            if (t == null) {
                if (s instanceof Player p) soundManager.play(p, "COMMANDS.ERROR");
                languageManager.send(s, "COMMANDS.NO-PLAYERS-FOUND");
                return;
            }
            if (cuboidManager.isInType(t.getLocation(), CuboidArea.AreaType.AFK)) languageManager.send(s, "FINDPLAYER.AFK", "player", t.getName());
            else if (cuboidManager.isInType(t.getLocation(), CuboidArea.AreaType.SPAWN)) languageManager.send(s, "FINDPLAYER.SPAWN", "player", t.getName());
            else {
                String env = switch (t.getWorld().getEnvironment()) {
                    case NETHER -> "NETHER";
                    case THE_END -> "THE_END";
                    default -> "OVERWORLD";
                };
                languageManager.send(s, "FINDPLAYER." + env, "player", t.getName());
            }
        }, (s, a) -> a.length == 1 ? CommandRegistry.onlinePlayerNames(a[0]) : List.of());

        reg.register("nightvision", List.of("nv"), "economy.command.nightvision", (s, a) -> {
            if (!(s instanceof Player p)) return;
            if (p.hasPotionEffect(PotionEffectType.NIGHT_VISION)) {
                p.removePotionEffect(PotionEffectType.NIGHT_VISION);
                soundManager.play(p, "MENUS.TOGGLE-OFF");
            } else {
                p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false));
                soundManager.play(p, "MENUS.TOGGLE-ON");
            }
        });

        reg.register("phantom", List.of(), "economy.command.phantom", (s, a) -> {
            if (s instanceof Player p) {
                boolean off = profileManager.getProfile(p).toggleSetting("DISABLE_PHANTOM_SPAWN");
                soundManager.play(p, off ? "MENUS.TOGGLE-OFF" : "MENUS.TOGGLE-ON");
                languageManager.send(p, off ? "PHANTOM.ENABLED" : "PHANTOM.DISABLED");
            }
        });

        reg.register("rules", List.of(), null, (s, a) -> { if (s instanceof Player p) utilityAdminGuis.openRules(p); });
        reg.register("info", List.of("guide"), null, (s, a) -> { if (s instanceof Player p) utilityAdminGuis.openServerInfo(p); });
        reg.register("help", List.of("?"), null, (s, a) -> {
            if (s instanceof Player p) utilityAdminGuis.openServerInfo(p);
            else s.sendMessage(ColorUtil.colorize("&#00A4FCEconomyCore Commands: &f/economycore, /economy, /portal, /cuboid, /profilemanager, /teammanager, /bountymanager, /shardmanager, /warpmanager, /shopchest, /keyall"));
        });
        reg.register("media", List.of(), null, (s, a) -> { if (s instanceof Player p) utilityAdminGuis.openMedia(p); });
        reg.register("discord", List.of(), null, (s, a) -> languageManager.sendList(s, "SOCIAL.DISCORD"));
        reg.register("twitter", List.of(), null, (s, a) -> languageManager.sendList(s, "SOCIAL.TWITTER"));

        reg.register("keyall", List.of(), null, (s, a) -> {
            if (s.hasPermission("economy.admin") && (a.length == 0 || a[0].equalsIgnoreCase("now"))) {
                shardAfkManager.triggerKeyall();
                s.sendMessage(ColorUtil.colorize("&aTriggered Keyall rewards!"));
            } else {
                s.sendMessage(ColorUtil.colorize(languageManager.get(s instanceof Player p ? p : null, "KEYALL.COUNTDOWN", "time", shardAfkManager.getKeyallCountdownFormatted())));
            }
        }, (s, a) -> (a.length == 1 && s.hasPermission("economy.admin")) ? CommandRegistry.filterPrefix(List.of("now"), a[0]) : List.of());

        reg.register("transactions", List.of(), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            PlayerProfile target = (a.length >= 1 && p.hasPermission("economy.admin"))
                    ? profileManager.loadOfflineByName(a[0])
                    : profileManager.getProfile(p);
            if (target == null) {
                languageManager.send(p, "COMMANDS.NO-PLAYERS-FOUND");
                return;
            }
            String cur = (a.length >= 2 ? a[1] : (a.length == 1 && !p.hasPermission("economy.admin") ? a[0] : "MONEY")).toUpperCase(Locale.ROOT);
            if (!cur.equals("SHARDS")) cur = "MONEY";
            utilityAdminGuis.openTransactions(p, target.getUuid(), target.getUsername(), cur);
        }, (s, a) -> {
            if (a.length == 1 && s.hasPermission("economy.admin")) return CommandRegistry.onlinePlayerNames(a[0]);
            if (a.length == 2 || (a.length == 1 && !s.hasPermission("economy.admin"))) return CommandRegistry.filterPrefix(List.of("MONEY", "SHARDS"), a[a.length - 1]);
            return List.of();
        });

        reg.register("killhistory", List.of("kds"), null, (s, a) -> {
            if (!(s instanceof Player p)) return;
            PlayerProfile target = (a.length >= 1 && p.hasPermission("economy.admin"))
                    ? profileManager.loadOfflineByName(a[0])
                    : profileManager.getProfile(p);
            if (target == null) {
                languageManager.send(p, "COMMANDS.NO-PLAYERS-FOUND");
                return;
            }
            utilityAdminGuis.openKillDeathHistory(p, target.getUuid(), target.getUsername());
        }, (s, a) -> (a.length == 1 && s.hasPermission("economy.admin")) ? CommandRegistry.onlinePlayerNames(a[0]) : List.of());

        // --- Admin Commands ---
        reg.register("economycore", List.of("ec", "donutcore"), "economy.admin", (s, a) -> {
            if (a.length == 0) {
                s.sendMessage(ColorUtil.colorize("&#00A4FCEconomyCore v" + getDescription().getVersion()
                        + " &7| reload, debugscoreboard, wand, amethyst, givespawner, setworth, nextbillford, keyall, clearlag, wipe, transactions, kds, eco, crystalDamage, anchorDamage, saveProfiles, saveTeams, setSpawnLocation, setAfkLocation, spawnnpc"));
                return;
            }
            switch (a[0].toLowerCase(Locale.ROOT)) {
                case "reload" -> {
                    configManager.loadAll();
                    languageManager.loadAll();
                    worthManager.reload();
                    shopManager.reload();
                    billfordManager.reload();
                    scoreboardTabManager.clearCaches();
                    s.sendMessage(ColorUtil.colorize("&aEconomyCore reloaded! &7(" + scoreboardTabManager.getBackendSummary() + ")"));
                }
                case "debugscoreboard" -> {
                    Player target = a.length >= 2 ? Bukkit.getPlayerExact(a[1]) : (s instanceof Player p ? p : null);
                    if (target == null) {
                        s.sendMessage(ColorUtil.colorize("&e" + scoreboardTabManager.getBackendSummary()));
                        s.sendMessage(ColorUtil.colorize("&7Usage: /economycore debugscoreboard <player>"));
                    } else {
                        String diag = scoreboardTabManager.debugInspectAndRefresh(target);
                        s.sendMessage(ColorUtil.colorize("&b[DebugScoreboard] &f" + diag));
                    }
                }
                case "wand" -> {
                    if (s instanceof Player p) {
                        p.getInventory().addItem(cuboidManager.createWandItem());
                        soundManager.play(p, "MENUS.BUTTON-CLICK");
                        p.sendMessage(ColorUtil.colorize("&aGiven Cuboid / Portal Selection Wand! Left-Click = Pos1, Right-Click = Pos2."));
                    }
                }
                case "crystaldamage" -> {
                    if (a.length >= 2) {
                        try {
                            double mult = Math.max(0.0, Double.parseDouble(a[1]));
                            configManager.config().set("PVP.END-CRYSTAL-DAMAGE-MULTIPLIER", mult);
                            configManager.save("config.yml");
                            s.sendMessage(ColorUtil.colorize("&aEnd Crystal damage multiplier set to &b" + mult + "x"));
                        } catch (NumberFormatException ex) {
                            s.sendMessage(ColorUtil.colorize("&cInvalid number: " + a[1]));
                        }
                    } else {
                        s.sendMessage(ColorUtil.colorize("&7End Crystal damage multiplier: &b" + configManager.config().getDouble("PVP.END-CRYSTAL-DAMAGE-MULTIPLIER", 1.0) + "x"));
                    }
                }
                case "anchordamage" -> {
                    if (a.length >= 2) {
                        try {
                            double mult = Math.max(0.0, Double.parseDouble(a[1]));
                            configManager.config().set("PVP.RESPAWN-ANCHOR-DAMAGE-MULTIPLIER", mult);
                            configManager.save("config.yml");
                            s.sendMessage(ColorUtil.colorize("&aRespawn Anchor damage multiplier set to &b" + mult + "x"));
                        } catch (NumberFormatException ex) {
                            s.sendMessage(ColorUtil.colorize("&cInvalid number: " + a[1]));
                        }
                    } else {
                        s.sendMessage(ColorUtil.colorize("&7Respawn Anchor damage multiplier: &b" + configManager.config().getDouble("PVP.RESPAWN-ANCHOR-DAMAGE-MULTIPLIER", 1.0) + "x"));
                    }
                }
                case "saveprofiles" -> {
                    profileManager.saveAllSync();
                    enderChestManager.saveAllSync();
                    s.sendMessage(ColorUtil.colorize("&aSaved " + profileManager.getOnlineProfiles().size() + " profiles & cached enderchests."));
                }
                case "saveteams" -> {
                    teamManager.saveAllTeamsSync();
                    s.sendMessage(ColorUtil.colorize("&aSaved " + teamManager.getAllTeams().size() + " teams."));
                }
                case "setspawnlocation" -> handleSetSpawn(s, new String[0]);
                case "setafklocation" -> handleSetAfk(s, new String[0]);
                case "spawnnpc" -> {
                    if (s instanceof Player p) {
                        String npc = a.length >= 2 ? a[1].toLowerCase(Locale.ROOT) : "billford";
                        if (npc.equals("billford")) {
                            org.bukkit.entity.Villager v = (org.bukkit.entity.Villager) p.getWorld().spawnEntity(p.getLocation(), EntityType.VILLAGER);
                            v.setAI(false);
                            v.setInvulnerable(true);
                            v.setSilent(true);
                            v.setPersistent(true);
                            v.setCustomNameVisible(true);
                            v.setCustomName(ColorUtil.colorize("&#00A4FC&l" + ColorUtil.toSmallCaps("billford") + " &7(&fClick to Trade&7)"));
                            v.getPersistentDataContainer().set(new NamespacedKey(this, "ec_npc_type"), PersistentDataType.STRING, "BILLFORD");
                            soundManager.play(p, "HOME.SET");
                            p.sendMessage(ColorUtil.colorize("&aSpawned &#00A4FCBillford &aNPC at your location!"));
                        } else {
                            p.sendMessage(ColorUtil.colorize("&cUsage: /economycore spawnnpc billford"));
                        }
                    }
                }
                case "amethyst" -> {
                    if (a.length >= 3) {
                        Player target = Bukkit.getPlayerExact(a[1]);
                        long sec = a.length >= 4 ? Long.parseLong(a[3]) : 86_400L;
                        if (target != null) {
                            target.getInventory().addItem(amethystToolManager.createTool(a[2], sec));
                            soundManager.play(target, "SHARDS.EARN");
                            s.sendMessage(ColorUtil.colorize("&aGave Amethyst &d" + a[2].toUpperCase(Locale.ROOT) + " &ato &b" + target.getName()));
                        } else {
                            languageManager.send(s, "COMMANDS.NO-PLAYERS-FOUND");
                        }
                    } else {
                        s.sendMessage(ColorUtil.colorize("&cUsage: /economycore amethyst <player> <PICKAXE|AXE|SELLAXE|SHOVEL|BUCKET|BOOSTER> [seconds]"));
                    }
                }
                case "givespawner" -> {
                    if (a.length >= 3) {
                        Player target = Bukkit.getPlayerExact(a[1]);
                        if (target == null) {
                            languageManager.send(s, "COMMANDS.NO-PLAYERS-FOUND");
                            return;
                        }
                        try {
                            EntityType et = EntityType.valueOf(a[2].toUpperCase(Locale.ROOT));
                            int amt = a.length >= 4 ? Math.max(1, Math.min(64, Integer.parseInt(a[3]))) : 1;
                            ItemStack spawner = createSpawnerItem(et, amt);
                            target.getInventory().addItem(spawner).values()
                                    .forEach(left -> target.getWorld().dropItemNaturally(target.getLocation(), left));
                            soundManager.play(target, "SHARDS.EARN");
                            s.sendMessage(ColorUtil.colorize("&aGave &d" + amt + "x " + et.name() + " Spawner &ato &b" + target.getName()));
                        } catch (IllegalArgumentException ex) {
                            s.sendMessage(ColorUtil.colorize("&cInvalid spawner type: " + a[2]));
                        }
                    } else {
                        s.sendMessage(ColorUtil.colorize("&cUsage: /economycore givespawner <player> <ENTITY_TYPE> [amount]"));
                    }
                }
                case "setworth" -> {
                    if (s instanceof Player p && a.length >= 2) {
                        double price = NumberFormatUtil.parseAmount(a[1]);
                        Material m = p.getInventory().getItemInMainHand().getType();
                        worthManager.setWorth(m, a.length >= 3 ? a[2] : "BLOCKS", price);
                        s.sendMessage(ColorUtil.colorize("&aSet worth of " + m.name() + " to $" + price));
                    }
                }
                case "nextbillford" -> {
                    billfordManager.nextTrade();
                    s.sendMessage(ColorUtil.colorize("&aRotated Billford trade!"));
                }
                case "keyall" -> shardAfkManager.triggerKeyall();
                case "clearlag" -> clearLagManager.clearNow();
                case "wipe" -> { if (s instanceof Player p) utilityAdminGuis.openWipeMenu(p); }
                case "transactions" -> {
                    if (s instanceof Player p && a.length >= 2) {
                        PlayerProfile prof = profileManager.loadOfflineByName(a[1]);
                        if (prof != null) utilityAdminGuis.openTransactions(p, prof.getUuid(), prof.getUsername(), a.length >= 3 ? a[2].toUpperCase(Locale.ROOT) : "MONEY");
                    }
                }
                case "kds" -> {
                    if (s instanceof Player p && a.length >= 2) {
                        PlayerProfile prof = profileManager.loadOfflineByName(a[1]);
                        if (prof != null) utilityAdminGuis.openKillDeathHistory(p, prof.getUuid(), prof.getUsername());
                    }
                }
                case "eco" -> {
                    if (a.length >= 4) {
                        PlayerProfile prof = profileManager.loadOfflineByName(a[2]);
                        double amt = NumberFormatUtil.parseAmount(a[3]);
                        if (prof != null && !Double.isNaN(amt)) {
                            switch (a[1].toLowerCase(Locale.ROOT)) {
                                case "give" -> economyManager.addMoney(prof.getUuid(), amt, "ADMIN_GIVE", s.getName(), "Admin give");
                                case "take" -> economyManager.takeMoney(prof.getUuid(), amt, "ADMIN_TAKE", s.getName(), "Admin take");
                                case "set" -> economyManager.setMoney(prof.getUuid(), amt, "Admin set");
                            }
                            s.sendMessage(ColorUtil.colorize("&aUpdated balance for " + prof.getUsername()));
                        }
                    } else {
                        s.sendMessage(ColorUtil.colorize("&cUsage: /economycore eco <give|take|set> <player> <amount>"));
                    }
                }
                default -> s.sendMessage(ColorUtil.colorize("&cUnknown subcommand. Try /economycore"));
            }
        }, (s, a) -> {
            if (a.length == 1) return CommandRegistry.filterPrefix(
                    List.of("reload", "debugscoreboard", "wand", "amethyst", "givespawner", "setworth", "nextbillford", "keyall", "clearlag", "wipe", "transactions", "kds", "eco", "crystalDamage", "anchorDamage", "saveProfiles", "saveTeams", "setSpawnLocation", "setAfkLocation", "spawnnpc"), a[0]);
            String sub = a[0].toLowerCase(Locale.ROOT);
            if (sub.equals("debugscoreboard") && a.length == 2) return CommandRegistry.onlinePlayerNames(a[1]);
            if (sub.equals("spawnnpc") && a.length == 2) return CommandRegistry.filterPrefix(List.of("billford"), a[1]);
            if ((sub.equals("crystaldamage") || sub.equals("anchordamage")) && a.length == 2) return CommandRegistry.filterPrefix(List.of("0.5", "1.0", "1.5", "2.0"), a[1]);
            if (sub.equals("amethyst")) {
                if (a.length == 2) return CommandRegistry.onlinePlayerNames(a[1]);
                if (a.length == 3) return CommandRegistry.filterPrefix(amTools, a[2]);
                if (a.length == 4) return CommandRegistry.filterPrefix(List.of("3600", "86400", "604800"), a[3]);
            } else if (sub.equals("givespawner")) {
                if (a.length == 2) return CommandRegistry.onlinePlayerNames(a[1]);
                if (a.length == 3) return CommandRegistry.filterPrefix(spawnerTypes, a[2]);
                if (a.length == 4) return CommandRegistry.filterPrefix(List.of("1", "4", "16"), a[3]);
            } else if (sub.equals("eco")) {
                if (a.length == 2) return CommandRegistry.filterPrefix(List.of("give", "take", "set"), a[1]);
                if (a.length == 3) return CommandRegistry.onlinePlayerNames(a[2]);
                if (a.length == 4) return CommandRegistry.filterPrefix(amountHints, a[3]);
            } else if (sub.equals("transactions") || sub.equals("kds")) {
                if (a.length == 2) return CommandRegistry.onlinePlayerNames(a[1]);
                if (sub.equals("transactions") && a.length == 3) return CommandRegistry.filterPrefix(List.of("MONEY", "SHARDS"), a[2]);
            }
            return List.of();
        });

        reg.register("shopchest", List.of(), "economy.admin", (s, a) -> {
            if (!(s instanceof Player p)) {
                if (a.length >= 1 && a[0].equalsIgnoreCase("list")) {
                    s.sendMessage("ShopChests (" + shopChestManager.getAll().size() + ")");
                }
                return;
            }
            if (a.length == 0) {
                soundManager.play(p, "COMMANDS.ERROR");
                p.sendMessage(ColorUtil.colorize("&cUsage: /shopchest <create <price> [MONEY|SHARD] | delete | list>"));
                return;
            }
            switch (a[0].toLowerCase(Locale.ROOT)) {
                case "create" -> {
                    if (a.length < 2) {
                        p.sendMessage(ColorUtil.colorize("&cUsage: /shopchest create <price> [MONEY|SHARD]"));
                        return;
                    }
                    Block target = p.getTargetBlockExact(6);
                    if (target == null || (target.getType() != Material.CHEST && target.getType() != Material.TRAPPED_CHEST && target.getType() != Material.BARREL)) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        p.sendMessage(ColorUtil.colorize("&cLook directly at a Chest or Barrel!"));
                        return;
                    }
                    ItemStack hand = p.getInventory().getItemInMainHand();
                    if (hand.getType().isAir()) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        p.sendMessage(ColorUtil.colorize("&cHold the item you want this chest to sell!"));
                        return;
                    }
                    double price = NumberFormatUtil.parseAmount(a[1]);
                    if (Double.isNaN(price) || price <= 0) {
                        soundManager.play(p, "COMMANDS.ERROR");
                        p.sendMessage(ColorUtil.colorize("&cInvalid price!"));
                        return;
                    }
                    String currency = a.length >= 3 ? a[2].toUpperCase(Locale.ROOT) : "MONEY";
                    ShopChestData created = shopChestManager.create(target.getLocation(), hand, price, currency);
                    soundManager.play(p, "HOME.SET");
                    p.sendMessage(ColorUtil.colorize("&aCreated Shop Chest &b" + created.getId() + " &aselling &e" + hand.getType().name()
                            + " &afor &e" + NumberFormatUtil.formatCommas(price) + " " + created.getCurrency()));
                }
                case "delete" -> {
                    Block target = p.getTargetBlockExact(6);
                    if (target != null && shopChestManager.deleteAt(target.getLocation())) {
                        soundManager.play(p, "HOME.DELETE");
                        p.sendMessage(ColorUtil.colorize("&aDeleted Shop Chest."));
                    } else {
                        soundManager.play(p, "COMMANDS.ERROR");
                        p.sendMessage(ColorUtil.colorize("&cLook at a Shop Chest to delete it."));
                    }
                }
                case "list" -> p.sendMessage(ColorUtil.colorize("&7Shop Chests (&b" + shopChestManager.getAll().size() + "&7): &f"
                        + String.join(", ", shopChestManager.getAll().stream().map(c -> c.getId() + "(" + c.getItem().getType().name() + ")").toList())));
            }
        }, (s, a) -> {
            if (a.length == 1) return CommandRegistry.filterPrefix(List.of("create", "delete", "list"), a[0]);
            if (a.length == 2 && a[0].equalsIgnoreCase("create")) return CommandRegistry.filterPrefix(List.of("100", "500", "1000", "5000"), a[1]);
            if (a.length == 3 && a[0].equalsIgnoreCase("create")) return CommandRegistry.filterPrefix(List.of("MONEY", "SHARD"), a[2]);
            return List.of();
        });

        reg.register("setspawn", List.of(), "economy.admin", this::handleSetSpawn,
                (s, a) -> a.length == 1 ? CommandRegistry.filterPrefix(List.of("10", "25", "50"), a[0]) : List.of());

        reg.register("portal", List.of("portals"), "economy.admin", (s, a) -> {
            if (a.length == 0) {
                s.sendMessage(ColorUtil.colorize("&cUsage: /portal <wand|create <id> <targetWorld>|delete <id>|list|tp <id>>"));
                return;
            }
            switch (a[0].toLowerCase(Locale.ROOT)) {
                case "wand" -> {
                    if (s instanceof Player p) {
                        p.getInventory().addItem(cuboidManager.createWandItem());
                        soundManager.play(p, "MENUS.BUTTON-CLICK");
                        p.sendMessage(ColorUtil.colorize("&aGiven Portal Wand! Left-Click = Pos1, Right-Click = Pos2."));
                    }
                }
                case "create" -> {
                    if (!(s instanceof Player p) || a.length < 3) {
                        s.sendMessage(ColorUtil.colorize("&cUsage: /portal create <id> <targetWorld>"));
                        return;
                    }
                    String id = a[1];
                    String targetWorld = a[2];
                    if (Bukkit.getWorld(targetWorld) == null) {
                        p.sendMessage(ColorUtil.colorize("&cWorld not found: " + targetWorld));
                        return;
                    }
                    var p1 = cuboidManager.getPos1(p.getUniqueId());
                    var p2 = cuboidManager.getPos2(p.getUniqueId());
                    if (p1 == null || p2 == null || p1.getWorld() != p2.getWorld()) {
                        var loc = p.getLocation();
                        p1 = loc.clone().add(-1, 0, -1);
                        p2 = loc.clone().add(1, 3, 1);
                    }
                    cuboidManager.createArea(id, CuboidArea.AreaType.RTP_PORTAL, p1, p2, targetWorld, p.getLocation());
                    soundManager.play(p, "HOME.SET");
                    p.sendMessage(ColorUtil.colorize("&aCreated RTP Portal &b" + id + " &a-> world &d" + targetWorld + "&a!"));
                }
                case "delete" -> {
                    if (a.length >= 2 && cuboidManager.deleteArea(a[1])) {
                        if (s instanceof Player p) soundManager.play(p, "HOME.DELETE");
                        s.sendMessage(ColorUtil.colorize("&aDeleted portal &b" + a[1]));
                    } else {
                        s.sendMessage(ColorUtil.colorize("&cPortal not found."));
                    }
                }
                case "tp" -> {
                    if (s instanceof Player p && a.length >= 2) {
                        CuboidArea area = cuboidManager.getArea(a[1]);
                        if (area != null && area.getTeleportPoint() != null) {
                            teleportManager.teleportWithWarmup(p, area.getTeleportPoint(), true);
                        } else {
                            p.sendMessage(ColorUtil.colorize("&cPortal not found."));
                        }
                    }
                }
                case "list" -> {
                    List<CuboidArea> portals = cuboidManager.getByType(CuboidArea.AreaType.RTP_PORTAL);
                    s.sendMessage(ColorUtil.colorize("&7RTP Portals (&b" + portals.size() + "&7): &f"
                            + String.join(", ", portals.stream().map(c -> c.getId() + "->" + c.getTargetWorld()).toList())));
                }
                default -> s.sendMessage(ColorUtil.colorize("&cUsage: /portal <wand|create|delete|list|tp>"));
            }
        }, (s, a) -> {
            if (a.length == 1) return CommandRegistry.filterPrefix(List.of("wand", "create", "delete", "list", "tp"), a[0]);
            if (a.length == 2 && (a[0].equalsIgnoreCase("delete") || a[0].equalsIgnoreCase("tp")))
                return CommandRegistry.filterPrefix(cuboidManager.getByType(CuboidArea.AreaType.RTP_PORTAL).stream().map(CuboidArea::getId).toList(), a[1]);
            if (a.length == 3 && a[0].equalsIgnoreCase("create"))
                return CommandRegistry.filterPrefix(Bukkit.getWorlds().stream().map(World::getName).toList(), a[2]);
            return List.of();
        });

        reg.register("setrtpzone", List.of(), "economy.admin", (s, a) -> {
            if (!(s instanceof Player p)) return;
            String id = a.length >= 1 ? a[0] : "rtp_zone_" + (cuboidManager.getByType(CuboidArea.AreaType.RTP_ZONE).size() + 1);
            String targetWorld = a.length >= 2 ? a[1] : p.getWorld().getName();
            int radius = 8;
            if (a.length >= 3) {
                try { radius = Math.max(2, Math.min(100, Integer.parseInt(a[2]))); } catch (NumberFormatException ignored) {}
            }
            var p1 = cuboidManager.getPos1(p.getUniqueId());
            var p2 = cuboidManager.getPos2(p.getUniqueId());
            if (p1 == null || p2 == null || p1.getWorld() != p2.getWorld()) {
                var loc = p.getLocation();
                p1 = loc.clone().add(-radius, -3, -radius);
                p2 = loc.clone().add(radius, 8, radius);
            }
            cuboidManager.createArea(id, CuboidArea.AreaType.RTP_ZONE, p1, p2, targetWorld, p.getLocation());
            soundManager.play(p, "HOME.SET");
            p.sendMessage(ColorUtil.colorize("&aRTP Zone &b" + id + " &acreated (-> &d" + targetWorld + "&a)!"));
        }, (s, a) -> a.length == 2 ? CommandRegistry.filterPrefix(Bukkit.getWorlds().stream().map(World::getName).toList(), a[1])
                : (a.length == 3 ? CommandRegistry.filterPrefix(List.of("5", "8", "15", "25"), a[2]) : List.of()));

        reg.register("setnohome", List.of(), "economy.admin", (s, a) -> {
            if (!(s instanceof Player p)) return;
            String id = a.length >= 1 ? a[0] : "nohome_" + (cuboidManager.getByType(CuboidArea.AreaType.NO_HOME).size() + 1);
            int radius = 15;
            if (a.length >= 2) {
                try { radius = Math.max(3, Math.min(200, Integer.parseInt(a[1]))); } catch (NumberFormatException ignored) {}
            }
            var p1 = cuboidManager.getPos1(p.getUniqueId());
            var p2 = cuboidManager.getPos2(p.getUniqueId());
            if (p1 == null || p2 == null || p1.getWorld() != p2.getWorld()) {
                var loc = p.getLocation();
                p1 = loc.clone().add(-radius, -15, -radius);
                p2 = loc.clone().add(radius, 35, radius);
            }
            cuboidManager.createArea(id, CuboidArea.AreaType.NO_HOME, p1, p2, p.getWorld().getName(), p.getLocation());
            soundManager.play(p, "HOME.SET");
            p.sendMessage(ColorUtil.colorize("&aNo-Home area &b" + id + " &acreated!"));
        }, (s, a) -> a.length == 2 ? CommandRegistry.filterPrefix(List.of("10", "15", "25", "50"), a[1]) : List.of());

        reg.register("economy", List.of("eco", "balmanager", "moneymanager"), "economy.admin", (s, a) -> {
            if (a.length == 0) {
                s.sendMessage(ColorUtil.colorize("&cUsage: /economy <give|take|set <player> <amount> | giveall <amount> | nextBillford | wipe>"));
                return;
            }
            switch (a[0].toLowerCase(Locale.ROOT)) {
                case "giveall" -> {
                    if (a.length >= 2) {
                        double amt = NumberFormatUtil.parseAmount(a[1]);
                        if (!Double.isNaN(amt) && amt > 0) {
                            for (Player op : Bukkit.getOnlinePlayers()) {
                                economyManager.addMoney(op.getUniqueId(), amt, "ADMIN_GIVEALL", s.getName(), "Economy giveall");
                            }
                            s.sendMessage(ColorUtil.colorize("&aGave $" + NumberFormatUtil.formatCommas(amt) + " to everyone!"));
                        }
                    }
                }
                case "give", "take", "set" -> {
                    if (a.length >= 3) {
                        PlayerProfile prof = profileManager.loadOfflineByName(a[1]);
                        double amt = NumberFormatUtil.parseAmount(a[2]);
                        if (prof == null || Double.isNaN(amt)) {
                            languageManager.send(s, "COMMANDS.NO-PLAYERS-FOUND");
                            return;
                        }
                        switch (a[0].toLowerCase(Locale.ROOT)) {
                            case "give" -> economyManager.addMoney(prof.getUuid(), amt, "ADMIN_GIVE", s.getName(), "Admin give");
                            case "take" -> economyManager.takeMoney(prof.getUuid(), amt, "ADMIN_TAKE", s.getName(), "Admin take");
                            case "set" -> economyManager.setMoney(prof.getUuid(), amt, "Admin set");
                        }
                        s.sendMessage(ColorUtil.colorize("&aUpdated balance for &b" + prof.getUsername()));
                    }
                }
                case "nextbillford" -> {
                    billfordManager.nextTrade();
                    s.sendMessage(ColorUtil.colorize("&aRotated Billford trade!"));
                }
                case "wipe" -> { if (s instanceof Player p) utilityAdminGuis.openWipeMenu(p); }
                default -> s.sendMessage(ColorUtil.colorize("&cUsage: /economy <give|take|set|giveall|nextBillford|wipe>"));
            }
        }, (s, a) -> {
            if (a.length == 1) return CommandRegistry.filterPrefix(List.of("give", "take", "set", "giveall", "nextBillford", "wipe"), a[0]);
            if (a.length == 2) {
                if (a[0].equalsIgnoreCase("giveall")) return CommandRegistry.filterPrefix(amountHints, a[1]);
                if (List.of("give", "take", "set").contains(a[0].toLowerCase(Locale.ROOT))) return CommandRegistry.onlinePlayerNames(a[1]);
            }
            if (a.length == 3 && List.of("give", "take", "set").contains(a[0].toLowerCase(Locale.ROOT))) return CommandRegistry.filterPrefix(amountHints, a[2]);
            return List.of();
        });

        reg.register("profilemanager", List.of("pm"), "economy.admin", (s, a) -> {
            if (a.length == 0) {
                s.sendMessage(ColorUtil.colorize("&cUsage: /profilemanager <view|stats|sellhistory|transactions|kds|homes <player> | transfer-data <from> <to> | saveProfiles>"));
                return;
            }
            String sub = a[0].toLowerCase(Locale.ROOT);
            if (sub.equals("saveprofiles")) {
                profileManager.saveAllSync();
                enderChestManager.saveAllSync();
                s.sendMessage(ColorUtil.colorize("&aSaved " + profileManager.getOnlineProfiles().size() + " profiles & enderchests."));
                return;
            }
            if (sub.equals("transfer-data") && a.length >= 3) {
                PlayerProfile from = profileManager.loadOfflineByName(a[1]);
                PlayerProfile to = profileManager.loadOfflineByName(a[2]);
                if (from == null || to == null) {
                    languageManager.send(s, "COMMANDS.NO-PLAYERS-FOUND");
                    return;
                }
                profileManager.transferData(from, to);
                s.sendMessage(ColorUtil.colorize("&aTransferred all data from &b" + from.getUsername() + " &ato &b" + to.getUsername() + "&a!"));
                return;
            }
            List<String> knownSubs = List.of("view", "stats", "sellhistory", "transactions", "kds", "homes", "transfer-data", "saveprofiles");
            if (a.length == 1 && !knownSubs.contains(sub)) {
                PlayerProfile direct = profileManager.loadOfflineByName(a[0]);
                if (direct == null) {
                    languageManager.send(s, "COMMANDS.NO-PLAYERS-FOUND");
                    return;
                }
                if (s instanceof Player p) {
                    utilityAdminGuis.openAdminProfile(p, direct);
                } else {
                    s.sendMessage(direct.getUsername() + " | $" + NumberFormatUtil.formatCommas(direct.getMoney())
                            + " | Shards: " + direct.getShards() + " | K/D: " + direct.getKills() + "/" + direct.getDeaths());
                }
                return;
            }
            if (a.length < 2) {
                s.sendMessage(ColorUtil.colorize("&cUsage: /profilemanager " + sub + " <player>"));
                return;
            }
            PlayerProfile target = profileManager.loadOfflineByName(a[1]);
            if (target == null) {
                languageManager.send(s, "COMMANDS.NO-PLAYERS-FOUND");
                return;
            }
            if (!(s instanceof Player p)) {
                s.sendMessage(target.getUsername() + " | $" + NumberFormatUtil.formatCommas(target.getMoney())
                        + " | Shards: " + target.getShards() + " | K/D: " + target.getKills() + "/" + target.getDeaths());
                return;
            }
            switch (sub) {
                case "view" -> utilityAdminGuis.openAdminProfile(p, target);
                case "stats" -> socialTeamGuis.openStats(p, target);
                case "sellhistory" -> marketGuis.openSellHistory(p, target, 1, true);
                case "transactions" -> utilityAdminGuis.openTransactions(p, target.getUuid(), target.getUsername(),
                        a.length >= 3 ? a[2].toUpperCase(Locale.ROOT) : "MONEY");
                case "kds" -> utilityAdminGuis.openKillDeathHistory(p, target.getUuid(), target.getUsername());
                case "homes" -> utilityAdminGuis.openAdminHomes(p, target);
                default -> s.sendMessage(ColorUtil.colorize("&cUnknown subcommand: " + sub));
            }
        }, (s, a) -> {
            if (a.length == 1) return CommandRegistry.filterPrefix(List.of("view", "stats", "sellhistory", "transactions", "kds", "homes", "transfer-data", "saveProfiles"), a[0]);
            if (a.length == 2 && !a[0].equalsIgnoreCase("saveprofiles")) return CommandRegistry.onlinePlayerNames(a[1]);
            if (a.length == 3 && a[0].equalsIgnoreCase("transfer-data")) return CommandRegistry.onlinePlayerNames(a[2]);
            if (a.length == 3 && a[0].equalsIgnoreCase("transactions")) return CommandRegistry.filterPrefix(List.of("MONEY", "SHARDS"), a[2]);
            return List.of();
        });

        reg.register("teammanager", List.of("tm"), "economy.admin", (s, a) -> {
            if (a.length == 0) {
                s.sendMessage(ColorUtil.colorize("&cUsage: /teammanager <forceJoin <player> <team> | disband <team> | kick <team> <player> | info <team> | saveTeams>"));
                return;
            }
            switch (a[0].toLowerCase(Locale.ROOT)) {
                case "saveteams" -> {
                    teamManager.saveAllTeamsSync();
                    s.sendMessage(ColorUtil.colorize("&aSaved " + teamManager.getAllTeams().size() + " teams."));
                }
                case "forcejoin" -> {
                    if (a.length >= 3) {
                        Player target = Bukkit.getPlayerExact(a[1]);
                        TeamData team = teamManager.getTeamByName(a[2]);
                        if (target == null || team == null) {
                            s.sendMessage(ColorUtil.colorize("&cPlayer or team not found."));
                            return;
                        }
                        teamManager.forceJoin(target, team);
                        s.sendMessage(ColorUtil.colorize("&aForced &b" + target.getName() + " &ainto team &e" + team.getName()));
                    }
                }
                case "disband" -> {
                    if (a.length >= 2) {
                        TeamData team = teamManager.getTeamByName(a[1]);
                        if (team != null) {
                            teamManager.disbandTeam(s instanceof Player p ? p : null, team);
                            s.sendMessage(ColorUtil.colorize("&aDisbanded team &e" + team.getName()));
                        } else s.sendMessage(ColorUtil.colorize("&cTeam not found."));
                    }
                }
                case "kick" -> {
                    if (a.length >= 3) {
                        TeamData team = teamManager.getTeamByName(a[1]);
                        PlayerProfile target = profileManager.loadOfflineByName(a[2]);
                        if (team != null && target != null) {
                            teamManager.removeMember(team, target.getUuid());
                            s.sendMessage(ColorUtil.colorize("&aRemoved &b" + target.getUsername() + " &afrom &e" + team.getName()));
                        } else s.sendMessage(ColorUtil.colorize("&cTeam or player not found."));
                    }
                }
                case "info" -> {
                    if (a.length >= 2) {
                        TeamData team = teamManager.getTeamByName(a[1]);
                        if (team != null) {
                            s.sendMessage(ColorUtil.colorize("&#00A4FCTeam &f" + team.getName() + " &7(" + team.size() + " members, PvP: "
                                    + (team.isPvpEnabled() ? "&aON" : "&cOFF") + "&7): &f" + String.join(", ", team.getMemberNames().values())));
                        } else s.sendMessage(ColorUtil.colorize("&cTeam not found."));
                    }
                }
            }
        }, (s, a) -> {
            if (a.length == 1) return CommandRegistry.filterPrefix(List.of("forceJoin", "disband", "kick", "info", "saveTeams"), a[0]);
            if (a.length == 2 && a[0].equalsIgnoreCase("forcejoin")) return CommandRegistry.onlinePlayerNames(a[1]);
            if (a.length == 2 && !a[0].equalsIgnoreCase("saveteams"))
                return CommandRegistry.filterPrefix(teamManager.getAllTeams().stream().map(TeamData::getName).toList(), a[1]);
            if (a.length == 3 && a[0].equalsIgnoreCase("forcejoin"))
                return CommandRegistry.filterPrefix(teamManager.getAllTeams().stream().map(TeamData::getName).toList(), a[2]);
            if (a.length == 3 && a[0].equalsIgnoreCase("kick")) return CommandRegistry.onlinePlayerNames(a[2]);
            return List.of();
        });

        reg.register("bountymanager", List.of("bm"), "economy.admin", (s, a) -> {
            if (a.length == 0) {
                s.sendMessage(ColorUtil.colorize("&cUsage: /bountymanager <set|add <player> <amount> | remove <player> | clear>"));
                return;
            }
            switch (a[0].toLowerCase(Locale.ROOT)) {
                case "clear" -> {
                    bountyManager.wipeBounties();
                    s.sendMessage(ColorUtil.colorize("&aCleared all bounties!"));
                }
                case "remove" -> {
                    if (a.length >= 2) {
                        PlayerProfile target = profileManager.loadOfflineByName(a[1]);
                        if (target != null) {
                            bountyManager.removeBounty(target.getUuid());
                            s.sendMessage(ColorUtil.colorize("&aRemoved bounty on &b" + target.getUsername()));
                        } else languageManager.send(s, "COMMANDS.NO-PLAYERS-FOUND");
                    }
                }
                case "set", "add" -> {
                    if (a.length >= 3) {
                        PlayerProfile target = profileManager.loadOfflineByName(a[1]);
                        double amt = NumberFormatUtil.parseAmount(a[2]);
                        if (target == null || Double.isNaN(amt) || amt <= 0) {
                            s.sendMessage(ColorUtil.colorize("&cInvalid player or amount."));
                            return;
                        }
                        if (a[0].equalsIgnoreCase("set")) {
                            bountyManager.removeBounty(target.getUuid());
                        }
                        if (s instanceof Player p) {
                            bountyManager.addBounty(p, target, amt);
                        } else {
                            var existing = bountyManager.getBounty(target.getUuid());
                            double newAmt = existing == null ? amt : existing.getAmount() + amt;
                            var data = new com.economycore.model.BountyData(target.getUuid(), target.getUsername(), newAmt, null, s.getName(), System.currentTimeMillis());
                            storage.saveBounty(data);
                            bountyManager.load();
                            s.sendMessage(ColorUtil.colorize("&aSet bounty of $" + NumberFormatUtil.formatCommas(newAmt) + " on " + target.getUsername()));
                        }
                    }
                }
            }
        }, (s, a) -> {
            if (a.length == 1) return CommandRegistry.filterPrefix(List.of("set", "add", "remove", "clear"), a[0]);
            if (a.length == 2 && !a[0].equalsIgnoreCase("clear")) return CommandRegistry.onlinePlayerNames(a[1]);
            if (a.length == 3 && (a[0].equalsIgnoreCase("set") || a[0].equalsIgnoreCase("add"))) return CommandRegistry.filterPrefix(amountHints, a[2]);
            return List.of();
        });

        reg.register("setafk", List.of(), "economy.admin", (s, a) -> handleSetAfk(s, a),
                (s, a) -> a.length == 1 ? CommandRegistry.filterPrefix(List.of("afk1", "afk2", "arena"), a[0])
                        : (a.length == 2 ? CommandRegistry.filterPrefix(List.of("10", "15", "25"), a[1]) : List.of()));

        reg.register("setafkarena", List.of("setafkloc", "setafklocation"), "economy.admin", (s, a) -> handleSetAfk(s, a),
                (s, a) -> a.length == 1 ? CommandRegistry.filterPrefix(List.of("arena", "afk1", "afk2"), a[0])
                        : (a.length == 2 ? CommandRegistry.filterPrefix(List.of("10", "15", "25"), a[1]) : List.of()));

        reg.register("shardmanager", List.of(), "economy.admin", (s, a) -> {
            if (a.length == 0) {
                if (s instanceof Player p) soundManager.play(p, "COMMANDS.ERROR");
                s.sendMessage(ColorUtil.colorize("&cUsage: /shardmanager <give <player> <amount> | take <player> <amount> | set <player> <amount> | giveall <amount>>"));
                return;
            }
            String sub = a[0].toLowerCase(Locale.ROOT);
            if (sub.equals("giveall") && a.length >= 2) {
                long amt = (long) NumberFormatUtil.parseAmount(a[1]);
                for (Player op : Bukkit.getOnlinePlayers()) {
                    economyManager.addShards(op.getUniqueId(), amt, "ADMIN_GIVEALL", s.getName(), "Shard giveall");
                    soundManager.play(op, "SHARDS.EARN");
                }
                s.sendMessage(ColorUtil.colorize("&aGave " + amt + " shards to everyone!"));
            } else if ((sub.equals("give") || sub.equals("take") || sub.equals("set")) && a.length >= 3) {
                PlayerProfile prof = profileManager.loadOfflineByName(a[1]);
                long amt = (long) NumberFormatUtil.parseAmount(a[2]);
                if (prof == null) {
                    languageManager.send(s, "COMMANDS.NO-PLAYERS-FOUND");
                    return;
                }
                switch (sub) {
                    case "give" -> economyManager.addShards(prof.getUuid(), amt, "ADMIN_GIVE", s.getName(), "Admin give");
                    case "take" -> economyManager.takeShards(prof.getUuid(), amt, "ADMIN_TAKE", s.getName(), "Admin take");
                    case "set" -> economyManager.setShards(prof.getUuid(), amt, "Admin set");
                }
                Player online = Bukkit.getPlayer(prof.getUuid());
                if (online != null) soundManager.play(online, "SHARDS.EARN");
                s.sendMessage(ColorUtil.colorize("&aUpdated shards for &b" + prof.getUsername() + " &7(" + sub + " " + amt + ")"));
            } else {
                if (s instanceof Player p) soundManager.play(p, "COMMANDS.ERROR");
                s.sendMessage(ColorUtil.colorize("&cUsage: /shardmanager <give|take|set> <player> <amount> OR giveall <amount>"));
            }
        }, (s, a) -> {
            if (a.length == 1) return CommandRegistry.filterPrefix(List.of("give", "giveall", "take", "set"), a[0]);
            if (a.length == 2) {
                if (a[0].equalsIgnoreCase("giveall")) return CommandRegistry.filterPrefix(List.of("10", "50", "100"), a[1]);
                return CommandRegistry.onlinePlayerNames(a[1]);
            }
            if (a.length == 3 && !a[0].equalsIgnoreCase("giveall")) return CommandRegistry.filterPrefix(List.of("10", "50", "100", "500"), a[2]);
            return List.of();
        });

        reg.register("warpmanager", List.of(), "economy.admin", (s, a) -> {
            if (!(s instanceof Player p) || a.length < 1) {
                s.sendMessage(ColorUtil.colorize("&cUsage: /warpmanager <create|delete|list> [name]"));
                return;
            }
            switch (a[0].toLowerCase(Locale.ROOT)) {
                case "create" -> { if (a.length >= 2) { teleportManager.setWarp(a[1], p.getLocation()); soundManager.play(p, "HOME.SET"); p.sendMessage("§aWarp created."); } }
                case "delete" -> { if (a.length >= 2) { teleportManager.deleteWarp(a[1]); soundManager.play(p, "HOME.DELETE"); p.sendMessage("§aWarp deleted."); } }
                case "list" -> p.sendMessage("§7Warps: §b" + String.join(", ", teleportManager.getWarps().stream().map(WarpData::name).toList()));
            }
        }, (s, a) -> {
            if (a.length == 1) return CommandRegistry.filterPrefix(List.of("create", "delete", "list"), a[0]);
            if (a.length == 2 && a[0].equalsIgnoreCase("delete"))
                return CommandRegistry.filterPrefix(teleportManager.getWarps().stream().map(WarpData::name).toList(), a[1]);
            return List.of();
        });

        reg.register("cuboid", List.of(), "economy.admin", (s, a) -> {
            if (!(s instanceof Player p) || a.length < 1) {
                s.sendMessage(ColorUtil.colorize("&cUsage: /cuboid <wand|pos1|pos2|create <id> <type> [world]|delete <id>|list>"));
                return;
            }
            switch (a[0].toLowerCase(Locale.ROOT)) {
                case "wand" -> {
                    p.getInventory().addItem(cuboidManager.createWandItem());
                    soundManager.play(p, "MENUS.BUTTON-CLICK");
                    p.sendMessage(ColorUtil.colorize("&aGiven Cuboid Selection Wand! Left-Click = Pos1, Right-Click = Pos2."));
                }
                case "pos1" -> { cuboidManager.setPos1(p.getUniqueId(), p.getLocation()); soundManager.play(p, "MENUS.BUTTON-CLICK"); p.sendMessage("§aPos1 set."); }
                case "pos2" -> { cuboidManager.setPos2(p.getUniqueId(), p.getLocation()); soundManager.play(p, "MENUS.BUTTON-CLICK"); p.sendMessage("§aPos2 set."); }
                case "create" -> {
                    if (a.length < 3) {
                        p.sendMessage(ColorUtil.colorize("&cUsage: /cuboid create <id> <SPAWN|AFK|RTP_ZONE|RTP_PORTAL|NO_HOME> [targetWorld]"));
                        return;
                    }
                    if (cuboidManager.getPos1(p.getUniqueId()) == null || cuboidManager.getPos2(p.getUniqueId()) == null) {
                        p.sendMessage(ColorUtil.colorize("&cSelect pos1 and pos2 first using /cuboid wand or /cuboid pos1|pos2!"));
                        return;
                    }
                    try {
                        CuboidArea.AreaType type = CuboidArea.AreaType.valueOf(a[2].toUpperCase(Locale.ROOT));
                        cuboidManager.createArea(a[1], type, cuboidManager.getPos1(p.getUniqueId()), cuboidManager.getPos2(p.getUniqueId()), a.length >= 4 ? a[3] : p.getWorld().getName(), p.getLocation());
                        soundManager.play(p, "HOME.SET");
                        p.sendMessage("§aCreated cuboid " + a[1] + " (" + type + ")");
                    } catch (IllegalArgumentException ex) {
                        p.sendMessage(ColorUtil.colorize("&cInvalid type! Use: SPAWN, AFK, RTP_ZONE, RTP_PORTAL, NO_HOME"));
                    }
                }
                case "delete" -> { if (a.length >= 2) { cuboidManager.deleteArea(a[1]); soundManager.play(p, "HOME.DELETE"); p.sendMessage("§aDeleted cuboid."); } }
                case "list" -> p.sendMessage("§7Cuboids: §b" + String.join(", ", cuboidManager.getAll().stream().map(c -> c.getId() + "(" + c.getType() + ")").toList()));
            }
        }, (s, a) -> {
            if (a.length == 1) return CommandRegistry.filterPrefix(List.of("wand", "pos1", "pos2", "create", "delete", "list"), a[0]);
            if (a.length == 3 && a[0].equalsIgnoreCase("create"))
                return CommandRegistry.filterPrefix(List.of("SPAWN", "AFK", "RTP_ZONE", "RTP_PORTAL", "NO_HOME"), a[2]);
            if (a.length == 2 && a[0].equalsIgnoreCase("delete"))
                return CommandRegistry.filterPrefix(cuboidManager.getAll().stream().map(CuboidArea::getId).toList(), a[1]);
            return List.of();
        });

        reg.register("spawnstash", List.of(), "economy.admin", (s, a) -> {
            if (!(s instanceof Player p)) return;
            int type = a.length >= 1 ? Integer.parseInt(a[0]) : 1;
            spawnStashManager.spawnStash(p.getLocation(), type);
            p.sendMessage(ColorUtil.colorize("&aSpawned bait stash type #" + type));
        }, (s, a) -> a.length == 1 ? CommandRegistry.filterPrefix(List.of("1", "2", "3", "4", "5"), a[0]) : List.of());

        reg.register("enderchestsee", List.of("ecsee"), "economy.admin", (s, a) -> {
            if (!(s instanceof Player p)) return;
            if (a.length < 1) { p.sendMessage(ColorUtil.colorize("&cUsage: /enderchestsee <player>")); return; }
            PlayerProfile target = profileManager.loadOfflineByName(a[0]);
            if (target != null) {
                enderChestManager.openEnderChest(p, target.getUuid(), target.getUsername());
            } else {
                Player online = Bukkit.getPlayerExact(a[0]);
                if (online != null) enderChestManager.openEnderChest(p, online.getUniqueId(), online.getName());
                else languageManager.send(p, "COMMANDS.NO-PLAYERS-FOUND");
            }
        }, (s, a) -> a.length == 1 ? CommandRegistry.onlinePlayerNames(a[0]) : List.of());
    }

    private void handleSetSpawn(org.bukkit.command.CommandSender s, String[] a) {
        if (!(s instanceof Player p)) return;
        int radius = 25;
        if (a.length >= 1) {
            try { radius = Math.max(3, Math.min(200, Integer.parseInt(a[0]))); } catch (NumberFormatException ignored) {}
        }
        var loc = p.getLocation();
        var c1 = loc.clone().add(-radius, -15, -radius);
        var c2 = loc.clone().add(radius, 35, radius);
        cuboidManager.createArea("spawn_main", CuboidArea.AreaType.SPAWN, c1, c2, loc.getWorld().getName(), loc);
        configManager.config().set("SPAWN.WORLD", loc.getWorld().getName());
        configManager.save("config.yml");
        loc.getWorld().setSpawnLocation(loc);
        soundManager.play(p, "HOME.SET");
        p.sendMessage(ColorUtil.colorize("&aSpawn area &bspawn_main &aset (radius: &f" + radius + "&a)!"));
    }

    private void handleSetAfk(org.bukkit.command.CommandSender s, String[] a) {
        if (!(s instanceof Player p)) return;
        String name = a.length >= 1 ? a[0] : "afk" + (cuboidManager.getByType(CuboidArea.AreaType.AFK).size() + 1);
        var p1 = cuboidManager.getPos1(p.getUniqueId());
        var p2 = cuboidManager.getPos2(p.getUniqueId());
        if (p1 != null && p2 != null && p1.getWorld() == p2.getWorld()) {
            cuboidManager.createArea(name, CuboidArea.AreaType.AFK, p1, p2, p.getWorld().getName(), p.getLocation());
            soundManager.play(p, "HOME.SET");
            p.sendMessage(ColorUtil.colorize("&aAFK Arena &#A303F9" + name + " &acreated from pos1/pos2 selection!"));
        } else {
            int radius = 10;
            if (a.length >= 2) {
                try { radius = Math.max(2, Math.min(100, Integer.parseInt(a[1]))); } catch (NumberFormatException ignored) {}
            }
            var loc = p.getLocation();
            cuboidManager.createArea(name, CuboidArea.AreaType.AFK,
                    loc.clone().add(-radius, -5, -radius),
                    loc.clone().add(radius, 10, radius),
                    loc.getWorld().getName(), loc);
            soundManager.play(p, "HOME.SET");
            p.sendMessage(ColorUtil.colorize("&aAFK Arena &#A303F9" + name + " &acreated at your exact location (radius: &f" + radius + "&a)!"));
        }
    }

    private ItemStack createSpawnerItem(EntityType entityType, int amount) {
        ItemStack item = new ItemStack(Material.SPAWNER, amount);
        if (item.getItemMeta() instanceof BlockStateMeta meta) {
            if (meta.getBlockState() instanceof CreatureSpawner cs) {
                cs.setSpawnedType(entityType);
                meta.setBlockState(cs);
            }
            meta.setDisplayName(ColorUtil.colorize("&#A303F9" + ColorUtil.toSmallCaps(entityType.name().replace('_', ' ') + " spawner")));
            meta.setLore(List.of(
                    ColorUtil.colorize("&7Spawns &f" + entityType.name().replace('_', ' ')),
                    ColorUtil.colorize("&8Place anywhere to activate")
            ));
            meta.getPersistentDataContainer().set(new NamespacedKey(this, "ec_spawner_type"), PersistentDataType.STRING, entityType.name());
            item.setItemMeta(meta);
        }
        return item;
    }
}
