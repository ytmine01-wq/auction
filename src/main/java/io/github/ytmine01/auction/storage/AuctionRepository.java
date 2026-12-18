package io.github.ytmine01.auction.storage;

import io.github.ytmine01.auction.model.AuctionListing;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

import java.io.*;
import java.sql.*;
import java.util.*;

public final class AuctionRepository implements AutoCloseable {
    private final Connection connection;

    public AuctionRepository(File file) throws SQLException {
        file.getParentFile().mkdirs();
        connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
        try (Statement s = connection.createStatement()) {
            s.executeUpdate("PRAGMA journal_mode=WAL");
            s.executeUpdate("PRAGMA foreign_keys=ON");
            s.executeUpdate("""
                CREATE TABLE IF NOT EXISTS listings (
                  id INTEGER PRIMARY KEY AUTOINCREMENT, seller_uuid TEXT NOT NULL,
                  seller_name TEXT NOT NULL, item BLOB NOT NULL, price INTEGER NOT NULL,
                  created_at INTEGER NOT NULL, expires_at INTEGER NOT NULL
                )""");
            s.executeUpdate("CREATE INDEX IF NOT EXISTS idx_listings_expiry ON listings(expires_at)");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS deliveries (id INTEGER PRIMARY KEY AUTOINCREMENT, player_uuid TEXT NOT NULL, item BLOB NOT NULL)");
            s.executeUpdate("""
                CREATE TABLE IF NOT EXISTS balances (
                  player_uuid TEXT PRIMARY KEY, amount INTEGER NOT NULL DEFAULT 0
                )""");
        }
    }

