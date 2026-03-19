package dev.gthebest.aGunlukOdul.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class ItemConfigUtil {

    private ItemConfigUtil() {
    }

    public static ItemStack fromSection(ConfigurationSection section) {
        Material material = Material.matchMaterial(section.getString("material", "STONE"));
        if (material == null) {
            material = Material.STONE;
        }

        ItemStack item = new ItemStack(material, Math.max(1, section.getInt("amount", 1)));
        ItemMeta meta = item.getItemMeta();

        if (section.contains("name")) {
            meta.setDisplayName(MessageUtil.color(section.getString("name")));
        }
        if (section.contains("lore")) {
            meta.setLore(section.getStringList("lore").stream().map(MessageUtil::color).toList());
        }
        if (section.getBoolean("glow", false)) {
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }

        item.setItemMeta(meta);
        return item;
    }

    public static Map<String, Object> toMap(ItemStack item) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("material", item.getType().name());
        map.put("amount", item.getAmount());

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (meta.hasDisplayName()) {
                map.put("name", meta.getDisplayName());
            }
            if (meta.hasLore()) {
                map.put("lore", new ArrayList<>(meta.getLore()));
            }
            if (!meta.getEnchants().isEmpty()) {
                map.put("glow", true);
            }
        }

        return map;
    }
}
