package io.github.ytmine01.auction.service;

import io.github.ytmine01.auction.AuctionPlugin;
import io.github.ytmine01.auction.model.AuctionListing;
import io.github.ytmine01.auction.storage.AuctionRepository;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.sql.SQLException;
import java.util.*;

public final class AuctionService {
    private final AuctionPlugin plugin;
    private final AuctionRepository repository;
    public AuctionService(AuctionPlugin plugin,AuctionRepository repository){this.plugin=plugin;this.repository=repository;}

    public synchronized long create(Player seller,long price,ItemStack item)throws SQLException{
        int max=plugin.getConfig().getInt("auction.max-listings-per-player",10);
        if(repository.listBySeller(seller.getUniqueId()).size()>=max)throw new IllegalStateException("등록 가능한 경매 수를 초과했습니다.");
        long now=System.currentTimeMillis(),hours=Math.max(1,plugin.getConfig().getLong("auction.default-duration-hours",48));
        return repository.insert(seller.getUniqueId(),seller.getName(),item,price,now,now+Math.multiplyExact(hours,3_600_000L));
    }

    public synchronized boolean buy(Player buyer,long id)throws SQLException{
        AuctionListing listing=repository.find(id).orElse(null);
        boolean allowSelfPurchase=plugin.getConfig().getBoolean("auction.allow-self-purchase",false);
        if(listing==null||listing.expiresAt()<=System.currentTimeMillis()
                ||(!allowSelfPurchase&&listing.sellerId().equals(buyer.getUniqueId())))return false;
        if(!hasSpace(buyer,listing.item()))throw new IllegalStateException("인벤토리 공간이 부족합니다.");
        if(!plugin.currencyService().remove(buyer,listing.price()))throw new IllegalStateException("화폐가 부족합니다.");
        boolean settled;
        try{settled=repository.completePurchase(id,listing.sellerId(),listing.price());}
        catch(SQLException e){plugin.currencyService().give(buyer,listing.price());throw e;}
        if(!settled){plugin.currencyService().give(buyer,listing.price());return false;}
        buyer.getInventory().addItem(listing.item().clone());
        Player seller=Bukkit.getPlayer(listing.sellerId());
        if(seller!=null)seller.sendMessage("§a경매 물품이 판매되었습니다. /auction claim 으로 대금을 수령하세요.");
        return true;
    }

    public synchronized boolean cancel(Player seller,long id)throws SQLException{
        AuctionListing listing=repository.find(id).orElse(null);
        if(listing==null||!listing.sellerId().equals(seller.getUniqueId())||!repository.delete(id))return false;
        return deliver(seller,listing.item());
    }

    public List<AuctionListing> listings(int page)throws SQLException { return listings(page, "", "newest"); }

    public List<AuctionListing> listings(int page, String query, String sort)throws SQLException {
        int size=Math.max(9,Math.min(45,plugin.getConfig().getInt("auction.page-size",45)));
        String needle=query==null?"":query.trim().toLowerCase(Locale.ROOT);
        List<AuctionListing> all=repository.list(100000,0);
        if(!needle.isEmpty()) all.removeIf(listing -> !matches(listing,needle));
        Comparator<AuctionListing> comparator=switch(sort==null?"newest":sort) {
            case "oldest" -> Comparator.comparingLong(AuctionListing::createdAt);
            case "price_asc" -> Comparator.comparingLong(AuctionListing::price);
            case "price_desc" -> Comparator.comparingLong(AuctionListing::price).reversed();
            default -> Comparator.comparingLong(AuctionListing::createdAt).reversed();
        };
        all.sort(comparator);
        int from=Math.min(all.size(),Math.max(0,page)*size),to=Math.min(all.size(),from+size);
        return new ArrayList<>(all.subList(from,to));
    }

    private boolean matches(AuctionListing listing,String needle) {
        ItemStack item=listing.item();
        String material=item.getType().getKey().asString().toLowerCase(Locale.ROOT);
        String display=item.hasItemMeta()&&item.getItemMeta().hasDisplayName()
                ? org.bukkit.ChatColor.stripColor(item.getItemMeta().getDisplayName()).toLowerCase(Locale.ROOT) : "";
        String seller=listing.sellerName().toLowerCase(Locale.ROOT);
        String lore=item.hasItemMeta()&&item.getItemMeta().hasLore()
                ? org.bukkit.ChatColor.stripColor(String.join(" ",item.getItemMeta().getLore())).toLowerCase(Locale.ROOT) : "";
        return material.contains(needle)||display.contains(needle)||lore.contains(needle)
                ||seller.contains(needle)||Long.toString(listing.id()).equals(needle);
    }
    public List<AuctionListing> own(UUID player)throws SQLException{return repository.listBySeller(player);}
    public long balance(UUID player)throws SQLException{return repository.balance(player);}
    /** Claims as much of the pending balance as fits, retaining the remainder. */
    public long claim(Player player)throws SQLException{
        long balance=repository.balance(player.getUniqueId());
        if(balance<=0)return 0L;

        // Build/validate the currency template before changing the persistent balance.
        plugin.currencyService().givePreview(player);
        long amount=Math.min(balance,plugin.currencyService().receivableCapacity(player));
        if(amount<=0)return 0L;
        if(!repository.debit(player.getUniqueId(),amount))return 0L;
        try {
            plugin.currencyService().giveToInventory(player,amount);
        } catch(RuntimeException e) {
            repository.credit(player.getUniqueId(),amount);
            throw e;
        }
        return amount;
    }
    public synchronized void expire()throws SQLException{
        for(AuctionListing listing:repository.expired()){
            if(repository.delete(listing.id())){
                repository.addDelivery(listing.sellerId(),listing.item());
                Player seller=Bukkit.getPlayer(listing.sellerId());
                if(seller!=null)seller.sendMessage(plugin.message("expired-items-notice"));
            }
        }
    }
    public int pendingItemCount(UUID player)throws SQLException{
        return repository.deliveryCount(player);
    }
    public int claimItems(Player player)throws SQLException{
        List<ItemStack> items=repository.takeDeliveries(player.getUniqueId());
        for(ItemStack item:items)deliver(player,item);
        return items.size();
    }
    private boolean deliver(Player player,ItemStack item){
        Map<Integer,ItemStack> leftovers=player.getInventory().addItem(item.clone());
        leftovers.values().forEach(stack->player.getWorld().dropItemNaturally(player.getLocation(),stack));
        return leftovers.isEmpty();
    }
    private boolean hasSpace(Player player,ItemStack item){
        ItemStack[] original=player.getInventory().getStorageContents();
        ItemStack[] copy=Arrays.stream(original).map(stack->stack==null?null:stack.clone()).toArray(ItemStack[]::new);
        player.getInventory().addItem(item.clone());
        player.getInventory().setStorageContents(copy);
        int remaining=item.getAmount();
        for(ItemStack stack:copy){
            if(stack==null||stack.getType().isAir())remaining-=item.getMaxStackSize();
            else if(stack.isSimilar(item))remaining-=Math.max(0,stack.getMaxStackSize()-stack.getAmount());
            if(remaining<=0)return true;
        }
        return false;
    }
}
