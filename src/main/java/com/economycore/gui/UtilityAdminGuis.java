package com.economycore.gui;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import com.economycore.manager.BountyManager;
import com.economycore.manager.CuboidManager;
import com.economycore.manager.ProfileManager;
import com.economycore.manager.TeamManager;
import com.economycore.manager.TeleportManager;
import com.economycore.model.CuboidArea;
import com.economycore.model.KillDeathRecord;
import com.economycore.model.TransactionRecord;
import com.economycore.storage.StorageProvider;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * RTP, Spawn Areas, AFK Areas, TPA Confirm, Transactions History, Kill/Death History,
 * Server Info, Rules, Media, and Admin Selective Wipe GUIs.
 */
public final class UtilityAdminGuis {

    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private final LanguageManager lang;
    private final SoundManager sound;
    private final TeleportManager teleportManager;
    private final CuboidManager cuboidManager;
    private final ProfileManager profileManager;
    private final TeamManager teamManager;
    private final BountyManager bountyManager;
    private final StorageProvider storage;
    private final TaskScheduler scheduler;
    private MarketGuis marketGuis;
    private SocialTeamGuis socialTeamGuis;

    public void setLinkedGuis(MarketGuis marketGuis, SocialTeamGuis socialTeamGuis) {
        this.marketGuis = marketGuis;
        this.socialTeamGuis = socialTeamGuis;
    }

    public UtilityAdminGuis(LanguageManager lang, SoundManager sound, TeleportManager teleportManager,
                            CuboidManager cuboidManager, ProfileManager profileManager,
                            TeamManager teamManager, BountyManager bountyManager,
                            StorageProvider storage, TaskScheduler scheduler) {
        this.lang = lang;
        this.sound = sound;
        this.teleportManager = teleportManager;
        this.cuboidManager = cuboidManager;
        this.profileManager = profileManager;
        this.teamManager = teamManager;
        this.bountyManager = bountyManager;
        this.storage = storage;
        this.scheduler = scheduler;
    }

    public void openRtp(Player player) {
        sound.play(player, "MENUS.OPEN");
        EconomyGui gui = new EconomyGui(27, lang.get(player, "GUI.RTP-TITLE"));
        int ping = CompatUtil.getPing(player);

        addRtpButton(gui, player, 11, Material.GRASS_BLOCK, "&#0bee88" + ColorUtil.toSmallCaps("overworld"), "world", ping);
        addRtpButton(gui, player, 13, Material.NETHERRACK, "&#0bee88" + ColorUtil.toSmallCaps("nether"), "world_nether", ping);
        addRtpButton(gui, player, 15, Material.END_STONE, "&#0bee88" + ColorUtil.toSmallCaps("end"), "world_the_end", ping);
        gui.open(player);
    }

    private void addRtpButton(EconomyGui gui, Player player, int slot, Material mat, String name, String worldName, int ping) {
        World w = Bukkit.getWorld(worldName);
        int players = w != null ? w.getPlayers().size() : 0;
        long cdRem = w != null ? teleportManager.getRemainingRtpCooldownSeconds(player, w) : 0L;
        String statusLine = cdRem > 0
                ? "&7Cooldown: &c" + cdRem + "s"
                : "&7Cooldown: " + lang.get(player, "RTP.READY");
        gui.setItem(slot, new ItemBuilder(mat).name(name)
                .lore("&fClick to randomly teleport", "", "&7Players: &b" + players, "&7Ping: &b" + ping + "ms", statusLine).build(), e -> {
            if (w == null) {
                sound.play(player, "COMMANDS.ERROR");
                return;
            }
            if (cdRem > 0) {
                sound.play(player, "COMMANDS.ERROR");
                lang.send(player, "RTP.COOLDOWN", "seconds", cdRem);
                return;
            }
            player.closeInventory();
            teleportManager.randomTeleport(player, w, false);
        });
    }

