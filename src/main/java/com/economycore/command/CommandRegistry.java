package com.economycore.command;

import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.defaults.BukkitCommand;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;

/**
 * Dynamic CommandMap registration allowing EVERY command to be toggled on/off,
 * given custom aliases, and assigned a LuckPerms-compatible permission node in config.yml.
 * Sets BukkitCommand.setPermission(...) so players only see commands they can use in Tab-Complete!
 */
public final class CommandRegistry {

    private final ConfigManager configManager;
    private final LanguageManager languageManager;
    private final SoundManager soundManager;
    private CommandMap commandMap;

    public CommandRegistry(ConfigManager configManager, LanguageManager languageManager, SoundManager soundManager) {
        this.configManager = configManager;
        this.languageManager = languageManager;
        this.soundManager = soundManager;
        try {
            Field f = Bukkit.getServer().getClass().getDeclaredField("commandMap");
            f.setAccessible(true);
            this.commandMap = (CommandMap) f.get(Bukkit.getServer());
        } catch (Throwable ignored) {
        }
    }

    public void register(String name, List<String> defaultAliases, String defaultPermission,
                         BiConsumer<CommandSender, String[]> executor,
                         BiFunction<CommandSender, String[], List<String>> tabCompleter) {
        if (commandMap == null) return;
        String cfgPath = "COMMANDS." + name.toUpperCase(Locale.ROOT);
        if (!configManager.config().getBoolean(cfgPath + ".ENABLED", true)) {
            return;
        }
        List<String> aliases = configManager.config().contains(cfgPath + ".ALIASES")
                ? configManager.config().getStringList(cfgPath + ".ALIASES")
                : defaultAliases;

        String resolvedPerm = configManager.config().contains(cfgPath + ".PERMISSION")
                ? configManager.config().getString(cfgPath + ".PERMISSION", "")
                : (defaultPermission != null ? defaultPermission : "");
        final String perm = (resolvedPerm != null && !resolvedPerm.isBlank()) ? resolvedPerm.trim() : null;

        Command cmd = new BukkitCommand(name, "EconomyCore " + name + " command", "/" + name, aliases) {
            @Override
            public boolean execute(@NotNull CommandSender sender, @NotNull String label, @NotNull String[] args) {
                if (perm != null && !sender.hasPermission(perm)) {
                    if (sender instanceof Player p && soundManager != null) {
                        soundManager.play(p, "COMMANDS.ERROR");
                    }
                    if (languageManager != null) {
                        languageManager.send(sender, "GENERAL.NO-PERMISSION");
                    } else {
                        sender.sendMessage("§cYou do not have permission to do this.");
                    }
                    return true;
                }
                executor.accept(sender, args);
                return true;
            }

            @Override
            public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String[] args) {
                if (perm != null && !sender.hasPermission(perm)) {
                    return Collections.emptyList();
                }
                if (tabCompleter != null) {
                    List<String> res = tabCompleter.apply(sender, args);
                    return res != null ? res : Collections.emptyList();
                }
                return super.tabComplete(sender, alias, args);
            }
        };
        if (perm != null) {
            cmd.setPermission(perm);
        }
        commandMap.register("economycore", cmd);
    }

    public void register(String name, List<String> defaultAliases, String permission,
                         BiConsumer<CommandSender, String[]> executor) {
        register(name, defaultAliases, permission, executor, null);
    }

    public static List<String> filterPrefix(List<String> candidates, String arg) {
        if (candidates == null || candidates.isEmpty()) return Collections.emptyList();
        if (arg == null || arg.isEmpty()) return new ArrayList<>(candidates);
        String lower = arg.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String c : candidates) {
            if (c.toLowerCase(Locale.ROOT).startsWith(lower)) {
                out.add(c);
            }
        }
        return out;
    }

    public static List<String> onlinePlayerNames(String prefix) {
        List<String> names = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            names.add(p.getName());
        }
        return filterPrefix(names, prefix);
    }
}
