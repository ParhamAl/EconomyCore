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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Animated EconomySMP Core Scoreboard & Tablist manager.
 * Folia-safe: updates each player on their EntityScheduler and safely handles
 * Folia scoreboard limitations with try/catch guards.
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

    public void startTasks() {
        long titleTicks = Math.max(2L, configManager.scoreboard().getLong("SCOREBOARD.TITLE-UPDATE-TICKS", 20L));
        scheduler.runGlobalTimer(() -> {
            List<String> titles = configManager.scoreboard().getStringList("SCOREBOARD.TITLE");
            if (!titles.isEmpty()) {
                titleFrame = (titleFrame + 1) % titles.size();
            }
            boolean refreshTab = (++tabTickCounter % 5 == 0);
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
    }

    public void updateScoreboard(Player player) {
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
            return;
        }
        try {
            Scoreboard sb = boards.computeIfAbsent(player.getUniqueId(), u -> {
                Scoreboard created = Bukkit.getScoreboardManager().getNewScoreboard();
                Objective obj = created.registerNewObjective("economycore", "dummy", getCurrentTitle());
                obj.setDisplaySlot(DisplaySlot.SIDEBAR);
                return created;
            });
            Objective obj = sb.getObjective("economycore");
            if (obj == null) {
                obj = sb.registerNewObjective("economycore", "dummy", getCurrentTitle());
                obj.setDisplaySlot(DisplaySlot.SIDEBAR);
            } else {
                obj.setDisplayName(getCurrentTitle());
            }
            // Hide red sidebar numbers on Paper/Purpur/Folia 1.20.3+ (reflection-safe for Spigot & 26.x)
            CompatUtil.hideScoreboardNumbers(obj);

            List<String> lines = buildLines(player, profile);
            int maxLines = Math.min(lines.size(), 15);
            List<String> prev = lastLines.get(player.getUniqueId());
            if (prev == null || !prev.equals(lines.subList(0, maxLines))) {
                int oldSize = prev != null ? prev.size() : 0;
                for (int i = maxLines; i < oldSize; i++) {
                    sb.resetScores("§" + Integer.toHexString(i) + "§r");
                }
                int score = maxLines;
                for (int i = 0; i < maxLines; i++) {
                    String line = ColorUtil.colorize(lines.get(i));
                    String entry = "§" + Integer.toHexString(i) + "§r";
                    String teamName = "ec_l_" + i;
                    Team team = sb.getTeam(teamName);
                    if (team == null) {
                        team = sb.registerNewTeam(teamName);
                        team.addEntry(entry);
                    }
                    if (!line.equals(team.getPrefix())) {
                        team.setPrefix(line);
                    }
                    obj.getScore(entry).setScore(score--);
                }
                lastLines.put(player.getUniqueId(), new ArrayList<>(lines.subList(0, maxLines)));
            }
            if (player.getScoreboard() != sb) {
                player.setScoreboard(sb);
            }
        } catch (Throwable ignored) {
            // Folia servers may reject Bukkit scoreboard mutations gracefully
        }
    }

    public void updateTablist(Player player) {
        if (!configManager.config().getBoolean("TABLIST.ENABLED", true)) return;
        String header = configManager.config().getString("TABLIST.HEADER", "");
        String footer = configManager.config().getString("TABLIST.FOOTER", "");
        String online = String.valueOf(Bukkit.getOnlinePlayers().size());
        String parsedHeader = ColorUtil.colorize(header.replace("%online%", online).replace("{online}", online));
        String parsedFooter = ColorUtil.colorize(footer.replace("%online%", online).replace("{online}", online));
        try {
            player.setPlayerListHeaderFooter(parsedHeader, parsedFooter);
        } catch (Throwable ignored) {
        }
        // LuckPerms weight-based tablist sorting + optional team tag
        if (!configManager.config().getBoolean("TABLIST.LUCKPERMS-PRIORITY", true)) return;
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
