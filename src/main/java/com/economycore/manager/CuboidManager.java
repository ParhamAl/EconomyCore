package com.economycore.manager;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.model.CuboidArea;
import com.economycore.storage.StorageProvider;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CuboidManager {

    private final StorageProvider storage;
    private final TaskScheduler scheduler;
    private NamespacedKey wandKey;
    private final Map<String, CuboidArea> areas = new ConcurrentHashMap<>();
    private final Map<UUID, Location> pos1 = new ConcurrentHashMap<>();
    private final Map<UUID, Location> pos2 = new ConcurrentHashMap<>();

    public CuboidManager(StorageProvider storage, TaskScheduler scheduler) {
        this.storage = storage;
        this.scheduler = scheduler;
    }

    public void setPlugin(Plugin plugin) {
        this.wandKey = new NamespacedKey(plugin, "ec_wand");
    }

    public ItemStack createWandItem() {
        ItemStack wand = new ItemStack(Material.GOLDEN_AXE);
        ItemMeta meta = wand.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtil.colorize("&#00A4FC" + ColorUtil.toSmallCaps("cuboid / portal wand")));
            meta.setLore(List.of(
                    ColorUtil.colorize("&7Left-Click block: &bSet Pos1"),
                    ColorUtil.colorize("&7Right-Click block: &bSet Pos2"),
                    ColorUtil.colorize("&8Use with /portal create or /cuboid create")
            ));
            if (wandKey != null) {
                meta.getPersistentDataContainer().set(wandKey, PersistentDataType.BYTE, (byte) 1);
            }
            wand.setItemMeta(meta);
        }
        return wand;
    }

    public boolean isWand(ItemStack item) {
        if (item == null || item.getType().isAir() || wandKey == null || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(wandKey, PersistentDataType.BYTE);
    }

    public void load() {
        areas.clear();
        for (CuboidArea a : storage.loadAllCuboids()) {
            areas.put(a.getId().toLowerCase(Locale.ROOT), a);
        }
    }

    public void setPos1(UUID uuid, Location loc) { pos1.put(uuid, loc.clone()); }
    public void setPos2(UUID uuid, Location loc) { pos2.put(uuid, loc.clone()); }
    public Location getPos1(UUID uuid) { return pos1.get(uuid); }
    public Location getPos2(UUID uuid) { return pos2.get(uuid); }

    public CuboidArea createArea(String id, CuboidArea.AreaType type, Location a, Location b, String targetWorld, Location tpPoint) {
        CuboidArea area = new CuboidArea(id, type, a.getWorld().getName(),
                a.getBlockX(), a.getBlockY(), a.getBlockZ(),
                b.getBlockX(), b.getBlockY(), b.getBlockZ(),
                targetWorld, tpPoint);
        areas.put(id.toLowerCase(Locale.ROOT), area);
        scheduler.runAsync(() -> storage.saveCuboid(area));
        return area;
    }

    public boolean deleteArea(String id) {
        CuboidArea removed = areas.remove(id.toLowerCase(Locale.ROOT));
        if (removed != null) {
            scheduler.runAsync(() -> storage.deleteCuboid(removed.getId()));
            return true;
        }
        return false;
    }

    public CuboidArea getArea(String id) {
        return id == null ? null : areas.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<CuboidArea> getAll() {
        return areas.values();
    }

    public List<CuboidArea> getByType(CuboidArea.AreaType type) {
        List<CuboidArea> out = new ArrayList<>();
        for (CuboidArea a : areas.values()) {
            if (a.getType() == type) out.add(a);
        }
        return out;
    }

    public CuboidArea findAreaAt(Location loc, CuboidArea.AreaType type) {
        if (loc == null) return null;
        for (CuboidArea a : areas.values()) {
            if (a.getType() == type && a.contains(loc)) {
                return a;
            }
        }
        return null;
    }

    public boolean isInType(Location loc, CuboidArea.AreaType type) {
        return findAreaAt(loc, type) != null;
    }

    public int countPlayersInArea(CuboidArea area) {
        int count = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (area.contains(p.getLocation())) count++;
        }
        return count;
    }
}