    public void openAreas(Player player, CuboidArea.AreaType type) {
        sound.play(player, "MENUS.OPEN");
        boolean isAfk = (type == CuboidArea.AreaType.AFK);
        String title = lang.get(player, isAfk ? "GUI.AFK-TITLE" : "GUI.SPAWN-TITLE");
        String accent = isAfk ? "&#A303F9" : "&#00A4FC";
        List<CuboidArea> areas = cuboidManager.getByType(type);
        EconomyGui gui = new EconomyGui(54, title);

        if (areas.isEmpty()) {
            gui.setItem(22, new ItemBuilder(Material.PAPER).name("&7No areas configured yet.").build());
        } else {
            for (int i = 0; i < areas.size() && i < 45; i++) {
                CuboidArea area = areas.get(i);
                int count = cuboidManager.countPlayersInArea(area);
                gui.setItem(i, new ItemBuilder(Material.ITEM_FRAME)
                        .name(accent + ColorUtil.toSmallCaps((isAfk ? "afk " : "spawn ") + "#" + (i + 1)))
                        .lore("&8" + count + "/200", "&7Click to go to this area.").build(), e -> {
                    player.closeInventory();
                    teleportManager.teleportWithWarmup(player, area.getTeleportPoint(), false);
                });
            }
        }

        Material randMat = isAfk ? CompatUtil.matchMaterial("AMETHYST_BLOCK", Material.PURPLE_CONCRETE) : Material.LIGHT_BLUE_GLAZED_TERRACOTTA;
        gui.setItem(49, new ItemBuilder(randMat)
                .name(accent + ColorUtil.toSmallCaps(isAfk ? "afk" : "spawn"))
                .lore("&fClick to teleport to a random area").build(), e -> {
            if (!areas.isEmpty()) {
                CuboidArea pick = areas.get(ThreadLocalRandom.current().nextInt(areas.size()));
                player.closeInventory();
                teleportManager.teleportWithWarmup(player, pick.getTeleportPoint(), false);
            } else if (!isAfk) {
                player.closeInventory();
                teleportManager.teleportWithWarmup(player, teleportManager.getPrimarySpawn(), false);
            }
        });
        gui.open(player);
    }

    public void openTpaConfirm(Player target, TeleportManager.TpaRequest req) {
        sound.play(target, "MENUS.OPEN");
        Player sender = Bukkit.getPlayer(req.senderUuid());
        String rawWorld = sender != null ? sender.getWorld().getName() : "Unknown";
        String worldName = switch (rawWorld.toLowerCase(java.util.Locale.ROOT)) {
            case "world" -> "Overworld";
            case "world_nether" -> "Nether";
            case "world_the_end" -> "The End";
            default -> rawWorld;
        };
        int ping = sender != null ? CompatUtil.getPing(sender) : 0;
        String dirLore = req.here()
                ? "&7" + req.senderName() + " wants you to teleport to them"
                : "&7" + req.senderName() + " wants to teleport to you";

        EconomyGui gui = new EconomyGui(27, "&8" + ColorUtil.toSmallCaps(req.here() ? "confirm tpa here" : "confirm tpa"));
        gui.setItem(10, ItemBuilder.cancelPane("&c" + lang.get(target, "GUI.CANCEL"), lang.get(target, "GUI.CLICK-CANCEL")), e -> {
            sound.play(target, "MENUS.BUTTON-CLICK");
            teleportManager.denyRequest(target, req);
            target.closeInventory();
        });
        gui.setItem(12, new ItemBuilder(Material.PLAYER_HEAD).skull(req.senderUuid(), req.senderName())
                .name("&#00FC00" + ColorUtil.toSmallCaps("player")).lore("&7" + req.senderName(), dirLore).build());
        gui.setItem(13, new ItemBuilder(Material.GRASS_BLOCK)
                .name("&#6BF18D" + ColorUtil.toSmallCaps("location")).lore("&7" + worldName).build());
        gui.setItem(14, new ItemBuilder(Material.FEATHER)
                .name("&#6BF18D" + ColorUtil.toSmallCaps("region")).lore("&7(&#0069D6" + ping + "ms&7)").build());
        gui.setItem(16, ItemBuilder.confirmPane("&a" + lang.get(target, "GUI.CONFIRM"), lang.get(target, "GUI.CLICK-CONFIRM")), e -> {
            sound.play(target, "MENUS.BUTTON-CLICK");
            target.closeInventory();
            teleportManager.acceptRequest(target, req);
        });
        gui.open(target);
    }

