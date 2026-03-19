package dev.gthebest.aGunlukOdul.listener;

import dev.gthebest.aGunlukOdul.AGunlukOdul;
import dev.gthebest.aGunlukOdul.model.PlayerRewardData;
import dev.gthebest.aGunlukOdul.service.PlayerDataStore;
import dev.gthebest.aGunlukOdul.service.RewardService;
import dev.gthebest.aGunlukOdul.util.MessageUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public final class PlayerNotifyListener implements Listener {

    private final AGunlukOdul plugin;
    private final RewardService rewardService;
    private final PlayerDataStore playerDataStore;

    public PlayerNotifyListener(AGunlukOdul plugin, RewardService rewardService, PlayerDataStore playerDataStore) {
        this.plugin = plugin;
        this.rewardService = rewardService;
        this.playerDataStore = playerDataStore;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!plugin.getConfig().getBoolean("notifications.join-ready-actionbar.enabled", true)) {
            return;
        }

        Player player = event.getPlayer();
        PlayerRewardData data = playerDataStore.get(player.getUniqueId());
        if (!rewardService.canClaim(data)) {
            return;
        }

        long delay = Math.max(0L, plugin.getConfig().getLong("notifications.join-ready-actionbar.delay-ticks", 40L));
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }
            player.sendActionBar(MessageUtil.component(
                    MessageUtil.get(plugin, "notifications.join-ready-actionbar.message", "&#22FF00Gunluk odulun hazir. &#FFFFFF/gunlukodul")
            ));
        }, delay);
    }
}
