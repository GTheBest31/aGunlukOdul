package dev.gthebest.aGunlukOdul.command;

import dev.gthebest.aGunlukOdul.AGunlukOdul;
import dev.gthebest.aGunlukOdul.gui.DailyRewardMenu;
import dev.gthebest.aGunlukOdul.model.Reward;
import dev.gthebest.aGunlukOdul.service.PlayerDataStore;
import dev.gthebest.aGunlukOdul.service.RewardService;
import dev.gthebest.aGunlukOdul.util.MessageUtil;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class DailyRewardCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("open", "claim", "reload", "reset");

    private final AGunlukOdul plugin;
    private final RewardService rewardService;
    private final PlayerDataStore playerDataStore;
    private final DailyRewardMenu dailyRewardMenu;

    public DailyRewardCommand(
            AGunlukOdul plugin,
            RewardService rewardService,
            PlayerDataStore playerDataStore,
            DailyRewardMenu dailyRewardMenu
    ) {
        this.plugin = plugin;
        this.rewardService = rewardService;
        this.playerDataStore = playerDataStore;
        this.dailyRewardMenu = dailyRewardMenu;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(MessageUtil.get(plugin, "messages.only-player", "&cThis command is for players only."));
                return true;
            }
            dailyRewardMenu.open(player);
            return true;
        }

        String subcommand = args[0].toLowerCase(Locale.ROOT);
        switch (subcommand) {
            case "open" -> handleOpen(sender, args);
            case "claim" -> handleClaim(sender);
            case "reload" -> handleReload(sender);
            case "reset" -> handleReset(sender, args);
            default -> sender.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.unknown-subcommand", "&cUnknown subcommand.")));
        }
        return true;
    }

    private void handleOpen(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player) && args.length < 2) {
            sender.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.console-needs-player", "&cSpecify a player from console.")));
            return;
        }

        Player target;
        if (args.length >= 2) {
            target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.player-not-found", "&cPlayer not found.")));
                return;
            }
        } else {
            target = (Player) sender;
        }

        if (!sender.hasPermission("agunlukodul.open.others") && sender != target) {
            sender.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.no-permission", "&cNo permission.")));
            return;
        }

        dailyRewardMenu.open(target);
        if (sender != target) {
            sender.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.menu-opened-other", "&aMenu opened for &f%player%").replace("%player%", target.getName())));
        }
    }

    private void handleClaim(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageUtil.get(plugin, "messages.only-player", "&cThis command is for players only."));
            return;
        }

        Reward reward = rewardService.claim(player, playerDataStore);
        if (reward != null) {
            dailyRewardMenu.open(player);
        }
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("agunlukodul.admin")) {
            sender.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.no-permission", "&cNo permission.")));
            return;
        }

        plugin.reloadPlugin();
        sender.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.reload-success", "&aConfiguration reloaded.")));
    }

    private void handleReset(CommandSender sender, String[] args) {
        if (!sender.hasPermission("agunlukodul.admin")) {
            sender.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.no-permission", "&cNo permission.")));
            return;
        }

        if (args.length < 2) {
            sender.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.usage-reset", "&cUsage: /dailyreward reset <player>")));
            return;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.player-not-found", "&cPlayer not found.")));
            return;
        }

        playerDataStore.reset(target.getUniqueId());
        sender.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.reset-success", "&aData reset for &f%player%").replace("%player%", target.getName())));
        target.sendMessage(MessageUtil.prefixed(plugin, MessageUtil.get(plugin, "messages.reset-notify", "&eYour daily reward data has been reset.")));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return SUBCOMMANDS.stream().filter(it -> it.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && List.of("open", "reset").contains(args[0].toLowerCase(Locale.ROOT))) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).filter(it -> it.startsWith(args[1])).toList();
        }
        return Collections.emptyList();
    }
}
