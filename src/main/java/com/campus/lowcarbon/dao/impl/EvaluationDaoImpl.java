package com.campus.lowcarbon.dao.impl;

import com.campus.lowcarbon.dao.BaseDao;
import com.campus.lowcarbon.dao.EvaluationDao;
import com.campus.lowcarbon.model.Evaluation;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 用户评价数据访问实现（单例模式）。
 */
public final class EvaluationDaoImpl extends BaseDao implements EvaluationDao {

    private static final String COLUMNS =
            "id, record_id, from_user, to_user, score, comment, created_at";

    private static volatile EvaluationDaoImpl instance;

    private EvaluationDaoImpl() {
    }

    public static EvaluationDaoImpl getInstance() {
        if (instance == null) {
            synchronized (EvaluationDaoImpl.class) {
                if (instance == null) {
                    instance = new EvaluationDaoImpl();
                }
            }
        }
        return instance;
    }

    @Override
    public Evaluation insert(Evaluation evaluation) {
        String sql = "INSERT INTO evaluations(record_id, from_user, to_user, score, comment, created_at) "
                + "VALUES(?, ?, ?, ?, ?, ?)";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, evaluation.getRecordId());
                ps.setLong(2, evaluation.getFromUser());
                ps.setLong(3, evaluation.getToUser());
                ps.setInt(4, evaluation.getScore());
                ps.setString(5, evaluation.getComment());
                ps.setString(6, evaluation.getCreatedAt());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return evaluation.withId(keys.getLong(1));
                    }
                }
                throw new SQLException("创建评价失败，未获取到自增ID");
            }
        });
    }

    @Override
    public Optional<Evaluation> findById(long id) {
        String sql = "SELECT " + COLUMNS + " FROM evaluations WHERE id = ?";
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
    public List<Evaluation> findByTarget(long toUser) {
        String sql = "SELECT " + COLUMNS + " FROM evaluations WHERE to_user = ? ORDER BY id DESC";
        return queryList(sql, toUser);
    }

    @Override
    public List<Evaluation> findByFrom(long fromUser) {
        String sql = "SELECT " + COLUMNS + " FROM evaluations WHERE from_user = ? ORDER BY id DESC";
        return queryList(sql, fromUser);
    }

    @Override
    public List<Evaluation> findByRecord(long recordId) {
        String sql = "SELECT " + COLUMNS + " FROM evaluations WHERE record_id = ? ORDER BY id";
        return queryList(sql, recordId);
    }

    @Override
    public Optional<Evaluation> findByRecordAndFrom(long recordId, long fromUser) {
        String sql = "SELECT " + COLUMNS + " FROM evaluations WHERE record_id = ? AND from_user = ?";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, recordId);
                ps.setLong(2, fromUser);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(map(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public boolean existsByRecordAndFrom(long recordId, long fromUser) {
        return findByRecordAndFrom(recordId, fromUser).isPresent();
    }

    private List<Evaluation> queryList(String sql, long id) {
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Evaluation> evaluations = new ArrayList<>();
                    while (rs.next()) {
                        evaluations.add(map(rs));
                    }
                    return evaluations;
                }
            }
        });
    }

    private static Evaluation map(ResultSet rs) throws SQLException {
        return new Evaluation(
                rs.getLong("id"),
                rs.getLong("record_id"),
                rs.getLong("from_user"),
                rs.getLong("to_user"),
                rs.getInt("score"),
                rs.getString("comment"),
                rs.getString("created_at"));
    }
}
