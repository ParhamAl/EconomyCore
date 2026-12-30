package com.economycore.gui;

import com.economycore.compat.CompatUtil;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class GuiListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        Inventory top = CompatUtil.getTopInventory(event);
        InventoryHolder holder = top != null ? top.getHolder() : null;
        if (holder instanceof EconomyGui gui) {
            gui.handleClick(event);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        Inventory top = CompatUtil.getTopInventory(event);
        InventoryHolder holder = top != null ? top.getHolder() : null;
        if (holder instanceof EconomyGui gui && !gui.isAllowPlayerItemInteraction()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof EconomyGui gui) {
            gui.handleClose(event);
        }
    }
}
