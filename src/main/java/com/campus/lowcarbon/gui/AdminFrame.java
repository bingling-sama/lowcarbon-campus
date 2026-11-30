package com.campus.lowcarbon.gui;

import com.campus.lowcarbon.gui.theme.DesignFonts;
import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ThemeAware;
import com.campus.lowcarbon.gui.ui.EmptyTable;
import com.campus.lowcarbon.gui.ui.GradientPanel;
import com.campus.lowcarbon.gui.ui.NameCache;
import com.campus.lowcarbon.gui.ui.StatCard;
import com.campus.lowcarbon.gui.ui.UiComponents;
import com.campus.lowcarbon.gui.ui.UiFeedback;
import com.campus.lowcarbon.gui.ui.UiFormat;
import com.campus.lowcarbon.gui.ui.UiKeys;
import com.campus.lowcarbon.gui.ui.UiStyles;
import com.campus.lowcarbon.gui.ui.UiTasks;
import com.campus.lowcarbon.gui.ui.UiUtils;
import com.campus.lowcarbon.gui.ui.VButton;
import com.campus.lowcarbon.gui.ui.ViewRefresher;
import com.campus.lowcarbon.model.Category;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemCategory;
import com.campus.lowcarbon.model.StatisticsReport;
import com.campus.lowcarbon.model.User;
import com.campus.lowcarbon.service.BackupService;
import com.campus.lowcarbon.service.CategoryService;
import com.campus.lowcarbon.service.ItemService;
import com.campus.lowcarbon.service.StatisticsService;
import com.campus.lowcarbon.service.UserService;
import com.campus.lowcarbon.util.CsvExporter;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 管理员后台窗口：用户管理、违规物品下架、类别维护、平台统计。
 *
 * <p>所有查询与文件操作经 {@link UiTasks} 离开 EDT，视图统一由 {@link ViewRefresher} 登记，
 * 反馈统一由 {@link UiFeedback} 呈现。
 */
public final class AdminFrame extends JFrame {

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final int TAB_USERS = 0;
    private static final int TAB_ITEMS = 1;
    private static final int TAB_CATEGORIES = 2;
    private static final int TAB_STATS = 3;

    private final User currentUser;
    private final UserService userService = new UserService();
    private final ItemService itemService = new ItemService();
    private final CategoryService categoryService = new CategoryService();
    private final StatisticsService statisticsService = new StatisticsService();
    private final BackupService backupService = new BackupService();
    private final NameCache names = new NameCache(userService, itemService);
    private final UiFeedback fb = new UiFeedback(this);
    private final ViewRefresher refresher = new ViewRefresher();

    private JTabbedPane tabs;
    private JLabel headerTitle;
    private JLabel headerInfo;
    private VButton headerSwitch;

    private final DefaultTableModel userModel = UiUtils.createModel("ID", "用户名", "昵称", "角色", "信用分", "注册时间");
    private final JTable userTable = new EmptyTable(userModel);
    private final VButton userResetButton = UiComponents.primary("重置密码");
    private final VButton userDeleteButton = UiComponents.danger("删除用户");

    private final DefaultTableModel itemModel = UiUtils.createModel("ID", "名称", "分类", "价格", "状态", "发布者");
    private final JTable itemTable = new EmptyTable(itemModel);
    private final VButton itemDetailButton = UiComponents.primary("查看详情");
    private final VButton itemRemoveButton = UiComponents.danger("违规下架");
    private final VButton itemDeleteButton = UiComponents.danger("删除物品");

    private final DefaultTableModel categoryModel = UiUtils.createModel("ID", "名称", "描述");
    private final JTable categoryTable = new EmptyTable(categoryModel);
    private final VButton categoryAddButton = UiComponents.primary("新增分类");
    private final VButton categoryDeleteButton = UiComponents.danger("删除分类");

    private final StatCard cardUsers = new StatCard("用户总数", UiFormat.count(0), "人", DesignTokens.StatusTone.SUCCESS);
    private final StatCard cardItems = new StatCard("物品总数", UiFormat.count(0), "件", DesignTokens.StatusTone.INFO);
    private final StatCard cardTrades = new StatCard("成交流转", UiFormat.count(0), "笔", DesignTokens.StatusTone.WARNING);
    private final StatCard cardCarbon = new StatCard("低碳减排", carbon(0), "kg CO2", DesignTokens.StatusTone.SUCCESS);
    private final JLabel statsUpdated = UiComponents.caption("更新时间 --");
    private final DefaultTableModel categoryStatsModel = UiUtils.createModel("分类", "成交流转数");
    private final JTable categoryStatsTable = new EmptyTable(categoryStatsModel);

