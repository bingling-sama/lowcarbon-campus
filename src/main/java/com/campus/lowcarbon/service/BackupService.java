package com.campus.lowcarbon.service;

import com.campus.lowcarbon.db.DatabaseManager;
import com.campus.lowcarbon.exception.DataAccessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * 数据备份与恢复服务（加分项）。
 * 备份采用 SQLite 的 VACUUM INTO 生成一致性副本；恢复用备份文件覆盖当前数据库文件。
 */
public class BackupService {

    private static final Logger log = LoggerFactory.getLogger(BackupService.class);

    public void backup(Path dest) {
        String sql = "VACUUM INTO '" + dest.toAbsolutePath().toString().replace("'", "''") + "'";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             Statement st = conn.createStatement()) {
            st.execute(sql);
            log.info("数据库备份成功 dest={}", dest.toAbsolutePath());
        } catch (SQLException e) {
            throw new DataAccessException("数据库备份失败: " + e.getMessage(), e);
        }
    }

    public void restore(Path src) {
        Path target = DatabaseManager.getInstance().getDatabaseFile();
        try {
            Files.copy(src, target, StandardCopyOption.REPLACE_EXISTING);
            log.info("数据库恢复成功 src={}", src.toAbsolutePath());
        } catch (IOException e) {
            throw new DataAccessException("数据库恢复失败: " + e.getMessage(), e);
        }
    }
}
