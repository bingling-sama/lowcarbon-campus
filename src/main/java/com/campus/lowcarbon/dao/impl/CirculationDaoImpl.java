package com.campus.lowcarbon.dao.impl;

import com.campus.lowcarbon.dao.BaseDao;
import com.campus.lowcarbon.dao.CirculationDao;
import com.campus.lowcarbon.model.CirculationRecord;
import com.campus.lowcarbon.model.CirculationStatus;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 流转记录数据访问实现（单例模式）。
 */
public final class CirculationDaoImpl extends BaseDao implements CirculationDao {

    private static final String COLUMNS =
            "id, item_id, seller_id, buyer_id, status, created_at";

    private static volatile CirculationDaoImpl instance;

    private CirculationDaoImpl() {
    }

    public static CirculationDaoImpl getInstance() {
        if (instance == null) {
            synchronized (CirculationDaoImpl.class) {
                if (instance == null) {
                    instance = new CirculationDaoImpl();
                }
            }
        }
        return instance;
    }

    @Override
    public CirculationRecord insert(CirculationRecord record) {
        String sql = "INSERT INTO circulation_records(item_id, seller_id, buyer_id, status, created_at) "
                + "VALUES(?, ?, ?, ?, ?)";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, record.getItemId());
                ps.setLong(2, record.getSellerId());
                ps.setLong(3, record.getBuyerId());
                ps.setString(4, record.getStatus().name());
                ps.setString(5, record.getCreatedAt());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return record.withId(keys.getLong(1));
                    }
                }
                throw new SQLException("创建流转记录失败，未获取到自增ID");
            }
        });
    }

    @Override
    public Optional<CirculationRecord> findById(long id) {
        String sql = "SELECT " + COLUMNS + " FROM circulation_records WHERE id = ?";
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
    public List<CirculationRecord> findByBuyer(long buyerId) {
        String sql = "SELECT " + COLUMNS + " FROM circulation_records WHERE buyer_id = ? ORDER BY id DESC";
        return queryList(sql, buyerId);
    }

    @Override
    public List<CirculationRecord> findBySeller(long sellerId) {
        String sql = "SELECT " + COLUMNS + " FROM circulation_records WHERE seller_id = ? ORDER BY id DESC";
        return queryList(sql, sellerId);
    }

    @Override
    public List<CirculationRecord> findByStatus(CirculationStatus status) {
        String sql = "SELECT " + COLUMNS + " FROM circulation_records WHERE status = ? ORDER BY id";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, status.name());
                try (ResultSet rs = ps.executeQuery()) {
                    return mapAll(rs);
                }
            }
        });
    }

    @Override
    public Optional<CirculationRecord> findPendingByItemAndBuyer(long itemId, long buyerId) {
        String sql = "SELECT " + COLUMNS
                + " FROM circulation_records WHERE item_id = ? AND buyer_id = ? AND status = 'PENDING'";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, itemId);
                ps.setLong(2, buyerId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(map(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public boolean updateStatus(long id, CirculationStatus status) {
        String sql = "UPDATE circulation_records SET status = ? WHERE id = ?";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, status.name());
                ps.setLong(2, id);
                return ps.executeUpdate() > 0;
            }
        });
    }

    @Override
    public boolean confirmCompleted(long recordId) {
        return executeInTransaction(conn -> {
            String updateItem = "UPDATE items SET status = 'TRADED', updated_at = datetime('now','localtime') "
                    + "WHERE id = (SELECT item_id FROM circulation_records WHERE id = ?)";
            String updateRecord = "UPDATE circulation_records SET status = 'COMPLETED' "
                    + "WHERE id = ? AND status = 'PENDING'";
            String cancelOthers = "UPDATE circulation_records SET status = 'CANCELLED' "
                    + "WHERE item_id = (SELECT item_id FROM circulation_records WHERE id = ?) "
                    + "AND id <> ? AND status = 'PENDING'";
            try (PreparedStatement psItem = conn.prepareStatement(updateItem);
                 PreparedStatement psRecord = conn.prepareStatement(updateRecord);
                 PreparedStatement psOthers = conn.prepareStatement(cancelOthers)) {
                psItem.setLong(1, recordId);
                psItem.executeUpdate();
                psRecord.setLong(1, recordId);
                int updated = psRecord.executeUpdate();
                psOthers.setLong(1, recordId);
                psOthers.setLong(2, recordId);
                psOthers.executeUpdate();
                return updated > 0;
            }
        });
    }

    @Override
    public long countByStatus(CirculationStatus status) {
        String sql = "SELECT COUNT(*) FROM circulation_records WHERE status = ?";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, status.name());
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getLong(1) : 0L;
                }
            }
        });
    }

    @Override
    public long count() {
        String sql = "SELECT COUNT(*) FROM circulation_records";
        return execute(conn -> {
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        });
    }

    private List<CirculationRecord> queryList(String sql, long id) {
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return mapAll(rs);
                }
            }
        });
    }

    private static List<CirculationRecord> mapAll(ResultSet rs) throws SQLException {
        List<CirculationRecord> records = new ArrayList<>();
        while (rs.next()) {
            records.add(map(rs));
        }
        return records;
    }

    private static CirculationRecord map(ResultSet rs) throws SQLException {
        return new CirculationRecord(
                rs.getLong("id"),
                rs.getLong("item_id"),
                rs.getLong("seller_id"),
                rs.getLong("buyer_id"),
                CirculationStatus.from(rs.getString("status")),
                rs.getString("created_at"));
    }
}
