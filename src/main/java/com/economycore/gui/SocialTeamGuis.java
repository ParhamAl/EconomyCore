package com.economycore.gui;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import com.economycore.manager.BountyManager;
import com.economycore.manager.CuboidManager;
import com.economycore.manager.LeaderboardManager;
import com.economycore.manager.ProfileManager;
import com.economycore.manager.ScoreboardTabManager;
import com.economycore.manager.TeamManager;
import com.economycore.manager.TeleportManager;
import com.economycore.model.BountyData;
import com.economycore.model.CuboidArea;
import com.economycore.model.PlayerProfile;
import com.economycore.model.TeamData;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fully localized Social, Team (with direct Set/Teleport Team Home banner + Leave/Disband),
 * Homes (10 slots + Team Home), Settings (22 localized toggles + Language selector),
 * Language Picker (8 langs with live scoreboard refresh + Persian font pack),
 * Stats, Leaderboards (12 types + pagination), and Bounty GUIs.
 */
public final class SocialTeamGuis {

    private final ConfigManager configManager;
    private final LanguageManager lang;
    private final SoundManager sound;
    private final ProfileManager profileManager;
    private final TeamManager teamManager;
    private final BountyManager bountyManager;
    private final LeaderboardManager leaderboardManager;
    private final TeleportManager teleportManager;
    private final CuboidManager cuboidManager;
    private ScoreboardTabManager scoreboardTabManager;

    private final Map<UUID, String> chatPrompts = new ConcurrentHashMap<>();

    public SocialTeamGuis(ConfigManager configManager, LanguageManager lang, SoundManager sound,
                          ProfileManager profileManager, TeamManager teamManager,
                          BountyManager bountyManager, LeaderboardManager leaderboardManager,
                          TeleportManager teleportManager, CuboidManager cuboidManager) {
        this.configManager = configManager;
        this.lang = lang;
        this.sound = sound;
        this.profileManager = profileManager;
        this.teamManager = teamManager;
        this.bountyManager = bountyManager;
        this.leaderboardManager = leaderboardManager;
        this.teleportManager = teleportManager;
        this.cuboidManager = cuboidManager;
    }

    public void setScoreboardTabManager(ScoreboardTabManager scoreboardTabManager) {
        this.scoreboardTabManager = scoreboardTabManager;
    }

    public String consumeChatPrompt(UUID uuid) {
        return chatPrompts.remove(uuid);
    }

    public void openTeam(Player player, String search, boolean sortOnline) {
        openTeam(player, search, sortOnline, 1);
    }

