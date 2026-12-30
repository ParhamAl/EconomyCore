package com.economycore.manager;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.model.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Animated EconomySMP Core Scoreboard & Tablist manager.
 * Universal across CraftBukkit, Bukkit, Spigot, Paper, Purpur, Pufferfish, Folia, and Canvas:
 * - On Paper/Purpur/Spigot: uses Adventure Component scoreboard (unlimited hex gradient length)
 *   with safe 128-char title & 64/64 prefix-suffix legacy fallback.
 * - On Folia (or if Bukkit scoreboard rejects mutation): seamlessly delegates to PacketEvents
 *   packet scoreboard & tablist backend when PacketEvents is installed.
 */
public final class ScoreboardTabManager {

    private final ConfigManager configManager;
    private final ProfileManager profileManager;
    private final ShardAfkManager shardAfkManager;
    private final TaskScheduler scheduler;
    private LanguageManager languageManager;
    private com.economycore.hook.LuckPermsHook luckPermsHook;
    private final Map<UUID, Scoreboard> boards = new ConcurrentHashMap<>();
    private final Map<UUID, List<String>> lastLines = new ConcurrentHashMap<>();
    private volatile int titleFrame = 0;
    private volatile int tabTickCounter = 0;

    private volatile Object packetBackend;
    private volatile boolean packetBackendChecked;
    private volatile Method peUpdateScoreboard;
    private volatile Method peRemoveScoreboard;
    private volatile Method peRemoveUuid;
    private volatile Method peUpdateTab;
    private final AtomicBoolean loggedScoreboardError = new AtomicBoolean(false);

    public ScoreboardTabManager(ConfigManager configManager, ProfileManager profileManager,
                                ShardAfkManager shardAfkManager, TaskScheduler scheduler) {
        this.configManager = configManager;
        this.profileManager = profileManager;
        this.shardAfkManager = shardAfkManager;
        this.scheduler = scheduler;
    }

    public void setLanguageManager(LanguageManager languageManager) {
        this.languageManager = languageManager;
    }

    public void setLuckPermsHook(com.economycore.hook.LuckPermsHook luckPermsHook) {
        this.luckPermsHook = luckPermsHook;
    }

    private Object getPacketBackend() {
        if (packetBackendChecked) return packetBackend;
        packetBackendChecked = true;
        try {
            if (Bukkit.getPluginManager().getPlugin("packetevents") != null) {
                Class<?> cls = Class.forName("com.economycore.hook.PacketEventsScoreboardBackend");
                Object instance = cls.getDeclaredConstructor().newInstance();
                peUpdateScoreboard = cls.getMethod("updateScoreboard", Player.class, String.class, List.class);
                peRemoveScoreboard = cls.getMethod("removeScoreboard", Player.class);
                peRemoveUuid = cls.getMethod("remove", UUID.class);
                peUpdateTab = cls.getMethod("updateTabHeaderFooter", Player.class, String.class, String.class);
                packetBackend = instance;
            }
        } catch (Throwable t) {
            Bukkit.getLogger().warning("[EconomyCore] Could not initialize PacketEvents scoreboard backend: " + t.getMessage());
        }
        return packetBackend;
    }

    public void startTasks() {
        long titleTicks = Math.max(2L, configManager.scoreboard().getLong("SCOREBOARD.TITLE-UPDATE-TICKS", 20L));
        scheduler.runGlobalTimer(() -> {
            List<String> titles = configManager.scoreboard().getStringList("SCOREBOARD.TITLE");
            if (!titles.isEmpty()) {
                titleFrame = (titleFrame + 1) % titles.size();
            }
            boolean refreshTab = (tabTickCounter++ % 5 == 0);
            for (Player p : Bukkit.getOnlinePlayers()) {
                scheduler.runEntity(p, () -> {
                    updateScoreboard(p);
                    if (refreshTab) {
                        updateTablist(p);
                    }
                });
            }
        }, Math.max(10L, titleTicks), Math.max(10L, titleTicks));
    }

