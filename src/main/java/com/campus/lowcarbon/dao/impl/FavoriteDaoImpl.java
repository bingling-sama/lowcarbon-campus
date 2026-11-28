package com.campus.lowcarbon.dao.impl;

import com.campus.lowcarbon.dao.BaseDao;
import com.campus.lowcarbon.dao.FavoriteDao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 收藏数据访问实现（单例模式）。
 */
public final class FavoriteDaoImpl extends BaseDao implements FavoriteDao {

    private static volatile FavoriteDaoImpl instance;

    private FavoriteDaoImpl() {
    }

    public static FavoriteDaoImpl getInstance() {
        if (instance == null) {
            synchronized (FavoriteDaoImpl.class) {
                if (instance == null) {
                    instance = new FavoriteDaoImpl();
                }
            }
        }
        return instance;
    }

    @Override
    public boolean add(long userId, long itemId, String createdAt) {
        String sql = "INSERT OR IGNORE INTO favorites(user_id, item_id, created_at) VALUES(?, ?, ?)";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, userId);
                ps.setLong(2, itemId);
                ps.setString(3, createdAt);
                return ps.executeUpdate() > 0;
            }
        });
    }

    @Override
    public boolean remove(long userId, long itemId) {
        String sql = "DELETE FROM favorites WHERE user_id = ? AND item_id = ?";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, userId);
                ps.setLong(2, itemId);
                return ps.executeUpdate() > 0;
            }
        });
    }

    @Override
    public boolean exists(long userId, long itemId) {
        String sql = "SELECT 1 FROM favorites WHERE user_id = ? AND item_id = ?";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, userId);
                ps.setLong(2, itemId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        });
    }

    @Override
    public List<Long> listItemIds(long userId) {
        String sql = "SELECT item_id FROM favorites WHERE user_id = ? ORDER BY id DESC";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Long> ids = new ArrayList<>();
                    while (rs.next()) {
                        ids.add(rs.getLong(1));
                    }
                    return ids;
                }
            }
        });
    }
}
