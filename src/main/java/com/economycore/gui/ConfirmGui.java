package com.economycore.gui;

import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Reusable 27-slot DonutSMP confirmation menu (red pane slot 11, center item slot 13, lime pane slot 15).
 */
public final class ConfirmGui {

    private ConfirmGui() {
    }

    public static void open(Player player, String title, ItemStack centerItem,
                            LanguageManager lang, SoundManager sound,
                            Runnable onConfirm, Runnable onCancel) {
        EconomyGui gui = new EconomyGui(27, title);
        gui.setItem(11, ItemBuilder.cancelPane("&#FC0000" + lang.get(player, "GUI.CANCEL"),
                lang.get(player, "GUI.CLICK-CANCEL")), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            if (onCancel != null) onCancel.run();
            else player.closeInventory();
        });
        if (centerItem != null) {
            gui.setItem(13, centerItem);
        }
        gui.setItem(15, ItemBuilder.confirmPane("&#00FC00" + lang.get(player, "GUI.CONFIRM"),
                lang.get(player, "GUI.CLICK-CONFIRM")), e -> {
            sound.play(player, "MENUS.BUTTON-CLICK");
            if (onConfirm != null) onConfirm.run();
            else player.closeInventory();
        });
        gui.open(player);
    }
}