    public void openTransactions(Player viewer, UUID targetUuid, String targetName, String currency) {
        openTransactions(viewer, targetUuid, targetName, currency, 1);
    }

    public void openTransactions(Player viewer, UUID targetUuid, String targetName, String currency, int page) {
        if (page == 1) sound.play(viewer, "MENUS.OPEN");
        String normCur = currency.equalsIgnoreCase("SHARDS") ? "SHARDS" : "MONEY";
        scheduler.runAsync(() -> {
            List<TransactionRecord> records = storage.getTransactions(targetUuid, normCur, 200);
            scheduler.runEntity(viewer, () -> {
                int maxPage = Math.max(1, (int) Math.ceil(records.size() / 45.0));
                int safePage = Math.max(1, Math.min(page, maxPage));
                EconomyGui gui = new EconomyGui(54, "&8" + ColorUtil.toSmallCaps(normCur.toLowerCase() + " history - " + targetName) + " - " + safePage + "/" + maxPage);
                Material mat = normCur.equals("SHARDS")
                        ? CompatUtil.matchMaterial("AMETHYST_SHARD", Material.PURPLE_DYE)
                        : Material.EMERALD;
                if (records.isEmpty()) {
                    gui.setItem(22, new ItemBuilder(Material.PAPER).name("&7No transactions found.").build());
                } else {
                    int start = (safePage - 1) * 45;
                    for (int i = 0; i < 45 && start + i < records.size(); i++) {
                        TransactionRecord r = records.get(start + i);
                        gui.setItem(i, new ItemBuilder(mat)
                                .name("&#6BF18D" + r.type() + " &7- &f" + NumberFormatUtil.formatCommas(r.amount()))
                                .lore(
                                        "&7Date: &f" + DATE_FMT.format(new Date(r.timestamp())),
                                        "&7Player: &f" + r.relatedPlayer(),
                                        "&7Balance After: &a" + NumberFormatUtil.formatCommas(r.balanceAfter()),
                                        "&7Details: &f" + r.description()
                                ).build());
                    }
                }
                if (safePage > 1) {
                    gui.setItem(48, new ItemBuilder(Material.ARROW).name("&a" + lang.get(viewer, "GUI.BACK")).build(), e -> {
                        sound.play(viewer, "MENUS.PAGE-TURN");
                        openTransactions(viewer, targetUuid, targetName, normCur, safePage - 1);
                    });
                }
                String nextCur = normCur.equals("MONEY") ? "SHARDS" : "MONEY";
                gui.setItem(49, new ItemBuilder(nextCur.equals("SHARDS") ? CompatUtil.matchMaterial("AMETHYST_SHARD", Material.PURPLE_DYE) : Material.EMERALD)
                        .name("&#6BF18D" + ColorUtil.toSmallCaps("switch to " + nextCur.toLowerCase()))
                        .lore("&7Current: &f" + normCur).build(), e -> {
                    sound.play(viewer, "MENUS.BUTTON-CLICK");
                    openTransactions(viewer, targetUuid, targetName, nextCur, 1);
                });
                if (safePage < maxPage) {
                    gui.setItem(50, new ItemBuilder(Material.ARROW).name("&a" + lang.get(viewer, "GUI.NEXT")).build(), e -> {
                        sound.play(viewer, "MENUS.PAGE-TURN");
                        openTransactions(viewer, targetUuid, targetName, normCur, safePage + 1);
                    });
                }
                gui.open(viewer);
            });
        });
    }

    public void openKillDeathHistory(Player viewer, UUID targetUuid, String targetName) {
        openKillDeathHistory(viewer, targetUuid, targetName, 1);
    }

