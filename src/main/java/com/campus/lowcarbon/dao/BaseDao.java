package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.db.DatabaseManager;
import com.campus.lowcarbon.exception.DataAccessException;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * DAO 抽象基类（模板方法模式）。
 * 统一封装连接获取、资源释放与事务边界，子类只需实现具体 SQL 步骤。
 */
public abstract class BaseDao {

    /**
     * 模板方法：管理连接与资源关闭。
     */
    protected <T> T execute(SqlExecutor<T> executor) {
        try (Connection conn = DatabaseManager.getInstance().getConnection()) {
            return executor.execute(conn);
        } catch (SQLException e) {
            throw new DataAccessException("数据库访问失败: " + e.getMessage(), e);
        }
    }

    /**
     * 模板方法：事务执行，发生异常时回滚。
     */
    protected <T> T executeInTransaction(TransactionExecutor<T> executor) {
        try (Connection conn = DatabaseManager.getInstance().getConnection()) {
            conn.setAutoCommit(false);
            try {
                T result = executor.execute(conn);
                conn.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("事务执行失败: " + e.getMessage(), e);
        }
    }

    @FunctionalInterface
    protected interface SqlExecutor<T> {
        T execute(Connection conn) throws SQLException;
    }

    @FunctionalInterface
    protected interface TransactionExecutor<T> {
        T execute(Connection conn) throws SQLException;
    }
}
