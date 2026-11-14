package com.campus.lowcarbon.dao.impl;

import com.campus.lowcarbon.dao.BaseDao;
import com.campus.lowcarbon.dao.UserDao;
import com.campus.lowcarbon.model.User;
import com.campus.lowcarbon.model.UserRole;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 用户数据访问实现（单例模式）。
 */
public final class UserDaoImpl extends BaseDao implements UserDao {

    private static final String COLUMNS =
            "id, username, password_hash, salt, nickname, role, credit_score, created_at";

    private static volatile UserDaoImpl instance;

    private UserDaoImpl() {
    }

    public static UserDaoImpl getInstance() {
        if (instance == null) {
            synchronized (UserDaoImpl.class) {
                if (instance == null) {
                    instance = new UserDaoImpl();
                }
            }
        }
        return instance;
    }

    @Override
    public User insert(User user) {
        String sql = "INSERT INTO users(username, password_hash, salt, nickname, role, credit_score, created_at) "
                + "VALUES(?, ?, ?, ?, ?, ?, ?)";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, user.getUsername());
                ps.setString(2, user.getPasswordHash());
                ps.setString(3, user.getSalt());
                ps.setString(4, user.getNickname());
                ps.setString(5, user.getRole().name());
                ps.setDouble(6, user.getCreditScore());
                ps.setString(7, user.getCreatedAt());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return user.withId(keys.getLong(1));
                    }
                }
                throw new SQLException("创建用户失败，未获取到自增ID");
            }
        });
    }

    @Override
    public Optional<User> findById(long id) {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE id = ?";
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
    public Optional<User> findByUsername(String username) {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE username = ?";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(map(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public List<User> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM users ORDER BY id";
        return execute(conn -> {
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                List<User> users = new ArrayList<>();
                while (rs.next()) {
                    users.add(map(rs));
                }
                return users;
            }
        });
    }

    @Override
    public boolean updatePassword(long id, String passwordHash, String salt) {
        return update("UPDATE users SET password_hash = ?, salt = ? WHERE id = ?", ps -> {
            ps.setString(1, passwordHash);
            ps.setString(2, salt);
            ps.setLong(3, id);
        });
    }

    @Override
    public boolean updateNickname(long id, String nickname) {
        return update("UPDATE users SET nickname = ? WHERE id = ?", ps -> {
            ps.setString(1, nickname);
            ps.setLong(2, id);
        });
    }

    @Override
    public boolean updateCreditScore(long id, double creditScore) {
        return update("UPDATE users SET credit_score = ? WHERE id = ?", ps -> {
            ps.setDouble(1, creditScore);
            ps.setLong(2, id);
        });
    }

    @Override
    public boolean deleteById(long id) {
        return update("DELETE FROM users WHERE id = ?", ps -> ps.setLong(1, id));
    }

    @Override
    public boolean existsByUsername(String username) {
        String sql = "SELECT 1 FROM users WHERE username = ?";
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            }
        });
    }

    @Override
    public long count() {
        String sql = "SELECT COUNT(*) FROM users";
        return execute(conn -> {
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        });
    }

    private boolean update(String sql, ParameterSetter setter) {
        return execute(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                setter.set(ps);
                return ps.executeUpdate() > 0;
            }
        });
    }

    private static User map(ResultSet rs) throws SQLException {
        return new User(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("salt"),
                rs.getString("nickname"),
                UserRole.from(rs.getString("role")),
                rs.getDouble("credit_score"),
                rs.getString("created_at"));
    }

    @FunctionalInterface
    private interface ParameterSetter {
        void set(PreparedStatement ps) throws SQLException;
    }
}
