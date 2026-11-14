package com.campus.lowcarbon;

import com.campus.lowcarbon.db.DatabaseManager;
import com.campus.lowcarbon.db.DbInitializer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * 测试数据库工具：为每个测试用例创建独立的临时 SQLite 数据库。
 */
public final class TestDatabase {

    private static Path tempDir;

    private TestDatabase() {
    }

    public static void setUpFreshDatabase() throws IOException {
        tempDir = Files.createTempDirectory("lowcarbon-test-");
        Path dbFile = tempDir.resolve("test.db");
        DatabaseManager.reset();
        DatabaseManager.getInstance().initialize("jdbc:sqlite:" + dbFile.toAbsolutePath());
        DbInitializer.initSchema();
    }

    public static void tearDown() {
        DatabaseManager.reset();
        if (tempDir != null) {
            try (Stream<Path> walk = Files.walk(tempDir)) {
                walk.sorted(Comparator.reverseOrder())
                        .forEach(p -> {
                            try {
                                Files.deleteIfExists(p);
                            } catch (IOException ignored) {
                                // 清理失败不影响测试结果
                            }
                        });
            } catch (IOException ignored) {
                // 忽略清理异常
            }
            tempDir = null;
        }
    }
}
