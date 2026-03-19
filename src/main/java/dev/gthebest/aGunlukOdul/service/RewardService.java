package dev.gthebest.aGunlukOdul.service;

import dev.gthebest.aGunlukOdul.AGunlukOdul;
import dev.gthebest.aGunlukOdul.model.PlayerRewardData;
import dev.gthebest.aGunlukOdul.model.Reward;
import dev.gthebest.aGunlukOdul.util.ItemConfigUtil;
import dev.gthebest.aGunlukOdul.util.MessageUtil;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class RewardService {

    private final AGunlukOdul plugin;
    private final Map<Integer, Reward> rewards = new HashMap<>();
    private long claimIntervalSeconds;
    private long streakResetSeconds;

    public RewardService(AGunlukOdul plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        rewards.clear();
        claimIntervalSeconds = plugin.getConfig().getLong("settings.claim-interval-hours", 24L) * 3600L;
        streakResetSeconds = plugin.getConfig().getLong("settings.streak-reset-hours", 48L) * 3600L;

        ConfigurationSection section = plugin.getRewardsConfig().getConfigurationSection("rewards");
        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            int day;
            try {
                day = Integer.parseInt(key);
            } catch (NumberFormatException exception) {
                continue;
            }

            List<String> commands = new ArrayList<>(section.getStringList(key + ".commands"));
            List<ItemStack> items = new ArrayList<>();
            ConfigurationSection itemsSection = section.getConfigurationSection(key + ".items");
            if (itemsSection != null) {
                for (String itemKey : itemsSection.getKeys(false)) {
                    ConfigurationSection itemSection = itemsSection.getConfigurationSection(itemKey);
                    if (itemSection != null) {
                        items.add(ItemConfigUtil.fromSection(itemSection));
                    }
                }
            }

            rewards.put(day, new Reward(day, commands, items));
        }
    }

    public Optional<Reward> getReward(int day) {
        return Optional.ofNullable(rewards.get(day));
    }

    public int getRewardCount() {
        return rewards.size();
    }

    public boolean canClaim(PlayerRewardData data) {
        if (data.lastClaimEpochSecond() == 0L) {
            return true;
        }
        long elapsed = Instant.now().getEpochSecond() - data.lastClaimEpochSecond();
        return elapsed >= claimIntervalSeconds;
    }

    public long getRemainingSeconds(PlayerRewardData data) {
        if (data.lastClaimEpochSecond() == 0L) {
            return 0L;
        }
        long elapsed = Instant.now().getEpochSecond() - data.lastClaimEpochSecond();
        return Math.max(0L, claimIntervalSeconds - elapsed);
    }

    public int getCurrentRewardDay(PlayerRewardData data) {
        int rewardCount = Math.max(1, rewards.size());
        return (data.streak() % rewardCount) + 1;
    }

    public Reward claim(Player player, PlayerDataStore playerDataStore) {
        if (rewards.isEmpty()) {
            player.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.no-rewards-configured", "&cNo rewards configured.")));
            return null;
        }

        PlayerRewardData data = playerDataStore.get(player.getUniqueId());
        if (!canClaim(data)) {
            player.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.claim-not-ready", "&cReward is not ready. Remaining: &f%remaining%")
                    .replace("%remaining%", MessageUtil.formatDuration(getRemainingSeconds(data)))));
            return null;
        }

        long now = Instant.now().getEpochSecond();
        int newStreak = calculateNextStreak(data, now);
        int rewardDay = ((newStreak - 1) % rewards.size()) + 1;
        Reward reward = rewards.get(rewardDay);
        if (reward == null) {
            reward = rewards.entrySet().stream().min(Comparator.comparingInt(Map.Entry::getKey)).map(Map.Entry::getValue).orElse(null);
        }
        if (reward == null) {
            player.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.reward-not-found", "&cReward not found.")));
            return null;
        }

        for (ItemStack item : reward.items()) {
            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(item.clone());
            leftovers.values().forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
        }

        for (String command : reward.commands()) {
            String parsed = command
                    .replace("%player%", player.getName())
                    .replace("%uuid%", player.getUniqueId().toString())
                    .replace("%streak%", String.valueOf(newStreak))
                    .replace("%day%", String.valueOf(reward.day()));
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
        }

        playerDataStore.set(player.getUniqueId(), new PlayerRewardData(now, newStreak));
        player.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.claim-success", "&aDaily reward claimed. Day: &f%day% &a| Streak: &f%streak%")
                .replace("%day%", String.valueOf(reward.day()))
                .replace("%streak%", String.valueOf(newStreak))));
        sendClaimNotifications(player, reward, newStreak);
        return reward;
    }

    private void sendClaimNotifications(Player player, Reward reward, int newStreak) {
        if (plugin.getConfig().getBoolean("notifications.claim-actionbar.enabled", true)) {
            String actionbar = MessageUtil.get(plugin, "notifications.claim-actionbar.message", "&#22FF00Daily reward claimed: &#FFFFFF%day%")
                    .replace("%day%", String.valueOf(reward.day()))
                    .replace("%streak%", String.valueOf(newStreak));
            player.sendActionBar(MessageUtil.component(actionbar));
        }

        if (plugin.getConfig().getBoolean("notifications.claim-title.enabled", true)) {
            String title = MessageUtil.get(plugin, "notifications.claim-title.title", "&#22FF00Daily Reward")
                    .replace("%day%", String.valueOf(reward.day()))
                    .replace("%streak%", String.valueOf(newStreak));
            String subtitle = MessageUtil.get(plugin, "notifications.claim-title.subtitle", "&#FFFFFF%day%. day reward claimed")
                    .replace("%day%", String.valueOf(reward.day()))
                    .replace("%streak%", String.valueOf(newStreak));
            int fadeIn = plugin.getConfig().getInt("notifications.claim-title.fade-in", 10);
            int stay = plugin.getConfig().getInt("notifications.claim-title.stay", 50);
            int fadeOut = plugin.getConfig().getInt("notifications.claim-title.fade-out", 10);

            player.showTitle(Title.title(
                    MessageUtil.component(title),
                    MessageUtil.component(subtitle),
                    Title.Times.times(
                            Duration.ofMillis(fadeIn * 50L),
                            Duration.ofMillis(stay * 50L),
                            Duration.ofMillis(fadeOut * 50L)
                    )
            ));
        }

        if (plugin.getConfig().getBoolean("notifications.claim-sound.enabled", true)) {
            String soundName = plugin.getConfig().getString("notifications.claim-sound.sound", "ENTITY_PLAYER_LEVELUP");
            Sound sound;
            try {
                sound = Sound.valueOf(soundName.toUpperCase());
            } catch (IllegalArgumentException exception) {
                sound = Sound.ENTITY_PLAYER_LEVELUP;
            }
            float volume = (float) plugin.getConfig().getDouble("notifications.claim-sound.volume", 1.0D);
            float pitch = (float) plugin.getConfig().getDouble("notifications.claim-sound.pitch", 1.0D);
            player.playSound(player.getLocation(), sound, volume, pitch);
        }
    }

    private int calculateNextStreak(PlayerRewardData data, long now) {
        if (data.lastClaimEpochSecond() == 0L) {
            return 1;
        }

        long elapsed = now - data.lastClaimEpochSecond();
        if (elapsed > streakResetSeconds) {
            return 1;
        }
        return data.streak() + 1;
    }
}
