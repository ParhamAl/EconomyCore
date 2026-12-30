package com.economycore.hook;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public final class LuckPermsHook {

    private LuckPerms api;

    public void tryHook() {
        if (Bukkit.getPluginManager().getPlugin("LuckPerms") == null) {
            return;
        }
        try {
            RegisteredServiceProvider<LuckPerms> provider = Bukkit.getServicesManager().getRegistration(LuckPerms.class);
            if (provider != null) {
                api = provider.getProvider();
            }
        } catch (Throwable ignored) {
        }
    }

    public String getPrefix(Player player) {
        if (api == null || player == null) return "";
        try {
            User user = api.getUserManager().getUser(player.getUniqueId());
            if (user == null) return "";
            String prefix = user.getCachedData().getMetaData().getPrefix();
            return prefix != null ? prefix : "";
        } catch (Throwable ignored) {
            return "";
        }
    }

    public int getWeight(Player player) {
        if (api == null || player == null) return 0;
        try {
            User user = api.getUserManager().getUser(player.getUniqueId());
            if (user == null) return 0;
            String groupName = user.getCachedData().getMetaData().getPrimaryGroup();
            if (groupName == null) return 0;
            var group = api.getGroupManager().getGroup(groupName);
            return group != null ? group.getWeight().orElse(0) : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }
}
