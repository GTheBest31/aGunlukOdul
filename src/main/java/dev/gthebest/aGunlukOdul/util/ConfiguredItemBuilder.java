package dev.gthebest.aGunlukOdul.util;

import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class ConfiguredItemBuilder {

    private ConfiguredItemBuilder() {
    }

    public static ItemStack build(ConfigurationSection section, Map<String, String> placeholders, Material fallbackMaterial) {
        Material material = fallbackMaterial;
        String materialName = section.getString("material");
        if (materialName != null) {
            Material parsed = Material.matchMaterial(materialName);
            if (parsed != null) {
                material = parsed;
            }
        }

        int amount = Math.max(1, section.getInt("amount", 1));
        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();

        if (section.contains("name")) {
            meta.setDisplayName(apply(MessageUtil.color(section.getString("name")), placeholders));
        }
        if (section.contains("lore")) {
            List<String> lore = section.getStringList("lore").stream()
                    .map(MessageUtil::color)
                    .map(line -> apply(line, placeholders))
                    .toList();
            meta.setLore(lore);
        }
        if (section.getBoolean("glow", false)) {
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        item.setItemMeta(meta);
        return item;
    }

    public static String apply(String text, Map<String, String> placeholders) {
        String result = text;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace(entry.getKey(), entry.getValue());
        }
        return result;
    }
}
