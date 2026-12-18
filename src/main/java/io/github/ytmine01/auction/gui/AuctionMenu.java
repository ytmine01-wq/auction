package io.github.ytmine01.auction.gui;

import io.github.ytmine01.auction.AuctionPlugin;
import io.github.ytmine01.auction.model.AuctionListing;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public final class AuctionMenu {
    private final AuctionPlugin plugin;
    public AuctionMenu(AuctionPlugin plugin) { this.plugin = plugin; }

    public void open(Player player, int page, boolean own) {
        try {
            List<AuctionListing> listings = own
                    ? plugin.auctionService().own(player.getUniqueId())
                    : plugin.auctionService().listings(page);
            int size = own ? 54 : Math.max(9, Math.min(54, plugin.getConfig().getInt("auction.page-size",45)));
            Inventory inv = Bukkit.createInventory(new MenuHolder(own, page), size,
                    own ? "내 경매 목록" : "경매장 - " + (page + 1) + "페이지");
            int slot = 0;
            for (AuctionListing listing : listings) {
                if (slot >= size - 9) break;
                ItemStack display = listing.item().clone();
                ItemMeta meta = display.getItemMeta();
                if (meta != null) {
                    List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
                    lore.add("§7판매자: §f" + listing.sellerName());
                    lore.add("§7가격: §e" + listing.price());
                    lore.add("§7등록번호: §8" + listing.id());
                    lore.add("§7남은 시간: §f" + Math.max(0,(listing.expiresAt()-System.currentTimeMillis())/3600000) + "시간");
                    lore.add(own ? "§c클릭하여 등록 취소" : "§a클릭하여 구매");
                    meta.setLore(lore); display.setItemMeta(meta);
                }
                inv.setItem(slot++, display);
            }
            inv.setItem(size-9, button(Material.ARROW, "§e이전 페이지"));
            inv.setItem(size-5, button(Material.BARRIER, "§c닫기"));
            if (!own) inv.setItem(size-1, button(Material.ARROW, "§e다음 페이지"));
            player.openInventory(inv);
        } catch (Exception e) {
            player.sendMessage(ChatColor.RED + "경매 목록을 불러오지 못했습니다.");
            plugin.getLogger().severe("Could not open auction menu: " + e.getMessage());
        }
    }

    private ItemStack button(Material material, String name) {
        ItemStack item = new ItemStack(material); ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name); item.setItemMeta(meta); return item;
    }

    public static final class MenuHolder implements InventoryHolder {
        private final boolean own; private final int page;
        public MenuHolder(boolean own, int page) { this.own=own; this.page=page; }
        public boolean own() { return own; } public int page() { return page; }
        @Override public Inventory getInventory() { return null; }
    }
}
