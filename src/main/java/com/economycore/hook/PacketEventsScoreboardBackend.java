package com.economycore.hook;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.score.ScoreFormat;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisplayScoreboard;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerListHeaderAndFooter;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerResetScore;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateScore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Folia-native & cross-version packet Scoreboard + Tablist backend using PacketEvents.
 * Isolated in com.economycore.hook so servers without PacketEvents never touch these classes.
 */
public final class PacketEventsScoreboardBackend {

    private static final String OBJECTIVE_NAME = "economycore";
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

    private final Set<UUID> createdObjectives = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Integer> lastLineCount = new ConcurrentHashMap<>();

    public void updateScoreboard(Player player, String legacyTitle, List<String> legacyLines) {
        if (player == null || !player.isOnline()) return;
        User user = PacketEvents.getAPI().getPlayerManager().getUser(player);
        if (user == null) return;

        UUID uuid = player.getUniqueId();
        Component titleComp = LEGACY.deserialize(legacyTitle != null ? legacyTitle : "");

        boolean first = createdObjectives.add(uuid) || !lastLineCount.containsKey(uuid);
        WrapperPlayServerScoreboardObjective objPacket = new WrapperPlayServerScoreboardObjective(
                OBJECTIVE_NAME,
                first ? WrapperPlayServerScoreboardObjective.ObjectiveMode.CREATE
                        : WrapperPlayServerScoreboardObjective.ObjectiveMode.UPDATE,
                titleComp,
                WrapperPlayServerScoreboardObjective.RenderType.INTEGER,
                ScoreFormat.blankScore()
        );
        user.sendPacket(objPacket);

        if (first) {
            WrapperPlayServerDisplayScoreboard displayPacket = new WrapperPlayServerDisplayScoreboard(1, OBJECTIVE_NAME);
            user.sendPacket(displayPacket);
        }

        int maxLines = Math.min(legacyLines != null ? legacyLines.size() : 0, 15);
        int prevCount = lastLineCount.getOrDefault(uuid, 0);

        for (int i = 0; i < maxLines; i++) {
            String rawLine = legacyLines.get(i);
            if (rawLine == null || rawLine.isEmpty()) {
                rawLine = " ".repeat(i + 1);
            }
            Component lineComp = LEGACY.deserialize(rawLine);
            WrapperPlayServerUpdateScore scorePacket = new WrapperPlayServerUpdateScore(
                    "ec_l_" + i,
                    WrapperPlayServerUpdateScore.Action.CREATE_OR_UPDATE_ITEM,
                    OBJECTIVE_NAME,
                    maxLines - i,
                    lineComp,
                    ScoreFormat.blankScore()
            );
            user.sendPacket(scorePacket);
        }

        for (int i = maxLines; i < prevCount; i++) {
            WrapperPlayServerResetScore resetPacket = new WrapperPlayServerResetScore("ec_l_" + i, OBJECTIVE_NAME);
            user.sendPacket(resetPacket);
        }

        lastLineCount.put(uuid, maxLines);
    }

    public void removeScoreboard(Player player) {
        if (player == null) return;
        UUID uuid = player.getUniqueId();
        if (createdObjectives.remove(uuid) && player.isOnline()) {
            try {
                User user = PacketEvents.getAPI().getPlayerManager().getUser(player);
                if (user != null) {
                    WrapperPlayServerScoreboardObjective removePacket = new WrapperPlayServerScoreboardObjective(
                            OBJECTIVE_NAME,
                            WrapperPlayServerScoreboardObjective.ObjectiveMode.REMOVE,
                            Component.empty(),
                            WrapperPlayServerScoreboardObjective.RenderType.INTEGER
                    );
                    user.sendPacket(removePacket);
                }
            } catch (Throwable ignored) {
            }
        }
        lastLineCount.remove(uuid);
    }

    public void remove(UUID uuid) {
        createdObjectives.remove(uuid);
        lastLineCount.remove(uuid);
    }

    public void clearAll() {
        createdObjectives.clear();
        lastLineCount.clear();
    }

    public void updateTabHeaderFooter(Player player, String legacyHeader, String legacyFooter) {
        if (player == null || !player.isOnline()) return;
        User user = PacketEvents.getAPI().getPlayerManager().getUser(player);
        if (user == null) return;
        Component hComp = LEGACY.deserialize(legacyHeader != null ? legacyHeader : "");
        Component fComp = LEGACY.deserialize(legacyFooter != null ? legacyFooter : "");
        WrapperPlayServerPlayerListHeaderAndFooter packet = new WrapperPlayServerPlayerListHeaderAndFooter(hComp, fComp);
        user.sendPacket(packet);
    }
}
