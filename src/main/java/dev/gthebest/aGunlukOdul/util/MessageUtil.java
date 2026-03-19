package dev.gthebest.aGunlukOdul.util;

import dev.gthebest.aGunlukOdul.AGunlukOdul;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.ChatColor;

public final class MessageUtil {

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final LegacyComponentSerializer LEGACY_SERIALIZER = LegacyComponentSerializer.builder().hexColors().character('§').build();

    private MessageUtil() {
    }

    public static String color(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        Matcher matcher = HEX_PATTERN.matcher(text);
        StringBuilder builder = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(builder, net.md_5.bungee.api.ChatColor.of("#" + matcher.group(1)).toString());
        }
        matcher.appendTail(builder);
        return ChatColor.translateAlternateColorCodes('&', builder.toString());
    }

    public static String prefixed(AGunlukOdul plugin, String text) {
        return color(plugin.getConfig().getString("messages.prefix", "&6GunlukOdul &8> &r") + text);
    }

    public static String get(AGunlukOdul plugin, String path, String fallback) {
        return color(plugin.getConfig().getString(path, fallback));
    }

    public static List<String> getList(AGunlukOdul plugin, String path, List<String> fallback) {
        List<String> list = plugin.getConfig().getStringList(path);
        if (list.isEmpty()) {
            list = fallback;
        }
        return list.stream().map(MessageUtil::color).toList();
    }

    public static String formatDuration(long totalSeconds) {
        if (totalSeconds <= 0L) {
            return color("&#55ff88hazir");
        }

        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        return hours + "s " + minutes + "d " + seconds + "sn";
    }

    public static Component component(String text) {
        return LEGACY_SERIALIZER.deserialize(color(text));
    }
}
