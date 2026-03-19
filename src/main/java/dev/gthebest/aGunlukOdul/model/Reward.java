package dev.gthebest.aGunlukOdul.model;

import java.util.List;
import org.bukkit.inventory.ItemStack;

public record Reward(int day, List<String> commands, List<ItemStack> items) {
}
