package com.economycore.listener;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import com.economycore.gui.EconomyGui;
import com.economycore.gui.ItemBuilder;
import com.economycore.manager.ShopChestManager;
import com.economycore.model.ShopChestData;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Handles right-click purchasing from admin Shop Chests and protects them from non-admin breaking.
 */
public final class ShopChestListener implements Listener {

    private final ShopChestManager shopChestManager;
    private final LanguageManager lang;
    private final SoundManager sound;

    public ShopChestListener(ShopChestManager shopChestManager, LanguageManager lang, SoundManager sound) {
        this.shopChestManager = shopChestManager;
        this.lang = lang;
        this.sound = sound;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        ShopChestData chest = shopChestManager.getAt(event.getClickedBlock().getLocation());
        if (chest == null) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        sound.play(player, "MENUS.OPEN");
        openPurchaseGui(player, chest, 1);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        ShopChestData chest = shopChestManager.getAt(event.getBlock().getLocation());
        if (chest == null) return;
        if (!event.getPlayer().hasPermission("economy.admin")) {
            event.setCancelled(true);
            sound.play(event.getPlayer(), "COMMANDS.ERROR");
            lang.send(event.getPlayer(), "GENERAL.NO-PERMISSION");
            return;
        }
        shopChestManager.deleteAt(event.getBlock().getLocation());
        event.getPlayer().sendMessage(ColorUtil.colorize("&7Removed shop chest &b" + chest.getId() + "&7."));
    }

    private void openPurchaseGui(Player player, ShopChestData chest, int quantity) {
        int qty = Math.max(1, Math.min(64, quantity));
        boolean isShard = chest.getCurrency().equalsIgnoreCase("SHARD");
        double total = chest.getPrice() * qty;
        EconomyGui gui = new EconomyGui(27, lang.get(player, "GUI.CONFIRM-TITLE"));

        String priceLine = isShard
                ? "&f" + ColorUtil.toSmallCaps("buy price:") + " &5" + NumberFormatUtil.formatCommas(total) + "x &lShards"
                : "&f" + ColorUtil.toSmallCaps("buy price:") + " &a$" + NumberFormatUtil.formatCommas(total);

        ItemStack display = new ItemBuilder(chest.getItem())
                .addLore("", priceLine, "&7Quantity: &f" + qty)
                .build();
        display.setAmount(Math.min(64, qty));

        gui.setItem(9, new ItemBuilder(Material.RED_STAINED_GLASS_PANE, 64).name("&c" + ColorUtil.toSmallCaps("remove 64")).build(),
                e -> {
                    sound.play(player, "MENUS.BUTTON-CLICK");
                    openPurchaseGui(player, chest, 1);
                });
        gui.setItem(10, new ItemBuilder(Material.RED_STAINED_GLASS_PANE, 10).name("&c" + ColorUtil.toSmallCaps("remove 10")).build(),
                e -> {
                    sound.play(player, "MENUS.BUTTON-CLICK");
                    openPurchaseGui(player, chest, Math.max(1, qty - 10));
                });
        gui.setItem(11, new ItemBuilder(Material.RED_STAINED_GLASS_PANE, 1).name("&c" + ColorUtil.toSmallCaps("remove 1")).build(),
                e -> {
                    sound.play(player, "MENUS.BUTTON-CLICK");
                    openPurchaseGui(player, chest, Math.max(1, qty - 1));
                });
        gui.setItem(13, display);
        gui.setItem(15, new ItemBuilder(Material.LIME_STAINED_GLASS_PANE, 1).name("&a" + ColorUtil.toSmallCaps("add 1")).build(),
                e -> {
                    sound.play(player, "MENUS.BUTTON-CLICK");
                    openPurchaseGui(player, chest, Math.min(64, qty + 1));
                });
        gui.setItem(16, new ItemBuilder(Material.LIME_STAINED_GLASS_PANE, 10).name("&a" + ColorUtil.toSmallCaps("add 10")).build(),
                e -> {
                    sound.play(player, "MENUS.BUTTON-CLICK");
                    openPurchaseGui(player, chest, Math.min(64, qty + 10));
                });
        gui.setItem(17, new ItemBuilder(Material.LIME_STAINED_GLASS_PANE, 64).name("&a" + ColorUtil.toSmallCaps("set to 64")).build(),
                e -> {
                    sound.play(player, "MENUS.BUTTON-CLICK");
                    openPurchaseGui(player, chest, 64);
                });

        gui.setItem(21, ItemBuilder.cancelPane("&c" + lang.get(player, "GUI.CANCEL"), lang.get(player, "GUI.CLICK-CANCEL")), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            player.closeInventory();
        });
        gui.setItem(23, ItemBuilder.confirmPane("&a" + lang.get(player, "GUI.CONFIRM"), lang.get(player, "GUI.CLICK-CONFIRM")), e -> {
            shopChestManager.purchase(player, chest, qty);
            openPurchaseGui(player, chest, qty);
        });
        gui.open(player);
    }
}
