package com.economycore.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public final class CuboidArea {

    public enum AreaType {
        SPAWN,
        AFK,
        RTP_ZONE,
        RTP_PORTAL,
        NO_HOME
    }

    private final String id;
    private final AreaType type;
    private final String worldName;
    private final int minX, minY, minZ;
    private final int maxX, maxY, maxZ;
    private final String targetWorld;
    private final Location teleportPoint;

    public CuboidArea(String id, AreaType type, String worldName,
                      int x1, int y1, int z1, int x2, int y2, int z2,
                      String targetWorld, Location teleportPoint) {
        this.id = id;
        this.type = type;
        this.worldName = worldName;
        this.minX = Math.min(x1, x2);
        this.minY = Math.min(y1, y2);
        this.minZ = Math.min(z1, z2);
        this.maxX = Math.max(x1, x2);
        this.maxY = Math.max(y1, y2);
        this.maxZ = Math.max(z1, z2);
        this.targetWorld = targetWorld != null ? targetWorld : "world";
        this.teleportPoint = teleportPoint;
    }

    public String getId() { return id; }
    public AreaType getType() { return type; }
    public String getWorldName() { return worldName; }
    public int getMinX() { return minX; }
    public int getMinY() { return minY; }
    public int getMinZ() { return minZ; }
    public int getMaxX() { return maxX; }
    public int getMaxY() { return maxY; }
    public int getMaxZ() { return maxZ; }
    public String getTargetWorld() { return targetWorld; }

    public Location getTeleportPoint() {
        if (teleportPoint != null) {
            return teleportPoint.clone();
        }
        if (Bukkit.getServer() == null) {
            return null;
        }
        World w = Bukkit.getWorld(worldName);
        if (w == null) {
            return null;
        }
        return new Location(w, (minX + maxX) / 2.0 + 0.5, minY + 1.0, (minZ + maxZ) / 2.0 + 0.5);
    }

    public boolean contains(Location loc) {
        if (loc == null || loc.getWorld() == null) {
            return false;
        }
        return contains(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
    }

    public boolean contains(String world, int x, int y, int z) {
        if (world == null || !world.equalsIgnoreCase(worldName)) {
            return false;
        }
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }
}
