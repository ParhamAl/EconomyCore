package com.economycore.hook;

import com.economycore.compat.CompatUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.config.LanguageManager;
import com.economycore.manager.AuctionManager;
import com.economycore.manager.BillfordManager;
import com.economycore.manager.BountyManager;
import com.economycore.manager.LeaderboardManager;
import com.economycore.manager.OrderManager;
import com.economycore.manager.ProfileManager;
import com.economycore.manager.ShardAfkManager;
import com.economycore.manager.TeleportManager;
import com.economycore.model.PlayerProfile;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public final class PlaceholderApiHook extends PlaceholderExpansion {

    private final ProfileManager profileManager;
    private final LeaderboardManager leaderboardManager;
    private final ShardAfkManager shardAfkManager;
    private final TeleportManager teleportManager;
    private final BillfordManager billfordManager;
    private final BountyManager bountyManager;
    private final AuctionManager auctionManager;
    private final OrderManager orderManager;
    private final LanguageManager languageManager;
    private com.economycore.manager.CombatManager combatManager;
    private com.economycore.manager.TeamManager teamManager;

    public void setExtras(com.economycore.manager.CombatManager combatManager,
                          com.economycore.manager.TeamManager teamManager) {
        this.combatManager = combatManager;
        this.teamManager = teamManager;
    }

    public PlaceholderApiHook(ProfileManager profileManager, LeaderboardManager leaderboardManager,
                              ShardAfkManager shardAfkManager, TeleportManager teleportManager,
                              BillfordManager billfordManager, BountyManager bountyManager,
                              AuctionManager auctionManager, OrderManager orderManager,
                              LanguageManager languageManager) {
        this.profileManager = profileManager;
        this.leaderboardManager = leaderboardManager;
        this.shardAfkManager = shardAfkManager;
        this.teleportManager = teleportManager;
        this.billfordManager = billfordManager;
        this.bountyManager = bountyManager;
        this.auctionManager = auctionManager;
        this.orderManager = orderManager;
        this.languageManager = languageManager;
    }

    @Override public @NotNull String getIdentifier() { return "economy"; }
    @Override public @NotNull String getAuthor() { return "EconomyCore"; }
    @Override public @NotNull String getVersion() { return "1.0.0"; }
    @Override public boolean persist() { return true; }

    @Override
    public @Nullable String onRequest(OfflinePlayer offline, @NotNull String params) {
        String key = params.toLowerCase(Locale.ROOT);

        // Global timers/counts
        switch (key) {
            case "keyall_countdown" -> { return shardAfkManager.getKeyallCountdownFormatted(); }
            case "rtp_countdown" -> { return String.valueOf(teleportManager.getRtpZoneCountdown()); }
            case "billford_countdown" -> { return billfordManager.getCountdownFormatted(); }
            case "ah_count" -> { return String.valueOf(auctionManager.getActiveCount()); }
            case "orders_count" -> { return String.valueOf(orderManager.getActiveCount()); }
        }

        // Leaderboard entries: lb_<type>_<pos>_name / lb_<type>_<pos>_value
        if (key.startsWith("lb_")) {
            String[] parts = params.split("_");
            if (parts.length >= 4) {
                String suffix = parts[parts.length - 1].toLowerCase(Locale.ROOT);
                int pos;
                try {
                    pos = Integer.parseInt(parts[parts.length - 2]);
                } catch (NumberFormatException e) {
                    return "";
                }
                StringBuilder typeSb = new StringBuilder();
                for (int i = 1; i < parts.length - 2; i++) {
                    if (i > 1) typeSb.append("_");
                    typeSb.append(parts[i]);
                }
                String type = typeSb.toString().toUpperCase(Locale.ROOT);
                LeaderboardManager.LeaderboardEntry entry = leaderboardManager.getEntry(type, pos);
                if (entry == null) return "-";
                return suffix.equals("name") ? entry.username() : NumberFormatUtil.formatShort(entry.value());
            }
        }

        if (offline == null) return "";
        PlayerProfile profile = profileManager.loadOffline(offline.getUniqueId());
        if (profile == null) return "";

        if (key.startsWith("rank_")) {
            String type = params.substring(5).toUpperCase(Locale.ROOT);
            int rank = leaderboardManager.getRank(type, offline.getUniqueId());
            return rank > 0 ? String.valueOf(rank) : "-";
        }

        return switch (key) {
            case "username" -> profile.getUsername();
            case "shards" -> String.valueOf(profile.getShards());
            case "nicestshards" -> NumberFormatUtil.formatShort(profile.getShards());
            case "money" -> String.format("%.2f", profile.getMoney());
            case "nicestmoney" -> NumberFormatUtil.formatShort(profile.getMoney());
            case "kills" -> String.valueOf(profile.getKills());
            case "deaths" -> String.valueOf(profile.getDeaths());
            case "playtime" -> NumberFormatUtil.formatDuration(profile.getPlaytimeSeconds());
            case "killstreak" -> String.valueOf(profile.getKillStreak());
            case "highestkillstreak" -> String.valueOf(profile.getHighestKillStreak());
            case "blocksplaced" -> String.valueOf(profile.getBlocksPlaced());
            case "blocksbroken" -> String.valueOf(profile.getBlocksBroken());
            case "mobskilled" -> String.valueOf(profile.getMobsKilled());
            case "moneyspent" -> NumberFormatUtil.formatShort(profile.getMoneySpent());
            case "moneymade" -> NumberFormatUtil.formatShort(profile.getMoneyMade());
            case "team" -> profile.getTeamName() != null ? profile.getTeamName() : "";
            case "team_members" -> {
                if (teamManager == null) yield "0";
                var t = teamManager.getPlayerTeam(offline.getUniqueId());
                yield t != null ? String.valueOf(t.size()) : "0";
            }
            case "in_combat" -> combatManager != null && combatManager.isInCombat(offline.getUniqueId()) ? "true" : "false";
            case "chat_color" -> "&f";
            case "bounty" -> NumberFormatUtil.formatShort(bountyManager.getBountyAmount(offline.getUniqueId()));
            case "bounty_raw" -> String.format("%.2f", bountyManager.getBountyAmount(offline.getUniqueId()));
            case "booster_countdown" -> NumberFormatUtil.formatDuration(profile.getBoosterRemainingSeconds());
            case "ping" -> offline instanceof Player p ? String.valueOf(CompatUtil.getPing(p)) : "0";
            case "language" -> offline instanceof Player p ? languageManager.resolveLanguage(p) : profile.getLanguage();
            default -> null;
        };
    }
}
