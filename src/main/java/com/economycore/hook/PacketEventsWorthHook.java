package com.economycore.hook;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.config.ConfigManager;
import com.economycore.manager.AmethystToolManager;
import com.economycore.manager.DynamicPricingManager;
import com.economycore.manager.ProfileManager;
import com.economycore.manager.WorthManager;
import com.economycore.model.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Optional PacketEvents worth-lore hook.
 * Safely isolates PacketEvents classes inside PacketEventsWorthListener so EconomyCore
 * runs cleanly with OR without PacketEvents installed.
 */
public final class PacketEventsWorthHook {

    private final Plugin plugin;
    private final ConfigManager configManager;
    private final ProfileManager profileManager;
    private final WorthManager worthManager;
    private final DynamicPricingManager pricingManager;
    private AmethystToolManager amethystToolManager;
    private boolean active = false;
    private Object listener; // PacketEventsWorthListener when active

    public void setAmethystToolManager(AmethystToolManager amethystToolManager) {
        this.amethystToolManager = amethystToolManager;
    }

    public boolean refreshAmethystTimer(ItemStack item) {
        return amethystToolManager != null && amethystToolManager.refreshAmethystLore(item, System.currentTimeMillis());
    }

    public boolean isAmethystTool(ItemStack item) {
        return amethystToolManager != null && amethystToolManager.getToolType(item) != null;
    }

    public void tickNonHeldAmethystTimers(Player player) {
        if (active && listener != null) {
            try {
                ((PacketEventsWorthListener) listener).sendNonHeldAmethystUpdates(player);
            } catch (Throwable ignored) {
            }
        }
    }

    public PacketEventsWorthHook(Plugin plugin, ConfigManager configManager, ProfileManager profileManager,
                                 WorthManager worthManager, DynamicPricingManager pricingManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.profileManager = profileManager;
        this.worthManager = worthManager;
        this.pricingManager = pricingManager;
    }

    public void tryRegister() {
        if (!configManager.config().getBoolean("WORTH-LORE.ENABLED", true)) {
            return;
        }
        if (Bukkit.getPluginManager().getPlugin("packetevents") == null) {
            plugin.getLogger().info("PacketEvents not found; live packet worth-lore injection disabled (GUI /worth still works).");
            return;
        }
        try {
            PacketEventsWorthListener peListener = new PacketEventsWorthListener(this);
            peListener.register();
            this.listener = peListener;
            this.active = true;
            plugin.getLogger().info("PacketEvents detected; live worth-lore packet listener registered.");
        } catch (Throwable t) {
            this.active = false;
            plugin.getLogger().warning("Could not register PacketEvents worth-lore listener: " + t.getMessage());
        }
    }

    public void unregister() {
        if (this.listener != null) {
            try {
                ((PacketEventsWorthListener) this.listener).unregister();
            } catch (Throwable ignored) {
            }
            this.listener = null;
        }
        this.active = false;
    }

    public boolean isActive() {
        return active;
    }

    public String getWorthPlainPrefix() {
        String tpl = configManager.config().getString("WORTH-LORE.FORMAT", "&7Worth: &a$%price%");
        int idx = tpl.indexOf("%price%");
        String prefix = idx >= 0 ? tpl.substring(0, idx) : tpl;
        prefix = prefix.replace("$", "");
        return ColorUtil.stripColors(prefix).trim();
    }

    public String formatWorthLine(Player player, ItemStack item) {
        if (player == null || item == null || item.getType().isAir()) return null;
        PlayerProfile prof = profileManager.getProfile(player);
        if (prof == null || !prof.getSetting("WORTH_DISPLAY")) return null;
        double base = worthManager.getStackWorth(item, true);
        if (base <= 0) return null;
        double mult = pricingManager.getMultiplier(worthManager.getPriceKey(item));
        double total = base * mult;
        String tpl = configManager.config().getString("WORTH-LORE.FORMAT", "&7Worth: &a$%price%");
        return ColorUtil.colorize(tpl.replace("%price%", NumberFormatUtil.formatCommas(total)));
    }
}
