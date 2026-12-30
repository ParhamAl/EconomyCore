package com.economycore.config;

import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

/**
 * Plays EconomySMP Core namespaced string sounds ("minecraft:...|volume|pitch").
 * Never references org.bukkit.Sound enum constants so it works across 1.16.5 - 1.21.11+ / 26.x.
 */
public final class SoundManager {

    private final ConfigManager configManager;

    public SoundManager(ConfigManager configManager) {
        this.configManager = configManager;
    }

    public void play(Player player, String path) {
        if (player == null || !player.isOnline() || path == null) {
            return;
        }
        FileConfiguration sounds = configManager.sounds();
        String spec = sounds.getString(path);
        if (spec == null || spec.isBlank() || spec.equalsIgnoreCase("none")) {
            return;
        }
        playRaw(player, spec);
    }

    public void playRaw(Player player, String spec) {
        if (player == null || spec == null || spec.isBlank()) {
            return;
        }
        String[] parts = spec.split("\\|");
        String soundKey = parts[0].trim();
        float volume = 1.0f;
        float pitch = 1.0f;
        try {
            if (parts.length > 1) {
                volume = Float.parseFloat(parts[1].trim());
            }
            if (parts.length > 2) {
                pitch = Float.parseFloat(parts[2].trim());
            }
        } catch (NumberFormatException ignored) {
        }
        try {
            Location loc = player.getLocation();
            player.playSound(loc, soundKey, volume, pitch);
        } catch (Throwable ignored) {
        }
    }
}
