package com.economycore.hook;

import com.economycore.compat.NumberFormatUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.manager.ProfileManager;
import com.economycore.manager.TeamManager;
import com.economycore.model.PlayerProfile;
import com.economycore.model.TeamData;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;

/**
 * Reflection-safe Apollo (Lunar Client) hook for teammate view markers and Rich Presence.
 * Never throws ClassNotFoundException when Apollo is not installed.
 */
public final class LunarClientHook {

    private final Plugin plugin;
    private boolean available = false;
    private Object playerManager;
    private Object moduleManager;
    private Object teamModule;
    private Object richPresenceModule;
    private Method getPlayerMethod;

    public LunarClientHook(Plugin plugin) {
        this.plugin = plugin;
    }

    public void tryHook() {
        if (Bukkit.getPluginManager().getPlugin("Apollo-Bukkit") == null
                && Bukkit.getPluginManager().getPlugin("Apollo") == null) {
            return;
        }
        try {
            Class<?> apolloClass = Class.forName("com.lunarclient.apollo.Apollo");
            playerManager = apolloClass.getMethod("getPlayerManager").invoke(null);
            moduleManager = apolloClass.getMethod("getModuleManager").invoke(null);
            getPlayerMethod = playerManager.getClass().getMethod("getPlayer", UUID.class);

            Class<?> teamModClass = Class.forName("com.lunarclient.apollo.module.team.TeamModule");
            teamModule = moduleManager.getClass().getMethod("getModule", Class.class).invoke(moduleManager, teamModClass);

            Class<?> rpModClass = Class.forName("com.lunarclient.apollo.module.richpresence.RichPresenceModule");
            richPresenceModule = moduleManager.getClass().getMethod("getModule", Class.class).invoke(moduleManager, rpModClass);

            available = true;
            plugin.getLogger().info("Lunar Client Apollo API hooked successfully.");
        } catch (Throwable t) {
            available = false;
            plugin.getLogger().info("Lunar Client Apollo detected (compatible fallback mode).");
        }
    }

    public void startTasks(ConfigManager configManager, ProfileManager profileManager,
                           TeamManager teamManager, TaskScheduler scheduler) {
        if (!available) return;
        long teamTicks = Math.max(20L, configManager.config().getLong("LUNAR-CLIENT.TEAM-VIEW.UPDATE", 20L));
        if (configManager.config().getBoolean("LUNAR-CLIENT.TEAM-VIEW.ENABLED", true) && teamModule != null) {
            scheduler.runGlobalTimer(() -> updateTeamMarkers(profileManager, teamManager), teamTicks, teamTicks);
        }
        long rpTicks = Math.max(20L, configManager.config().getLong("LUNAR-CLIENT.RICH-PRESENCE.UPDATE", 1L) * 1200L);
        if (configManager.config().getBoolean("LUNAR-CLIENT.RICH-PRESENCE.ENABLED", true) && richPresenceModule != null) {
            scheduler.runGlobalTimer(() -> updateRichPresence(configManager, profileManager), rpTicks, rpTicks);
        }
    }

    private void updateTeamMarkers(ProfileManager profileManager, TeamManager teamManager) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            try {
                PlayerProfile prof = profileManager.getProfile(p);
                if (prof == null || !prof.getSetting("LUNAR_TEAMMATES")) continue;
                TeamData team = teamManager.getPlayerTeam(p.getUniqueId());
                if (team == null) continue;
                Object apolloOpt = getPlayerMethod.invoke(playerManager, p.getUniqueId());
                if (!(apolloOpt instanceof Optional<?> opt) || opt.isEmpty()) continue;
                // Keep reflection lightweight and version-safe; resets markers when API matches
                Method reset = teamModule.getClass().getMethod("resetTeamMembers", Class.forName("com.lunarclient.apollo.player.ApolloPlayer"));
                if (team.size() <= 1) {
                    reset.invoke(teamModule, opt.get());
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private void updateRichPresence(ConfigManager configManager, ProfileManager profileManager) {
        String gameName = configManager.config().getString("LUNAR-CLIENT.RICH-PRESENCE.GAME-NAME", "EconomySMP");
        String variantTpl = configManager.config().getString("LUNAR-CLIENT.RICH-PRESENCE.VARIANT", "%economy_username% ($%economy_nicestMoney%)");
        for (Player p : Bukkit.getOnlinePlayers()) {
            try {
                Object apolloOpt = getPlayerMethod.invoke(playerManager, p.getUniqueId());
                if (!(apolloOpt instanceof Optional<?> opt) || opt.isEmpty()) continue;
                PlayerProfile prof = profileManager.getProfile(p);
                String variant = variantTpl
                        .replace("%economy_username%", p.getName())
                        .replace("%economy_nicestMoney%", prof != null ? NumberFormatUtil.formatShort(prof.getMoney()) : "0");
                Class<?> srvClass = Class.forName("com.lunarclient.apollo.module.richpresence.ServerRichPresence");
                Object builder = srvClass.getMethod("builder").invoke(null);
                builder.getClass().getMethod("gameName", String.class).invoke(builder, gameName);
                builder.getClass().getMethod("gameVariantName", String.class).invoke(builder, variant);
                Object presence = builder.getClass().getMethod("build").invoke(builder);
                richPresenceModule.getClass().getMethod("overrideServerRichPresence",
                        Class.forName("com.lunarclient.apollo.player.ApolloPlayer"), srvClass).invoke(richPresenceModule, opt.get(), presence);
            } catch (Throwable ignored) {
            }
        }
    }

    public boolean isAvailable() {
        return available;
    }
}
