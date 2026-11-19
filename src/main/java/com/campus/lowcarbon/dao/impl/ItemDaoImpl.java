package com.campus.lowcarbon.dao.impl;

import com.campus.lowcarbon.dao.BaseDao;
import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemCategory;
import com.campus.lowcarbon.model.ItemStatus;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 物品数据访问实现（单例模式）。
 */
public final class ItemDaoImpl extends BaseDao implements ItemDao {

    private static final String COLUMNS =
            "id, owner_id, name, category, description, price, status, tags, created_at, updated_at";

    private static volatile ItemDaoImpl instance;

    private ItemDaoImpl() {
    }

    public static ItemDaoImpl getInstance() {
        if (instance == null) {
            synchronized (ItemDaoImpl.class) {
                if (instance == null) {
                    instance = new ItemDaoImpl();
                }
            }
        }
        return instance;
    }

    @Override
    public Item insert(Item item) {
        String sql = "INSERT INTO items(owner_id, name, category, description, price, status, tags, created_at, updated_at) "
                + "VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?)";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, item.getOwnerId());
                ps.setString(2, item.getName());
                ps.setString(3, item.getCategory().name());
                ps.setString(4, item.getDescription());
                ps.setDouble(5, item.getPrice());
                ps.setString(6, item.getStatus().name());
                ps.setString(7, item.getTags());
                ps.setString(8, item.getCreatedAt());
                ps.setString(9, item.getUpdatedAt());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return item.withId(keys.getLong(1));
                    }
                }
                throw new SQLException("创建物品失败，未获取到自增ID");
            }
        });
    }

    @Override
    public Optional<Item> findById(long id) {
        String sql = "SELECT " + COLUMNS + " FROM items WHERE id = ?";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(map(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public List<Item> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM items ORDER BY id";
        return execute(conn -> {
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                List<Item> items = new ArrayList<>();
                while (rs.next()) {
                    items.add(map(rs));
                }
                return items;
            }
        });
    }

    @Override
    public List<Item> findByOwner(long ownerId) {
        String sql = "SELECT " + COLUMNS + " FROM items WHERE owner_id = ? ORDER BY updated_at DESC";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, ownerId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Item> items = new ArrayList<>();
                    while (rs.next()) {
                        items.add(map(rs));
                    }
                    return items;
                }
            }
        });
    }

    @Override
    public List<Item> search(String keyword, String category, Double minPrice, Double maxPrice) {
        StringBuilder sql = new StringBuilder("SELECT ").append(COLUMNS).append(" FROM items WHERE 1 = 1");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (name LIKE ? OR description LIKE ? OR tags LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (category != null && !category.isBlank()) {
            sql.append(" AND category = ?");
            params.add(category.trim().toUpperCase());
        }
        if (minPrice != null) {
            sql.append(" AND price >= ?");
            params.add(minPrice);
        }
        if (maxPrice != null) {
            sql.append(" AND price <= ?");
            params.add(maxPrice);
        }
        sql.append(" ORDER BY updated_at DESC");

        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    ps.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = ps.executeQuery()) {
                    List<Item> items = new ArrayList<>();
                    while (rs.next()) {
                        items.add(map(rs));
                    }
                    return items;
                }
            }
        });
    }

    @Override
    public boolean update(Item item) {
        String sql = "UPDATE items SET name = ?, category = ?, description = ?, price = ?, tags = ?, updated_at = ? "
                + "WHERE id = ?";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, item.getName());
                ps.setString(2, item.getCategory().name());
                ps.setString(3, item.getDescription());
                ps.setDouble(4, item.getPrice());
                ps.setString(5, item.getTags());
                ps.setString(6, item.getUpdatedAt());
                ps.setLong(7, item.getId());
                return ps.executeUpdate() > 0;
            }
        });
    }

    @Override
    public boolean updateStatus(long id, ItemStatus status) {
        String sql = "UPDATE items SET status = ?, updated_at = datetime('now','localtime') WHERE id = ?";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, status.name());
                ps.setLong(2, id);
                return ps.executeUpdate() > 0;
            }
        });
    }

    @Override
    public boolean deleteById(long id) {
        String sql = "DELETE FROM items WHERE id = ?";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                return ps.executeUpdate() > 0;
            }
        });
    }

    @Override
    public long count() {
        String sql = "SELECT COUNT(*) FROM items";
        return execute(conn -> {
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        });
    }

    private static Item map(ResultSet rs) throws SQLException {
        return new Item(
                rs.getLong("id"),
                rs.getLong("owner_id"),
                rs.getString("name"),
                ItemCategory.from(rs.getString("category")),
                rs.getString("description"),
                rs.getDouble("price"),
                ItemStatus.from(rs.getString("status")),
                rs.getString("tags"),
                rs.getString("created_at"),
                rs.getString("updated_at"));
    }
}
