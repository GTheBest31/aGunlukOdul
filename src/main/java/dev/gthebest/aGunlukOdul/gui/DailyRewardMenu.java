package dev.gthebest.aGunlukOdul.gui;

import dev.gthebest.aGunlukOdul.AGunlukOdul;
import dev.gthebest.aGunlukOdul.model.PlayerRewardData;
import dev.gthebest.aGunlukOdul.model.Reward;
import dev.gthebest.aGunlukOdul.service.PlayerDataStore;
import dev.gthebest.aGunlukOdul.service.RewardService;
import dev.gthebest.aGunlukOdul.util.ConfiguredItemBuilder;
import dev.gthebest.aGunlukOdul.util.MessageUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class DailyRewardMenu {

    private final AGunlukOdul plugin;
    private final RewardService rewardService;
    private final PlayerDataStore playerDataStore;
    private String title;
    private int size;
    private List<Integer> rewardSlots;

    public DailyRewardMenu(AGunlukOdul plugin, RewardService rewardService, PlayerDataStore playerDataStore) {
        this.plugin = plugin;
        this.rewardService = rewardService;
        this.playerDataStore = playerDataStore;
        reload();
    }

    public void reload() {
        this.title = MessageUtil.get(plugin, "menu.title", "&8Gunluk Odul");
        this.size = normalizeSize(plugin.getConfig().getInt("menu.size", 27));
        this.rewardSlots = plugin.getConfig().getIntegerList("menu.reward-slots");
        if (rewardSlots.isEmpty()) {
            this.rewardSlots = List.of(9, 10, 11, 12, 13, 14, 15);
        }
    }

    public void open(Player player) {
        Inventory inventory = Bukkit.createInventory(new DailyRewardMenuHolder(), size, title);
        PlayerRewardData data = playerDataStore.get(player.getUniqueId());
        int currentDay = rewardService.getCurrentRewardDay(data);

        renderBackground(inventory);
        renderStaticItems(inventory, data, currentDay);
        renderRewards(inventory, data, currentDay);
        player.openInventory(inventory);
    }

    public boolean isMenu(Inventory inventory) {
        return inventory.getHolder() instanceof DailyRewardMenuHolder;
    }

    public void handleClick(Player player, int slot) {
        for (int index = 0; index < rewardSlots.size(); index++) {
            if (rewardSlots.get(index) != slot) {
                continue;
            }

            int clickedDay = index + 1;
            PlayerRewardData data = playerDataStore.get(player.getUniqueId());
            int currentDay = rewardService.getCurrentRewardDay(data);
            if (clickedDay == currentDay) {
                Reward reward = rewardService.claim(player, playerDataStore);
                if (reward != null) {
                    open(player);
                }
            } else {
                player.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.menu-click-blocked", "&cBu gune henuz tiklayamazsin.")));
            }
            return;
        }
    }

    private void renderBackground(Inventory inventory) {
        ConfigurationSection filler = plugin.getConfig().getConfigurationSection("menu.items.filler");
        if (filler == null) {
            return;
        }

        ItemStack fillerItem = buildItem(filler, null, 0, "none", 0L);
        if (filler.getBoolean("fill-empty", true)) {
            for (int slot = 0; slot < inventory.getSize(); slot++) {
                if (inventory.getItem(slot) == null) {
                    inventory.setItem(slot, fillerItem);
                }
            }
        }

        for (int slot : filler.getIntegerList("slots")) {
            if (isValidSlot(slot)) {
                inventory.setItem(slot, fillerItem);
            }
        }
    }

    private void renderStaticItems(Inventory inventory, PlayerRewardData data, int currentDay) {
        ConfigurationSection staticItems = plugin.getConfig().getConfigurationSection("menu.static-items");
        if (staticItems == null) {
            return;
        }

        for (String key : staticItems.getKeys(false)) {
            ConfigurationSection itemSection = staticItems.getConfigurationSection(key);
            if (itemSection == null) {
                continue;
            }
            ItemStack item = buildItem(itemSection, null, currentDay, "none", rewardService.getRemainingSeconds(data));
            for (int slot : itemSection.getIntegerList("slots")) {
                if (isValidSlot(slot)) {
                    inventory.setItem(slot, item);
                }
            }
        }
    }

    private void renderRewards(Inventory inventory, PlayerRewardData data, int currentDay) {
        for (int index = 0; index < rewardSlots.size(); index++) {
            int day = index + 1;
            int slot = rewardSlots.get(index);
            if (!isValidSlot(slot)) {
                continue;
            }

            Reward reward = rewardService.getReward(day).orElse(null);
            String statusKey = resolveStatusKey(day, currentDay, data);
            inventory.setItem(slot, buildRewardItem(day, reward, statusKey, rewardService.getRemainingSeconds(data)));
        }
    }

    private ItemStack buildRewardItem(int day, Reward reward, String statusKey, long remaining) {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("menu.reward-item.states." + statusKey);
        if (section == null) {
            section = plugin.getConfig().getConfigurationSection("menu.reward-item");
        }
        return buildItem(section, reward, day, MessageUtil.get(plugin, "menu.text.status." + statusKey, statusKey), remaining);
    }

    private ItemStack buildItem(ConfigurationSection section, Reward reward, int day, String status, long remaining) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("%day%", String.valueOf(day));
        placeholders.put("%status%", status);
        placeholders.put("%remaining%", MessageUtil.formatDuration(remaining));
        placeholders.put("%commands%", String.valueOf(reward == null ? 0 : reward.commands().size()));
        placeholders.put("%items%", String.valueOf(reward == null ? 0 : reward.items().size()));
        placeholders.put("%streak%", String.valueOf(Math.max(0, day)));
        return ConfiguredItemBuilder.build(section, placeholders, Material.CHEST_MINECART);
    }

    private String resolveStatusKey(int day, int currentDay, PlayerRewardData data) {
        if (day < currentDay || (currentDay == 1 && data.streak() >= rewardService.getRewardCount())) {
            return "claimed";
        }
        if (day == currentDay && rewardService.canClaim(data)) {
            return "available";
        }
        if (day == currentDay) {
            return "waiting";
        }
        return "locked";
    }

    private boolean isValidSlot(int slot) {
        return slot >= 0 && slot < size;
    }

    private int normalizeSize(int raw) {
        if (raw < 9) {
            return 9;
        }
        int normalized = ((raw + 8) / 9) * 9;
        return Math.min(normalized, 54);
    }
}
