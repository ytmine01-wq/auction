package io.github.ytmine01.auction;

import io.github.ytmine01.auction.command.AuctionCommand;
import io.github.ytmine01.auction.currency.CurrencyService;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class AuctionPlugin extends JavaPlugin {
    private CurrencyService currencyService;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.currencyService = new CurrencyService(this);
        AuctionCommand command = new AuctionCommand(this);
        PluginCommand pluginCommand = Objects.requireNonNull(
                getCommand("auction"), "auction command missing from plugin.yml");
        pluginCommand.setExecutor(command);
        pluginCommand.setTabCompleter(command);

        getLogger().info("Auction enabled. Currency base material: "
                + getConfig().getString("currency.base-material", "DIAMOND"));
    }

    @Override
    public void onDisable() {
        // Persistent storage lifecycle will be connected in the storage implementation.
    }

    public CurrencyService currencyService() {
        return currencyService;
    }

    public void reloadPluginConfig() {
        reloadConfig();
        currencyService.reload();
    }
}
