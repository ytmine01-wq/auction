package io.github.ytmine01.auction.listener;

import io.github.ytmine01.auction.AuctionPlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public final class PlayerDeliveryListener implements Listener {
    private final AuctionPlugin plugin;
    public PlayerDeliveryListener(AuctionPlugin plugin){this.plugin=plugin;}
    @EventHandler public void onJoin(PlayerJoinEvent event){
        plugin.getServer().getScheduler().runTask(plugin,()->{
            try{plugin.auctionService().claimItems(event.getPlayer());}
            catch(Exception e){plugin.getLogger().severe("Mailbox delivery failed for "+event.getPlayer().getUniqueId()+": "+e.getMessage());}
        });
    }
}
