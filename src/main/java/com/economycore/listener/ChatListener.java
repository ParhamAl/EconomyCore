package com.economycore.listener;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.gui.AuctionOrdersGuis;
import com.economycore.gui.SocialTeamGuis;
import com.economycore.hook.LuckPermsHook;
import com.economycore.manager.ProfileManager;
import com.economycore.manager.TeamManager;
import com.economycore.model.PlayerProfile;
import com.economycore.model.TeamData;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.List;

/**
 * Handles EconomySMP Core Hover Stats Chat, Team Chat, and GUI chat input prompts.
 */
@SuppressWarnings("deprecation")
public final class ChatListener implements Listener {

    private final ConfigManager configManager;
    private final ProfileManager profileManager;
    private final TeamManager teamManager;
    private final SocialTeamGuis socialTeamGuis;
    private AuctionOrdersGuis auctionOrdersGuis;
    private final LuckPermsHook luckPermsHook;
    private final TaskScheduler scheduler;

    public ChatListener(ConfigManager configManager, ProfileManager profileManager,
                        TeamManager teamManager, SocialTeamGuis socialTeamGuis,
                        LuckPermsHook luckPermsHook, TaskScheduler scheduler) {
        this.configManager = configManager;
        this.profileManager = profileManager;
        this.teamManager = teamManager;
        this.socialTeamGuis = socialTeamGuis;
        this.luckPermsHook = luckPermsHook;
        this.scheduler = scheduler;
    }

    public void setAuctionOrdersGuis(AuctionOrdersGuis auctionOrdersGuis) {
        this.auctionOrdersGuis = auctionOrdersGuis;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        String message = event.getMessage();

        // Check GUI chat prompts (working Team Search, Home Rename & AH Search!)
        String prompt = socialTeamGuis.consumeChatPrompt(player.getUniqueId());
        if (prompt != null) {
            event.setCancelled(true);
            if (prompt.equals("TEAM_SEARCH")) {
                scheduler.runEntity(player, () -> socialTeamGuis.openTeam(player, message.equalsIgnoreCase("clear") ? "" : message, true));
            } else if (prompt.startsWith("HOME_RENAME:")) {
                String slotKey = prompt.substring("HOME_RENAME:".length());
                String clean = message.trim().replaceAll("[^a-zA-Z0-9_\\- ]", "");
                if (clean.length() > 24) clean = clean.substring(0, 24);
                final String finalName = clean;
                scheduler.runEntity(player, () -> {
                    PlayerProfile prof = profileManager.getProfile(player);
                    if (prof != null) {
                        prof.setHomeDisplayName(slotKey, finalName);
                        player.sendMessage(ColorUtil.colorize("&7Home renamed to &b" + (finalName.isEmpty() ? slotKey : finalName) + "&7."));
                    }
                    socialTeamGuis.openHomes(player);
                });
            }
            return;
        }
        if (auctionOrdersGuis != null && auctionOrdersGuis.consumeAhSearchPrompt(player.getUniqueId())) {
            event.setCancelled(true);
            scheduler.runEntity(player, () -> auctionOrdersGuis.openAuction(player, "ALL", "NEWEST",
                    message.equalsIgnoreCase("clear") ? "" : message, 1, null));
            return;
        }

        PlayerProfile profile = profileManager.getProfile(player);

        // Team Chat routing
        if (profile.getSetting("TEAM_CHAT")) {
            TeamData team = teamManager.getPlayerTeam(player.getUniqueId());
            if (team == null) {
                profile.setSetting("TEAM_CHAT", false);
            } else if (team.hasPermission(player.getUniqueId(), TeamData.TeamPermission.TEAM_CHAT)) {
                event.setCancelled(true);
                teamManager.broadcastChat(team, player, message);
                return;
            }
        }

        // Hover Stats Chat formatting
        if (!configManager.config().getBoolean("CHAT-FORMAT.ENABLED", true)) return;
        event.setCancelled(true);

        String prefix = luckPermsHook != null ? luckPermsHook.getPrefix(player) : "";
        String chatFormat = configManager.config().getString("CHAT-FORMAT.CHAT", "&f%prefix%%player%&7: &f%message%")
                .replace("%prefix%", prefix)
                .replace("%player%", player.getName())
                .replace("%message%", message);

        String clickCmd = configManager.config().getString("CHAT-FORMAT.CLICK-COMMAND", "/stats %player%")
                .replace("%player%", player.getName());

        List<String> hoverLines = configManager.config().getStringList("CHAT-FORMAT.HOVER-LORE");
        StringBuilder hover = new StringBuilder();
        for (int i = 0; i < hoverLines.size(); i++) {
            String line = hoverLines.get(i)
                    .replace("%prefix%", prefix)
                    .replace("%player%", player.getName())
                    .replace("%money%", NumberFormatUtil.formatShort(profile.getMoney()))
                    .replace("%shards%", NumberFormatUtil.formatCommas(profile.getShards()))
                    .replace("%kills%", String.valueOf(profile.getKills()))
                    .replace("%deaths%", String.valueOf(profile.getDeaths()))
                    .replace("%playtime%", NumberFormatUtil.formatDuration(profile.getPlaytimeSeconds()))
                    .replace("%team%", profile.getTeamName() != null ? profile.getTeamName() : "None");
            hover.append(line);
            if (i + 1 < hoverLines.size()) hover.append("\n");
        }
        String hoverStr = hover.toString();

        for (Player recipient : event.getRecipients()) {
            ColorUtil.sendClickableHoverMessage(recipient, chatFormat, hoverStr, clickCmd);
        }
        Bukkit.getConsoleSender().sendMessage(ColorUtil.colorize(chatFormat));
    }
}
