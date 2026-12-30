package com.economycore.manager;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Creates, identifies, and expires all 6 Amethyst tools using PersistentDataContainer:
 * PICKAXE (3x3 Drill), AXE (Tree Chopper), SELLAXE, SHOVEL (3x3), BUCKET (27-water drain), BOOSTER (4x Shard).
 */
public final class AmethystToolManager {

    private final NamespacedKey typeKey;
    private final NamespacedKey expireKey;
    private final ConfigManager configManager;
    private final LanguageManager languageManager;
    private final SoundManager soundManager;
    private final TaskScheduler scheduler;
    private EnderChestManager enderChestManager;

    public void setEnderChestManager(EnderChestManager enderChestManager) {
        this.enderChestManager = enderChestManager;
    }

    public AmethystToolManager(Plugin plugin, ConfigManager configManager,
                               LanguageManager languageManager, SoundManager soundManager, TaskScheduler scheduler) {
        this.typeKey = new NamespacedKey(plugin, "amethyst_type");
        this.expireKey = new NamespacedKey(plugin, "amethyst_expire");
        this.configManager = configManager;
        this.languageManager = languageManager;
        this.soundManager = soundManager;
        this.scheduler = scheduler;
    }

    public void startExpirationTask() {
        scheduler.runGlobalTimer(() -> {
            long now = System.currentTimeMillis();
            for (Player p : Bukkit.getOnlinePlayers()) {
                scheduler.runEntity(p, () -> {
                    boolean invExpired = sweepInventory(p.getInventory(), now);
                    boolean ecExpired = sweepInventory(p.getEnderChest(), now);
                    if (invExpired || ecExpired) {
                        soundManager.play(p, "AMETHYST.EXPIRED");
                        languageManager.send(p, ecExpired && !invExpired ? "AMETHYST.ENDERCHEST-EXPIRED" : "AMETHYST.INVENTORY-EXPIRED");
                    }
                });
            }
            if (enderChestManager != null) {
                enderChestManager.sweepExpiredAmethyst(this, now);
            }
        }, 20L, 20L);
    }

    public boolean refreshAmethystLore(ItemStack item, long now) {
        String toolType = getToolType(item);
        if (toolType == null) return false;
        long exp = getExpireAt(item);
        if (exp <= 0) return false;
        long remSec = Math.max(0L, (exp - now) / 1000L);
        String timeStr = NumberFormatUtil.formatDurationExact(remSec);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;

        String path = "AMETHYST-TOOLS." + toolType;
        List<String> rawLore = configManager.config().getStringList(path + ".LORE");
        if (rawLore.isEmpty()) {
            rawLore = List.of("&8Self Destruct", "&8{time}");
        }
        List<String> newLore = new ArrayList<>(rawLore.size());
        for (String line : rawLore) {
            newLore.add(ColorUtil.colorize(line.replace("{time}", timeStr)));
        }
        List<String> oldLore = meta.getLore();
        if (newLore.equals(oldLore)) {
            return false;
        }
        meta.setLore(newLore);
        item.setItemMeta(meta);
        return true;
    }

    private boolean sweepInventory(Inventory inv, long now) {
        boolean any = false;
        ItemStack[] contents = inv.getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (item == null || item.getType().isAir()) continue;
            long exp = getExpireAt(item);
            if (exp > 0 && now >= exp) {
                contents[i] = null;
                any = true;
            }
        }
        if (any) inv.setContents(contents);
        return any;
    }

    public ItemStack createTool(String toolType, long durationSeconds) {
        String upper = toolType.toUpperCase(Locale.ROOT);
        Material mat = switch (upper) {
            case "PICKAXE", "DRILL" -> CompatUtil.matchMaterial("NETHERITE_PICKAXE", Material.DIAMOND_PICKAXE);
            case "AXE", "CHOPPER" -> CompatUtil.matchMaterial("NETHERITE_AXE", Material.DIAMOND_AXE);
            case "SELLAXE" -> CompatUtil.matchMaterial("DIAMOND_AXE", Material.IRON_AXE);
            case "SHOVEL" -> CompatUtil.matchMaterial("NETHERITE_SHOVEL", Material.DIAMOND_SHOVEL);
            case "BUCKET" -> Material.BUCKET;
            case "BOOSTER" -> CompatUtil.matchMaterial("AMETHYST_SHARD", Material.PURPLE_DYE);
            default -> CompatUtil.matchMaterial("NETHERITE_PICKAXE", Material.DIAMOND_PICKAXE);
        };
        String normalizedType = switch (upper) {
            case "DRILL" -> "PICKAXE";
            case "CHOPPER" -> "AXE";
            default -> upper;
        };

        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        String path = "AMETHYST-TOOLS." + normalizedType;
        String defaultName = switch (normalizedType) {
            case "PICKAXE" -> "&#A303F9ᴀᴍᴇᴛʜʏѕᴛ ᴅʀɪʟʟ";
            case "AXE" -> "&#A303F9ᴀᴍᴇᴛʜʏѕᴛ ᴛʀᴇᴇ ᴄʜᴏᴘᴘᴇʀ";
            case "SELLAXE" -> "&#A303F9ᴀᴍᴇᴛʜʏѕᴛ ѕᴇʟʟ ᴀxᴇ";
            case "SHOVEL" -> "&#A303F9ᴀᴍᴇᴛʜʏѕᴛ ѕʜᴏᴠᴇʟ";
            case "BUCKET" -> "&#A303F9ᴀᴍᴇᴛʜʏѕᴛ ʙᴜᴄᴋᴇᴛ";
            case "BOOSTER" -> "&#A303F9ѕʜᴀʀᴅ ʙᴏᴏѕᴛᴇʀ";
            default -> "&#A303F9ᴀᴍᴇᴛʜʏѕᴛ ᴛᴏᴏʟ";
        };
        String name = configManager.config().getString(path + ".NAME", defaultName);
        meta.setDisplayName(ColorUtil.colorize(name));

        long expireAt = durationSeconds > 0 ? System.currentTimeMillis() + (durationSeconds * 1000L) : 0L;
        String timeStr = durationSeconds > 0 ? NumberFormatUtil.formatDurationExact(durationSeconds) : "Permanent";

        List<String> rawLore = configManager.config().getStringList(path + ".LORE");
        if (rawLore.isEmpty()) {
            rawLore = List.of("&8Self Destruct", "&8{time}");
        }
        List<String> lore = new ArrayList<>();
        for (String line : rawLore) {
            lore.add(ColorUtil.colorize(line.replace("{time}", timeStr)));
        }
        meta.setLore(lore);

        for (String enchRaw : configManager.config().getStringList(path + ".ENCHANTMENTS")) {
            String[] parts = enchRaw.split(":");
            Enchantment ench = CompatUtil.resolveEnchantment(parts[0]);
            int lvl = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
            if (ench != null) {
                meta.addEnchant(ench, lvl, true);
            }
        }

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(typeKey, PersistentDataType.STRING, normalizedType);
        if (expireAt > 0) {
            pdc.set(expireKey, PersistentDataType.LONG, expireAt);
        }

        item.setItemMeta(meta);
        return item;
    }

    public String getToolType(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        return meta.getPersistentDataContainer().get(typeKey, PersistentDataType.STRING);
    }

    public long getExpireAt(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return 0L;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0L;
        Long val = meta.getPersistentDataContainer().get(expireKey, PersistentDataType.LONG);
        return val != null ? val : 0L;
    }
}
