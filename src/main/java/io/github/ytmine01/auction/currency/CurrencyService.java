package io.github.ytmine01.auction.currency;
import io.github.ytmine01.auction.AuctionPlugin;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.Locale;
import java.util.Optional;
public final class CurrencyService {
 private final AuctionPlugin plugin; private Material baseMaterial; private String modifierKey; private boolean modifierRequired;
 public CurrencyService(AuctionPlugin plugin){this.plugin=plugin;reload();}
 public void reload(){String name=plugin.getConfig().getString("currency.base-material","DIAMOND");Material parsed=Material.matchMaterial(name==null?"DIAMOND":name);if(parsed==null||!parsed.isItem()){plugin.getLogger().severe("Invalid currency material: "+name);parsed=Material.DIAMOND;}baseMaterial=parsed;modifierKey=Optional.ofNullable(plugin.getConfig().getString("currency.item-modifier")).orElse("").trim().toLowerCase(Locale.ROOT);modifierRequired=plugin.getConfig().getBoolean("currency.require-modifier-match",true);if(!modifierKey.isEmpty())plugin.getLogger().warning("Generic datapack item-modifier execution is not available through Bukkit API; matching is fail-closed.");}
 public boolean isCurrency(ItemStack stack){return stack!=null&&stack.getType()==baseMaterial&&(modifierKey.isEmpty()||!modifierRequired);}
 public long count(ItemStack stack){return isCurrency(stack)?stack.getAmount():0L;}
 public boolean remove(Player player,long amount){if(amount<0)return false;long available=0;for(ItemStack item:player.getInventory().getStorageContents())available+=count(item);if(available<amount)return false;long left=amount;ItemStack[] contents=player.getInventory().getStorageContents();for(int i=0;i<contents.length&&left>0;i++){ItemStack item=contents[i];if(!isCurrency(item))continue;int take=(int)Math.min(left,item.getAmount());item.setAmount(item.getAmount()-take);if(item.getAmount()<=0)contents[i]=null;left-=take;}player.getInventory().setStorageContents(contents);return left==0;}
 public void give(Player player,long amount){long remaining=Math.max(0,amount);while(remaining>0){int count=(int)Math.min(remaining,baseMaterial.getMaxStackSize());ItemStack stack=new ItemStack(baseMaterial,count);player.getInventory().addItem(stack).values().forEach(item->player.getWorld().dropItemNaturally(player.getLocation(),item));remaining-=count;}}
 public Material baseMaterial(){return baseMaterial;} public String modifierKey(){return modifierKey;}
}