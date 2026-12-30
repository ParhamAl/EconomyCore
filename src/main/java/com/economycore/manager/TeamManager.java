package com.economycore.manager;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.model.PlayerProfile;
import com.economycore.model.TeamData;
import com.economycore.storage.StorageProvider;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TeamManager {

    private final ConfigManager configManager;
    private final StorageProvider storage;
    private final ProfileManager profileManager;
    private final LanguageManager languageManager;
    private final TaskScheduler scheduler;

    private final Map<String, TeamData> teams = new ConcurrentHashMap<>();
    private final Map<UUID, String> playerTeamMap = new ConcurrentHashMap<>();
    // targetUuid -> teamName
    private final Map<UUID, Map<String, Long>> invites = new ConcurrentHashMap<>();

    public TeamManager(ConfigManager configManager, StorageProvider storage,
                       ProfileManager profileManager, LanguageManager languageManager, TaskScheduler scheduler) {
        this.configManager = configManager;
        this.storage = storage;
        this.profileManager = profileManager;
        this.languageManager = languageManager;
        this.scheduler = scheduler;
    }

    public void load() {
        teams.clear();
        playerTeamMap.clear();
        for (TeamData t : storage.loadAllTeams()) {
            teams.put(t.getName().toLowerCase(Locale.ROOT), t);
            for (UUID member : t.getMembers().keySet()) {
                playerTeamMap.put(member, t.getName().toLowerCase(Locale.ROOT));
            }
        }
    }

    public TeamData getTeamByName(String name) {
        return name == null ? null : teams.get(name.toLowerCase(Locale.ROOT));
    }

    public TeamData getPlayerTeam(UUID uuid) {
        String key = playerTeamMap.get(uuid);
        return key == null ? null : teams.get(key);
    }

    public int getMaxMembers() {
        return configManager.config().getInt("TEAMS.MAX-MEMBERS", 10);
    }

    public Collection<TeamData> getAllTeams() {
        return teams.values();
    }

    public boolean createTeam(Player leader, String name) {
        if (getPlayerTeam(leader.getUniqueId()) != null) {
            languageManager.send(leader, "TEAM.ALREADY-IN-TEAM");
            return false;
        }
        String clean = name == null ? "" : name.trim();
        int maxLen = configManager.config().getInt("TEAMS.MAX-NAME-LENGTH", 12);
        if (clean.length() < 2 || clean.length() > maxLen || !clean.matches("[a-zA-Z0-9_]+")) {
            languageManager.send(leader, "TEAM.RESTRICTED-NAME");
            return false;
        }
        List<String> restricted = configManager.config().getStringList("TEAMS.RESTRICTED-NAMES");
        if (restricted.stream().anyMatch(r -> r.equalsIgnoreCase(clean))) {
            languageManager.send(leader, "TEAM.RESTRICTED-NAME");
            return false;
        }
        String key = clean.toLowerCase(Locale.ROOT);
        if (teams.containsKey(key)) {
            languageManager.send(leader, "TEAM.ALREADY-EXISTS");
            return false;
        }

        TeamData team = new TeamData(clean, leader.getUniqueId(), leader.getName());
        teams.put(key, team);
        playerTeamMap.put(leader.getUniqueId(), key);
        PlayerProfile profile = profileManager.getProfile(leader);
        profile.setTeamName(clean);
        profile.markDirty();
        scheduler.runAsync(() -> storage.saveTeam(team));
        languageManager.send(leader, "TEAM.TEAM-CREATED");
        return true;
    }

    public void disbandTeam(Player actor, TeamData team) {
        if (team == null) return;
        String key = team.getName().toLowerCase(Locale.ROOT);
        teams.remove(key);
        for (UUID m : team.getMembers().keySet()) {
            playerTeamMap.remove(m);
            PlayerProfile p = profileManager.getProfile(m);
            if (p != null) {
                p.setTeamName(null);
                p.setSetting("TEAM_CHAT", false);
                p.markDirty();
            }
            Player op = Bukkit.getPlayer(m);
            if (op != null) {
                languageManager.send(op, "TEAM.TEAM-DISBANDED");
            }
        }
        scheduler.runAsync(() -> storage.deleteTeam(team.getName()));
    }

    public boolean invite(Player sender, Player target) {
        TeamData team = getPlayerTeam(sender.getUniqueId());
        if (team == null) {
            languageManager.send(sender, "TEAM.NO-TEAM");
            return false;
        }
        if (sender.getUniqueId().equals(target.getUniqueId())) {
            languageManager.send(sender, "TEAM.CANT-EDIT-SELF");
            return false;
        }
        if (!team.hasPermission(sender.getUniqueId(), TeamData.TeamPermission.MANAGE_TEAMMATES)) {
            languageManager.send(sender, "TEAM.NOT-LEADER");
            return false;
        }
        if (team.size() >= getMaxMembers()) {
            languageManager.send(sender, "TEAM.TEAM-FULL");
            return false;
        }
        if (getPlayerTeam(target.getUniqueId()) != null) {
            languageManager.send(sender, "TEAM.PLAYER-IN-TEAM", "player", target.getName());
            return false;
        }
        PlayerProfile targetProf = profileManager.getProfile(target);
        if (!targetProf.getSetting("TEAM_INVITES")) {
            languageManager.send(sender, "TEAM.PLAYER-NO-INVITES");
            return false;
        }
        invites.computeIfAbsent(target.getUniqueId(), k -> new ConcurrentHashMap<>())
                .put(team.getName().toLowerCase(Locale.ROOT), System.currentTimeMillis() + 120_000L);
        languageManager.send(sender, "TEAM.INVITE-SENT", "player", target.getName());
        languageManager.send(target, "TEAM.INVITED-TO-JOIN", "team", team.getName());
        ColorUtil.sendClickableHoverMessage(target,
                languageManager.get(target, "TEAM.CLICK-TO-JOIN", "team", team.getName()),
                languageManager.get(target, "TEAM.HOVER-JOIN", "team", team.getName()),
                "/team join " + team.getName());
        return true;
    }

    public List<String> getPendingInvites(UUID playerUuid) {
        Map<String, Long> pending = invites.get(playerUuid);
        if (pending == null || pending.isEmpty()) return List.of();
        long now = System.currentTimeMillis();
        List<String> out = new java.util.ArrayList<>();
        pending.entrySet().removeIf(e -> e.getValue() < now || !teams.containsKey(e.getKey()));
        for (String key : pending.keySet()) {
            TeamData t = teams.get(key);
            if (t != null) out.add(t.getName());
        }
        return out;
    }

    public boolean joinTeam(Player player, String teamName) {
        if (getPlayerTeam(player.getUniqueId()) != null) {
            languageManager.send(player, "TEAM.ALREADY-IN-TEAM");
            return false;
        }
        TeamData team = getTeamByName(teamName);
        if (team == null) {
            languageManager.send(player, "TEAM.TEAM-NOT-EXIST");
            return false;
        }
        Map<String, Long> pending = invites.get(player.getUniqueId());
        Long exp = pending != null ? pending.get(team.getName().toLowerCase(Locale.ROOT)) : null;
        if (exp == null || exp < System.currentTimeMillis()) {
            languageManager.send(player, "TEAM.NO-PENDING-INVITES", "team", team.getName());
            return false;
        }
        if (team.size() >= getMaxMembers()) {
            languageManager.send(player, "TEAM.TEAM-FULL");
            return false;
        }
        pending.remove(team.getName().toLowerCase(Locale.ROOT));
        addMemberInternal(team, player.getUniqueId(), player.getName());
        languageManager.send(player, "TEAM.JOIN-SUCCESS", "team", team.getName());
        broadcast(team, "TEAM.JOINED-BROADCAST", "player", player.getName());
        return true;
    }

    public void forceJoin(Player player, TeamData team) {
        TeamData old = getPlayerTeam(player.getUniqueId());
        if (old != null) {
            removeMember(old, player.getUniqueId());
        }
        addMemberInternal(team, player.getUniqueId(), player.getName());
    }

    private void addMemberInternal(TeamData team, UUID uuid, String name) {
        team.addMember(uuid, name);
        playerTeamMap.put(uuid, team.getName().toLowerCase(Locale.ROOT));
        PlayerProfile p = profileManager.getProfile(uuid);
        if (p != null) {
            p.setTeamName(team.getName());
            p.markDirty();
        }
        scheduler.runAsync(() -> storage.saveTeam(team));
    }

    public void removeMember(TeamData team, UUID target) {
        team.removeMember(target);
        playerTeamMap.remove(target);
        PlayerProfile p = profileManager.getProfile(target);
        if (p != null) {
            p.setTeamName(null);
            p.setSetting("TEAM_CHAT", false);
            p.markDirty();
        }
        scheduler.runAsync(() -> storage.saveTeam(team));
    }

    public void saveTeamAsync(TeamData team) {
        scheduler.runAsync(() -> storage.saveTeam(team));
    }

    public void saveAllTeamsSync() {
        for (TeamData t : teams.values()) {
            storage.saveTeam(t);
        }
    }

    public void setTeamHome(TeamData team, Location loc) {
        team.setTeamHome(loc);
        saveTeamAsync(team);
    }

    public void broadcast(TeamData team, String langKey, Object... placeholders) {
        for (UUID m : team.getMembers().keySet()) {
            Player op = Bukkit.getPlayer(m);
            if (op != null && op.isOnline()) {
                languageManager.send(op, langKey, placeholders);
            }
        }
    }

    public void broadcastChat(TeamData team, Player sender, String message) {
        String fmt = ColorUtil.colorize("&#00A4FC[\uD83E\uDE93 " + team.getName() + "] &f" + sender.getName() + "&7: &f" + message);
        for (UUID m : team.getMembers().keySet()) {
            Player op = Bukkit.getPlayer(m);
            if (op != null && op.isOnline()) {
                op.sendMessage(fmt);
            }
        }
    }

    public void wipeTeams() {
        teams.clear();
        playerTeamMap.clear();
        for (PlayerProfile p : profileManager.getOnlineProfiles()) {
            p.setTeamName(null);
            p.setSetting("TEAM_CHAT", false);
        }
        scheduler.runAsync(storage::wipeTeams);
    }
}
