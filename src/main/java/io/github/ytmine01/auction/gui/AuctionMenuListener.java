package io.github.ytmine01.auction.gui;

import io.github.ytmine01.auction.AuctionPlugin;
import io.github.ytmine01.auction.gui.AuctionMenu.MenuHolder;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryClickEvent;

public final class AuctionMenuListener implements Listener {
    private final AuctionPlugin plugin; private final AuctionMenu menu;
    public AuctionMenuListener(AuctionPlugin plugin,AuctionMenu menu){this.plugin=plugin;this.menu=menu;}

    @EventHandler public void onClick(InventoryClickEvent event) {
        if(!(event.getView().getTopInventory().getHolder(false) instanceof MenuHolder holder))return;
        event.setCancelled(true);
        if(!(event.getWhoClicked() instanceof Player player)||event.getClickedInventory()==null
                ||event.getClickedInventory()!=event.getView().getTopInventory())return;
        int slot=event.getRawSlot();
        if(slot>=45) {
            if(slot==49){player.closeInventory();return;}
            if(holder.own())return;
            if(slot==45)menu.open(player,Math.max(0,holder.page()-1),false,holder.query(),holder.sort());
            else if(slot==53)menu.open(player,holder.page()+1,false,holder.query(),holder.sort());
            else if(slot==46)menu.open(player,0,false,holder.query(),"price_asc");
            else if(slot==47)menu.open(player,0,false,holder.query(),"price_desc");
            else if(slot==48)menu.open(player,0,false,holder.query(),"newest");
            else if(slot==50)menu.open(player,0,false,holder.query(),"oldest");
            return;
        }
        try {
            var listings=holder.own()?plugin.auctionService().own(player.getUniqueId())
                    :plugin.auctionService().listings(holder.page(),holder.query(),holder.sort());
            if(slot<0||slot>=listings.size())return;
            var listing=listings.get(slot);
            boolean success=holder.own()?plugin.auctionService().cancel(player,listing.id())
                    :plugin.auctionService().buy(player,listing.id());
            player.sendMessage(success?ChatColor.GREEN+(holder.own()?"경매를 취소했습니다.":"구매했습니다.")
                    :ChatColor.RED+"거래할 수 없습니다. 목록을 새로고침합니다.");
            menu.open(player,holder.page(),holder.own(),holder.query(),holder.sort());
        } catch(Exception e) {
            player.sendMessage(ChatColor.RED+(e.getMessage()==null?"거래에 실패했습니다.":e.getMessage()));
        }
    }
}
