package dev.gthebest.aGunlukOdul.listener;

import dev.gthebest.aGunlukOdul.gui.DailyRewardMenu;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public final class MenuListener implements Listener {

    private final DailyRewardMenu dailyRewardMenu;

    public MenuListener(DailyRewardMenu dailyRewardMenu) {
        this.dailyRewardMenu = dailyRewardMenu;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!dailyRewardMenu.isMenu(event.getInventory())) {
            return;
        }

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        dailyRewardMenu.handleClick(player, event.getRawSlot());
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (dailyRewardMenu.isMenu(event.getInventory())) {
            event.setCancelled(true);
        }
    }
}
