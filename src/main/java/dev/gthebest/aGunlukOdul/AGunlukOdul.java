package dev.gthebest.aGunlukOdul;

import dev.gthebest.aGunlukOdul.command.DailyRewardCommand;
import dev.gthebest.aGunlukOdul.gui.DailyRewardMenu;
import dev.gthebest.aGunlukOdul.listener.MenuListener;
import dev.gthebest.aGunlukOdul.listener.PlayerNotifyListener;
import dev.gthebest.aGunlukOdul.placeholder.DailyRewardExpansion;
import dev.gthebest.aGunlukOdul.service.PlayerDataStore;
import dev.gthebest.aGunlukOdul.service.RewardService;
import java.io.File;
import java.io.IOException;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class AGunlukOdul extends JavaPlugin {

    private PlayerDataStore playerDataStore;
    private RewardService rewardService;
    private DailyRewardMenu dailyRewardMenu;
    private File rewardsFile;
    private FileConfiguration rewardsConfig;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResource("rewards.yml", false);
        loadRewardsConfig();

        this.playerDataStore = new PlayerDataStore(this);
        this.rewardService = new RewardService(this);
        this.dailyRewardMenu = new DailyRewardMenu(this, rewardService, playerDataStore);

        PluginCommand command = getCommand("dailyreward");
        if (command == null) {
            throw new IllegalStateException("dailyreward command is missing from plugin.yml");
        }

        DailyRewardCommand executor = new DailyRewardCommand(this, rewardService, playerDataStore, dailyRewardMenu);
        command.setExecutor(executor);
        command.setTabCompleter(executor);

        getServer().getPluginManager().registerEvents(new MenuListener(dailyRewardMenu), this);
        getServer().getPluginManager().registerEvents(new PlayerNotifyListener(this, rewardService, playerDataStore), this);

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new DailyRewardExpansion(this, rewardService, playerDataStore).register();
        }
    }

    @Override
    public void onDisable() {
        if (playerDataStore != null) {
            playerDataStore.save();
            playerDataStore.close();
        }
    }

    public void reloadPlugin() {
        reloadConfig();
        loadRewardsConfig();
        rewardService.reload();
        dailyRewardMenu.reload();
    }

    public FileConfiguration getRewardsConfig() {
        return rewardsConfig;
    }

    public void saveRewardsConfig() {
        try {
            rewardsConfig.save(rewardsFile);
        } catch (IOException exception) {
            getLogger().warning("rewards.yml could not be saved: " + exception.getMessage());
        }
    }

    private void loadRewardsConfig() {
        rewardsFile = new File(getDataFolder(), "rewards.yml");
        rewardsConfig = YamlConfiguration.loadConfiguration(rewardsFile);
    }
}
