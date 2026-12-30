package com.economycore.gui;

import com.economycore.compat.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Base InventoryHolder GUI. Avoids InventoryView.getTitle() completely
 * so it is 100% binary-safe across MC 1.16.5 - 1.21.11+ / 26.x.
 */
public class EconomyGui implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, Consumer<InventoryClickEvent>> actions = new HashMap<>();
    private Consumer<InventoryCloseEvent> onClose;
    private boolean allowPlayerItemInteraction = false;

    public EconomyGui(int size, String title) {
        int safeSize = Math.max(9, Math.min(54, ((size + 8) / 9) * 9));
        this.inventory = Bukkit.createInventory(this, safeSize, ColorUtil.colorize(title));
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public EconomyGui setItem(int slot, ItemStack item, Consumer<InventoryClickEvent> handler) {
        if (slot >= 0 && slot < inventory.getSize()) {
            inventory.setItem(slot, item);
            if (handler != null) {
                actions.put(slot, handler);
            } else {
                actions.remove(slot);
            }
        }
        return this;
    }

    public EconomyGui setItem(int slot, ItemStack item) {
        return setItem(slot, item, null);
    }

    public EconomyGui fill(ItemStack filler) {
        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, filler);
            }
        }
        return this;
    }

    public EconomyGui setOnClose(Consumer<InventoryCloseEvent> onClose) {
        this.onClose = onClose;
        return this;
    }

    public EconomyGui setAllowPlayerItemInteraction(boolean allow) {
        this.allowPlayerItemInteraction = allow;
        return this;
    }

    public boolean isAllowPlayerItemInteraction() {
        return allowPlayerItemInteraction;
    }

    public void handleClick(InventoryClickEvent event) {
        if (!allowPlayerItemInteraction) {
            event.setCancelled(true);
        }
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(inventory)) {
            return;
        }
        Consumer<InventoryClickEvent> action = actions.get(event.getSlot());
        if (action != null) {
            event.setCancelled(true);
            action.accept(event);
        }
    }

    public void handleClose(InventoryCloseEvent event) {
        if (onClose != null) {
            onClose.accept(event);
        }
    }

    public void open(Player player) {
        if (player != null) {
            player.openInventory(inventory);
        }
    }
}
