package com.campus.lowcarbon;

import com.campus.lowcarbon.db.DatabaseManager;
import com.campus.lowcarbon.db.DbInitializer;
import com.campus.lowcarbon.gui.LoginFrame;
import com.campus.lowcarbon.gui.UiTheme;
import com.campus.lowcarbon.service.UserService;

import javax.swing.SwingUtilities;

/**
 * 应用入口：初始化数据库、应用主题并启动 Swing 图形界面。
 */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        UiTheme.init();
        DatabaseManager.getInstance().initialize(DatabaseManager.DEFAULT_URL);
        DbInitializer.initSchema();
        new UserService().ensureDefaultAdmin();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
