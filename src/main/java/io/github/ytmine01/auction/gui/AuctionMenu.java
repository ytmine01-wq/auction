package io.github.ytmine01.auction.gui;
import io.github.ytmine01.auction.AuctionPlugin;
import io.github.ytmine01.auction.model.AuctionListing;
import org.bukkit.Bukkit;import org.bukkit.Material;import org.bukkit.entity.Player;import org.bukkit.inventory.*;import org.bukkit.inventory.meta.ItemMeta;import java.util.*;
public final class AuctionMenu {
 private final AuctionPlugin plugin;public AuctionMenu(AuctionPlugin plugin){this.plugin=plugin;}
 public void open(Player p,int page,boolean own){open(p,page,own,"","newest");}
 public void open(Player p,int page,boolean own,String query,String sort){try{
  List<AuctionListing> rows=own?plugin.auctionService().own(p.getUniqueId()):plugin.auctionService().listings(page,query,sort);
  Inventory inv=Bukkit.createInventory(new MenuHolder(own,page,query,sort),54,plugin.message(own?"gui-own-title":"gui-main-title",Map.of("page",Integer.toString(page+1),"query",query)));
  int slot=0;for(AuctionListing l:rows){if(slot>=45)break;ItemStack item=l.item().clone();ItemMeta m=item.getItemMeta();if(m!=null){List<String> lore=m.hasLore()?new ArrayList<>(m.getLore()):new ArrayList<>();lore.add(plugin.message("gui-seller",Map.of("seller",l.sellerName())));lore.add(plugin.message("gui-price",Map.of("price",plugin.formatPrice(l.price()))));lore.add(plugin.message("gui-id",Map.of("id",Long.toString(l.id()))));lore.add(plugin.message("gui-time",Map.of("hours",Long.toString(Math.max(0,(l.expiresAt()-System.currentTimeMillis())/3600000)))));lore.add(plugin.message(own?"gui-click-cancel":"gui-click-buy"));m.setLore(lore);item.setItemMeta(m);}inv.setItem(slot++,item);}
  if(!own){inv.setItem(45,button(Material.ARROW,"gui-previous"));inv.setItem(46,button(Material.GOLD_INGOT,"gui-price-ascending"));inv.setItem(47,button(Material.GOLD_BLOCK,"gui-price-descending"));inv.setItem(48,button(Material.CLOCK,"gui-newest"));inv.setItem(49,button(Material.BARRIER,"gui-close"));inv.setItem(50,button(Material.PAPER,"gui-oldest"));inv.setItem(53,button(Material.ARROW,"gui-next"));}else {
   inv.setItem(48,button(Material.CHEST,"gui-claim-items",Map.of("count",Integer.toString(plugin.auctionService().pendingItemCount(p.getUniqueId())))));
   inv.setItem(49,button(Material.BARRIER,"gui-close"));
  }p.openInventory(inv);
 }catch(Exception e){p.sendMessage(plugin.message("gui-load-failed"));plugin.getLogger().severe("Could not open auction menu: "+e.getMessage());}}
 private ItemStack button(Material mat,String key){return button(mat,key,Map.of());}
 private ItemStack button(Material mat,String key,Map<String,String> placeholders){ItemStack i=new ItemStack(mat);ItemMeta m=i.getItemMeta();m.setDisplayName(plugin.message(key,placeholders));i.setItemMeta(m);return i;}
 public static final class MenuHolder implements InventoryHolder{private final boolean own;private final int page;private final String query,sort;public MenuHolder(boolean o,int p,String q,String s){own=o;page=p;query=q;sort=s;}public boolean own(){return own;}public int page(){return page;}public String query(){return query;}public String sort(){return sort;}public Inventory getInventory(){return null;}}
}
