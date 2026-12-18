package io.github.ytmine01.auction.currency;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Executes a datapack item modifier through the vanilla /item command.
 * The player's offhand is used as a temporary server-side scratch slot and is
 * restored in a finally block before this method returns.
 *
 * Must only be called on the primary server thread. The configured modifier
 * should be deterministic and must not depend on entity/location/random loot context.
 */
public final class ItemModifierExecutor {
    private static final Pattern RESOURCE_LOCATION =
            Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    public ItemStack apply(Player player, ItemStack input, String modifier) {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Item modifiers must be evaluated on the server thread.");
        }
        String key = modifier == null ? "" : modifier.trim().toLowerCase(Locale.ROOT);
        if (!RESOURCE_LOCATION.matcher(key).matches()) {
            throw new IllegalArgumentException("Invalid item modifier resource location: " + modifier);
        }

        ItemStack originalOffhand = player.getInventory().getItemInOffHand().clone();
        try {
            player.getInventory().setItemInOffHand(input.clone());
            String target = player.getName();
            boolean replaced = Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                    "minecraft:item replace entity " + target + " weapon.offhand with "
                            + input.getType().getKey().asString() + " " + input.getAmount());
            if (!replaced) {
                throw new IllegalStateException("Vanilla item replace command is unavailable.");
            }
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                    "minecraft:item modify entity " + target + " weapon.offhand " + key);
            ItemStack result = player.getInventory().getItemInOffHand();
            if (result == null || result.getType().isAir()) {
                throw new IllegalStateException("Item modifier produced an empty stack.");
            }
            return result.clone();
        } finally {
            player.getInventory().setItemInOffHand(originalOffhand);
        }
    }
}
