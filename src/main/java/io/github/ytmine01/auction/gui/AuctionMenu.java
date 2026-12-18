package io.github.ytmine01.auction.gui;

import io.github.ytmine01.auction.AuctionPlugin;
import io.github.ytmine01.auction.model.AuctionListing;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.*;

public final class AuctionMenu {
    private final AuctionPlugin plugin;
    public AuctionMenu(AuctionPlugin plugin) { this.plugin=plugin; }

    public void open(Player player,int page,boolean own) { open(player,page,own,"","newest"); }

    public void open(Player player,int page,boolean own,String query,String sort) {
        try {
            List<AuctionListing> listings=own?plugin.auctionService().own(player.getUniqueId())
                    :plugin.auctionService().listings(page,query,sort);
            Inventory inv=Bukkit.createInventory(new MenuHolder(own,page,query,sort),54,
                    own?"내 경매 목록":"경매장"+(query.isBlank()?"":" - "+query)+" ("+(page+1)+"페이지)");
            int slot=0;
            for(AuctionListing listing:listings) {
                if(slot>=45) break;
                ItemStack display=listing.item().clone();
                ItemMeta meta=display.getItemMeta();
                if(meta!=null) {
                    List<String> lore=meta.hasLore()?new ArrayList<>(meta.getLore()):new ArrayList<>();
                    lore.add("§7판매자: §f"+listing.sellerName());
                    lore.add("§7가격: §e"+listing.price());
                    lore.add("§7등록번호: §8"+listing.id());
                    lore.add("§7남은 시간: §f"+Math.max(0,(listing.expiresAt()-System.currentTimeMillis())/3600000)+"시간");
                    lore.add(own?"§c클릭하여 등록 취소":"§a클릭하여 구매");
                    meta.setLore(lore); display.setItemMeta(meta);
                }
                inv.setItem(slot++,display);
            }
            if(!own) {
                inv.setItem(45,button(Material.ARROW,"§e이전 페이지"));
                inv.setItem(46,button(Material.GOLD_INGOT,"§6가격 낮은순"));
                inv.setItem(47,button(Material.GOLD_BLOCK,"§6가격 높은순"));
                inv.setItem(48,button(Material.CLOCK,"§b최신 등록순"));
                inv.setItem(49,button(Material.BARRIER,"§c닫기"));
                inv.setItem(50,button(Material.PAPER,"§b오래된 등록순"));
                inv.setItem(53,button(Material.ARROW,"§e다음 페이지"));
            } else inv.setItem(49,button(Material.BARRIER,"§c닫기"));
            player.openInventory(inv);
        } catch(Exception e) {
            player.sendMessage(ChatColor.RED+"경매 목록을 불러오지 못했습니다.");
            plugin.getLogger().severe("Could not open auction menu: "+e.getMessage());
        }
    }

    private ItemStack button(Material material,String name) {
        ItemStack item=new ItemStack(material); ItemMeta meta=item.getItemMeta();
        meta.setDisplayName(name); item.setItemMeta(meta); return item;
    }

    public static final class MenuHolder implements InventoryHolder {
        private final boolean own; private final int page; private final String query,sort;
        public MenuHolder(boolean own,int page,String query,String sort){this.own=own;this.page=page;this.query=query;this.sort=sort;}
        public boolean own(){return own;} public int page(){return page;}
        public String query(){return query;} public String sort(){return sort;}
        @Override public Inventory getInventory(){return null;}
    }
}