    public void openKillDeathHistory(Player viewer, UUID targetUuid, String targetName, int page) {
        if (page == 1) sound.play(viewer, "MENUS.OPEN");
        scheduler.runAsync(() -> {
            List<KillDeathRecord> records = storage.getKillDeathHistory(targetUuid, 200);
            scheduler.runEntity(viewer, () -> {
                int maxPage = Math.max(1, (int) Math.ceil(records.size() / 45.0));
                int safePage = Math.max(1, Math.min(page, maxPage));
                EconomyGui gui = new EconomyGui(54, "&8" + ColorUtil.toSmallCaps("kill/death history - " + targetName) + " - " + safePage + "/" + maxPage);
                if (records.isEmpty()) {
                    gui.setItem(22, new ItemBuilder(Material.PAPER).name("&7No kill/death records found.").build());
                } else {
                    int start = (safePage - 1) * 45;
                    for (int i = 0; i < 45 && start + i < records.size(); i++) {
                        KillDeathRecord r = records.get(start + i);
                        if (r.isKill()) {
                            gui.setItem(i, new ItemBuilder(Material.DIAMOND_SWORD)
                                    .name("&#55FF55" + ColorUtil.toSmallCaps("kill") + " &7- &f" + r.otherName())
                                    .lore(
                                            "&7Date: &f" + DATE_FMT.format(new Date(r.timestamp())),
                                            "&7Victim: &a" + r.otherName(),
                                            "&7Weapon: &f" + r.weapon(),
                                            "&7Location: &f" + r.coords()
                                    ).hideFlags().build());
                        } else {
                            gui.setItem(i, new ItemBuilder(Material.SKELETON_SKULL)
                                    .name("&#FF5555" + ColorUtil.toSmallCaps("death") + " &7- &f" + r.cause())
                                    .lore(
                                            "&7Date: &f" + DATE_FMT.format(new Date(r.timestamp())),
                                            "&7Killer: &c" + r.otherName(),
                                            "&7Weapon: &f" + r.weapon(),
                                            "&7Location: &f" + r.coords()
                                    ).build());
                        }
                    }
                }
                if (safePage > 1) {
                    gui.setItem(48, new ItemBuilder(Material.ARROW).name("&a" + lang.get(viewer, "GUI.BACK")).build(), e -> {
                        sound.play(viewer, "MENUS.PAGE-TURN");
                        openKillDeathHistory(viewer, targetUuid, targetName, safePage - 1);
                    });
                }
                gui.setItem(49, new ItemBuilder(Material.SKELETON_SKULL)
                        .name("&#6BF18D" + ColorUtil.toSmallCaps("refresh"))
                        .lore("&7Click to refresh").build(), e -> {
                    sound.play(viewer, "MENUS.BUTTON-CLICK");
                    openKillDeathHistory(viewer, targetUuid, targetName, safePage);
                });
                if (safePage < maxPage) {
                    gui.setItem(50, new ItemBuilder(Material.ARROW).name("&a" + lang.get(viewer, "GUI.NEXT")).build(), e -> {
                        sound.play(viewer, "MENUS.PAGE-TURN");
                        openKillDeathHistory(viewer, targetUuid, targetName, safePage + 1);
                    });
                }
                gui.open(viewer);
            });
        });
    }

