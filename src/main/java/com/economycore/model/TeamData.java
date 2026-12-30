package com.economycore.model;

import org.bukkit.Location;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TeamData {

    public enum TeamPermission {
        EDIT_HOME,
        KICK,
        MANAGE_TEAMMATES,
        PVP,
        VISIT_HOME,
        TEAM_CHAT
    }

    private final String name;
    private volatile UUID leader;
    private final Map<UUID, Set<TeamPermission>> members = new ConcurrentHashMap<>();
    private final Map<UUID, String> memberNames = new ConcurrentHashMap<>();
    private volatile Location teamHome;
    private volatile boolean pvpEnabled;

    public TeamData(String name, UUID leader, String leaderName) {
        this.name = name;
        this.leader = leader;
        this.pvpEnabled = false;
        EnumSet<TeamPermission> all = EnumSet.allOf(TeamPermission.class);
        this.members.put(leader, all);
        this.memberNames.put(leader, leaderName != null ? leaderName : "Unknown");
    }

    public String getName() { return name; }
    public UUID getLeader() { return leader; }
    public void setLeader(UUID leader) { this.leader = leader; }
    public Map<UUID, Set<TeamPermission>> getMembers() { return members; }
    public Map<UUID, String> getMemberNames() { return memberNames; }
    public Location getTeamHome() { return teamHome != null ? teamHome.clone() : null; }
    public void setTeamHome(Location teamHome) { this.teamHome = teamHome != null ? teamHome.clone() : null; }
    public boolean isPvpEnabled() { return pvpEnabled; }
    public void setPvpEnabled(boolean pvpEnabled) { this.pvpEnabled = pvpEnabled; }

    public boolean isMember(UUID uuid) {
        return members.containsKey(uuid);
    }

    public boolean isLeader(UUID uuid) {
        return leader.equals(uuid);
    }

    public void addMember(UUID uuid, String name) {
        EnumSet<TeamPermission> defaults = EnumSet.of(TeamPermission.VISIT_HOME, TeamPermission.TEAM_CHAT);
        members.put(uuid, defaults);
        memberNames.put(uuid, name != null ? name : "Unknown");
    }

    public void removeMember(UUID uuid) {
        members.remove(uuid);
        memberNames.remove(uuid);
    }

    public boolean hasPermission(UUID uuid, TeamPermission perm) {
        if (isLeader(uuid)) {
            return true;
        }
        Set<TeamPermission> perms = members.get(uuid);
        return perms != null && perms.contains(perm);
    }

    public boolean togglePermission(UUID uuid, TeamPermission perm) {
        Set<TeamPermission> perms = members.computeIfAbsent(uuid, k -> EnumSet.noneOf(TeamPermission.class));
        if (perms.contains(perm)) {
            perms.remove(perm);
            return false;
        }
        perms.add(perm);
        return true;
    }

    public int size() {
        return members.size();
    }
}
