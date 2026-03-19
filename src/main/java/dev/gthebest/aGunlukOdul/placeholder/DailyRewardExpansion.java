package dev.gthebest.aGunlukOdul.placeholder;

import dev.gthebest.aGunlukOdul.AGunlukOdul;
import dev.gthebest.aGunlukOdul.model.PlayerRewardData;
import dev.gthebest.aGunlukOdul.service.PlayerDataStore;
import dev.gthebest.aGunlukOdul.service.RewardService;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class DailyRewardExpansion extends PlaceholderExpansion {

    private final AGunlukOdul plugin;
    private final RewardService rewardService;
    private final PlayerDataStore playerDataStore;

    public DailyRewardExpansion(AGunlukOdul plugin, RewardService rewardService, PlayerDataStore playerDataStore) {
        this.plugin = plugin;
        this.rewardService = rewardService;
        this.playerDataStore = playerDataStore;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "agunlukodul";
    }

    @Override
    public @NotNull String getAuthor() {
        return String.join(", ", plugin.getDescription().getAuthors());
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) {
            return "";
        }

        PlayerRewardData data = playerDataStore.get(player.getUniqueId());
        return switch (params.toLowerCase()) {
            case "streak" -> String.valueOf(data.streak());
            case "current_day" -> String.valueOf(rewardService.getCurrentRewardDay(data));
            case "can_claim" -> String.valueOf(rewardService.canClaim(data));
            case "remaining_seconds" -> String.valueOf(rewardService.getRemainingSeconds(data));
            case "remaining" -> dev.gthebest.aGunlukOdul.util.MessageUtil.formatDuration(rewardService.getRemainingSeconds(data));
            default -> null;
        };
    }
}
