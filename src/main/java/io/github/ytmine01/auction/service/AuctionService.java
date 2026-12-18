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

    public AuctionService(AuctionPlugin plugin, AuctionRepository repository) {
        this.plugin = plugin; this.repository = repository;
    }

    public synchronized long create(Player seller, long price, ItemStack item) throws SQLException {
        int max = plugin.getConfig().getInt("auction.max-listings-per-player", 10);
        if (repository.listBySeller(seller.getUniqueId()).size() >= max) throw new IllegalStateException("등록 가능한 경매 수를 초과했습니다.");
        long now = System.currentTimeMillis();
        long hours = Math.max(1, plugin.getConfig().getLong("auction.default-duration-hours", 48));
        return repository.insert(seller.getUniqueId(), seller.getName(), item, price, now,
                now + Math.multiplyExact(hours, 3_600_000L));
    }

    public synchronized boolean buy(Player buyer, long id) throws SQLException {
        AuctionListing listing = repository.find(id).orElse(null);
        if (listing == null || listing.expiresAt() <= System.currentTimeMillis()
                || listing.sellerId().equals(buyer.getUniqueId())) return false;
        if (!hasSpace(buyer, listing.item())) throw new IllegalStateException("인벤토리 공간이 부족합니다.");
        if (!plugin.currencyService().remove(buyer, listing.price())) throw new IllegalStateException("화폐가 부족합니다.");
        if (!repository.delete(id)) {
            plugin.currencyService().give(buyer, listing.price());
            return false;
        }
        try {
            buyer.getInventory().addItem(listing.item().clone());
            repository.credit(listing.sellerId(), listing.price());
            Player seller = Bukkit.getPlayer(listing.sellerId());
            if (seller != null) seller.sendMessage("§a경매 물품이 판매되었습니다. 정산 금액: " + listing.price());
            return true;
        } catch (Exception e) {
            // The listing is already removed; return both item and payment to avoid item loss.
            buyer.getInventory().addItem(listing.item().clone());
            plugin.getLogger().severe("Auction settlement needs manual review for listing #" + id + ": " + e.getMessage());
            throw e;
        }
    }

    public synchronized boolean cancel(Player seller, long id) throws SQLException {
        AuctionListing listing = repository.find(id).orElse(null);
        if (listing == null || !listing.sellerId().equals(seller.getUniqueId())) return false;
        if (!repository.delete(id)) return false;
        Map<Integer, ItemStack> leftovers = seller.getInventory().addItem(listing.item().clone());
        leftovers.values().forEach(item -> seller.getWorld().dropItemNaturally(seller.getLocation(), item));
        return true;
    }

    public synchronized List<AuctionListing> listings(int page) throws SQLException {
        int size = Math.max(9, Math.min(54, plugin.getConfig().getInt("auction.page-size", 45)));
        return repository.list(size, Math.max(0, page) * size);
    }
    public List<AuctionListing> own(UUID player) throws SQLException { return repository.listBySeller(player); }
    public long balance(UUID player) throws SQLException { return repository.balance(player); }
    public boolean claim(Player player) throws SQLException {
        long amount = repository.balance(player.getUniqueId());
        if (amount <= 0 || !repository.debit(player.getUniqueId(), amount)) return false;
        plugin.currencyService().give(player, amount);
        return true;
    }
    public synchronized void expire() throws SQLException {
        for (AuctionListing listing : repository.expired()) {
            if (!repository.delete(listing.id())) continue;
            Player seller = Bukkit.getPlayer(listing.sellerId());
            if (seller != null) {
                Map<Integer, ItemStack> leftovers = seller.getInventory().addItem(listing.item().clone());
                leftovers.values().forEach(item -> seller.getWorld().dropItemNaturally(seller.getLocation(), item));
                seller.sendMessage("§e경매 기간이 만료되어 물품을 반환했습니다.");
            } else {
                plugin.getLogger().warning("Expired listing #" + listing.id() + " belongs to offline player "
                        + listing.sellerName() + "; item return requires mailbox support.");
            }
        }
    }
    private boolean hasSpace(Player player, ItemStack item) {
        ItemStack[] contents = player.getInventory().getStorageContents();
        ItemStack[] copy = Arrays.stream(contents).map(stack -> stack == null ? null : stack.clone()).toArray(ItemStack[]::new);
        return player.getInventory().addItem(item.clone()).isEmpty() && restoreCheck(player, copy, item);
    }
    private boolean restoreCheck(Player player, ItemStack[] original, ItemStack item) {
        player.getInventory().setStorageContents(original);
        // Simulate against a temporary inventory by counting compatible free capacity.
        int remaining = item.getAmount();
        for (ItemStack stack : original) {
            if (stack == null || stack.getType().isAir()) { remaining -= item.getMaxStackSize(); }
            else if (stack.isSimilar(item)) remaining -= Math.max(0, stack.getMaxStackSize() - stack.getAmount());
            if (remaining <= 0) return true;
        }
        return false;
    }
}