    public void openTeam(Player player, String search, boolean sortOnline, int page) {
        TeamData team = teamManager.getPlayerTeam(player.getUniqueId());
        if (team == null) {
            sound.play(player, "COMMANDS.ERROR");
            lang.send(player, "TEAM.NO-TEAM");
            return;
        }
        if (page == 1) sound.play(player, "MENUS.OPEN");
        List<Map.Entry<UUID, String>> members = new ArrayList<>(team.getMemberNames().entrySet());
        String q = search == null ? "" : search.trim().toLowerCase();
        if (!q.isEmpty()) {
            members.removeIf(e -> !e.getValue().toLowerCase().contains(q));
        }
        if (sortOnline) {
            members.sort(Comparator.comparing((Map.Entry<UUID, String> e) -> Bukkit.getPlayer(e.getKey()) == null));
        } else {
            members.sort(Map.Entry.comparingByValue(String.CASE_INSENSITIVE_ORDER));
        }

        int maxPage = Math.max(1, (int) Math.ceil(members.size() / 45.0));
        int safePage = Math.max(1, Math.min(page, maxPage));
        EconomyGui gui = new EconomyGui(54, lang.get(player, "GUI.TEAM-TITLE") + " &8- " + safePage + "/" + maxPage);

        int start = (safePage - 1) * 45;
        for (int i = 0; i < 45 && start + i < members.size(); i++) {
            UUID mu = members.get(start + i).getKey();
            String mname = members.get(start + i).getValue();
            boolean online = Bukkit.getPlayer(mu) != null;
            String sym = online ? "&a■" : "&4■";
            gui.setItem(i, new ItemBuilder(Material.PLAYER_HEAD).skull(mu, mname)
                    .name(sym + " &f" + mname + (team.isLeader(mu) ? " &e★" : ""))
                    .lore(lang.get(player, "GUI.TEAM-CLICK-EDIT")).build(), e -> {
                if (mu.equals(player.getUniqueId())) {
                    sound.play(player, "COMMANDS.ERROR");
                    lang.send(player, "TEAM.CANT-EDIT-SELF");
                    return;
                }
                if (!team.hasPermission(player.getUniqueId(), TeamData.TeamPermission.MANAGE_TEAMMATES)) {
                    sound.play(player, "COMMANDS.ERROR");
                    lang.send(player, "TEAM.NOT-LEADER");
                    return;
                }
                sound.play(player, "MENUS.BUTTON-CLICK");
                openTeamEditMember(player, team, mu, mname);
            });
        }

        gui.setItem(45, new ItemBuilder(Material.OAK_SIGN).name(lang.get(player, "GUI.SEARCH"))
                .lore(q.isEmpty() ? lang.get(player, "GUI.SEARCH-ALL") : lang.get(player, "GUI.SEARCH-FILTER", "filter", q)).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            chatPrompts.put(player.getUniqueId(), "TEAM_SEARCH");
            player.closeInventory();
            lang.send(player, "TEAM.SEARCH-PROMPT");
        });
        gui.setItem(46, new ItemBuilder(Material.HOPPER).name(lang.get(player, "GUI.SORT", "mode", sortOnline ? "Online" : "Name"))
                .lore(lang.get(player, "GUI.CLICK-SORT")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openTeam(player, search, !sortOnline);
        });
        if (safePage > 1) {
            gui.setItem(48, new ItemBuilder(Material.ARROW).name("&a" + lang.get(player, "GUI.BACK")).build(), e -> {
                sound.play(player, "MENUS.PAGE-TURN");
                openTeam(player, search, sortOnline, safePage - 1);
            });
        }
        gui.setItem(49, new ItemBuilder(Material.IRON_HELMET).name(lang.get(player, "GUI.TEAM-INFO", "team", team.getName()))
                .lore(lang.get(player, "GUI.TEAM-REFRESH"), lang.get(player, "GUI.TEAM-MEMBERS", "count", team.size(), "max", teamManager.getMaxMembers())).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openTeam(player, "", sortOnline, 1);
        });
        if (safePage < maxPage) {
            gui.setItem(50, new ItemBuilder(Material.ARROW).name("&a" + lang.get(player, "GUI.NEXT")).build(), e -> {
                sound.play(player, "MENUS.PAGE-TURN");
                openTeam(player, search, sortOnline, safePage + 1);
            });
        }

        boolean isLeader = team.isLeader(player.getUniqueId());
        gui.setItem(51, new ItemBuilder(Material.BARRIER)
                .name(lang.get(player, isLeader ? "GUI.TEAM-DISBAND" : "GUI.TEAM-LEAVE"))
                .lore(lang.get(player, isLeader ? "GUI.TEAM-DISBAND-LORE" : "GUI.TEAM-LEAVE-LORE")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            if (isLeader) {
                ConfirmGui.open(player, lang.get(player, "GUI.TEAM-DISBAND-TITLE"),
                        new ItemBuilder(Material.BARRIER).name(lang.get(player, "GUI.TEAM-DISBAND")).build(),
                        lang, sound, () -> {
                            teamManager.disbandTeam(player, team);
                            sound.play(player, "TEAM.ACTION");
                            player.closeInventory();
                        }, () -> openTeam(player, search, sortOnline));
            } else {
                teamManager.removeMember(team, player.getUniqueId());
                sound.play(player, "TEAM.ACTION");
                player.closeInventory();
            }
        });

        // Team Home Banner: unset -> click to SET; set -> Left-Click TP, Right-Click UPDATE
        boolean hasHome = team.getTeamHome() != null;
        gui.setItem(52, new ItemBuilder(hasHome ? Material.LIGHT_BLUE_BANNER : Material.WHITE_BANNER)
                .name(lang.get(player, "GUI.TEAM-HOME"))
                .lore(hasHome
                        ? List.of(lang.get(player, "GUI.TEAM-HOME-TP-LORE"), lang.get(player, "GUI.TEAM-HOME-UPDATE-LORE"))
                        : List.of(lang.get(player, "GUI.TEAM-HOME-SET-LORE"))).build(), e -> {
            if (!hasHome || e.isRightClick()) {
                if (!team.hasPermission(player.getUniqueId(), TeamData.TeamPermission.EDIT_HOME)) {
                    sound.play(player, "COMMANDS.ERROR");
                    lang.send(player, "TEAM.NOT-LEADER");
                    return;
                }
                if (cuboidManager.isInType(player.getLocation(), CuboidArea.AreaType.NO_HOME)) {
                    sound.play(player, "COMMANDS.ERROR");
                    lang.send(player, "HOME.RESTRICTED-AREA");
                    return;
                }
                teamManager.setTeamHome(team, player.getLocation());
                sound.play(player, "HOME.SET");
                lang.send(player, "TEAM.TEAM-HOME-SET");
                openTeam(player, search, sortOnline);
            } else {
                if (!team.hasPermission(player.getUniqueId(), TeamData.TeamPermission.VISIT_HOME)) {
                    sound.play(player, "COMMANDS.ERROR");
                    lang.send(player, "TEAM.NOT-LEADER");
                    return;
                }
                player.closeInventory();
                teleportManager.teleportWithWarmup(player, team.getTeamHome(), false);
            }
        });

        gui.setItem(53, new ItemBuilder(Material.IRON_SWORD).name(lang.get(player, "GUI.TEAM-PVP"))
                .lore(lang.get(player, "GUI.CURRENTLY", "state", team.isPvpEnabled() ? "&a&lON" : "&c&lOFF")).build(), e -> {
            if (team.hasPermission(player.getUniqueId(), TeamData.TeamPermission.PVP)) {
                team.setPvpEnabled(!team.isPvpEnabled());
                teamManager.saveTeamAsync(team);
                sound.play(player, team.isPvpEnabled() ? "MENUS.TOGGLE-ON" : "MENUS.TOGGLE-OFF");
                openTeam(player, search, sortOnline);
            } else {
                sound.play(player, "COMMANDS.ERROR");
                lang.send(player, "TEAM.NOT-LEADER");
            }
        });
        gui.open(player);
    }

    public void openTeamEditMember(Player actor, TeamData team, UUID targetUuid, String targetName) {
        EconomyGui gui = new EconomyGui(27, lang.get(actor, "GUI.TEAM-EDIT-TITLE", "player", targetName));

        TeamData.TeamPermission[] perms = {
                TeamData.TeamPermission.EDIT_HOME,
                TeamData.TeamPermission.MANAGE_TEAMMATES,
                TeamData.TeamPermission.PVP,
                TeamData.TeamPermission.VISIT_HOME,
                TeamData.TeamPermission.TEAM_CHAT
        };
        Material[] mats = {Material.WHITE_BANNER, Material.IRON_HELMET, Material.IRON_SWORD, Material.ENDER_PEARL, Material.FEATHER};
        int[] slots = {10, 12, 13, 14, 15};
        for (int i = 0; i < perms.length; i++) {
            TeamData.TeamPermission perm = perms[i];
            boolean has = team.hasPermission(targetUuid, perm);
            gui.setItem(slots[i], new ItemBuilder(mats[i])
                    .name("&#6BF18D" + ColorUtil.toSmallCaps(perm.name().replace('_', ' ')))
                    .lore(lang.get(actor, "GUI.CURRENTLY", "state", has ? "&a&lON" : "&c&lOFF")).build(), e -> {
                boolean now = team.togglePermission(targetUuid, perm);
                teamManager.saveTeamAsync(team);
                sound.play(actor, now ? "MENUS.TOGGLE-ON" : "MENUS.TOGGLE-OFF");
                openTeamEditMember(actor, team, targetUuid, targetName);
            });
        }
        gui.setItem(11, new ItemBuilder(Material.IRON_DOOR).name(lang.get(actor, "GUI.TEAM-KICK"))
                .lore(lang.get(actor, "GUI.TEAM-KICK-LORE", "player", targetName)).build(), e -> {
            ConfirmGui.open(actor, lang.get(actor, "GUI.CONFIRM-TITLE"),
                    new ItemBuilder(Material.PLAYER_HEAD).skull(targetUuid, targetName).name("&e" + targetName).build(),
                    lang, sound,
                    () -> {
                        teamManager.removeMember(team, targetUuid);
                        sound.play(actor, "TEAM.ACTION");
                        lang.send(actor, "TEAM.KICK-SUCCESS", "player", targetName);
                        openTeam(actor, "", true);
                    },
                    () -> openTeamEditMember(actor, team, targetUuid, targetName));
        });
        gui.setItem(18, new ItemBuilder(Material.RED_STAINED_GLASS_PANE).name("&c" + lang.get(actor, "GUI.BACK")).build(), e -> {
            sound.play(actor, "MENUS.BUTTON-CLICK");
            openTeam(actor, "", true);
        });
        gui.open(actor);
    }

    public int getMaxHomeSlots(Player player) {
        int max = configManager.config().getInt("HOMES.DEFAULT-SLOTS", 2);
        for (int i = 10; i >= 1; i--) {
            if (player.hasPermission("economy.home.slot." + i)) {
                return Math.max(max, i);
            }
        }
        return max;
    }

    public void openHomes(Player player) {
        sound.play(player, "MENUS.OPEN");
        PlayerProfile profile = profileManager.getProfile(player);
        TeamData team = teamManager.getPlayerTeam(player.getUniqueId());
        int allowed = getMaxHomeSlots(player);

        EconomyGui gui = new EconomyGui(54, lang.get(player, "GUI.HOMES-TITLE"));

        boolean hasTeam = team != null;
        boolean hasTeamHome = hasTeam && team.getTeamHome() != null;
        gui.setItem(10, new ItemBuilder(hasTeam ? (hasTeamHome ? Material.LIGHT_BLUE_BANNER : Material.WHITE_BANNER) : Material.RED_BANNER)
                .name(lang.get(player, "GUI.TEAM-HOME"))
                .lore(hasTeam ? (hasTeamHome ? lang.get(player, "GUI.TEAM-HOME-TP-LORE") : lang.get(player, "GUI.TEAM-HOME-SET-LORE")) : lang.get(player, "TEAM.NO-TEAM")).build(), e -> {
            if (!hasTeam) {
                sound.play(player, "COMMANDS.ERROR");
                lang.send(player, "TEAM.NO-TEAM");
                return;
            }
            if (hasTeamHome) {
                if (team.hasPermission(player.getUniqueId(), TeamData.TeamPermission.VISIT_HOME)) {
                    player.closeInventory();
                    teleportManager.teleportWithWarmup(player, team.getTeamHome(), false);
                }
            } else if (team.hasPermission(player.getUniqueId(), TeamData.TeamPermission.EDIT_HOME)) {
                if (cuboidManager.isInType(player.getLocation(), CuboidArea.AreaType.NO_HOME)) {
                    sound.play(player, "COMMANDS.ERROR");
                    lang.send(player, "HOME.RESTRICTED-AREA");
                    return;
                }
                teamManager.setTeamHome(team, player.getLocation());
                sound.play(player, "HOME.SET");
                lang.send(player, "TEAM.TEAM-HOME-SET");
                openHomes(player);
            }
        });
        gui.setItem(19, new ItemBuilder(hasTeamHome ? Material.BLUE_DYE : (hasTeam ? Material.GRAY_DYE : Material.RED_DYE))
                .name(lang.get(player, "GUI.TEAM-HOME"))
                .lore(hasTeam ? (hasTeamHome ? lang.get(player, "GUI.HOME-CLICK-DELETE") : lang.get(player, "GUI.HOME-CLICK-SET")) : lang.get(player, "TEAM.NO-TEAM")).build(), e -> {
            if (!hasTeam || !team.hasPermission(player.getUniqueId(), TeamData.TeamPermission.EDIT_HOME)) {
                sound.play(player, "COMMANDS.ERROR");
                return;
            }
            if (hasTeamHome) {
                ConfirmGui.open(player, lang.get(player, "GUI.CONFIRM-TITLE"),
                        new ItemBuilder(Material.BLUE_DYE).name(lang.get(player, "GUI.TEAM-HOME")).build(),
                        lang, sound, () -> {
                            team.setTeamHome(null);
                            teamManager.saveTeamAsync(team);
                            sound.play(player, "HOME.DELETE");
                            openHomes(player);
                        }, () -> openHomes(player));
            } else {
                teamManager.setTeamHome(team, player.getLocation());
                sound.play(player, "HOME.SET");
                lang.send(player, "TEAM.TEAM-HOME-SET");
                openHomes(player);
            }
        });

        for (int i = 1; i <= 10; i++) {
            final int homeNum = i;
            String key = String.valueOf(homeNum);
            Location loc = profile.getHomes().get(key);
            boolean canUse = homeNum <= allowed;
            Material bed = !canUse ? Material.RED_BED : (loc != null ? Material.LIGHT_BLUE_BED : Material.LIGHT_GRAY_BED);
            Material dye = !canUse ? Material.RED_DYE : (loc != null ? Material.BLUE_DYE : Material.GRAY_DYE);

            int rowOffset = homeNum <= 5 ? 0 : 18;
            int colIdx = homeNum <= 5 ? homeNum : homeNum - 5;
            int bedSlot = 11 + colIdx + rowOffset;
            int dyeSlot = 20 + colIdx + rowOffset;
            String customName = profile.getHomeDisplayName(key);
            String homeLabel = !canUse
                    ? lang.get(player, "GUI.HOME-NO-PERM")
                    : (loc != null ? (customName.isEmpty() ? lang.get(player, "GUI.HOME-NUM", "num", homeNum) : "&b" + customName) : lang.get(player, "GUI.HOME-UNSET"));

            gui.setItem(bedSlot, new ItemBuilder(bed)
                    .name(homeLabel)
                    .lore(!canUse
                            ? List.of(lang.get(player, "GUI.HOME-NEED-RANK"))
                            : (loc != null
                                    ? List.of(lang.get(player, "GUI.HOME-CLICK-TP"), lang.get(player, "GUI.HOME-CLICK-RENAME"))
                                    : List.of(lang.get(player, "GUI.HOME-CLICK-SET")))).build(), e -> {
                if (!canUse) {
                    sound.play(player, "COMMANDS.ERROR");
                    lang.send(player, "HOME.NO-PERMISSION");
                    return;
                }
                if (loc != null) {
                    if (e.isRightClick()) {
                        sound.play(player, "MENUS.BUTTON-CLICK");
                        chatPrompts.put(player.getUniqueId(), "HOME_RENAME:" + key);
                        player.closeInventory();
                        lang.send(player, "HOME.RENAME-PROMPT");
                    } else {
                        player.closeInventory();
                        teleportManager.teleportWithWarmup(player, loc, false);
                    }
                } else {
                    setHomeAt(player, profile, key);
                    openHomes(player);
                }
            });

            gui.setItem(dyeSlot, new ItemBuilder(dye)
                    .name(homeLabel)
                    .lore(!canUse ? lang.get(player, "GUI.HOME-NEED-RANK") : (loc != null ? lang.get(player, "GUI.HOME-CLICK-DELETE") : lang.get(player, "GUI.HOME-CLICK-SET"))).build(), e -> {
                if (!canUse) {
                    sound.play(player, "COMMANDS.ERROR");
                    lang.send(player, "HOME.NO-PERMISSION");
                    return;
                }
                if (loc != null) {
                    ConfirmGui.open(player, lang.get(player, "GUI.CONFIRM-TITLE"),
                            new ItemBuilder(Material.BLUE_DYE).name(homeLabel).build(),
                            lang, sound, () -> {
                                profile.removeHome(key);
                                sound.play(player, "HOME.DELETE");
                                lang.send(player, "HOME.DELETED");
                                openHomes(player);
                            }, () -> openHomes(player));
                } else {
                    setHomeAt(player, profile, key);
                    openHomes(player);
                }
            });
        }
        gui.open(player);
    }

    private void setHomeAt(Player player, PlayerProfile profile, String name) {
        if (configManager.config().getStringList("HOMES.RESTRICTED-WORLDS").stream()
                .anyMatch(w -> w.equalsIgnoreCase(player.getWorld().getName()))) {
            sound.play(player, "COMMANDS.ERROR");
            lang.send(player, "HOME.WORLD-RESTRICTED");
            return;
        }
        if (!player.hasPermission("economy.admin") && (cuboidManager.isInType(player.getLocation(), CuboidArea.AreaType.NO_HOME)
                || cuboidManager.isInType(player.getLocation(), CuboidArea.AreaType.SPAWN)
                || cuboidManager.isInType(player.getLocation(), CuboidArea.AreaType.AFK))) {
            sound.play(player, "COMMANDS.ERROR");
            lang.send(player, "HOME.RESTRICTED-AREA");
            return;
        }
        profile.setHome(name, player.getLocation());
        sound.play(player, "HOME.SET");
        lang.send(player, "HOME.SET");
    }

    public void openSettings(Player player) {
        sound.play(player, "MENUS.OPEN");
        PlayerProfile profile = profileManager.getProfile(player);
        EconomyGui gui = new EconomyGui(54, lang.get(player, "GUI.SETTINGS-TITLE"));

        String[] keys = PlayerProfile.DEFAULT_SETTINGS.toArray(new String[0]);
        String[] mats = {
                "CHERRY_SIGN", "CRIMSON_SIGN", "BAMBOO_SIGN", "WARPED_SIGN",
                "CHAINMAIL_HELMET", "LECTERN", "FEATHER", "BLUE_CANDLE",
                "ENDER_PEARL", "ENDER_EYE", "SHIELD",
                "EMERALD", "BELL", "ZOMBIE_HEAD", "PHANTOM_MEMBRANE",
                "PAPER", "GOAT_HORN", "END_CRYSTAL",
                "LIME_CANDLE", "TOTEM_OF_UNDYING", "ENDER_PEARL", "SHULKER_BOX"
        };
        int[] slots = {
                10, 11, 12, 13,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34,
                37, 38, 39, 40
        };

        for (int i = 0; i < keys.length && i < slots.length; i++) {
            String key = keys[i];
            boolean enabled = profile.getSetting(key);
            gui.setItem(slots[i], new ItemBuilder(mats[i], Material.PAPER)
                    .name(lang.get(player, "SETTINGS_NAMES." + key))
                    .lore(lang.get(player, "GUI.CURRENTLY", "state", enabled ? "&a&lON" : "&c&lOFF")).hideFlags().build(), e -> {
                if (key.equals("TEAM_CHAT") && !enabled) {
                    TeamData t = teamManager.getPlayerTeam(player.getUniqueId());
                    if (t == null || !t.hasPermission(player.getUniqueId(), TeamData.TeamPermission.TEAM_CHAT)) {
                        profile.setSetting("TEAM_CHAT", false);
                        sound.play(player, "COMMANDS.ERROR");
                        lang.send(player, t == null ? "TEAM.NO-TEAM" : "TEAM.NOT-LEADER");
                        return;
                    }
                }
                boolean nowOn = profile.toggleSetting(key);
                if (key.equals("TP_AUTO")) {
                    sound.play(player, nowOn ? "TPAUTO.ACTIVATE" : "TPAUTO.DEACTIVATE");
                    lang.send(player, nowOn ? "TPAUTO.ENABLED" : "TPAUTO.DISABLED");
                    if (nowOn) {
                        ColorUtil.sendActionBar(player, lang.get(player, "TPAUTO.ACTIONBAR"));
                    }
                } else {
                    sound.play(player, nowOn ? "MENUS.TOGGLE-ON" : "MENUS.TOGGLE-OFF");
                }
                if (key.equals("WORTH_DISPLAY")) {
                    player.updateInventory();
                } else if (key.equals("SCOREBOARD_VISIBILITY") && scoreboardTabManager != null) {
                    scoreboardTabManager.updateScoreboard(player);
                }
                openSettings(player);
            });
        }

        String curLang = lang.resolveLanguage(player);
        gui.setItem(49, new ItemBuilder(Material.BOOK)
                .name("&#00A4FC" + lang.get(player, "GUI.LANGUAGE-BUTTON"))
                .lore(lang.get(player, "GUI.LANGUAGE-CURRENT", "lang", lang.getDisplayName(curLang)), lang.get(player, "GUI.LANGUAGE-LORE")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openLanguageMenu(player);
        });
        gui.open(player);
    }

    public void openLanguageMenu(Player player) {
        sound.play(player, "MENUS.OPEN");
        EconomyGui gui = new EconomyGui(27, lang.get(player, "GUI.LANGUAGE-TITLE"));
        List<String> available = lang.getAvailableLanguages();
        String current = lang.resolveLanguage(player);
        int[] slots = {9, 10, 11, 12, 14, 15, 16, 17, 13};
        for (int i = 0; i < available.size() && i < slots.length; i++) {
            String code = available.get(i);
            boolean selected = code.equalsIgnoreCase(current);
            gui.setItem(slots[i], new ItemBuilder(selected ? Material.LIME_CONCRETE : Material.PAPER)
                    .name((selected ? "&a&l" : "&#6BF18D") + lang.getDisplayName(code))
                    .lore(selected ? lang.get(player, "GUI.ACTIVE") : lang.get(player, "GUI.CLICK-SELECT")).build(), e -> {
                PlayerProfile profile = profileManager.getProfile(player);
                profile.setLanguage(code);
                sound.play(player, "LANGUAGE.CHANGED");
                lang.send(player, "LANGUAGE.CHANGED", "language", lang.getDisplayName(code));
                if (scoreboardTabManager != null) {
                    scoreboardTabManager.updateScoreboard(player);
                }
                openLanguageMenu(player);
            });
        }
        gui.setItem(18, new ItemBuilder(Material.RED_STAINED_GLASS_PANE).name("&c" + lang.get(player, "GUI.BACK")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openSettings(player);
        });
        gui.open(player);
    }

    public void openStats(Player viewer, PlayerProfile target) {
        sound.play(viewer, "MENUS.OPEN");
        EconomyGui gui = new EconomyGui(36, lang.get(viewer, "GUI.STATS-TITLE", "player", target.getUsername()));
        String[] types = LeaderboardManager.STAT_TYPES.toArray(new String[0]);
        Material[] mats = {
                Material.EMERALD, CompatUtil.matchMaterial("AMETHYST_SHARD", Material.PURPLE_DYE),
                Material.DIAMOND_SWORD, Material.SKELETON_SKULL, Material.CLOCK,
                Material.STONE, Material.COBBLESTONE, Material.ZOMBIE_HEAD,
                Material.DIAMOND_AXE, CompatUtil.matchMaterial("NETHERITE_SWORD", Material.DIAMOND_SWORD),
                Material.GOLD_NUGGET, Material.IRON_NUGGET
        };
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23};
        for (int i = 0; i < types.length; i++) {
            String t = types[i];
            String val = formatStat(t, target.getStatValue(t));
            gui.setItem(slots[i], new ItemBuilder(mats[i])
                    .name(lang.get(viewer, "STATS_NAMES." + t))
                    .lore("&7" + val).hideFlags().build());
        }
        gui.open(viewer);
    }

    public void openLeaderboards(Player player) {
        sound.play(player, "MENUS.OPEN");
        EconomyGui gui = new EconomyGui(36, lang.get(player, "GUI.LEADERBOARDS-TITLE"));
        String[] types = LeaderboardManager.STAT_TYPES.toArray(new String[0]);
        Material[] mats = {
                Material.EMERALD, CompatUtil.matchMaterial("AMETHYST_SHARD", Material.PURPLE_DYE),
                Material.DIAMOND_SWORD, Material.SKELETON_SKULL, Material.CLOCK,
                Material.STONE, Material.COBBLESTONE, Material.ZOMBIE_HEAD,
                Material.DIAMOND_AXE, CompatUtil.matchMaterial("NETHERITE_SWORD", Material.DIAMOND_SWORD),
                Material.GOLD_NUGGET, Material.IRON_NUGGET
        };
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23};
        for (int i = 0; i < types.length; i++) {
            String t = types[i];
            List<LeaderboardManager.LeaderboardEntry> top = leaderboardManager.getTop(t);
            List<String> lore = new ArrayList<>();
            int previewCount = Math.min(5, top.size());
            for (int p = 0; p < previewCount; p++) {
                LeaderboardManager.LeaderboardEntry entry = top.get(p);
                lore.add("&#6BF18D#" + entry.position() + " &f" + entry.username() + " &7- &a" + formatStat(t, entry.value()));
            }
            if (previewCount == 0) {
                lore.add(lang.get(player, "GUI.LB-EMPTY"));
            }
            lore.add("");
            lore.add(lang.get(player, "GUI.LB-VIEW"));
            gui.setItem(slots[i], new ItemBuilder(mats[i])
                    .name(lang.get(player, "STATS_NAMES." + t))
                    .lore(lore).hideFlags().build(), e -> {
                sound.play(player, "MENUS.BUTTON-CLICK");
                openLeaderboardType(player, t, 1);
            });
        }
        gui.open(player);
    }

    public void openLeaderboardType(Player player, String statType, int page) {
        List<LeaderboardManager.LeaderboardEntry> list = leaderboardManager.getTop(statType);
        int maxPage = Math.max(1, (int) Math.ceil(list.size() / 45.0));
        int safePage = Math.max(1, Math.min(page, maxPage));
        EconomyGui gui = new EconomyGui(54, "&8" + ColorUtil.stripColors(lang.get(player, "STATS_NAMES." + statType)) + " - " + safePage + "/" + maxPage);

        if (list.isEmpty()) {
            gui.setItem(22, new ItemBuilder(Material.PAPER).name(lang.get(player, "GUI.LB-EMPTY")).build());
        } else {
            int start = (safePage - 1) * 45;
            for (int i = 0; i < 45 && start + i < list.size(); i++) {
                LeaderboardManager.LeaderboardEntry entry = list.get(start + i);
                gui.setItem(i, new ItemBuilder(Material.PLAYER_HEAD).skull(entry.uuid(), entry.username())
                        .name("&#6BF18D" + entry.username())
                        .lore("&f" + formatStat(statType, entry.value()) + " &#6BF18D(#" + entry.position() + ")")
                        .build());
            }
        }
        if (safePage > 1) {
            gui.setItem(48, new ItemBuilder(Material.ARROW).name("&a" + lang.get(player, "GUI.BACK")).build(), e -> {
                sound.play(player, "MENUS.PAGE-TURN");
                openLeaderboardType(player, statType, safePage - 1);
            });
        }
        gui.setItem(49, new ItemBuilder(Material.RED_STAINED_GLASS_PANE).name("&c" + lang.get(player, "GUI.BACK")).build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openLeaderboards(player);
        });
        if (safePage < maxPage) {
            gui.setItem(50, new ItemBuilder(Material.ARROW).name("&a" + lang.get(player, "GUI.NEXT")).build(), e -> {
                sound.play(player, "MENUS.PAGE-TURN");
                openLeaderboardType(player, statType, safePage + 1);
            });
        }
        gui.open(player);
    }

    public void openBounties(Player player, int page) {
        if (page == 1) sound.play(player, "MENUS.OPEN");
        List<BountyData> list = bountyManager.getAllSorted();
        int maxPage = Math.max(1, (int) Math.ceil(list.size() / 45.0));
        int safePage = Math.max(1, Math.min(page, maxPage));
        EconomyGui gui = new EconomyGui(54, lang.get(player, "GUI.BOUNTIES-TITLE") + " &8- " + safePage + "/" + maxPage);

        if (list.isEmpty()) {
            gui.setItem(22, new ItemBuilder(Material.PAPER).name(lang.get(player, "GUI.BOUNTIES-EMPTY")).build());
        } else {
            int start = (safePage - 1) * 45;
            for (int i = 0; i < 45 && start + i < list.size(); i++) {
                BountyData b = list.get(start + i);
                gui.setItem(i, new ItemBuilder(Material.PLAYER_HEAD).skull(b.getTargetUuid(), b.getTargetName())
                        .name("&#6BF18D" + b.getTargetName())
                        .lore(lang.get(player, "GUI.BOUNTY-VALUE", "price", NumberFormatUtil.formatCommas(b.getAmount())), "", "&7Click to view stats").build(), e -> {
                    sound.play(player, "MENUS.BUTTON-CLICK");
                    PlayerProfile targetProf = profileManager.loadOfflineByName(b.getTargetName());
                    if (targetProf != null) {
                        openStats(player, targetProf);
                    }
                });
            }
        }
        if (safePage > 1) {
            gui.setItem(48, new ItemBuilder(Material.ARROW).name("&a" + lang.get(player, "GUI.BACK")).build(), e -> {
                sound.play(player, "MENUS.PAGE-TURN");
                openBounties(player, safePage - 1);
            });
        }
        gui.setItem(49, new ItemBuilder(Material.SKELETON_SKULL)
                .name(lang.get(player, "GUI.BOUNTIES-TITLE"))
                .lore(lang.get(player, "GUI.TEAM-REFRESH"), "", "&7/bounty add <player> <amount>").build(), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            openBounties(player, safePage);
        });
        if (safePage < maxPage) {
            gui.setItem(50, new ItemBuilder(Material.ARROW).name("&a" + lang.get(player, "GUI.NEXT")).build(), e -> {
                sound.play(player, "MENUS.PAGE-TURN");
                openBounties(player, safePage + 1);
            });
        }
        gui.open(player);
    }

    public void openBountyConfirm(Player player, PlayerProfile target, double amount) {
        sound.play(player, "MENUS.OPEN");
        String amtStr = NumberFormatUtil.formatCommas(amount);
        EconomyGui gui = new EconomyGui(27, lang.get(player, "GUI.BOUNTY-CONFIRM-TITLE"));
        gui.setItem(11, ItemBuilder.cancelPane("&#FC0000" + lang.get(player, "GUI.CANCEL"), lang.get(player, "GUI.CLICK-CANCEL")), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            player.closeInventory();
        });
        gui.setItem(13, new ItemBuilder(Material.PLAYER_HEAD).skull(target.getUuid(), target.getUsername())
                .name("&#00FC00" + target.getUsername())
                .lore("&f" + ColorUtil.toSmallCaps("bounty:") + " &#00FC00$" + amtStr).build());
        gui.setItem(15, ItemBuilder.confirmPane("&#00FC00" + lang.get(player, "GUI.CONFIRM"), lang.get(player, "GUI.CLICK-CONFIRM")), e -> {
            player.closeInventory();
            if (bountyManager.addBounty(player, target, amount)) {
                sound.play(player, "BOUNTY.SET");
            } else {
                sound.play(player, "COMMANDS.ERROR");
            }
        });
        gui.open(player);
    }

    private String formatStat(String type, double val) {
        return switch (type.toUpperCase()) {
            case "MONEY", "MONEY_SPENT", "MONEY_MADE" -> "$" + NumberFormatUtil.formatShort(val);
            case "PLAYTIME" -> NumberFormatUtil.formatDuration((long) val);
            default -> NumberFormatUtil.formatCommas(val);
        };
    }
}
