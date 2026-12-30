package com.economycore.gui;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public final class ItemBuilder {

    private final ItemStack item;
    private final ItemMeta meta;

    public ItemBuilder(Material material) {
        this(material, 1);
    }

    public ItemBuilder(Material material, int amount) {
        this.item = new ItemStack(material != null ? material : Material.STONE, Math.max(1, amount));
        this.meta = this.item.getItemMeta();
    }

    public ItemBuilder(String materialName, Material fallback) {
        this(CompatUtil.matchMaterial(materialName, fallback), 1);
    }

    public ItemBuilder(ItemStack base) {
        this.item = base != null ? base.clone() : new ItemStack(Material.STONE);
        this.meta = this.item.getItemMeta();
    }

    public ItemBuilder name(String name) {
        if (meta != null && name != null) {
            meta.setDisplayName(ColorUtil.colorize(name));
        }
        return this;
    }

    public ItemBuilder lore(String... lines) {
        return lore(Arrays.asList(lines));
    }

    public ItemBuilder lore(List<String> lines) {
        if (meta != null && lines != null) {
            List<String> colored = new ArrayList<>(lines.size());
            for (String l : lines) {
                colored.add(ColorUtil.colorize(l));
            }
            meta.setLore(colored);
        }
        return this;
    }

    public ItemBuilder addLore(String... lines) {
        if (meta != null && lines != null) {
            List<String> cur = meta.getLore() != null ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
            for (String l : lines) {
                cur.add(ColorUtil.colorize(l));
            }
            meta.setLore(cur);
        }
        return this;
    }

    public ItemBuilder skull(UUID uuid, String ownerName) {
        CompatUtil.setPlayerHead(meta, uuid, ownerName);
        return this;
    }

    public ItemBuilder hideFlags() {
        if (meta != null) {
            try {
                meta.addItemFlags(ItemFlag.values());
            } catch (Throwable ignored) {
            }
        }
        return this;
    }

    public ItemStack build() {
        if (meta != null) {
            item.setItemMeta(meta);
        }
        return item;
    }

    public static ItemStack filler() {
        return new ItemBuilder(Material.BLACK_STAINED_GLASS_PANE).name(" ").build();
    }

    public static ItemStack confirmPane(String name, String... lore) {
        return new ItemBuilder(Material.LIME_STAINED_GLASS_PANE).name(name).lore(lore).build();
    }

    public static ItemStack cancelPane(String name, String... lore) {
        return new ItemBuilder(Material.RED_STAINED_GLASS_PANE).name(name).lore(lore).build();
    }
}
