package com.campus.lowcarbon.db;

import com.campus.lowcarbon.exception.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * 数据库初始化器：读取 classpath 下的 schema.sql 并执行。
 */
public final class DbInitializer {

    private static final String SCHEMA_RESOURCE = "/db/schema.sql";

    private DbInitializer() {
    }

    public static void initSchema() {
        String sql = readSchema();
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement stmt = conn.createStatement()) {
            for (String statement : sql.split(";")) {
                if (!statement.isBlank()) {
                    stmt.execute(statement);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("数据库初始化失败: " + e.getMessage(), e);
        }
    }

    private static String readSchema() {
        try (InputStream in = DbInitializer.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("找不到数据库脚本: " + SCHEMA_RESOURCE);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DataAccessException("读取数据库脚本失败", e);
        }
    }
}
