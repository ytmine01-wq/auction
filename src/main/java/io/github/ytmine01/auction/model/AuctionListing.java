package io.github.ytmine01.auction.model;

import org.bukkit.inventory.ItemStack;
import java.util.UUID;

public record AuctionListing(long id, UUID sellerId, String sellerName, ItemStack item,
                             long price, long createdAt, long expiresAt) { }