    public void remove(UUID uuid) {
        boards.remove(uuid);
        lastLines.remove(uuid);
        Object backend = packetBackend;
        if (backend != null && peRemoveUuid != null) {
            try {
                peRemoveUuid.invoke(backend, uuid);
            } catch (Throwable ignored) {
            }
        }
    }

    public void updateScoreboard(Player player) {
        if (player == null || !player.isOnline()) return;
        if (!configManager.scoreboard().getBoolean("SCOREBOARD.ENABLED", true)) return;
        PlayerProfile profile = profileManager.getProfile(player);
        if (!profile.getSetting("SCOREBOARD_VISIBILITY")) {
            if (boards.containsKey(player.getUniqueId())) {
                try {
                    player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
                } catch (Throwable ignored) {
                }
                boards.remove(player.getUniqueId());
            }
            lastLines.remove(player.getUniqueId());
            Object backend = packetBackend;
            if (backend != null && peRemoveScoreboard != null) {
                try {
                    peRemoveScoreboard.invoke(backend, player);
                } catch (Throwable ignored) {
                }
            }
            return;
        }

        String title = getCurrentTitle();
        List<String> rawLines = buildLines(player, profile);
        int maxLines = Math.min(rawLines.size(), 15);
        List<String> colorizedLines = new ArrayList<>(maxLines);
        for (int i = 0; i < maxLines; i++) {
            colorizedLines.add(ColorUtil.colorize(rawLines.get(i)));
        }

        // On Folia, prefer native PacketEvents packet scoreboard directly
        if (TaskScheduler.isFolia()) {
            Object backend = getPacketBackend();
            if (backend != null && peUpdateScoreboard != null) {
                try {
                    peUpdateScoreboard.invoke(backend, player, title, colorizedLines);
                    return;
                } catch (Throwable t) {
                    if (loggedScoreboardError.compareAndSet(false, true)) {
                        Bukkit.getLogger().warning("[EconomyCore] Folia packet scoreboard error: " + t.getMessage());
                    }
                }
            }
            return;
        }

        try {
            Scoreboard sb = boards.computeIfAbsent(player.getUniqueId(), u -> {
                Scoreboard created = Bukkit.getScoreboardManager().getNewScoreboard();
                Objective obj = CompatUtil.createSidebarObjective(created, "economycore", title);
                obj.setDisplaySlot(DisplaySlot.SIDEBAR);
                return created;
            });
            Objective obj = sb.getObjective("economycore");
            if (obj == null) {
                obj = CompatUtil.createSidebarObjective(sb, "economycore", title);
                obj.setDisplaySlot(DisplaySlot.SIDEBAR);
            } else {
                CompatUtil.setObjectiveTitle(obj, title);
            }
            // Hide red sidebar numbers on Paper/Purpur/Folia 1.20.3+ (reflection-safe for Spigot & 26.x)
            CompatUtil.hideScoreboardNumbers(obj);

            List<String> prev = lastLines.get(player.getUniqueId());
            if (prev == null || !prev.equals(colorizedLines)) {
                int oldSize = prev != null ? prev.size() : 0;
                for (int i = maxLines; i < oldSize; i++) {
                    sb.resetScores("§" + Integer.toHexString(i) + "§r");
                }
                int score = maxLines;
                for (int i = 0; i < maxLines; i++) {
                    String line = colorizedLines.get(i);
                    String entry = "§" + Integer.toHexString(i) + "§r";
                    String teamName = "ec_l_" + i;
                    Team team = sb.getTeam(teamName);
                    if (team == null) {
                        team = sb.registerNewTeam(teamName);
                        team.addEntry(entry);
                    }
                    CompatUtil.setTeamLine(team, line);
                    obj.getScore(entry).setScore(score--);
                }
                lastLines.put(player.getUniqueId(), colorizedLines);
            }
            if (player.getScoreboard() != sb) {
                player.setScoreboard(sb);
            }
        } catch (Throwable t) {
            // Fallback to PacketEvents packet scoreboard if Bukkit scoreboard throws (e.g. Folia fork)
            Object backend = getPacketBackend();
            if (backend != null && peUpdateScoreboard != null) {
                try {
                    peUpdateScoreboard.invoke(backend, player, title, colorizedLines);
                    return;
                } catch (Throwable ignored) {
                }
            }
            if (loggedScoreboardError.compareAndSet(false, true)) {
                Bukkit.getLogger().warning("[EconomyCore] Failed to update scoreboard for " + player.getName()
                        + ": " + t.getClass().getSimpleName() + ": " + t.getMessage());
            }
        }
    }

