package com.economycore.hook;

import com.economycore.gui.EconomyGui;
import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetSlot;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWindowItems;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Isolated PacketEvents listener that injects live Worth lore (including Shulker Box
 * contents and dynamic pricing) into outgoing SET_SLOT and WINDOW_ITEMS packets.
 */
final class PacketEventsWorthListener extends PacketListenerAbstract {

    private final PacketEventsWorthHook hook;
    private PacketListenerCommon registered;

    PacketEventsWorthListener(PacketEventsWorthHook hook) {
        super(PacketListenerPriority.NORMAL);
        this.hook = hook;
    }

    void register() {
        this.registered = PacketEvents.getAPI().getEventManager().registerListener(this);
    }

    void unregister() {
        if (this.registered != null) {
            PacketEvents.getAPI().getEventManager().unregisterListener(this.registered);
            this.registered = null;
        }
    }

    /**
     * Sends packet-only timer updates for Amethyst tools in NON-held inventory slots
     * (never touches the player's currently held hotbar slot while in the world,
     * so mining/hand animation never resets!).
     * When a container/inventory GUI is open, heldSlot IS updated so hovering inside
     * any GUI shows the live ticking countdown.
     */
    void sendNonHeldAmethystUpdates(Player player) {
        if (player == null || !player.isOnline()) return;
        try {
            int heldSlot = player.getInventory().getHeldItemSlot();
            org.bukkit.inventory.Inventory top = com.economycore.compat.CompatUtil.getTopInventory(player);
            boolean containerOpen = top != null && top.getType() != org.bukkit.event.inventory.InventoryType.CRAFTING;
            ItemStack[] contents = player.getInventory().getContents();
            for (int i = 0; i < contents.length; i++) {
                // Skip currently held hotbar slot when no container GUI is open so pickaxe NEVER bobs!
                if (i == heldSlot && !containerOpen) continue;
                ItemStack item = contents[i];
                if (item == null || item.getType().isAir()) continue;
                if (!hook.isAmethystTool(item)) continue;

                ItemStack clone = item.clone();
                if (!hook.refreshAmethystTimer(clone)) continue;
                String worthLine = hook.formatWorthLine(player, clone);
                if (worthLine != null && !worthLine.isEmpty()) {
                    appendWorthLineIfMissing(clone, worthLine);
                }
                int packetSlot = toPlayerInventoryPacketSlot(i);
                if (packetSlot < 0) continue;
                com.github.retrooper.packetevents.protocol.item.ItemStack peItem = SpigotConversionUtil.fromBukkitItemStack(clone);
                WrapperPlayServerSetSlot pkt = new WrapperPlayServerSetSlot(0, 0, packetSlot, peItem);
                PacketEvents.getAPI().getPlayerManager().sendPacket(player, pkt);
            }
        } catch (Throwable ignored) {
        }
    }

    private int toPlayerInventoryPacketSlot(int bukkitIndex) {
        if (bukkitIndex >= 0 && bukkitIndex <= 8) return 36 + bukkitIndex;   // hotbar
        if (bukkitIndex >= 9 && bukkitIndex <= 35) return bukkitIndex;       // main inventory
        if (bukkitIndex == 40) return 45;                                    // offhand
        return -1;
    }

    private void appendWorthLineIfMissing(ItemStack clone, String worthLine) {
        ItemMeta meta = clone.getItemMeta();
        if (meta == null) return;
        String plainPrefix = hook.getWorthPlainPrefix();
        List<String> lore = meta.hasLore() && meta.getLore() != null
                ? new ArrayList<>(meta.getLore())
                : new ArrayList<>();
        for (String existing : lore) {
            String stripped = ChatColor.stripColor(existing);
            if (stripped != null && stripped.startsWith(plainPrefix)) {
                return;
            }
        }
        lore.add(worthLine);
        meta.setLore(lore);
        clone.setItemMeta(meta);
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPacketType() != PacketType.Play.Server.SET_SLOT
                && event.getPacketType() != PacketType.Play.Server.WINDOW_ITEMS) {
            return;
        }
        Object rawPlayer = event.getPlayer();
        if (!(rawPlayer instanceof Player player)) {
            return;
        }
        if (shouldSkipWindow(player)) {
            return;
        }

        if (event.getPacketType() == PacketType.Play.Server.SET_SLOT) {
            WrapperPlayServerSetSlot wrapper = new WrapperPlayServerSetSlot(event);
            com.github.retrooper.packetevents.protocol.item.ItemStack peItem = wrapper.getItem();
            com.github.retrooper.packetevents.protocol.item.ItemStack updated = injectIfNeeded(player, peItem);
            if (updated != null) {
                wrapper.setItem(updated);
                event.markForReEncode(true);
            }
        } else {
            WrapperPlayServerWindowItems wrapper = new WrapperPlayServerWindowItems(event);
            List<com.github.retrooper.packetevents.protocol.item.ItemStack> items = wrapper.getItems();
            if (items == null || items.isEmpty()) {
                return;
            }
            boolean changed = false;
            List<com.github.retrooper.packetevents.protocol.item.ItemStack> newList = new ArrayList<>(items.size());
            for (com.github.retrooper.packetevents.protocol.item.ItemStack peItem : items) {
                com.github.retrooper.packetevents.protocol.item.ItemStack updated = injectIfNeeded(player, peItem);
                if (updated != null) {
                    newList.add(updated);
                    changed = true;
                } else {
                    newList.add(peItem);
                }
            }
            if (changed) {
                wrapper.setItems(newList);
                event.markForReEncode(true);
            }
        }
    }

    private boolean shouldSkipWindow(Player player) {
        try {
            org.bukkit.inventory.Inventory top = com.economycore.compat.CompatUtil.getTopInventory(player);
            InventoryHolder holder = top != null ? top.getHolder() : null;
            if (holder instanceof EconomyGui gui && !gui.isAllowPlayerItemInteraction()) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private com.github.retrooper.packetevents.protocol.item.ItemStack injectIfNeeded(
            Player player, com.github.retrooper.packetevents.protocol.item.ItemStack peItem) {
        if (peItem == null || peItem.isEmpty()) {
            return null;
        }
        try {
            ItemStack bukkit = SpigotConversionUtil.toBukkitItemStack(peItem);
            if (bukkit == null || bukkit.getType().isAir()) {
                return null;
            }
            ItemStack clone = bukkit.clone();
            boolean timerUpdated = hook.refreshAmethystTimer(clone);
            String worthLine = hook.formatWorthLine(player, clone);
            if ((worthLine == null || worthLine.isEmpty()) && !timerUpdated) {
                return null;
            }
            if (worthLine != null && !worthLine.isEmpty()) {
                ItemMeta meta = clone.getItemMeta();
                if (meta != null) {
                    String plainPrefix = hook.getWorthPlainPrefix();
                    List<String> lore = meta.hasLore() && meta.getLore() != null
                            ? new ArrayList<>(meta.getLore())
                            : new ArrayList<>();
                    boolean alreadyHasWorth = false;
                    for (String existing : lore) {
                        String stripped = ChatColor.stripColor(existing);
                        if (stripped != null && stripped.startsWith(plainPrefix)) {
                            alreadyHasWorth = true;
                            break;
                        }
                    }
                    if (!alreadyHasWorth) {
                        lore.add(worthLine);
                        meta.setLore(lore);
                        clone.setItemMeta(meta);
                    } else if (!timerUpdated) {
                        return null;
                    }
                }
            }
            return SpigotConversionUtil.fromBukkitItemStack(clone);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