    public void openServerInfo(Player player) {
        sound.play(player, "MENUS.OPEN");
        EconomyGui gui = new EconomyGui(27, lang.get(player, "GUI.INFO-TITLE"));
        gui.setItem(10, new ItemBuilder(Material.LANTERN).name("&#00A4FC" + ColorUtil.toSmallCaps("economycore")).lore(lang.get(player, "GUI.INFO-CORE")).build(),
                e -> sound.play(player, "MENUS.BUTTON-CLICK"));
        gui.setItem(11, new ItemBuilder(Material.GOLD_INGOT).name("&#00A4FC" + lang.get(player, "GUI.SHOP-TITLE")).lore("&7/sell, /shop, /ah, /orders").build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            if (marketGuis != null) marketGuis.openShopCategories(player);
        });
        gui.setItem(12, new ItemBuilder(Material.KNOWLEDGE_BOOK).name("&#00A4FC" + lang.get(player, "GUI.RULES-TITLE")).lore(lang.get(player, "GUI.CLICK-SELECT")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openRules(player);
        });
        gui.setItem(13, new ItemBuilder(Material.CLOCK).name("&#00A4FC" + lang.get(player, "GUI.LEADERBOARDS-TITLE")).lore(lang.get(player, "GUI.CLICK-SELECT")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            if (socialTeamGuis != null) socialTeamGuis.openLeaderboards(player);
        });
        gui.setItem(14, new ItemBuilder(CompatUtil.matchMaterial("AMETHYST_SHARD", Material.PURPLE_DYE)).name("&#A303F9" + lang.get(player, "GUI.AFK-TITLE")).lore(lang.get(player, "GUI.CLICK-SELECT")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            if (cuboidManager.getByType(CuboidArea.AreaType.AFK).isEmpty()) {
                lang.send(player, "AFK.NO-AREAS");
            } else {
                openAreas(player, CuboidArea.AreaType.AFK);
            }
        });
        gui.setItem(15, new ItemBuilder(Material.GRAY_DYE).name("&#00A4FC" + lang.get(player, "GUI.SETTINGS-TITLE")).lore(lang.get(player, "GUI.CLICK-SELECT")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            if (socialTeamGuis != null) socialTeamGuis.openSettings(player);
        });
        gui.setItem(16, new ItemBuilder(Material.OAK_SAPLING).name("&#0bee88" + lang.get(player, "GUI.RTP-TITLE")).lore(lang.get(player, "GUI.CLICK-SELECT")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openRtp(player);
        });
        gui.open(player);
    }

    public void openRules(Player player) {
        sound.play(player, "MENUS.OPEN");
        EconomyGui gui = new EconomyGui(27, lang.get(player, "GUI.RULES-TITLE"));
        gui.setItem(12, new ItemBuilder(Material.KNOWLEDGE_BOOK).name("&#00A4FCServer Rules")
                .lore(lang.getList(player, "RULES.SERVER")).build());
        gui.setItem(14, new ItemBuilder(Material.KNOWLEDGE_BOOK).name("&#00A4FC&lChat Rules")
                .lore(lang.getList(player, "RULES.CHAT")).build());
        gui.setItem(18, new ItemBuilder(Material.RED_STAINED_GLASS_PANE).name("&c" + lang.get(player, "GUI.BACK")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openServerInfo(player);
        });
        gui.open(player);
    }

    public void openMedia(Player player) {
        sound.play(player, "MENUS.OPEN");
        EconomyGui gui = new EconomyGui(27, lang.get(player, "GUI.MEDIA-TITLE"));
        gui.setItem(13, new ItemBuilder(Material.PINK_DYE).name("&d" + ColorUtil.toSmallCaps("media rank"))
                .lore(lang.getList(player, "MEDIA.LORE")).build());
        gui.open(player);
    }

    public void openAdminProfile(Player admin, com.economycore.model.PlayerProfile target) {
        sound.play(admin, "MENUS.OPEN");
        EconomyGui gui = new EconomyGui(27, "&8" + target.getUsername() + "'s Profile");

        gui.setItem(11, new ItemBuilder(Material.PLAYER_HEAD).skull(target.getUuid(), target.getUsername())
                .name("&#6BF18D" + target.getUsername() + "'s Profile")
                .lore(
                        "&7Money: &a$" + NumberFormatUtil.formatShort(target.getMoney()),
                        "&7Shards: &d" + NumberFormatUtil.formatCommas(target.getShards()),
                        "&7Playtime: &b" + NumberFormatUtil.formatDuration(target.getPlaytimeSeconds()),
                        "",
                        "&7Money Spent: &f$" + NumberFormatUtil.formatShort(target.getMoneySpent()),
                        "&7Money Made: &f$" + NumberFormatUtil.formatShort(target.getMoneyMade()),
                        "",
                        "&aClick to view transactions"
                ).build(), e -> {
            sound.play(admin, "MENUS.BUTTON-CLICK");
            openTransactions(admin, target.getUuid(), target.getUsername(), "MONEY", 1);
        });

        gui.setItem(13, new ItemBuilder(Material.IRON_SWORD)
                .name("&#6BF18D" + target.getUsername() + "'s PvP Stats")
                .lore(
                        "&7Kills: &a" + target.getKills(),
                        "&7Deaths: &c" + target.getDeaths(),
                        "",
                        "&7Kill Streak: &f" + target.getKillStreak(),
                        "&7Highest Kill Streak: &f" + target.getHighestKillStreak(),
                        "",
                        "&aClick to view Kill/Death history"
                ).hideFlags().build(), e -> {
            sound.play(admin, "MENUS.BUTTON-CLICK");
            openKillDeathHistory(admin, target.getUuid(), target.getUsername(), 1);
        });

        Player online = Bukkit.getPlayer(target.getUuid());
        List<String> infoLore = new java.util.ArrayList<>();
        infoLore.add("&7Status: " + (online != null ? "&aOnline" : "&cOffline"));
        if (online != null) {
            org.bukkit.Location loc = online.getLocation();
            infoLore.add("&7World: &f" + loc.getWorld().getName() + " &8(" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")");
        }
        infoLore.add("&7Team: &b" + (target.getTeamName() != null ? target.getTeamName() : "N/A"));
        infoLore.add("&7Sell History: &f" + target.getSellHistory().size() + " items");
        infoLore.add("");
        infoLore.add("&aLeft-Click: Teleport | Right-Click: Sell History");

        gui.setItem(15, new ItemBuilder(Material.GRASS_BLOCK)
                .name("&#6BF18D" + target.getUsername() + "'s Info & Location")
                .lore(infoLore).build(), e -> {
            sound.play(admin, "MENUS.BUTTON-CLICK");
            if (e.isRightClick()) {
                if (marketGuis != null) {
                    marketGuis.openSellHistory(admin, target, 1, true);
                }
            } else if (online != null) {
                admin.closeInventory();
                teleportManager.teleportWithWarmup(admin, online.getLocation(), true);
            } else {
                sound.play(admin, "COMMANDS.ERROR");
                admin.sendMessage(ColorUtil.colorize("&cPlayer is offline."));
            }
        });

        boolean hasHomes = !target.getHomes().isEmpty();
        gui.setItem(22, new ItemBuilder(hasHomes ? Material.LIGHT_BLUE_BED : Material.RED_BED)
                .name(hasHomes ? "&#6BF18D" + target.getUsername() + "'s Homes" : "&cNO HOME SET")
                .lore("&7Homes: &f" + target.getHomes().size() + "/10", "&fClick to view homes").build(), e -> {
            sound.play(admin, "MENUS.BUTTON-CLICK");
            openAdminHomes(admin, target);
        });

        gui.open(admin);
    }

    public void openWipeMenu(Player admin) {
        sound.play(admin, "MENUS.OPEN");
        scheduler.runAsync(() -> {
            int profileCount = storage.loadAllProfilesForLeaderboard().size();
            int teamCount = teamManager.getAllTeams().size();
            int bountyCount = bountyManager.getAllSorted().size();
            scheduler.runEntity(admin, () -> {
                EconomyGui gui = new EconomyGui(27, "&8ECONOMY WIPE MENU");
                gui.setItem(10, new ItemBuilder(Material.PLAYER_HEAD)
                        .name("&ePROFILE DOCUMENTS")
                        .lore("&7There are &a" + profileCount + " &7profiles in the database.", "&aClick to wipe stats & money.").build(), e ->
                        ConfirmGui.open(admin, "&8Confirm Wipe Money", new ItemBuilder(Material.PLAYER_HEAD).name("&cWipe Money & Stats").build(),
                                lang, sound, () -> {
                                    profileManager.wipeProfiles(true, false, false, false);
                                    admin.sendMessage(ColorUtil.colorize("&aYou wiped " + profileCount + " profile stats & money."));
                                    openWipeMenu(admin);
                                }, () -> openWipeMenu(admin)));
                gui.setItem(12, new ItemBuilder(CompatUtil.matchMaterial("AMETHYST_SHARD", Material.PURPLE_DYE))
                        .name("&#A303F9SHARD DOCUMENTS")
                        .lore("&7Wipe all player shard balances.").build(), e ->
                        ConfirmGui.open(admin, "&8Confirm Wipe Shards", new ItemBuilder(CompatUtil.matchMaterial("AMETHYST_SHARD", Material.PURPLE_DYE)).name("&cWipe Shards").build(),
                                lang, sound, () -> {
                                    profileManager.wipeProfiles(false, true, false, false);
                                    admin.sendMessage(ColorUtil.colorize("&aWiped all shards!"));
                                    openWipeMenu(admin);
                                }, () -> openWipeMenu(admin)));
                gui.setItem(14, new ItemBuilder(Material.CYAN_BANNER)
                        .name("&dTEAM DOCUMENTS")
                        .lore("&7There are &e" + teamCount + " &7teams in the database.", "&eClick to delete all teams.").build(), e ->
                        ConfirmGui.open(admin, "&8Confirm Wipe Teams", new ItemBuilder(Material.CYAN_BANNER).name("&cWipe Teams").build(),
                                lang, sound, () -> {
                                    teamManager.wipeTeams();
                                    admin.sendMessage(ColorUtil.colorize("&aYou wiped " + teamCount + " teams."));
                                    openWipeMenu(admin);
                                }, () -> openWipeMenu(admin)));
                gui.setItem(16, new ItemBuilder(Material.SKELETON_SKULL)
                        .name("&cBOUNTY DOCUMENTS")
                        .lore("&7There are &c" + bountyCount + " &7active bounties.", "&cClick to wipe all bounties.").build(), e ->
                        ConfirmGui.open(admin, "&8Confirm Wipe Bounties", new ItemBuilder(Material.SKELETON_SKULL).name("&cWipe Bounties").build(),
                                lang, sound, () -> {
                                    bountyManager.wipeBounties();
                                    admin.sendMessage(ColorUtil.colorize("&aYou wiped " + bountyCount + " bounties."));
                                    openWipeMenu(admin);
                                }, () -> openWipeMenu(admin)));
                gui.open(admin);
            });
        });
    }

    public void openAdminHomes(Player admin, com.economycore.model.PlayerProfile target) {
        sound.play(admin, "MENUS.OPEN");
        EconomyGui gui = new EconomyGui(54, "&8" + ColorUtil.toSmallCaps(target.getUsername() + " homes"));

        com.economycore.model.TeamData team = teamManager.getPlayerTeam(target.getUuid());
        if (team != null && team.getTeamHome() != null) {
            org.bukkit.Location th = team.getTeamHome();
            gui.setItem(10, new ItemBuilder(Material.LIGHT_BLUE_BANNER)
                    .name("&#6BF18D" + ColorUtil.toSmallCaps("team home"))
                    .lore("&7Team: &b" + team.getName(),
                            "&7Location: &f" + th.getWorld().getName() + " " + th.getBlockX() + " " + th.getBlockY() + " " + th.getBlockZ(),
                            "&aClick to teleport").build(), e -> {
                admin.closeInventory();
                teleportManager.teleportWithWarmup(admin, th, true);
            });
        } else {
            gui.setItem(10, new ItemBuilder(Material.RED_BANNER).name("&c" + ColorUtil.toSmallCaps("no team home")).build());
        }

        int slot = 12;
        for (int i = 1; i <= 10; i++) {
            String key = String.valueOf(i);
            org.bukkit.Location loc = target.getHomes().get(key);
            if (i == 6) slot = 21;
            String label = target.getHomeDisplayName(key);
            String title = label.isEmpty() ? "&b" + ColorUtil.toSmallCaps("home " + i) : "&b" + label;
            if (loc != null) {
                gui.setItem(slot++, new ItemBuilder(Material.LIGHT_BLUE_BED)
                        .name(title)
                        .lore("&7Slot: &f#" + i,
                                "&7Location: &f" + loc.getWorld().getName() + " " + loc.getBlockX() + " " + loc.getBlockY() + " " + loc.getBlockZ(),
                                "&aClick to teleport").build(), e -> {
                    admin.closeInventory();
                    teleportManager.teleportWithWarmup(admin, loc, true);
                });
            } else {
                gui.setItem(slot++, new ItemBuilder(Material.LIGHT_GRAY_BED)
                        .name("&7" + ColorUtil.toSmallCaps("home " + i + " (unset)")).build());
            }
        }
        gui.setItem(49, new ItemBuilder(Material.RED_STAINED_GLASS_PANE).name("&c" + lang.get(admin, "GUI.BACK")).build(), e -> {
            sound.play(admin, "MENUS.BUTTON-CLICK");
            openAdminProfile(admin, target);
        });
        gui.open(admin);
    }
}
