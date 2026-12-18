package io.github.ytmine01.auction.command;

import io.github.ytmine01.auction.AuctionPlugin;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.*;

public final class AuctionCommand implements CommandExecutor,TabCompleter {
 private static final List<String> SORTS=List.of("newest","oldest","price_asc","price_desc");
 private final AuctionPlugin plugin;
 public AuctionCommand(AuctionPlugin plugin){this.plugin=plugin;}
 private boolean is(String value,String... aliases){for(String a:aliases)if(value.equalsIgnoreCase(a))return true;return false;}
 @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){
  if(args.length>0&&is(args[0],"reload","리로드","재설정")){
   if(!sender.hasPermission("auction.admin")){sender.sendMessage(plugin.message("no-permission"));return true;}
   plugin.reloadPluginConfig();sender.sendMessage(plugin.message("reload-success"));return true;
  }
  if(!(sender instanceof Player player)){sender.sendMessage(plugin.message("player-only"));return true;}
  if(!player.hasPermission("auction.use")){player.sendMessage(plugin.message("no-permission"));return true;}
  try{
   if(args.length>0&&is(args[0],"currency","화폐")){
    if(args.length>=2&&is(args[1],"verify","검증")){
     ItemStack hand=player.getInventory().getItemInMainHand();
     if(hand.getType().isAir()){player.sendMessage(plugin.message("currency-empty-hand"));return true;}
     boolean valid=plugin.currencyService().isCurrency(player,hand);
     player.sendMessage(plugin.message(valid?"currency-verified":"currency-not-verified",Map.of("item",hand.getType().name(),"modifier",plugin.currencyService().modifierKey())));
     return true;
    }
    player.sendMessage(plugin.message("currency-usage"));return true;
   }
   if(args.length>0&&is(args[0],"sell","판매")){
    if(args.length<2){player.sendMessage(plugin.message("sell-usage"));return true;}
    long price=Long.parseLong(args[1]),max=plugin.getConfig().getLong("auction.max-price",1_000_000_000L);
    if(price<1||price>max){player.sendMessage(plugin.message("price-invalid"));return true;}
    ItemStack hand=player.getInventory().getItemInMainHand();
    if(hand.getType().isAir()||plugin.currencyService().isCurrency(player,hand)){player.sendMessage(plugin.message("sell-invalid-item"));return true;}
    long id=plugin.auctionService().create(player,price,hand.clone());hand.setAmount(0);
    player.sendMessage(plugin.message("sell-success",Map.of("id",Long.toString(id))));return true;
   }
   if(args.length>0&&is(args[0],"own","내경매","내경매목록")){plugin.auctionMenu().open(player,0,true);return true;}
   if(args.length>0&&is(args[0],"claim","수령","정산")){
    long claimed=plugin.auctionService().claim(player);
    long remaining=plugin.auctionService().balance(player.getUniqueId());
    if(claimed>0)player.sendMessage(plugin.message("claim-success",Map.of("amount",plugin.formatPrice(claimed),"remaining",plugin.formatPrice(remaining))));
    else if(remaining>0)player.sendMessage(plugin.message("claim-no-space"));
    else player.sendMessage(plugin.message("claim-empty"));
    return true;
   }
   if(args.length>0&&is(args[0],"search","검색")){
    if(args.length<2){player.sendMessage(plugin.message("search-usage"));return true;}
    boolean hasSort=args.length>=3&&SORTS.contains(args[args.length-1].toLowerCase(Locale.ROOT));
    String sort=hasSort?args[args.length-1].toLowerCase(Locale.ROOT):"newest";
    String query=String.join(" ",Arrays.copyOfRange(args,1,hasSort?args.length-1:args.length));
    plugin.auctionMenu().open(player,0,false,query,sort);return true;
   }
   plugin.auctionMenu().open(player,0,false);
  }catch(NumberFormatException e){player.sendMessage(plugin.message("price-not-number"));}
  catch(Exception e){player.sendMessage(plugin.message("request-failed",Map.of("error",String.valueOf(e.getMessage()))));plugin.getLogger().severe("Auction command failed: "+e);}
  return true;
 }
 @Override public List<String> onTabComplete(CommandSender sender,Command command,String alias,String[] args){
  if(args.length==1)return List.of("sell","판매","own","내경매","claim","수령","search","검색","currency","화폐","reload","리로드").stream().filter(s->s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
  if(args.length==2&&is(args[0],"currency","화폐"))return List.of("verify","검증");
  if(args.length==3&&is(args[0],"search","검색"))return SORTS;
  return List.of();
 }
}
