package io.github.ytmine01.auction;
import io.github.ytmine01.auction.command.AuctionCommand;
import io.github.ytmine01.auction.currency.CurrencyService;
import io.github.ytmine01.auction.gui.*;
import io.github.ytmine01.auction.listener.PlayerDeliveryListener;
import io.github.ytmine01.auction.service.AuctionService;
import io.github.ytmine01.auction.storage.AuctionRepository;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.sql.SQLException;
import java.util.Objects;
public final class AuctionPlugin extends JavaPlugin {
 private CurrencyService currencyService; private AuctionRepository repository; private AuctionService auctionService; private AuctionMenu auctionMenu;
 @Override public void onEnable(){saveDefaultConfig();currencyService=new CurrencyService(this);try{repository=new AuctionRepository(new File(getDataFolder(),getConfig().getString("storage.file","auction.db")));auctionService=new AuctionService(this,repository);}catch(SQLException e){getLogger().severe("Database initialization failed: "+e.getMessage());getServer().getPluginManager().disablePlugin(this);return;}auctionMenu=new AuctionMenu(this);getServer().getPluginManager().registerEvents(new AuctionMenuListener(this,auctionMenu),this);getServer().getPluginManager().registerEvents(new PlayerDeliveryListener(this),this);AuctionCommand executor=new AuctionCommand(this);PluginCommand command=Objects.requireNonNull(getCommand("auction"));command.setExecutor(executor);command.setTabCompleter(executor);getServer().getScheduler().runTaskTimer(this,()->{try{auctionService.expire();}catch(Exception e){getLogger().severe("Expiry processing failed: "+e.getMessage());}},1200L,1200L);getLogger().info("Auction enabled. Currency: "+currencyService.baseMaterial());}
 @Override public void onDisable(){if(repository!=null)try{repository.close();}catch(SQLException e){getLogger().severe("Database close failed: "+e.getMessage());}}
 public CurrencyService currencyService(){return currencyService;} public AuctionService auctionService(){return auctionService;} public AuctionMenu auctionMenu(){return auctionMenu;} public void reloadPluginConfig(){reloadConfig();currencyService.reload();}
}