    public void updateTablist(Player player) {
        if (player == null || !player.isOnline()) return;
        if (!configManager.config().getBoolean("TABLIST.ENABLED", true)) return;
        String header = configManager.config().getString("TABLIST.HEADER", "");
        String footer = configManager.config().getString("TABLIST.FOOTER", "");
        String online = String.valueOf(Bukkit.getOnlinePlayers().size());
        String parsedHeader = ColorUtil.colorize(header.replace("%online%", online).replace("{online}", online));
        String parsedFooter = ColorUtil.colorize(footer.replace("%online%", online).replace("{online}", online));

        if (TaskScheduler.isFolia()) {
            Object backend = getPacketBackend();
            if (backend != null && peUpdateTab != null) {
                try {
                    peUpdateTab.invoke(backend, player, parsedHeader, parsedFooter);
                    return;
                } catch (Throwable ignored) {
                }
            }
        }
        CompatUtil.sendTabHeaderFooter(player, parsedHeader, parsedFooter);

        // LuckPerms weight-based tablist sorting + optional team tag (non-Folia Bukkit scoreboards)
        if (TaskScheduler.isFolia() || !configManager.config().getBoolean("TABLIST.LUCKPERMS-PRIORITY", true)) return;
        boolean showTeam = configManager.config().getBoolean("TABLIST.SHOW-TEAM-NAME", false);
        try {
            Scoreboard sb = player.getScoreboard();
            if (sb == null) return;
            for (Player other : Bukkit.getOnlinePlayers()) {
                int weight = luckPermsHook != null ? luckPermsHook.getWeight(other) : 0;
                int inv = Math.max(0, Math.min(9999, 9999 - weight));
                String shortId = other.getUniqueId().toString().substring(0, 6);
                String teamId = String.format("ec_t_%04d_%s", inv, shortId);
                if (teamId.length() > 16) teamId = teamId.substring(0, 16);
                Team team = sb.getTeam(teamId);
                if (team == null) {
                    team = sb.registerNewTeam(teamId);
                }
                String prefix = ColorUtil.colorize(luckPermsHook != null ? luckPermsHook.getPrefix(other) : "");
                if (!prefix.equals(team.getPrefix())) {
                    team.setPrefix(prefix);
                }
                String suffix = "";
                if (showTeam) {
                    PlayerProfile op = profileManager.getProfile(other);
                    String tName = op != null && op.getTeamName() != null ? op.getTeamName() : "";
                    suffix = tName.isEmpty() ? "" : ColorUtil.colorize(" &8[&#00A4FC" + tName + "&8]");
                }
                if (!suffix.equals(team.getSuffix())) {
                    team.setSuffix(suffix);
                }
                if (!team.hasEntry(other.getName())) {
                    team.addEntry(other.getName());
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private String getCurrentTitle() {
        List<String> titles = configManager.scoreboard().getStringList("SCOREBOARD.TITLE");
        if (titles.isEmpty()) {
            return ColorUtil.colorize("&#0069d6&lE&#0374da&lc&#067fdf&lo&#0a8be3&ln&#0d96e7&lo&#10a1ec&lm&#13acf0&ly&#17b8f4&lS&#1ac3f9&lM&#1dcefd&lP");
        }
        return ColorUtil.colorize(titles.get(titleFrame % titles.size()));
    }

    private List<String> buildLines(Player player, PlayerProfile profile) {
        List<String> template = configManager.scoreboard().getStringList("SCOREBOARD.LINES");
        List<String> out = new ArrayList<>();
        String teamLineTpl = configManager.scoreboard().getString("SCOREBOARD.TEAM", "&#00A4FC\uD83E\uDE93 &fTeam &#00A4FC%economy_team%     ");
        String boosterLineTpl = configManager.scoreboard().getString("SCOREBOARD.SHARD-BOOSTER", "&#A303F9⚡ &fBooster &#A303F9%economy_booster_countdown%     ");

        String money = NumberFormatUtil.formatShort(profile.getMoney());
        String shards = NumberFormatUtil.formatCommas(profile.getShards());
        String kills = String.valueOf(profile.getKills());
        String deaths = String.valueOf(profile.getDeaths());
        String playtime = NumberFormatUtil.formatDuration(profile.getPlaytimeSeconds());
        String keyall = shardAfkManager.getKeyallCountdownFormatted();
        String ping = String.valueOf(CompatUtil.getPing(player));
        String teamName = profile.getTeamName() != null ? profile.getTeamName() : "";
        String booster = NumberFormatUtil.formatDuration(profile.getBoosterRemainingSeconds());

        String lblMoney = languageManager != null ? languageManager.getRaw(languageManager.resolveLanguage(player), "SCOREBOARD.MONEY") : "Money";
        String lblShards = languageManager != null ? languageManager.getRaw(languageManager.resolveLanguage(player), "SCOREBOARD.SHARDS") : "Shards";
        String lblKills = languageManager != null ? languageManager.getRaw(languageManager.resolveLanguage(player), "SCOREBOARD.KILLS") : "Kills";
        String lblDeaths = languageManager != null ? languageManager.getRaw(languageManager.resolveLanguage(player), "SCOREBOARD.DEATHS") : "Deaths";
        String lblKeyall = languageManager != null ? languageManager.getRaw(languageManager.resolveLanguage(player), "SCOREBOARD.KEYALL") : "Keyall";
        String lblPlaytime = languageManager != null ? languageManager.getRaw(languageManager.resolveLanguage(player), "SCOREBOARD.PLAYTIME") : "Playtime";
        String lblTeam = languageManager != null ? languageManager.getRaw(languageManager.resolveLanguage(player), "SCOREBOARD.TEAM") : "Team";
        String lblBooster = languageManager != null ? languageManager.getRaw(languageManager.resolveLanguage(player), "SCOREBOARD.BOOSTER") : "Booster";

        for (String line : template) {
            if (line.equals("{team}")) {
                if (teamName.isEmpty()) continue;
                line = teamLineTpl;
            }
            if (line.equals("{shard_booster}")) {
                if (!profile.hasActiveBooster()) continue;
                line = boosterLineTpl;
            }
            // 1. Replace ALL placeholders FIRST so label replacement never corrupts %economy_nicestMoney%
            String rendered = line
                    .replace("%economy_nicestMoney%", money)
                    .replace("%economy_money%", String.format("%.2f", profile.getMoney()))
                    .replace("%economy_shards%", shards)
                    .replace("%economy_kills%", kills)
                    .replace("%economy_deaths%", deaths)
                    .replace("%economy_keyall_countdown%", keyall)
                    .replace("%economy_playtime%", playtime)
                    .replace("%economy_team%", teamName)
                    .replace("%economy_booster_countdown%", booster)
                    .replace("%economy_ping%", ping);
            // 2. Replace standalone display labels cleanly
            rendered = rendered
                    .replace(" Money ", " " + lblMoney + " ")
                    .replace(" Shards ", " " + lblShards + " ")
                    .replace(" Kills ", " " + lblKills + " ")
                    .replace(" Deaths ", " " + lblDeaths + " ")
                    .replace(" Keyall ", " " + lblKeyall + " ")
                    .replace(" Playtime ", " " + lblPlaytime + " ")
                    .replace(" Team ", " " + lblTeam + " ")
                    .replace(" Booster ", " " + lblBooster + " ");
            out.add(rendered);
        }
        return out;
    }
}
