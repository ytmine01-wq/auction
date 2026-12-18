package io.github.ytmine01.auction.currency;

import io.github.ytmine01.auction.AuctionPlugin;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;
import java.util.Optional;

public final class CurrencyService {
    private final AuctionPlugin plugin;
    private Material baseMaterial;
    private String modifierKey;
    private boolean modifierRequired;

    public CurrencyService(AuctionPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        String materialName = plugin.getConfig().getString("currency.base-material", "DIAMOND");
        Material parsed = Material.matchMaterial(materialName == null ? "DIAMOND" : materialName);
        if (parsed == null || !parsed.isItem()) {
            plugin.getLogger().severe("Invalid currency.base-material: " + materialName);
            parsed = Material.DIAMOND;
        }
        this.baseMaterial = parsed;
        this.modifierKey = Optional.ofNullable(plugin.getConfig().getString("currency.item-modifier"))
                .orElse("").trim().toLowerCase(Locale.ROOT);
        this.modifierRequired = plugin.getConfig().getBoolean("currency.require-modifier-match", true);
        if (!modifierKey.isEmpty()) {
            plugin.getLogger().warning("Configured item modifier '" + modifierKey
                    + "'. Modifier execution/matching is not yet available in this build; "
                    + "currency validation will fail closed.");
        }
    }

    /**
     * Returns the number of currency items represented by this stack.
     * Modifier currencies deliberately fail closed until a verified runtime adapter exists.
     */
    public long count(ItemStack stack) {
        if (stack == null || stack.getType() != baseMaterial) return 0L;
        if (!modifierKey.isEmpty() && modifierRequired) return 0L;
        return stack.getAmount();
    }

    public Material baseMaterial() {
        return baseMaterial;
    }

    public String modifierKey() {
        return modifierKey;
    }
}