    public synchronized long insert(UUID seller, String name, ItemStack item, long price, long created, long expires) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement(
                "INSERT INTO listings(seller_uuid,seller_name,item,price,created_at,expires_at) VALUES(?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            p.setString(1, seller.toString()); p.setString(2, name); p.setBytes(3, serialize(item));
            p.setLong(4, price); p.setLong(5, created); p.setLong(6, expires); p.executeUpdate();
            try (ResultSet r = p.getGeneratedKeys()) { if (r.next()) return r.getLong(1); }
        }
        throw new SQLException("Could not obtain listing id");
    }

    public synchronized List<AuctionListing> list(int limit, int offset) throws SQLException {
        List<AuctionListing> result = new ArrayList<>();
        try (PreparedStatement p = connection.prepareStatement(
                "SELECT * FROM listings WHERE expires_at>? ORDER BY created_at DESC LIMIT ? OFFSET ?")) {
            p.setLong(1, System.currentTimeMillis()); p.setInt(2, limit); p.setInt(3, offset);
            try (ResultSet r = p.executeQuery()) { while (r.next()) result.add(read(r)); }
        }
        return result;
    }

    public synchronized List<AuctionListing> listBySeller(UUID seller) throws SQLException {
        List<AuctionListing> result = new ArrayList<>();
        try (PreparedStatement p = connection.prepareStatement(
                "SELECT * FROM listings WHERE seller_uuid=? ORDER BY created_at DESC")) {
            p.setString(1, seller.toString());
            try (ResultSet r = p.executeQuery()) { while (r.next()) result.add(read(r)); }
        }
        return result;
    }

    public synchronized Optional<AuctionListing> find(long id) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement("SELECT * FROM listings WHERE id=?")) {
            p.setLong(1, id);
            try (ResultSet r = p.executeQuery()) { return r.next() ? Optional.of(read(r)) : Optional.empty(); }
        }
    }

    public synchronized boolean delete(long id) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement("DELETE FROM listings WHERE id=?")) {
            p.setLong(1, id); return p.executeUpdate() == 1;
        }
    }

    public synchronized void credit(UUID player, long amount) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement("""
            INSERT INTO balances(player_uuid,amount) VALUES(?,?)
            ON CONFLICT(player_uuid) DO UPDATE SET amount=amount+excluded.amount""")) {
            p.setString(1, player.toString()); p.setLong(2, amount); p.executeUpdate();
        }
    }

    public synchronized long balance(UUID player) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement("SELECT amount FROM balances WHERE player_uuid=?")) {
            p.setString(1, player.toString());
            try (ResultSet r = p.executeQuery()) { return r.next() ? r.getLong(1) : 0L; }
        }
    }

    public synchronized boolean debit(UUID player, long amount) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement(
                "UPDATE balances SET amount=amount-? WHERE player_uuid=? AND amount>=?")) {
            p.setLong(1, amount); p.setString(2, player.toString()); p.setLong(3, amount);
            return p.executeUpdate() == 1;
        }
    }

    public synchronized void addDelivery(UUID player, ItemStack item) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement("INSERT INTO deliveries(player_uuid,item) VALUES(?,?)")) {
            p.setString(1, player.toString()); p.setBytes(2, serialize(item)); p.executeUpdate();
        }
    }

    public synchronized int deliveryCount(UUID player) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement("SELECT COUNT(*) FROM deliveries WHERE player_uuid=?")) {
            p.setString(1, player.toString());
            try (ResultSet r = p.executeQuery()) { return r.next() ? r.getInt(1) : 0; }
        }
    }

    public synchronized List<ItemStack> takeDeliveries(UUID player) throws SQLException {
        List<ItemStack> items = new ArrayList<>(); connection.setAutoCommit(false);
        try {
            try (PreparedStatement p = connection.prepareStatement("SELECT item FROM deliveries WHERE player_uuid=? ORDER BY id")) {
                p.setString(1, player.toString()); try (ResultSet r = p.executeQuery()) { while (r.next()) items.add(deserialize(r.getBytes("item"))); }
            }
            try (PreparedStatement p = connection.prepareStatement("DELETE FROM deliveries WHERE player_uuid=?")) { p.setString(1, player.toString()); p.executeUpdate(); }
            connection.commit(); return items;
        } catch (Exception e) { connection.rollback(); if (e instanceof SQLException sql) throw sql; throw new SQLException("Could not read mailbox", e); }
        finally { connection.setAutoCommit(true); }
    }

    public synchronized boolean completePurchase(long listingId, UUID seller, long price) throws SQLException {
        connection.setAutoCommit(false);
        try {
            try (PreparedStatement p = connection.prepareStatement("INSERT INTO balances(player_uuid,amount) VALUES(?,?) ON CONFLICT(player_uuid) DO UPDATE SET amount=amount+excluded.amount")) { p.setString(1,seller.toString()); p.setLong(2,price); p.executeUpdate(); }
            int changed; try (PreparedStatement p = connection.prepareStatement("DELETE FROM listings WHERE id=?")) { p.setLong(1,listingId); changed=p.executeUpdate(); }
            if (changed != 1) { connection.rollback(); return false; } connection.commit(); return true;
        } catch (SQLException e) { connection.rollback(); throw e; } finally { connection.setAutoCommit(true); }
    }

    public synchronized List<AuctionListing> expired() throws SQLException {
        List<AuctionListing> result = new ArrayList<>();
        try (PreparedStatement p = connection.prepareStatement("SELECT * FROM listings WHERE expires_at<=?")) {
            p.setLong(1, System.currentTimeMillis());
            try (ResultSet r = p.executeQuery()) { while (r.next()) result.add(read(r)); }
        }
        return result;
    }

    private AuctionListing read(ResultSet r) throws SQLException {
        try {
            return new AuctionListing(r.getLong("id"), UUID.fromString(r.getString("seller_uuid")),
                    r.getString("seller_name"), deserialize(r.getBytes("item")), r.getLong("price"),
                    r.getLong("created_at"), r.getLong("expires_at"));
        } catch (IOException | ClassNotFoundException e) { throw new SQLException("Invalid stored item", e); }
    }

    private byte[] serialize(ItemStack item) throws SQLException {
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
             BukkitObjectOutputStream out = new BukkitObjectOutputStream(bytes)) {
            out.writeObject(item); return bytes.toByteArray();
        } catch (IOException e) { throw new SQLException("Could not serialize item", e); }
    }

    private ItemStack deserialize(byte[] bytes) throws IOException, ClassNotFoundException {
        try (BukkitObjectInputStream in = new BukkitObjectInputStream(new ByteArrayInputStream(bytes))) {
            return (ItemStack) in.readObject();
        }
    }

    @Override public synchronized void close() throws SQLException { connection.close(); }
}
