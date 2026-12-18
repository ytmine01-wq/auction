package io.github.ytmine01.auction;
import io.github.ytmine01.auction.command.AuctionCommand;
import io.github.ytmine01.auction.currency.CurrencyService;
import io.github.ytmine01.auction.gui.*;
import io.github.ytmine01.auction.listener.PlayerDeliveryListener;
import io.github.ytmine01.auction.service.AuctionService;
import io.github.ytmine01.auction.storage.AuctionRepository;
import org.bukkit.ChatColor;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.*;
public final class AuctionPlugin extends JavaPlugin {
 private CurrencyService currencyService; private AuctionRepository repository; private AuctionService auctionService; private AuctionMenu auctionMenu;
 private org.bukkit.configuration.file.FileConfiguration messages;
 @Override public void onEnable(){saveDefaultConfig();saveResource("message.yml",false);reloadMessages();currencyService=new CurrencyService(this);
  try{repository=new AuctionRepository(new File(getDataFolder(),getConfig().getString("storage.file","auction.db")));auctionService=new AuctionService(this,repository);}catch(SQLException e){getLogger().severe("Database initialization failed: "+e.getMessage());getServer().getPluginManager().disablePlugin(this);return;}
  auctionMenu=new AuctionMenu(this);getServer().getPluginManager().registerEvents(new AuctionMenuListener(this,auctionMenu),this);getServer().getPluginManager().registerEvents(new PlayerDeliveryListener(this),this);
  AuctionCommand executor=new AuctionCommand(this);PluginCommand command=Objects.requireNonNull(getCommand("auction"));command.setExecutor(executor);command.setTabCompleter(executor);
  getServer().getScheduler().runTaskTimer(this,()->{try{auctionService.expire();}catch(Exception e){getLogger().severe("Expiry processing failed: "+e.getMessage());}},1200L,1200L);getLogger().info("Auction enabled. Currency: "+currencyService.baseMaterial());
 }
 @Override public void onDisable(){if(repository!=null)try{repository.close();}catch(SQLException e){getLogger().severe("Database close failed: "+e.getMessage());}}
 public CurrencyService currencyService(){return currencyService;}public AuctionService auctionService(){return auctionService;}public AuctionMenu auctionMenu(){return auctionMenu;}
 public String formatPrice(long amount){String unit=getConfig().getString("currency.display-unit","화폐");if(unit==null)unit="화폐";return NumberFormat.getIntegerInstance(Locale.KOREA).format(amount)+" "+unit;}
 public String message(String key){return message(key,Map.of());}
 public String message(String key,Map<String,String> values){String value=messages.getString(key,"메시지가 설정되지 않았습니다: "+key);for(var e:values.entrySet())value=value.replace("{"+e.getKey()+"}",e.getValue());return ChatColor.translateAlternateColorCodes('&',value);}
 public void reloadMessages(){File f=new File(getDataFolder(),"message.yml");if(!f.exists())saveResource("message.yml",false);messages=org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(f);}
 public void reloadPluginConfig(){reloadConfig();reloadMessages();currencyService.reload();}
}