    public AdminFrame(User user) {
        this.currentUser = user;
        setTitle("低碳校园资源循环流转系统 - 管理员后台 (" + user.getUsername() + ")");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1100, 760);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitSystem();
            }
        });

        setJMenuBar(buildMenuBar());

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildHeader(), BorderLayout.NORTH);

        tabs = new JTabbedPane();
        tabs.addTab("用户管理", buildUserPanel());
        tabs.addTab("物品管理", buildItemPanel());
        tabs.addTab("类别维护", buildCategoryPanel());
        tabs.addTab("统计报表", buildStatsPanel());
        for (int i = 0; i < tabs.getTabCount(); i++) {
            tabs.setMnemonicAt(i, KeyEvent.VK_1 + i);
        }
        tabs.setToolTipTextAt(TAB_USERS, "用户账号、信用分与密码维护");
        tabs.setToolTipTextAt(TAB_ITEMS, "核对违规内容、下架或删除物品");
        tabs.setToolTipTextAt(TAB_CATEGORIES, "维护后台分类目录");
        tabs.setToolTipTextAt(TAB_STATS, "平台统计与 CSV 导出");
        UiKeys.describe(tabs, "管理员后台页签：用户管理、物品管理、类别维护、统计报表，Alt+1 到 Alt+4 切换");
        root.add(tabs, BorderLayout.CENTER);
        root.add(fb.statusBar(), BorderLayout.SOUTH);
        setContentPane(root);
        UiComponents.windowDefaults(this, 1024, 704);

        styleTables();
        updateUserActions();
        updateItemActions();
        updateCategoryActions();
        registerRefreshes();
        installKeys(root);
        refresher.refreshAll();
        refresher.attach(tabs);
        fb.info("欢迎回来，" + currentUser.getNickname() + "：F5 刷新，Alt+1..4 切换页签");
    }

    // ---------- 头部、菜单、快捷键 ----------

    private JComponent buildHeader() {
        GradientPanel header = new GradientPanel();
        header.setLayout(new BorderLayout(DesignMetrics.S8, 0));
        header.setPreferredSize(new Dimension(0, DesignMetrics.S64));
        header.setBorder(BorderFactory.createEmptyBorder(0, DesignMetrics.PAD_MD, 0, DesignMetrics.PAD_MD));
        // 渐变与前景均在绘制/主题刷新时取色，切换亮暗主题不留过期颜色
        header.putClientProperty(ThemeAware.class, (ThemeAware) tokens -> applyHeaderColors());

        headerTitle = new JLabel("管理员后台");
        headerTitle.setFont(DesignFonts.of(DesignFonts.TextRole.SUBHEAD));
        headerInfo = new JLabel("管理员：" + currentUser.getNickname() + "（" + currentUser.getUsername() + "）");
        headerInfo.setFont(DesignFonts.of(DesignFonts.TextRole.BODY_SMALL));

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);
        left.add(headerTitle);
        left.add(headerInfo);

        headerSwitch = UiComponents.button("切换账号", VButton.Variant.FILLED, VButton.Size.SMALL);
        headerSwitch.setToolTipText("退出当前管理员账号，返回登录界面");
        UiKeys.describe(headerSwitch, "切换账号，快捷键 Ctrl+L");
        headerSwitch.addActionListener(e -> logout());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, DesignMetrics.S12, 0));
        right.setOpaque(false);
        right.add(headerSwitch);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        applyHeaderColors();
        return header;
    }

    private void applyHeaderColors() {
        Color fg = DesignTokens.onPrimary();
        if (headerTitle != null) {
            headerTitle.setForeground(fg);
        }
        if (headerInfo != null) {
            headerInfo.setForeground(DesignTokens.withAlpha(fg, 0.85f));
        }
    }

    private void refreshHeader() {
        if (headerInfo != null) {
            headerInfo.setText("管理员：" + currentUser.getNickname() + "（" + currentUser.getUsername() + "）");
        }
        applyHeaderColors();
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();
        JMenu systemMenu = new JMenu("系统");
        UiKeys.mnemonic(systemMenu, KeyEvent.VK_X, "系统菜单");

        JMenuItem refresh = new JMenuItem("刷新当前页签");
        prepareMenu(refresh, KeyEvent.VK_F, "刷新当前页签", "刷新当前页签的数据（F5 或 Ctrl+R）",
                KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0));
        refresh.addActionListener(e -> refreshCurrent());
        JMenuItem logout = new JMenuItem("退出登录");
        prepareMenu(logout, KeyEvent.VK_L, "退出登录", "切换到登录界面",
                KeyStroke.getKeyStroke(KeyEvent.VK_L, InputEvent.CTRL_DOWN_MASK));
        logout.addActionListener(e -> logout());
        JMenuItem exit = new JMenuItem("退出系统");
        prepareMenu(exit, KeyEvent.VK_Q, "退出系统", "确认后关闭整个应用",
                KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
        exit.addActionListener(e -> exitSystem());
        JMenuItem backup = new JMenuItem("备份数据库");
        prepareMenu(backup, KeyEvent.VK_B, "备份数据库", "将当前数据导出为 SQLite 备份",
                KeyStroke.getKeyStroke(KeyEvent.VK_B, InputEvent.CTRL_DOWN_MASK));
        backup.addActionListener(e -> backupDatabase());
        JMenuItem restore = new JMenuItem("恢复数据库");
        prepareMenu(restore, KeyEvent.VK_H, "恢复数据库", "从备份文件完整覆盖当前数据",
                KeyStroke.getKeyStroke(KeyEvent.VK_B, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
        restore.addActionListener(e -> restoreDatabase());
        systemMenu.add(refresh);
        systemMenu.addSeparator();
        systemMenu.add(logout);
        systemMenu.add(exit);
        systemMenu.addSeparator();
        systemMenu.add(backup);
        systemMenu.add(restore);
        bar.add(systemMenu);

        JMenu viewMenu = new JMenu("外观");
        UiKeys.mnemonic(viewMenu, KeyEvent.VK_W, "外观菜单");
        ButtonGroup group = new ButtonGroup();
        JRadioButtonMenuItem lightTheme = new JRadioButtonMenuItem("亮色主题");
        JRadioButtonMenuItem darkTheme = new JRadioButtonMenuItem("暗色主题");
        prepareMenu(lightTheme, KeyEvent.VK_G, "亮色主题", "切换到亮色主题", null);
        prepareMenu(darkTheme, KeyEvent.VK_D, "暗色主题", "切换到暗色主题", null);
        lightTheme.addActionListener(e -> UiTheme.setDark(false));
        darkTheme.addActionListener(e -> UiTheme.setDark(true));
        group.add(lightTheme);
        group.add(darkTheme);
        viewMenu.add(lightTheme);
        viewMenu.add(darkTheme);
        viewMenu.putClientProperty(ThemeAware.class, (ThemeAware) tokens -> {
            lightTheme.setSelected(!UiTheme.isDark());
            darkTheme.setSelected(UiTheme.isDark());
        });
        lightTheme.setSelected(!UiTheme.isDark());
        darkTheme.setSelected(UiTheme.isDark());
        bar.add(viewMenu);
        return bar;
    }

    private static void prepareMenu(JMenuItem item, int mnemonic, String name, String tooltip,
                                   KeyStroke accelerator) {
        UiKeys.mnemonic(item, mnemonic, name);
        item.setToolTipText(tooltip);
        UiKeys.describe(item, tooltip);
        if (accelerator != null) {
            item.setAccelerator(accelerator);
        }
    }

    private static void prepareButton(VButton button, int mnemonic, String name, String tooltip) {
        UiKeys.mnemonic(button, mnemonic, name);
        button.setToolTipText(tooltip);
        UiKeys.describe(button, tooltip);
    }

    private void installKeys(JComponent root) {
        UiKeys.shortcut(root, KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "admin.refresh.f5",
                this::refreshCurrent);
        UiKeys.shortcut(root, KeyStroke.getKeyStroke(KeyEvent.VK_R, InputEvent.CTRL_DOWN_MASK),
                "admin.refresh.ctrlR", this::refreshCurrent);
        for (int index = 0; index < 4; index++) {
            int tab = index;
            UiKeys.shortcut(root, KeyStroke.getKeyStroke(KeyEvent.VK_1 + index, InputEvent.ALT_DOWN_MASK),
                    "admin.tab." + index, () -> tabs.setSelectedIndex(tab));
        }
        UiKeys.shortcut(root, KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK),
                "admin.addCategory", this::addCategory);
        UiKeys.shortcut(root, KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK),
                "admin.focusTable", this::focusCurrentTable);
    }

    private void focusCurrentTable() {
        JTable table = switch (tabs.getSelectedIndex()) {
            case TAB_USERS -> userTable;
            case TAB_ITEMS -> itemTable;
            case TAB_CATEGORIES -> categoryTable;
            default -> categoryStatsTable;
        };
        table.requestFocusInWindow();
    }

    private void logout() {
        if (!UiComponents.confirm(this, "退出登录",
                "确认退出管理员「" + currentUser.getUsername() + "」并切换到登录界面？")) {
            return;
        }
        refresher.clear();
        new LoginFrame().setVisible(true);
        dispose();
    }

    private void exitSystem() {
        if (!UiComponents.confirmDestructive(this, "退出系统",
                "确认退出系统？正在进行的后台查询会被中断，未保存的操作将丢失。")) {
            return;
        }
        refresher.clear();
        fb.dispose();
        dispose();
        System.exit(0);
    }

    // ---------- 刷新总线 ----------

    private void registerRefreshes() {
        refresher.register(TAB_USERS, this::refreshUsers);
        refresher.register(TAB_ITEMS, this::refreshItems);
        refresher.register(TAB_CATEGORIES, this::refreshCategories);
        // 统计卡常刷（负索引），切到任何页签都会拿到最新数据
        refresher.register(-1, this::refreshStats);
        refresher.register(TAB_STATS, this::refreshStatsStamp);
        refresher.registerHeader(this::refreshHeader);
    }

    private void refreshCurrent() {
        refresher.refreshActive();
    }

    /** 任何 service 变更后的统一入口：名称缓存失效并刷新全部视图与头部。 */
    private void afterMutation() {
        names.invalidate();
        refresher.afterMutation();
    }

    private void styleTables() {
        UiStyles.styleTable(userTable, "暂无用户", "注册用户会显示在这里，选中行后可重置密码或删除账号");
        UiStyles.styleTable(itemTable, "暂无物品", "学生发布物品后显示在这里，双击可查看完整内容");
        UiStyles.styleTable(categoryTable, "暂无分类", "点击「新增分类」维护目录，双击可查看完整描述");
        UiStyles.styleTable(categoryStatsTable, "暂无成交流转", "有已成交的流转记录后，这里会按分类汇总数量");
        UiStyles.installStatusRenderer(itemTable, 4);
        categoryStatsTable.getColumnModel().getColumn(0).setPreferredWidth(160);
        UiKeys.describe(userTable, "用户列表，单击选中行后可用工具栏操作，双击重置密码");
        UiKeys.describe(itemTable, "物品列表，状态列以语义色标记，双击查看完整内容");
        UiKeys.describe(categoryTable, "后台分类目录，双击查看完整描述");
        UiKeys.describe(categoryStatsTable, "按分类汇总的已成交流转数");
    }

    // ---------- 用户管理 ----------

    private JPanel buildUserPanel() {
        VButton refresh = UiComponents.ghost("刷新");
        prepareButton(userResetButton, KeyEvent.VK_P, "重置密码", "为选中用户设置新密码（6-32 位，遮蔽输入）");
        prepareButton(userDeleteButton, KeyEvent.VK_U, "删除用户", "级联删除选中用户及其全部数据，不可恢复");
        prepareButton(refresh, KeyEvent.VK_S, "刷新用户列表", "重新加载用户列表（F5）");
        userResetButton.addActionListener(e -> resetPassword());
        userDeleteButton.addActionListener(e -> deleteUser());
        refresh.addActionListener(e -> refreshUsers());
        userTable.getSelectionModel().addListSelectionListener(e -> updateUserActions());
        UiStyles.installDoubleClick(userTable, this::resetPassword);

        JPanel toolbar = UiComponents.toolbar(userResetButton, userDeleteButton, refresh,
                UiComponents.urgency("重置后原密码立即失效"),
                UiComponents.caption("选中行后可操作 · F5 刷新"));
        return tabPanel(toolbar, new JScrollPane(userTable), null);
    }

    private void updateUserActions() {
        long id = UiUtils.selectedId(userTable);
        boolean selected = id > 0;
        userResetButton.setEnabled(selected);
        userDeleteButton.setEnabled(selected && id != currentUser.getId());
    }

    private void refreshUsers() {
        UiTasks.run(this, fb, () -> {
            return loadUserRows();
        }, rows -> {
            UiUtils.replaceRows(userModel, rows);
            updateUserActions();
        }, e -> fb.error("用户列表加载失败：" + messageOf(e)));
    }

    private List<Object[]> loadUserRows() {
        List<Object[]> rows = new ArrayList<>();
        for (User u : userService.listAll()) {
            rows.add(new Object[]{UiFormat.id(u.getId()), u.getUsername(), u.getNickname(),
                    u.getRole().getLabel(), UiFormat.credit(u.getCreditScore()),
                    UiFormat.timestamp(u.getCreatedAt())});
        }
        return rows;
    }

    private void resetPassword() {
        long id = UiUtils.selectedId(userTable);
        if (id <= 0) {
            fb.error("请先选择用户");
            return;
        }
        String username = modelValue(userTable, 1);
        String idText = modelValue(userTable, 0);
        char[] secret = UiComponents.passwordDialog(this, "重置密码",
                "为用户「" + username + "」（" + idText + "）设置新密码：长度 6-32 位，遮蔽输入。");
        if (secret == null) {
            return;
        }
        String newPwd = new String(secret);
        Arrays.fill(secret, '\0');
        if (!UiComponents.confirm(this, "确认重置密码",
                "确认将用户「" + username + "」（" + idText + "）的密码重置？原密码将立即失效。")) {
            return;
        }
        UiTasks.run(this, fb, () -> {
            userService.resetPassword(id, newPwd);
        }, () -> {
            fb.success("用户「" + username + "」的密码已重置");
            afterMutation();
        }, e -> fb.error("密码重置失败：" + messageOf(e)));
    }

    private void deleteUser() {
        long id = UiUtils.selectedId(userTable);
        if (id <= 0) {
            fb.error("请先选择用户");
            return;
        }
        if (id == currentUser.getId()) {
            fb.error("不能删除当前登录的管理员账号");
            return;
        }
        String username = modelValue(userTable, 1);
        String idText = modelValue(userTable, 0);
        if (!UiComponents.confirmDestructive(this, "删除用户",
                "确认删除用户「" + username + "」（" + idText
                        + "）？其发布的物品、收藏、流转记录与评价将级联删除且不可恢复。")) {
            return;
        }
        UiTasks.run(this, fb, () -> {
            userService.deleteUser(id);
        }, () -> {
            fb.success("用户「" + username + "」已删除，相关数据已级联清理");
            afterMutation();
        }, e -> fb.error("删除用户失败：" + messageOf(e)));
    }

    // ---------- 物品管理 ----------

    private JPanel buildItemPanel() {
        VButton refresh = UiComponents.ghost("刷新");
        prepareButton(itemDetailButton, KeyEvent.VK_V, "查看详情", "查看选中物品的完整描述，便于判断是否违规");
        prepareButton(itemRemoveButton, KeyEvent.VK_T, "违规下架", "下架违规物品，下架不可恢复");
        prepareButton(itemDeleteButton, KeyEvent.VK_E, "删除物品", "级联删除物品及其收藏、流转记录、评价，不可恢复");
        prepareButton(refresh, KeyEvent.VK_S, "刷新物品列表", "重新加载物品列表（F5）");
        itemDetailButton.addActionListener(e -> viewItemDetail());
        itemRemoveButton.addActionListener(e -> removeItem());
        itemDeleteButton.addActionListener(e -> deleteItem());
        refresh.addActionListener(e -> refreshItems());
        itemTable.getSelectionModel().addListSelectionListener(e -> updateItemActions());
        UiStyles.installDoubleClick(itemTable, this::viewItemDetail);

        JPanel toolbar = UiComponents.toolbar(itemDetailButton, itemRemoveButton, itemDeleteButton, refresh,
                UiComponents.urgency("下架不可恢复，请先核对内容"),
                UiComponents.caption("双击行查看完整描述"));
        return tabPanel(toolbar, new JScrollPane(itemTable), null);
    }

    private void updateItemActions() {
        int row = UiUtils.selectedModelRow(itemTable);
        boolean selected = row >= 0;
        itemDetailButton.setEnabled(selected);
        itemDeleteButton.setEnabled(selected);
        String status = selected ? String.valueOf(itemModel.getValueAt(row, 4)) : "";
        boolean removed = "已下架".equals(status);
        itemRemoveButton.setEnabled(selected && !removed);
        itemRemoveButton.setToolTipText(removed ? "该物品已下架，无需重复下架" : "下架违规物品，下架不可恢复");
    }

    private void refreshItems() {
        UiTasks.run(this, fb, () -> {
            return loadItemRows();
        }, rows -> {
            UiUtils.replaceRows(itemModel, rows);
            updateItemActions();
        }, e -> fb.error("物品列表加载失败：" + messageOf(e)));
    }

    private List<Object[]> loadItemRows() {
        names.load();
        List<Object[]> rows = new ArrayList<>();
        for (Item it : itemService.listAll()) {
            rows.add(new Object[]{UiFormat.id(it.getId()), it.getName(), it.getCategory().getLabel(),
                    UiFormat.price(it.getPrice()), it.getStatus().getLabel(), names.userName(it.getOwnerId())});
        }
        return rows;
    }

    private void viewItemDetail() {
        long id = UiUtils.selectedId(itemTable);
        if (id <= 0) {
            fb.error("请先选择物品");
            return;
        }
        UiTasks.run(this, fb, () -> {
            Item item = itemService.getItem(id);
            names.load();
            return new String[]{
                    "编号：" + UiFormat.id(id),
                    "名称：" + item.getName(),
                    "分类：" + item.getCategory().getLabel(),
                    "价格：" + UiFormat.price(item.getPrice()),
                    "状态：" + item.getStatus().getLabel(),
                    "发布者：" + names.userName(item.getOwnerId()),
                    "标签：" + blankToDash(item.getTags()),
                    "发布时间：" + UiFormat.timestamp(item.getCreatedAt()),
                    "描述：" + blankToDash(item.getDescription())};
        }, lines -> showInfoDialog("物品详情", lines),
                e -> fb.error("物品详情加载失败：" + messageOf(e)));
    }

    private void removeItem() {
        long id = UiUtils.selectedId(itemTable);
        if (id <= 0) {
            fb.error("请先选择物品");
            return;
        }
        String name = modelValue(itemTable, 1);
        String idText = modelValue(itemTable, 0);
        if (!UiComponents.confirmDestructive(this, "违规下架",
                "确认下架违规物品「" + name + "」（" + idText
                        + "）？下架不可恢复，物品将从在售与检索列表中移除。")) {
            return;
        }
        UiTasks.run(this, fb, () -> {
            itemService.adminRemoveItem(id);
        }, () -> {
            fb.success("物品「" + name + "」已下架");
            afterMutation();
        }, e -> fb.error("违规下架失败：" + messageOf(e)));
    }

    private void deleteItem() {
        long id = UiUtils.selectedId(itemTable);
        if (id <= 0) {
            fb.error("请先选择物品");
            return;
        }
        String name = modelValue(itemTable, 1);
        String idText = modelValue(itemTable, 0);
        if (!UiComponents.confirmDestructive(this, "删除物品",
                "确认彻底删除物品「" + name + "」（" + idText
                        + "）？其收藏、流转记录、评价将级联删除且不可恢复。")) {
            return;
        }
        UiTasks.run(this, fb, () -> {
            itemService.adminDeleteItem(id);
        }, () -> {
            fb.success("物品「" + name + "」已删除");
            afterMutation();
        }, e -> fb.error("删除物品失败：" + messageOf(e)));
    }

    // ---------- 类别维护 ----------

    private JPanel buildCategoryPanel() {
        VButton refresh = UiComponents.ghost("刷新");
        prepareButton(categoryAddButton, KeyEvent.VK_N, "新增分类", "在一个对话框中填写分类名称与描述（Ctrl+N）");
        prepareButton(categoryDeleteButton, KeyEvent.VK_C, "删除分类", "删除选中的分类目录，不可恢复");
        prepareButton(refresh, KeyEvent.VK_S, "刷新分类列表", "重新加载分类列表（F5）");
        categoryAddButton.addActionListener(e -> addCategory());
        categoryDeleteButton.addActionListener(e -> removeCategory());
        refresh.addActionListener(e -> refreshCategories());
        categoryTable.getSelectionModel().addListSelectionListener(e -> updateCategoryActions());
        UiStyles.installDoubleClick(categoryTable, this::viewCategoryDetail);

        JPanel toolbar = UiComponents.toolbar(categoryAddButton, categoryDeleteButton, refresh,
                UiComponents.urgency("名称不超过 30 字，重名由系统校验"),
                UiComponents.caption("双击行查看完整描述"));
        JComponent note = UiComponents.caption("此处维护后台分类目录；物品发布时的分类使用系统枚举（教材图书等），两者互不影响。");
        return tabPanel(toolbar, new JScrollPane(categoryTable), note);
    }

    private void updateCategoryActions() {
        categoryDeleteButton.setEnabled(UiUtils.selectedModelRow(categoryTable) >= 0);
    }

    private void refreshCategories() {
        UiTasks.run(this, fb, () -> {
            return loadCategoryRows();
        }, rows -> {
            UiUtils.replaceRows(categoryModel, rows);
            updateCategoryActions();
        }, e -> fb.error("分类列表加载失败：" + messageOf(e)));
    }

    private List<Object[]> loadCategoryRows() {
        List<Object[]> rows = new ArrayList<>();
        for (Category c : categoryService.listAll()) {
            rows.add(new Object[]{UiFormat.id(c.getId()), c.getName(), blankToDash(c.getDescription())});
        }
        return rows;
    }

    private void addCategory() {
        String[] values = UiComponents.showFormDialog(this, "新增分类",
                "分类名称", "必填且不超过 30 个字符，重名由系统校验",
                "分类描述", "选填，简要说明分类用途");
        if (values == null) {
            return;
        }
        String name = values[0] == null ? "" : values[0].trim();
        String desc = values[1] == null ? "" : values[1].trim();
        UiTasks.run(this, fb, () -> {
            categoryService.add(name, desc);
        }, () -> {
            fb.success("分类「" + name + "」新增成功");
            afterMutation();
        }, e -> fb.error("新增分类失败：" + messageOf(e)));
    }

    private void removeCategory() {
        long id = UiUtils.selectedId(categoryTable);
        if (id <= 0) {
            fb.error("请先选择分类");
            return;
        }
        String name = modelValue(categoryTable, 1);
        String idText = modelValue(categoryTable, 0);
        if (!UiComponents.confirmDestructive(this, "删除分类",
                "确认删除分类「" + name + "」（" + idText + "）？该后台分类目录将被移除且不可恢复。")) {
            return;
        }
        UiTasks.run(this, fb, () -> {
            categoryService.remove(id);
        }, () -> {
            fb.success("分类「" + name + "」已删除");
            afterMutation();
        }, e -> fb.error("删除分类失败：" + messageOf(e)));
    }

    private void viewCategoryDetail() {
        int row = UiUtils.selectedModelRow(categoryTable);
        if (row < 0) {
            return;
        }
        showInfoDialog("分类详情", new String[]{
                "编号：" + modelValue(categoryTable, 0),
                "名称：" + modelValue(categoryTable, 1),
                "描述：" + modelValue(categoryTable, 2),
                "提示：物品发布时的分类使用系统枚举，此目录仅用于后台维护。"});
    }

    // ---------- 统计报表 ----------

    private JPanel buildStatsPanel() {
        VButton export = UiComponents.primary("导出 CSV");
        VButton refresh = UiComponents.ghost("刷新统计");
        prepareButton(export, KeyEvent.VK_O, "导出 CSV", "导出当前平台统计报表为 CSV 文件");
        prepareButton(refresh, KeyEvent.VK_S, "刷新统计", "重新生成统计报表（F5）");
        export.addActionListener(e -> exportCsv());
        refresh.addActionListener(e -> refreshStats());

        JPanel toolbar = UiComponents.toolbar(export, refresh,
                UiComponents.urgency("导出当前报表的完整数据"), statsUpdated);

        JPanel north = new JPanel();
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.setOpaque(false);
        JComponent section = UiComponents.sectionTitle("平台统计", "汇总注册、发布、成交流转与低碳减排数据");
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        north.add(section);
        north.add(Box.createVerticalStrut(DesignMetrics.S16));
        JPanel cards = new JPanel(new GridLayout(1, 4, DesignMetrics.S16, 0));
        cards.setOpaque(false);
        cards.setAlignmentX(Component.LEFT_ALIGNMENT);
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        cards.add(cardUsers);
        cards.add(cardItems);
        cards.add(cardTrades);
        cards.add(cardCarbon);
        north.add(cards);
        north.add(Box.createVerticalStrut(DesignMetrics.S24));
        JComponent detailTitle = UiComponents.sectionTitle("各类物品成交流转数量", "仅统计已成交的流转记录");
        detailTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        north.add(detailTitle);
        north.add(Box.createVerticalStrut(DesignMetrics.S8));

        JPanel center = new JPanel(new BorderLayout(0, DesignMetrics.S8));
        center.setOpaque(false);
        center.add(north, BorderLayout.NORTH);
        center.add(tableCard(new JScrollPane(categoryStatsTable)), BorderLayout.CENTER);

        JPanel panel = tabPanel(toolbar, center, null);
        return panel;
    }

    private void refreshStatsStamp() {
        statsUpdated.setText("更新时间 " + LocalTime.now().format(CLOCK));
    }

    private void refreshStats() {
        UiTasks.run(this, fb, () -> {
            return statisticsService.generateReport();
        }, this::applyStats, e -> fb.error("统计报表加载失败：" + messageOf(e)));
    }

    private void applyStats(StatisticsReport report) {
        cardUsers.setValue(UiFormat.count(report.getUserCount()));
        cardItems.setValue(UiFormat.count(report.getItemCount()));
        cardTrades.setValue(UiFormat.count(report.getCompletedCirculationCount()));
        cardCarbon.setValue(carbon(report.getCarbonReduction()));
        List<Object[]> rows = new ArrayList<>();
        for (Map.Entry<ItemCategory, Long> entry : report.getCompletedByCategory().entrySet()) {
            rows.add(new Object[]{entry.getKey().getLabel(), UiFormat.count(entry.getValue())});
        }
        UiUtils.replaceRows(categoryStatsModel, rows);
        refreshStatsStamp();
    }

    private void exportCsv() {
        JFileChooser chooser = fileChooser("选择 CSV 导出位置", "导出", "CSV 文件 (*.csv)", "csv");
        chooser.setSelectedFile(new File("statistics-" + LocalDate.now() + ".csv"));
        chooser.setApproveButtonToolTipText("将当前统计报表导出到所选位置");
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path file = withExtension(chooser.getSelectedFile().toPath(), ".csv");
        UiTasks.run(this, fb, () -> {
            try {
                CsvExporter.exportStatistics(statisticsService.generateReport(), file);
                return null;
            } catch (RuntimeException e) {
                return "导出 CSV 失败：" + messageOf(e);
            }
        }, failure -> {
            if (failure == null) {
                fb.success("已导出到：" + file.toAbsolutePath());
            } else {
                fb.error(failure);
            }
        });
    }

    // ---------- 备份与恢复 ----------

    private void backupDatabase() {
        JFileChooser chooser = fileChooser("选择备份文件保存位置", "保存", "SQLite 数据库 (*.db)", "db");
        chooser.setSelectedFile(new File("campus-backup-" + LocalDate.now() + ".db"));
        chooser.setApproveButtonToolTipText("将当前数据库完整备份到所选文件");
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path file = withExtension(chooser.getSelectedFile().toPath(), ".db");
        if (Files.exists(file)) {
            fb.error("备份文件已存在，请换一个文件名：" + file.getFileName());
            return;
        }
        UiTasks.run(this, fb, () -> {
            try {
                backupService.backup(file);
                return null;
            } catch (RuntimeException e) {
                return "备份失败：" + messageOf(e);
            }
        }, failure -> {
            if (failure == null) {
                fb.success("备份成功：" + file.toAbsolutePath());
            } else {
                fb.error(failure);
            }
        });
    }

    private void restoreDatabase() {
        JFileChooser chooser = fileChooser("选择要恢复的数据库备份", "恢复", "SQLite 数据库 (*.db)", "db");
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        chooser.setApproveButtonToolTipText("用所选备份完整覆盖当前数据");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path file = chooser.getSelectedFile().toPath();
        if (!Files.isRegularFile(file)) {
            fb.error("请选择存在的备份文件：" + file);
            return;
        }
        if (!file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".db")) {
            fb.error("仅支持 .db 格式的备份文件");
            return;
        }
        if (!isSqliteFile(file)) {
            fb.error("所选文件不是有效的 SQLite 备份：" + file.getFileName());
            return;
        }
        if (!UiComponents.confirmDestructive(this, "恢复数据库",
                "确认从备份文件「" + file.getFileName() + "」恢复？将完整覆盖当前全部数据（用户、物品、分类、收藏、流转记录与评价），"
                        + "且不可撤销；恢复前会自动生成一份安全备份。")) {
            return;
        }
        Path safety = Path.of("campus-pre-restore-" + LocalDateTime.now().format(FILE_STAMP) + ".db");
        UiTasks.run(this, fb, () -> {
            try {
                backupService.backup(safety);
            } catch (RuntimeException e) {
                return "安全备份创建失败，已取消恢复：" + messageOf(e);
            }
            try {
                backupService.restore(file);
            } catch (RuntimeException e) {
                return "恢复失败：" + messageOf(e) + "，安全备份：" + safety.toAbsolutePath();
            }
            return null;
        }, failure -> {
            if (failure != null) {
                fb.error(failure);
                return;
            }
            afterMutation();
            fb.success("恢复成功，建议重启应用（安全备份：" + safety.toAbsolutePath() + "）");
        });
    }

    // ---------- 通用工具 ----------

    private JPanel tabPanel(JComponent toolbar, JComponent content, JComponent caption) {
        JPanel panel = new JPanel(new BorderLayout(0, DesignMetrics.S8));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(DesignMetrics.PAD_MD, DesignMetrics.PAD_MD,
                DesignMetrics.PAD_MD, DesignMetrics.PAD_MD));
        JPanel north = new JPanel(new BorderLayout(0, DesignMetrics.S4));
        north.setOpaque(false);
        north.add(toolbar, BorderLayout.NORTH);
        if (caption != null) {
            north.add(caption, BorderLayout.CENTER);
        }
        panel.add(north, BorderLayout.NORTH);
        panel.add(content instanceof JScrollPane ? tableCard(content) : content, BorderLayout.CENTER);
        return panel;
    }

    private static JPanel tableCard(JComponent content) {
        JPanel card = UiComponents.card(DesignMetrics.R_LARGE, DesignMetrics.Elevation.SUBTLE, DesignMetrics.PAD_SM);
        card.setLayout(new BorderLayout());
        content.setBorder(BorderFactory.createEmptyBorder());
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private void showInfoDialog(String title, String[] lines) {
        JOptionPane.showOptionDialog(this, UiComponents.infoPanel(lines), title,
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null,
                new Object[]{"关闭"}, "关闭");
    }

    private String modelValue(JTable table, int column) {
        int row = UiUtils.selectedModelRow(table);
        if (row < 0) {
            return "";
        }
        Object value = table.getModel().getValueAt(row, column);
        return value == null ? "" : value.toString();
    }

    private static JFileChooser fileChooser(String title, String approve, String filterText, String extension) {
        JFileChooser chooser = new JFileChooser();
        chooser.setLocale(Locale.SIMPLIFIED_CHINESE);
        chooser.setDialogTitle(title);
        chooser.setApproveButtonText(approve);
        chooser.setFileFilter(new FileNameExtensionFilter(filterText, extension));
        chooser.updateUI();
        return chooser;
    }

    private static Path withExtension(Path path, String extension) {
        String name = path.getFileName().toString();
        if (name.toLowerCase(Locale.ROOT).endsWith(extension)) {
            return path;
        }
        return path.resolveSibling(name + extension);
    }

    private static boolean isSqliteFile(Path file) {
        byte[] expected = "SQLite format 3\u0000".getBytes(StandardCharsets.US_ASCII);
        try (InputStream in = Files.newInputStream(file)) {
            byte[] header = in.readNBytes(expected.length);
            return Arrays.equals(header, expected);
        } catch (Exception e) {
            return false;
        }
    }

    private static String blankToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private static String carbon(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String messageOf(Throwable e) {
        String message = e == null || e.getMessage() == null ? "" : e.getMessage().replaceAll("\\s+", " ").trim();
        if (message.isBlank()) {
            return "请稍后重试";
        }
        return message.length() > 120 ? message.substring(0, 120) + "…" : message;
    }
}
