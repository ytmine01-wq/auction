package io.github.ytmine01.auction.currency;

import io.github.ytmine01.auction.AuctionPlugin;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.Locale;
import java.util.Optional;

public final class CurrencyService {
    private final AuctionPlugin plugin;
    private final ItemModifierExecutor modifierExecutor = new ItemModifierExecutor();
    private Material baseMaterial;
    private String modifierKey;
    private boolean modifierRequired;
    private ItemStack currencyTemplate;

    public CurrencyService(AuctionPlugin plugin) { this.plugin=plugin; reload(); }

    public void reload() {
        String name=plugin.getConfig().getString("currency.base-material","DIAMOND");
        Material parsed=Material.matchMaterial(name==null?"DIAMOND":name);
        if(parsed==null||!parsed.isItem()) { plugin.getLogger().severe("Invalid currency material: "+name); parsed=Material.DIAMOND; }
        baseMaterial=parsed;
        modifierKey=Optional.ofNullable(plugin.getConfig().getString("currency.item-modifier")).orElse("").trim().toLowerCase(Locale.ROOT);
        modifierRequired=plugin.getConfig().getBoolean("currency.require-modifier-match",true);
        currencyTemplate=null;
        if(!modifierKey.isEmpty()) plugin.getLogger().info("Datapack currency modifier configured: "+modifierKey);
    }

    private ItemStack template(Player player) {
        if(currencyTemplate!=null) return currencyTemplate.clone();
        if(modifierKey.isEmpty()) currencyTemplate=new ItemStack(baseMaterial);
        else {
            if(!modifierRequired) currencyTemplate=new ItemStack(baseMaterial);
            else currencyTemplate=modifierExecutor.apply(player,new ItemStack(baseMaterial),modifierKey);
        }
        if(currencyTemplate.getType().isAir()) throw new IllegalStateException("Currency modifier returned an empty item.");
        currencyTemplate.setAmount(1);
        return currencyTemplate.clone();
    }

    public boolean isCurrency(Player player,ItemStack stack) {
        if(stack==null) return false;
        if(modifierKey.isEmpty()||!modifierRequired) return stack.getType()==baseMaterial;
        try { return stack.isSimilar(template(player)); }
        catch(RuntimeException e) {
            plugin.getLogger().severe("Could not evaluate currency modifier '"+modifierKey+"': "+e.getMessage());
            return false;
        }
    }

    public long count(Player player,ItemStack stack) { return isCurrency(player,stack)?stack.getAmount():0L; }

    public boolean remove(Player player,long amount) {
        if(amount<0) return false;
        if(amount==0) return true;
        // Resolve the template before changing any inventory slot.
        if(modifierRequired&&!modifierKey.isEmpty()) template(player);
        long available=0;
        for(ItemStack item:player.getInventory().getStorageContents()) available+=count(player,item);
        if(available<amount) return false;
        long left=amount;
        ItemStack[] contents=player.getInventory().getStorageContents();
        for(int i=0;i<contents.length&&left>0;i++) {
            ItemStack item=contents[i];
            if(!isCurrency(player,item)) continue;
            int take=(int)Math.min(left,item.getAmount());
            item.setAmount(item.getAmount()-take);
            if(item.getAmount()<=0) contents[i]=null;
            left-=take;
        }
        player.getInventory().setStorageContents(contents);
        return left==0;
    }

    public void givePreview(Player player) { template(player); }

    public void give(Player player,long amount) {
        if(amount<=0) return;
        ItemStack template=template(player);
        long remaining=amount;
        while(remaining>0) {
            int stack=(int)Math.min(remaining,template.getMaxStackSize());
            ItemStack currency=template.clone(); currency.setAmount(stack);
            player.getInventory().addItem(currency).values().forEach(item ->
                    player.getWorld().dropItemNaturally(player.getLocation(),item));
            remaining-=stack;
        }
    }
    public Material baseMaterial(){return baseMaterial;}
    public String modifierKey(){return modifierKey;}
}
