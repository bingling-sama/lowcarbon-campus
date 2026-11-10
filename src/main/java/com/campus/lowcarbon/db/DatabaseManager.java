package com.campus.lowcarbon.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.nio.file.Path;

/**
 * 数据库连接管理器（单例模式）。
 * 负责统一管理 SQLite 连接 URL，并向 DAO 层提供连接。
 */
public final class DatabaseManager {

    public static final String DEFAULT_URL = "jdbc:sqlite:campus.db";

    private static volatile DatabaseManager instance;

    private String url;

    private DatabaseManager() {
        this.url = DEFAULT_URL;
    }

    public static DatabaseManager getInstance() {
        if (instance == null) {
            synchronized (DatabaseManager.class) {
                if (instance == null) {
                    instance = new DatabaseManager();
                }
            }
        }
        return instance;
    }

    public synchronized void initialize(String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("数据库URL不能为空");
        }
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("未找到SQLite驱动", e);
        }
        this.url = url;
    }

    public Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(url);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return conn;
    }

    /**
     * 返回当前 SQLite 数据库文件路径（用于备份与恢复）。
     */
    public Path getDatabaseFile() {
        String path = url.startsWith("jdbc:sqlite:") ? url.substring("jdbc:sqlite:".length()) : url;
        return Path.of(path);
    }

    /**
     * 仅用于测试环境重置单例状态。
     */
    public static synchronized void reset() {
        instance = null;
    }
}
