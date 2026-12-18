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

    /** Maximum amount that can be received now, using an internal stack limit of 64. */
    public long receivableCapacity(Player player) {
        ItemStack template=template(player);
        int stackLimit=Math.min(64,template.getMaxStackSize());
        if(stackLimit<=0) return 0L;
        long capacity=0L;
        for(ItemStack item:player.getInventory().getStorageContents()) {
            if(item==null||item.getType().isAir()) capacity+=stackLimit;
            else if(item.isSimilar(template)&&item.getAmount()<stackLimit)
                capacity+=stackLimit-item.getAmount();
        }
        return capacity;
    }

    /**
     * Gives up to the requested amount without dropping items.
     * Every stack created/filled by the auction is capped at 64, even if the
     * actual item component permits a larger stack.
     */
    public void giveToInventory(Player player,long amount) {
        if(amount<=0) return;
        ItemStack template=template(player);
        int stackLimit=Math.min(64,template.getMaxStackSize());
        ItemStack[] contents=player.getInventory().getStorageContents();
        long remaining=amount;

        for(int i=0;i<contents.length&&remaining>0;i++) {
            ItemStack item=contents[i];
            if(item==null||item.getType().isAir()||!item.isSimilar(template)) continue;
            int room=Math.max(0,stackLimit-item.getAmount());
            int add=(int)Math.min(remaining,room);
            if(add>0) { item.setAmount(item.getAmount()+add); remaining-=add; }
        }
        for(int i=0;i<contents.length&&remaining>0;i++) {
            ItemStack item=contents[i];
            if(item!=null&&!item.getType().isAir()) continue;
            int stack=(int)Math.min(remaining,stackLimit);
            ItemStack currency=template.clone();
            currency.setAmount(stack);
            contents[i]=currency;
            remaining-=stack;
        }
        if(remaining>0) throw new IllegalStateException("Inventory capacity changed during currency claim.");
        player.getInventory().setStorageContents(contents);
    }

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
