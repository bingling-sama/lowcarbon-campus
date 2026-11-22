package com.campus.lowcarbon.gui;

import com.campus.lowcarbon.gui.theme.DesignFonts;
import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ThemeAware;
import com.campus.lowcarbon.gui.ui.EmptyTable;
import com.campus.lowcarbon.gui.ui.FormBuilder;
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
import com.campus.lowcarbon.model.CirculationRecord;
import com.campus.lowcarbon.model.CirculationStatus;
import com.campus.lowcarbon.model.Evaluation;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemCategory;
import com.campus.lowcarbon.model.ItemStatus;
import com.campus.lowcarbon.model.User;
import com.campus.lowcarbon.service.CirculationService;
import com.campus.lowcarbon.service.EvaluationService;
import com.campus.lowcarbon.service.FavoriteService;
import com.campus.lowcarbon.service.ItemService;
import com.campus.lowcarbon.service.UserService;
import com.campus.lowcarbon.util.ValidationUtils;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 学生用户主窗口：发布、检索、收藏、流转沟通、评价、我的物品。
 *
 * <p>所有数据加载都经 {@link UiTasks} 在后台线程查询服务，成功后回到 EDT 用
 * {@link UiUtils#replaceRows} 替换模型；增删改后统一调用 {@link ViewRefresher#afterMutation()}。
 */
public final class MainFrame extends JFrame {

    private static final int TAB_HOME = 0;
    private static final int TAB_PUBLISH = 1;
    private static final int TAB_SEARCH = 2;
    private static final int TAB_MINE = 3;
    private static final int TAB_FAVORITES = 4;
    private static final int TAB_CIRCULATION = 5;
    private static final int TAB_EVALUATION = 6;
    private static final int TAB_COUNT = 7;

    /** 「仅看在售」筛选：按模型列 4 的状态标签过滤，不改动 DAO / service。 */
    private static final RowFilter<TableModel, Integer> AVAILABLE_ONLY = new RowFilter<>() {
        @Override
        public boolean include(Entry<? extends TableModel, ? extends Integer> entry) {
            return ItemStatus.AVAILABLE.getLabel().equals(String.valueOf(entry.getValue(4)));
        }
    };

    private record ReceivedView(List<Object[]> rows, int pending) {
    }

    private record EvaluationView(double credit, List<Object[]> received, List<Object[]> pending) {
    }

    private record EvalTarget(String targetName, String itemName) {
    }

    private final User currentUser;
    private final ItemService itemService = new ItemService();
    private final UserService userService = new UserService();
    private final FavoriteService favoriteService = new FavoriteService();
    private final CirculationService circulationService = new CirculationService();
    private final EvaluationService evaluationService = new EvaluationService();
    private final NameCache names = new NameCache(userService, itemService);
    private final ViewRefresher refresher = new ViewRefresher();
    private final UiFeedback fb;

    private JTabbedPane tabs;
    private JLabel headerInfo;
    private Consumer<DesignTokens> themeMenuListener;

    // 首页统计与紧迫感提示（不再冻结在构造时）
    private final StatCard creditCard = new StatCard("我的信用分", "—", "分", DesignTokens.StatusTone.SUCCESS);
    private final StatCard itemCard = new StatCard("我的物品", "—", "件", DesignTokens.StatusTone.INFO);
    private final StatCard favoriteCard = new StatCard("我的收藏", "—", "件", DesignTokens.StatusTone.WARNING);
    private final StatCard pendingCard = new StatCard("待处理请求", "—", "条", DesignTokens.StatusTone.ERROR);
    private JLabel homeUrgency;
    private JLabel receivedUrgency;

    // 发布表单
    private final FormBuilder publishForm = new FormBuilder();
    private final JTextField pName = UiComponents.input("例如：闲置高等数学教材", 24);
    private final JComboBox<ItemCategory> pCategory =
            UiComponents.enumCombo(ItemCategory.values(), ItemCategory::getLabel);
    private final JTextArea pDesc = UiComponents.textArea(4);
    private final JTextField pPrice = UiComponents.input("0.00", 16);
    private final JTextField pTags = UiComponents.input("教材,九成新", 24);

    // 检索
    private final FormBuilder searchRules = new FormBuilder();
    private final JTextField sKeyword = UiComponents.input("名称、描述或标签", 16);
    private final JComboBox<String> sCategory = UiComponents.enumCombo(categoryLabels(), text -> text);
    private final JTextField sMin = UiComponents.input("不限", 8);
    private final JTextField sMax = UiComponents.input("不限", 8);
    private final DefaultTableModel searchModel = UiUtils.createModel("ID", "名称", "分类", "价格", "状态", "标签", "发布者");
    private final JTable searchTable = new EmptyTable(searchModel);
    private JToggleButton onlySaleChip;
    private JLabel searchCaption;
    private VButton searchFavoriteButton;
    private VButton searchIntentButton;
    private VButton searchDetailButton;
    private boolean favoriteState;

    // 我的物品 / 我的收藏
    private final DefaultTableModel mineModel = UiUtils.createModel("ID", "名称", "分类", "价格", "状态");
    private final JTable mineTable = new EmptyTable(mineModel);
    private final DefaultTableModel favoriteModel = UiUtils.createModel("ID", "名称", "分类", "价格", "状态");
    private final JTable favoriteTable = new EmptyTable(favoriteModel);
    private VButton mineEditButton;
    private VButton mineDelistButton;
    private VButton favoriteRemoveButton;

    // 供需流转
    private final DefaultTableModel sentModel = UiUtils.createModel("ID", "物品", "卖家", "状态", "发起时间");
    private final JTable sentTable = new EmptyTable(sentModel);
    private final DefaultTableModel receivedModel = UiUtils.createModel("ID", "物品", "买家", "状态", "发起时间");
    private final JTable receivedTable = new EmptyTable(receivedModel);
    private VButton sentCancelButton;
    private VButton receivedConfirmButton;
    private VButton receivedRejectButton;

    // 信用评价
    private final JLabel creditLabel = UiComponents.label("—", DesignFonts.TextRole.BODY_LARGE);
    private final DefaultTableModel receivedEvalModel = UiUtils.createModel("ID", "评分", "评语", "时间");
    private final JTable receivedEvalTable = new EmptyTable(receivedEvalModel);
    private final DefaultTableModel pendingEvalModel = UiUtils.createModel("记录ID", "物品", "对方", "时间");
    private final JTable pendingEvalTable = new EmptyTable(pendingEvalModel);
    private VButton evaluateButton;

    public MainFrame(User user) {
        this.currentUser = user;
        setTitle("低碳校园资源循环流转系统 - " + user.getNickname() + " (" + user.getUsername() + ")");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1120, 760);
        setLocationRelativeTo(null);
        fb = new UiFeedback(this);

        setJMenuBar(buildMenuBar());

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildHeader(), BorderLayout.NORTH);
        tabs = new JTabbedPane();
        tabs.addTab("首页", buildHomePanel());
        tabs.addTab("发布物品", buildPublishPanel());
        tabs.addTab("物品检索", buildSearchPanel());
        tabs.addTab("我的物品", buildMinePanel());
        tabs.addTab("我的收藏", buildFavoritePanel());
        tabs.addTab("供需流转", buildCirculationPanel());
        tabs.addTab("信用评价", buildEvaluationPanel());
        root.add(tabs, BorderLayout.CENTER);
        root.add(fb.statusBar(), BorderLayout.SOUTH);
        setContentPane(root);
        UiComponents.windowDefaults(this, 1024, 704);

        installTableStyles();
        installShortcuts(root);
        installRefresher();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApp();
            }

            @Override
            public void windowClosed(WindowEvent e) {
                if (themeMenuListener != null) {
                    UiTheme.removeThemeListener(themeMenuListener);
                }
                refresher.clear();
            }
        });
    }

    // ---------- 头部与菜单 ----------

    private JComponent buildHeader() {
        JPanel wrapper = new JPanel(new BorderLayout());

        GradientPanel banner = new GradientPanel();
        banner.setLayout(new BorderLayout(DesignMetrics.S16, 0));
        banner.setBorder(BorderFactory.createEmptyBorder(DesignMetrics.S12, DesignMetrics.S24,
                DesignMetrics.S12, DesignMetrics.S24));
        banner.setPreferredSize(new Dimension(0, DesignMetrics.S64));
        JLabel title = headerLabel("低碳校园资源循环流转系统", DesignFonts.TextRole.SUBHEAD);
        headerInfo = headerLabel("欢迎，" + currentUser.getNickname() + "（" + currentUser.getUsername() + "）",
                DesignFonts.TextRole.BODY_SMALL);

        VButton switchButton = UiComponents.button("切换账号", VButton.Variant.FILLED, VButton.Size.SMALL);
        switchButton.addActionListener(e -> switchAccount());
        accessible(switchButton, "切换账号", "确认后返回登录窗口并更换账号", KeyEvent.VK_T);

        JPanel right = new JPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.X_AXIS));
        right.setOpaque(false);
        right.add(headerInfo);
        right.add(Box.createHorizontalStrut(DesignMetrics.S12));
        right.add(switchButton);
        banner.add(title, BorderLayout.WEST);
        banner.add(right, BorderLayout.EAST);

        // 常驻导航条：关键动作在任意页面都可达（headerNav 尚未提供，使用 toolbar + ghost 按钮）
        VButton navPublish = UiComponents.ghost("发布物品");
        navPublish.addActionListener(e -> tabs.setSelectedIndex(TAB_PUBLISH));
        VButton navSearch = UiComponents.ghost("物品检索");
        navSearch.addActionListener(e -> tabs.setSelectedIndex(TAB_SEARCH));
        VButton navFavorites = UiComponents.ghost("我的收藏");
        navFavorites.addActionListener(e -> tabs.setSelectedIndex(TAB_FAVORITES));
        accessible(navPublish, "导航到发布物品", "打开发布物品表单（Ctrl+N）", KeyEvent.VK_P);
        accessible(navSearch, "导航到物品检索", "打开物品检索（Ctrl+F）", KeyEvent.VK_S);
        accessible(navFavorites, "导航到我的收藏", "打开我的收藏", KeyEvent.VK_C);
        JPanel nav = UiComponents.toolbar(UiComponents.caption("快捷导航"),
                navPublish, navSearch, navFavorites);

        wrapper.add(banner, BorderLayout.NORTH);
        wrapper.add(nav, BorderLayout.SOUTH);
        return wrapper;
    }

    private JLabel headerLabel(String text, DesignFonts.TextRole role) {
        JLabel label = new JLabel(text);
        label.setFont(DesignFonts.of(role));
        label.setForeground(DesignTokens.onPrimary());
        label.putClientProperty(ThemeAware.class,
                (ThemeAware) tokens -> label.setForeground(DesignTokens.onPrimary()));
        return label;
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();

        JMenu systemMenu = new JMenu("系统");
        UiKeys.mnemonic(systemMenu, KeyEvent.VK_X, "系统菜单");
        JMenuItem logout = new JMenuItem("退出登录");
        logout.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_L,
                InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
        logout.addActionListener(e -> logout());
        accessible(logout, "退出登录", "立即关闭当前窗口并返回登录窗口（无需确认）", KeyEvent.VK_O);
        JMenuItem exit = new JMenuItem("退出系统");
        exit.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
        exit.addActionListener(e -> exitApp());
        accessible(exit, "退出系统", "确认后退出整个应用程序", KeyEvent.VK_Q);
        systemMenu.add(logout);
        systemMenu.add(exit);
        bar.add(systemMenu);

        JMenu viewMenu = new JMenu("外观");
        UiKeys.mnemonic(viewMenu, KeyEvent.VK_W, "外观菜单");
        JRadioButtonMenuItem light = new JRadioButtonMenuItem("亮色主题", !UiTheme.isDark());
        JRadioButtonMenuItem dark = new JRadioButtonMenuItem("暗色主题", UiTheme.isDark());
        ButtonGroup group = new ButtonGroup();
        group.add(light);
        group.add(dark);
        light.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_L,
                InputEvent.CTRL_DOWN_MASK | InputEvent.ALT_DOWN_MASK));
        dark.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_D,
                InputEvent.CTRL_DOWN_MASK | InputEvent.ALT_DOWN_MASK));
        light.addActionListener(e -> UiTheme.setDark(false));
        dark.addActionListener(e -> UiTheme.setDark(true));
        accessible(light, "亮色主题", "切换到亮色主题", KeyEvent.VK_L);
        accessible(dark, "暗色主题", "切换到暗色主题", KeyEvent.VK_D);
        viewMenu.add(light);
        viewMenu.add(dark);
        bar.add(viewMenu);

        themeMenuListener = tokens -> {
            boolean darkMode = UiTheme.isDark();
            light.setSelected(!darkMode);
            dark.setSelected(darkMode);
        };
        UiTheme.addThemeListener(themeMenuListener);
        return bar;
    }

    private void switchAccount() {
        if (!UiComponents.confirm(this, "切换账号",
                "确认切换账号？当前窗口将关闭，未保存的编辑内容会丢失，需要重新登录。")) {
            return;
        }
        logout();
    }

    /** 菜单中的退出登录保持即时生效，文案与 tooltip 明确说明无需确认。 */
    private void logout() {
        refresher.clear();
        new LoginFrame().setVisible(true);
        dispose();
    }

    private void exitApp() {
        if (!UiComponents.confirmDestructive(this, "退出系统",
                "确认退出系统？未保存的编辑内容将丢失，所有窗口都会关闭。")) {
            return;
        }
        System.exit(0);
    }

    // ---------- 首页 ----------

    private JPanel buildHomePanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(DesignTokens.background());
        panel.putClientProperty(ThemeAware.class,
                (ThemeAware) tokens -> panel.setBackground(tokens.getBackground()));
        panel.setBorder(BorderFactory.createEmptyBorder(DesignMetrics.S32, DesignMetrics.S32,
                DesignMetrics.S24, DesignMetrics.S32));

        JLabel welcome = UiComponents.label("欢迎回来，" + currentUser.getNickname() + "！",
                DesignFonts.TextRole.SUBHEAD);
        welcome.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitle = UiComponents.label("让闲置物品流动起来，为低碳校园贡献力量",
                DesignFonts.TextRole.BODY_LARGE);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel cards = new JPanel(new GridLayout(1, 4, DesignMetrics.S16, 0));
        cards.setOpaque(false);
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, DesignMetrics.S128));
        cards.setAlignmentX(Component.LEFT_ALIGNMENT);
        cards.add(creditCard);
        cards.add(itemCard);
        cards.add(favoriteCard);
        cards.add(pendingCard);

        JPanel quickTitle = UiComponents.sectionTitle("快捷操作", "常用入口，随时可达");
        quickTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        VButton publishCta = UiComponents.primary("发布物品");
        publishCta.addActionListener(e -> tabs.setSelectedIndex(TAB_PUBLISH));
        accessible(publishCta, "发布物品", "打开发布物品表单（Ctrl+N）", KeyEvent.VK_P);
        homeUrgency = UiComponents.urgency("待处理请求 0 条");
        VButton browseBtn = UiComponents.ghost("浏览检索");
        browseBtn.addActionListener(e -> tabs.setSelectedIndex(TAB_SEARCH));
        VButton favoriteBtn = UiComponents.ghost("我的收藏");
        favoriteBtn.addActionListener(e -> tabs.setSelectedIndex(TAB_FAVORITES));
        VButton flowBtn = UiComponents.ghost("供需流转");
        flowBtn.addActionListener(e -> tabs.setSelectedIndex(TAB_CIRCULATION));
        accessible(browseBtn, "浏览检索", "打开物品检索", KeyEvent.VK_B);
        accessible(favoriteBtn, "我的收藏", "打开我的收藏", KeyEvent.VK_F);
        accessible(flowBtn, "供需流转", "打开供需流转", KeyEvent.VK_G);
        JPanel quick = UiComponents.toolbar(publishCta, homeUrgency, browseBtn, favoriteBtn, flowBtn);
        quick.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(welcome);
        panel.add(Box.createVerticalStrut(DesignMetrics.S8));
        panel.add(subtitle);
        panel.add(Box.createVerticalStrut(DesignMetrics.S24));
        panel.add(cards);
        panel.add(Box.createVerticalStrut(DesignMetrics.S32));
        panel.add(quickTitle);
        panel.add(Box.createVerticalStrut(DesignMetrics.S12));
        panel.add(quick);
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    // ---------- 发布物品 ----------

    private JPanel buildPublishPanel() {
        publishForm.row("物品名称", pName, "必填，不超过 50 个字符")
                .row("分类", pCategory, "请选择物品分类")
                .row("描述", new JScrollPane(pDesc), "选填，不超过 500 个字符")
                .row("价格", pPrice, "≥ 0 的数字，留空按 0 处理")
                .row("标签", pTags, "多个标签用英文逗号分隔");
        publishForm.rule(pName, text -> {
            ValidationUtils.validateItemName(text);
            return true;
        }, "物品名称须为 1-50 个字符");
        publishForm.rule(pDesc, text -> {
            ValidationUtils.validateDescription(text);
            return true;
        }, "描述不能超过 500 个字符");
        publishForm.rule(pPrice, this::validPriceText, "价格必须为不小于 0 的数字");

        JPanel card = UiComponents.card(DesignMetrics.R_LARGE, DesignMetrics.Elevation.MEDIUM,
                DesignMetrics.PAD_LG);
        card.setLayout(new BorderLayout(0, DesignMetrics.S16));
        card.add(UiComponents.sectionTitle("发布闲置物品", "填写物品信息，发布后可在「我的物品」中管理"),
                BorderLayout.NORTH);
        JScrollPane formScroll = new JScrollPane(publishForm.panel());
        formScroll.setBorder(null);
        formScroll.setOpaque(false);
        formScroll.getViewport().setOpaque(false);
        card.add(formScroll, BorderLayout.CENTER);

        VButton publishButton = UiComponents.primary("发布");
        publishButton.addActionListener(e -> publish());
        accessible(publishButton, "发布", "校验表单并发布物品（Ctrl+N 可跳转到此页）", KeyEvent.VK_P);
        card.add(UiComponents.toolbar(publishButton,
                UiComponents.caption("名称 ≤50、描述 ≤500、价格 ≥0")), BorderLayout.SOUTH);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(DesignTokens.background());
        wrapper.putClientProperty(ThemeAware.class,
                (ThemeAware) tokens -> wrapper.setBackground(tokens.getBackground()));
        wrapper.setBorder(BorderFactory.createEmptyBorder(DesignMetrics.S24, DesignMetrics.S96,
                DesignMetrics.S24, DesignMetrics.S96));
        wrapper.add(card, BorderLayout.CENTER);
        return wrapper;
    }

    // ---------- 物品检索 ----------

    private JPanel buildSearchPanel() {
        searchRules.rule(sMin, this::validPriceText, "价格必须为不小于 0 的数字")
                .rule(sMax, this::validPriceText, "价格必须为不小于 0 的数字");
        sKeyword.addActionListener(e -> search());
        UiKeys.describe(sKeyword, "输入关键词后按 Enter 立即检索");
        UiKeys.describe(sMin, "最低价，≥0 且不得超过最高价，可留空");
        UiKeys.describe(sMax, "最高价，≥0，可留空");

        onlySaleChip = UiComponents.filterChip("仅看在售");
        onlySaleChip.setToolTipText("只看状态为在售的物品（视图层过滤）");
        UiKeys.describe(onlySaleChip, "仅看在售状态物品");
        onlySaleChip.addActionListener(e -> {
            UiStyles.installFilter(searchTable, onlySaleChip.isSelected() ? AVAILABLE_ONLY : null);
            updateSearchActions();
        });

        VButton searchButton = UiComponents.primary("检索");
        searchButton.addActionListener(e -> search());
        accessible(searchButton, "检索", "按关键词、分类与价格区间检索（Enter 或 Ctrl+F）", KeyEvent.VK_S);
        VButton clearButton = UiComponents.outline("清空筛选");
        clearButton.addActionListener(e -> clearFilters());
        accessible(clearButton, "清空筛选", "清空关键词、分类、价格与在售筛选", KeyEvent.VK_K);
        searchCaption = UiComponents.caption("共 0 件物品");
        JPanel filters = UiComponents.toolbar(
                UiComponents.label("关键词", DesignFonts.TextRole.LABEL), sKeyword,
                UiComponents.label("分类", DesignFonts.TextRole.LABEL), sCategory,
                UiComponents.label("最低价", DesignFonts.TextRole.LABEL), sMin,
                UiComponents.label("最高价", DesignFonts.TextRole.LABEL), sMax,
                onlySaleChip, searchButton, clearButton, searchCaption);

        searchFavoriteButton = UiComponents.outline("★ 收藏");
        searchFavoriteButton.addActionListener(e -> favoriteSelected());
        accessible(searchFavoriteButton, "收藏或取消收藏", "收藏状态随选中行变化，支持撤销", KeyEvent.VK_A);
        searchIntentButton = UiComponents.primary("发起意向");
        searchIntentButton.addActionListener(e -> initiateIntent());
        accessible(searchIntentButton, "发起意向", "对选中的在售物品发起流转意向", KeyEvent.VK_I);
        searchDetailButton = UiComponents.ghost("查看详情");
        searchDetailButton.addActionListener(e -> viewDetail());
        accessible(searchDetailButton, "查看详情", "查看选中物品的完整描述（亦可双击行）", KeyEvent.VK_V);
        JPanel actions = UiComponents.toolbar(searchFavoriteButton, searchIntentButton, searchDetailButton);

        searchTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onSearchSelection();
            }
        });
        searchTable.getColumnModel().getColumn(1).setPreferredWidth(DesignMetrics.S128 + DesignMetrics.S24);
        return tablePage("物品检索", "按关键词、分类与价格区间寻找闲置物品",
                filters, new JScrollPane(searchTable), actions);
    }

    // ---------- 我的物品 ----------

    private JPanel buildMinePanel() {
        VButton refresh = UiComponents.ghost("刷新");
        refresh.addActionListener(e -> refreshMine());
        accessible(refresh, "刷新我的物品", "重新加载我发布的物品（F5 / Ctrl+R）", KeyEvent.VK_R);
        VButton publishNew = UiComponents.primary("发布新物品");
        publishNew.addActionListener(e -> tabs.setSelectedIndex(TAB_PUBLISH));
        accessible(publishNew, "发布新物品", "跳转到发布物品表单", KeyEvent.VK_N);
        mineEditButton = UiComponents.outline("修改选中物品");
        mineEditButton.addActionListener(e -> editSelected());
        accessible(mineEditButton, "修改选中物品", "修改选中物品（亦可双击行）", KeyEvent.VK_E);
        mineDelistButton = UiComponents.danger("下架");
        mineDelistButton.addActionListener(e -> delist());
        accessible(mineDelistButton, "下架", "下架选中物品，需确认且不可恢复", KeyEvent.VK_D);
        JPanel tools = UiComponents.toolbar(publishNew, refresh, mineEditButton, mineDelistButton);

        mineTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateMineActions();
            }
        });
        mineTable.getColumnModel().getColumn(1).setPreferredWidth(DesignMetrics.S128 + DesignMetrics.S48);
        return tablePage("我的物品", "修改价格与描述，或下架不再流转的物品",
                tools, new JScrollPane(mineTable), null);
    }

    // ---------- 我的收藏 ----------

    private JPanel buildFavoritePanel() {
        VButton refresh = UiComponents.ghost("刷新");
        refresh.addActionListener(e -> refreshFavorites());
        accessible(refresh, "刷新我的收藏", "重新加载收藏列表（F5 / Ctrl+R）", KeyEvent.VK_R);
        VButton goSearch = UiComponents.primary("去检索");
        goSearch.addActionListener(e -> tabs.setSelectedIndex(TAB_SEARCH));
        accessible(goSearch, "去检索", "跳转到物品检索", KeyEvent.VK_S);
        favoriteRemoveButton = UiComponents.danger("取消收藏");
        favoriteRemoveButton.addActionListener(e -> removeFavorite());
        accessible(favoriteRemoveButton, "取消收藏", "取消选中物品的收藏，支持撤销", KeyEvent.VK_D);
        JPanel tools = UiComponents.toolbar(goSearch, refresh, favoriteRemoveButton);

        favoriteTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                favoriteRemoveButton.setEnabled(UiUtils.selectedId(favoriteTable) > 0);
            }
        });
        favoriteTable.getColumnModel().getColumn(1).setPreferredWidth(DesignMetrics.S128 + DesignMetrics.S48);
        return tablePage("我的收藏", "收藏感兴趣的物品，随时回来查看",
                tools, new JScrollPane(favoriteTable), null);
    }

    // ---------- 供需流转 ----------

    private JPanel buildCirculationPanel() {
        VButton sentRefresh = UiComponents.ghost("刷新");
        sentRefresh.addActionListener(e -> refreshSent());
        accessible(sentRefresh, "刷新我发起的", "重新加载我发起的意向", KeyEvent.VK_R);
        VButton sentBrowse = UiComponents.primary("去找物品");
        sentBrowse.addActionListener(e -> tabs.setSelectedIndex(TAB_SEARCH));
        accessible(sentBrowse, "去找物品", "跳转到物品检索并发起意向", KeyEvent.VK_N);
        sentCancelButton = UiComponents.danger("取消选中意向");
        sentCancelButton.addActionListener(e -> cancelSentIntent());
        accessible(sentCancelButton, "取消选中意向", "取消选中的待确认意向", KeyEvent.VK_C);
        JPanel sentTools = UiComponents.toolbar(sentBrowse, sentRefresh, sentCancelButton);
        JPanel sentView = tablePage("我发起的", "查看意向状态，待确认的意向可以取消",
                sentTools, new JScrollPane(sentTable), null);

        VButton receivedRefresh = UiComponents.ghost("刷新");
        receivedRefresh.addActionListener(e -> refreshReceived());
        accessible(receivedRefresh, "刷新收到的请求", "重新加载收到的请求", KeyEvent.VK_R);
        receivedConfirmButton = UiComponents.primary("确认成交");
        receivedConfirmButton.addActionListener(e -> confirmReceived());
        accessible(receivedConfirmButton, "确认成交", "确认选中的待确认请求成交", KeyEvent.VK_C);
        receivedRejectButton = UiComponents.danger("拒绝");
        receivedRejectButton.addActionListener(e -> cancelReceived());
        accessible(receivedRejectButton, "拒绝", "拒绝选中的待确认请求", KeyEvent.VK_J);
        receivedUrgency = UiComponents.urgency("待处理请求 0 条");
        JPanel receivedTools = UiComponents.toolbar(receivedConfirmButton, receivedUrgency,
                receivedRejectButton, receivedRefresh);
        JPanel receivedView = tablePage("收到的请求", "买家发起的意向，确认成交后可进入评价",
                receivedTools, new JScrollPane(receivedTable), null);

        JTabbedPane inner = new JTabbedPane();
        inner.addTab("我发起的", sentView);
        inner.addTab("收到的请求", receivedView);
        UiKeys.describe(inner, "供需流转的两个子页：我发起的意向与收到的请求");

        sentTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateSentActions();
            }
        });
        receivedTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateReceivedActions();
            }
        });

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(DesignTokens.background());
        panel.putClientProperty(ThemeAware.class,
                (ThemeAware) tokens -> panel.setBackground(tokens.getBackground()));
        panel.add(inner, BorderLayout.CENTER);
        return panel;
    }

    // ---------- 信用评价 ----------

    private JPanel buildEvaluationPanel() {
        VButton refresh = UiComponents.ghost("刷新");
        refresh.addActionListener(e -> refreshEvaluation());
        accessible(refresh, "刷新信用评价", "重新加载信用分、收到的评价与待评价订单", KeyEvent.VK_R);
        evaluateButton = UiComponents.primary("评价选中订单");
        evaluateButton.addActionListener(e -> evaluateSelected());
        accessible(evaluateButton, "评价选中订单", "对选中的待评价订单评分（亦可双击行）", KeyEvent.VK_E);
        JPanel tools = UiComponents.toolbar(UiComponents.label("我的信用分：", DesignFonts.TextRole.LABEL),
                creditLabel, refresh, evaluateButton);

        JPanel receivedPanel = new JPanel(new BorderLayout(0, DesignMetrics.S8));
        receivedPanel.setOpaque(false);
        receivedPanel.add(UiComponents.sectionTitle("我收到的评价", "评分以星级显示"), BorderLayout.NORTH);
        receivedPanel.add(new JScrollPane(receivedEvalTable), BorderLayout.CENTER);

        JPanel pendingPanel = new JPanel(new BorderLayout(0, DesignMetrics.S8));
        pendingPanel.setOpaque(false);
        pendingPanel.add(UiComponents.sectionTitle("待评价的成交订单", "双击一行即可评价"), BorderLayout.NORTH);
        pendingPanel.add(new JScrollPane(pendingEvalTable), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, receivedPanel, pendingPanel);
        split.setResizeWeight(0.5);
        UiKeys.describe(split, "上方是我收到的评价，下方是待评价的成交订单");

        pendingEvalTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                evaluateButton.setEnabled(UiUtils.selectedId(pendingEvalTable) > 0);
            }
        });

        JPanel panel = tablePage("信用评价", "信用分来自收到的评价，成交后记得评价对方",
                tools, split, null);
        return panel;
    }

    // ---------- 页面容器与样式 ----------

    private JPanel tablePage(String title, String subtitle, JComponent tools,
                            JComponent center, JComponent footer) {
        JPanel panel = new JPanel(new BorderLayout(0, DesignMetrics.S8));
        panel.setBackground(DesignTokens.background());
        panel.putClientProperty(ThemeAware.class,
                (ThemeAware) tokens -> panel.setBackground(tokens.getBackground()));
        panel.setBorder(BorderFactory.createEmptyBorder(DesignMetrics.S8, DesignMetrics.S16,
                DesignMetrics.S16, DesignMetrics.S16));
        JPanel head = new JPanel(new BorderLayout(0, DesignMetrics.S8));
        head.setOpaque(false);
        head.add(UiComponents.sectionTitle(title, subtitle), BorderLayout.NORTH);
        if (tools != null) {
            head.add(tools, BorderLayout.SOUTH);
        }
        panel.add(head, BorderLayout.NORTH);
        panel.add(center, BorderLayout.CENTER);
        if (footer != null) {
            panel.add(footer, BorderLayout.SOUTH);
        }
        return panel;
    }

    private void installTableStyles() {
        UiStyles.styleTable(searchTable, "没有找到物品", "试试调整关键词、分类或价格区间");
        UiStyles.styleTable(mineTable, "还没有发布物品", "前往「发布物品」发布第一件闲置");
        UiStyles.styleTable(favoriteTable, "收藏夹是空的", "在「物品检索」里收藏感兴趣的物品");
        UiStyles.styleTable(sentTable, "还没有发起意向", "在「物品检索」中选择物品发起意向");
        UiStyles.styleTable(receivedTable, "暂无收到的请求", "有人对你的物品发起意向时会显示在这里");
        UiStyles.styleTable(receivedEvalTable, "还没有收到评价", "完成流转后对方可以给你评价");
        UiStyles.styleTable(pendingEvalTable, "没有待评价的订单", "已成交且未评价的订单会显示在这里");

        // 状态 Chip 使用视图列索引
        UiStyles.installStatusRenderer(searchTable, 4);
        UiStyles.installStatusRenderer(mineTable, 4);
        UiStyles.installStatusRenderer(favoriteTable, 4);
        UiStyles.installStatusRenderer(sentTable, 3);
        UiStyles.installStatusRenderer(receivedTable, 3);

        UiStyles.installDoubleClick(searchTable, this::viewDetail);
        UiStyles.installDoubleClick(mineTable, this::editSelected);
        UiStyles.installDoubleClick(pendingEvalTable, this::evaluateSelected);

        UiKeys.describe(searchTable, "物品检索结果，支持排序、单选与双击查看详情");
        UiKeys.describe(mineTable, "我发布的物品，支持排序、单选与双击修改");
        UiKeys.describe(favoriteTable, "我收藏的物品，支持排序与单选");
        UiKeys.describe(sentTable, "我发起的流转意向，支持排序与单选");
        UiKeys.describe(receivedTable, "收到的流转请求，支持排序与单选");
        UiKeys.describe(receivedEvalTable, "我收到的评价");
        UiKeys.describe(pendingEvalTable, "待评价的成交订单，双击即可评价");

        updateSearchActions();
        updateMineActions();
        favoriteRemoveButton.setEnabled(false);
        updateSentActions();
        updateReceivedActions();
        evaluateButton.setEnabled(false);
    }

    private void installShortcuts(JComponent root) {
        UiKeys.shortcut(root, KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0),
                "main.refresh.f5", refresher::refreshActive);
        UiKeys.shortcut(root, KeyStroke.getKeyStroke(KeyEvent.VK_R, InputEvent.CTRL_DOWN_MASK),
                "main.refresh.ctrlR", refresher::refreshActive);
        UiKeys.shortcut(root, KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK),
                "main.search.focus", this::focusSearch);
        UiKeys.shortcut(root, KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK),
                "main.publish.focus", this::focusPublish);
        for (int i = 0; i < TAB_COUNT; i++) {
            final int index = i;
            UiKeys.shortcut(root, KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, InputEvent.ALT_DOWN_MASK),
                    "main.tab." + index, () -> tabs.setSelectedIndex(index));
        }
    }

    private void installRefresher() {
        refresher.register(TAB_HOME, this::refreshHome);
        // 发布页没有服务端数据，仅保留登记位以便切页语义完整
        refresher.register(TAB_PUBLISH, () -> { });
        refresher.register(TAB_SEARCH, this::search);
        refresher.register(TAB_MINE, this::refreshMine);
        refresher.register(TAB_FAVORITES, this::refreshFavorites);
        refresher.register(TAB_CIRCULATION, () -> {
            refreshSent();
            refreshReceived();
        });
        refresher.register(TAB_EVALUATION, this::refreshEvaluation);
        refresher.registerHeader(this::refreshHeader);
        refresher.attach(tabs);
        refresher.refreshAll();
    }

    // ---------- 数据加载（全部经 UiTasks 后台查询，成功后才替换模型） ----------

    private void refreshHeader() {
        UiTasks.run(this, fb,
                () -> userService.findById(uid()).getCreditScore(),
                score -> headerInfo.setText("欢迎，" + currentUser.getNickname() + "（"
                        + currentUser.getUsername() + "）  ·  信用分 " + UiFormat.credit(score)));
    }

    /** 四个统计一次后台任务完成，失败由 UiTasks 走 fb.error，不再静默返回 0。 */
    private void refreshHome() {
        UiTasks.run(this, fb, () -> {
            double credit = userService.findById(uid()).getCreditScore();
            int mine = itemService.listByOwner(uid()).size();
            int favorites = favoriteService.listItems(uid()).size();
            int pending = (int) circulationService.listAsSeller(uid()).stream()
                    .filter(r -> r.getStatus() == CirculationStatus.PENDING).count();
            return new double[]{credit, mine, favorites, pending};
        }, stats -> {
            creditCard.setValue(UiFormat.credit(stats[0]));
            itemCard.setValue(UiFormat.count((long) stats[1]));
            favoriteCard.setValue(UiFormat.count((long) stats[2]));
            pendingCard.setValue(UiFormat.count((long) stats[3]));
            String urgency = "待处理请求 " + UiFormat.count((long) stats[3]) + " 条";
            homeUrgency.setText(urgency);
            receivedUrgency.setText(urgency);
        });
    }

    private void search() {
        if (!searchRules.validateAll()) {
            return;
        }
        final String keyword = sKeyword.getText().trim();
        final ItemCategory category = categoryOf((String) sCategory.getSelectedItem());
        final Double min = parseOptional(sMin);
        final Double max = parseOptional(sMax);
        UiTasks.run(this, fb, () -> {
            names.invalidate();
            names.load();
            List<Object[]> rows = new ArrayList<>();
            for (Item it : itemService.search(keyword.isEmpty() ? null : keyword, category, min, max)) {
                rows.add(searchRow(it));
            }
            return rows;
        }, rows -> {
            UiUtils.replaceRows(searchModel, rows);
            searchCaption.setText("共 " + UiFormat.count(rows.size()) + " 件物品");
            updateSearchActions();
        });
    }

    private void clearFilters() {
        sKeyword.setText("");
        sCategory.setSelectedIndex(0);
        sMin.setText("");
        sMax.setText("");
        searchRules.clearErrors();
        if (onlySaleChip.isSelected()) {
            onlySaleChip.setSelected(false);
        } else {
            UiStyles.installFilter(searchTable, null);
        }
        fb.info("已清空筛选条件");
        search();
    }

    private void refreshMine() {
        UiTasks.run(this, fb, () -> {
            List<Object[]> rows = new ArrayList<>();
            for (Item it : itemService.listByOwner(uid())) {
                rows.add(itemRow(it));
            }
            return rows;
        }, rows -> {
            UiUtils.replaceRows(mineModel, rows);
            updateMineActions();
        });
    }

    private void refreshFavorites() {
        UiTasks.run(this, fb, () -> {
            List<Object[]> rows = new ArrayList<>();
            for (Item it : favoriteService.listItems(uid())) {
                rows.add(itemRow(it));
            }
            return rows;
        }, rows -> {
            UiUtils.replaceRows(favoriteModel, rows);
            favoriteRemoveButton.setEnabled(UiUtils.selectedId(favoriteTable) > 0);
        });
    }

    private void refreshSent() {
        UiTasks.run(this, fb, () -> {
            names.invalidate();
            names.load();
            List<Object[]> rows = new ArrayList<>();
            for (CirculationRecord r : circulationService.listAsBuyer(uid())) {
                rows.add(new Object[]{UiFormat.id(r.getId()), names.itemName(r.getItemId()),
                        names.userName(r.getSellerId()), r.getStatus().getLabel(),
                        UiFormat.timestamp(r.getCreatedAt())});
            }
            return rows;
        }, rows -> {
            UiUtils.replaceRows(sentModel, rows);
            updateSentActions();
        });
    }

    private void refreshReceived() {
        UiTasks.run(this, fb, () -> {
            names.invalidate();
            names.load();
            List<Object[]> rows = new ArrayList<>();
            int pending = 0;
            for (CirculationRecord r : circulationService.listAsSeller(uid())) {
                rows.add(new Object[]{UiFormat.id(r.getId()), names.itemName(r.getItemId()),
                        names.userName(r.getBuyerId()), r.getStatus().getLabel(),
                        UiFormat.timestamp(r.getCreatedAt())});
                if (r.getStatus() == CirculationStatus.PENDING) {
                    pending++;
                }
            }
            return new ReceivedView(rows, pending);
        }, view -> {
            UiUtils.replaceRows(receivedModel, view.rows());
            receivedUrgency.setText("待处理请求 " + UiFormat.count(view.pending()) + " 条");
            updateReceivedActions();
        });
    }

    private void refreshEvaluation() {
        UiTasks.run(this, fb, () -> {
            names.invalidate();
            names.load();
            // creditScore 与两张表在同一次后台加载里取，避免 EDT 上查服务
            double credit = userService.findById(uid()).getCreditScore();
            List<Object[]> received = new ArrayList<>();
            for (Evaluation e : evaluationService.listReceived(uid())) {
                received.add(new Object[]{UiFormat.id(e.getId()), UiFormat.stars(e.getScore()),
                        e.getComment(), UiFormat.timestamp(e.getCreatedAt())});
            }
            List<Object[]> pending = new ArrayList<>();
            long myId = uid();
            List<CirculationRecord> records = new ArrayList<>(circulationService.listAsBuyer(myId));
            records.addAll(circulationService.listAsSeller(myId));
            for (CirculationRecord r : records) {
                if (r.getStatus() == CirculationStatus.COMPLETED
                        && evaluationService.canEvaluate(myId, r.getId())) {
                    long other = r.getBuyerId() == myId ? r.getSellerId() : r.getBuyerId();
                    pending.add(new Object[]{UiFormat.id(r.getId()), names.itemName(r.getItemId()),
                            names.userName(other), UiFormat.timestamp(r.getCreatedAt())});
                }
            }
            return new EvaluationView(credit, received, pending);
        }, view -> {
            creditLabel.setText(UiFormat.credit(view.credit()));
            UiUtils.replaceRows(receivedEvalModel, view.received());
            UiUtils.replaceRows(pendingEvalModel, view.pending());
            evaluateButton.setEnabled(UiUtils.selectedId(pendingEvalTable) > 0);
        });
    }

    // ---------- 业务流：发布 ----------

    private void publish() {
        if (!publishForm.validateAll()) {
            return;
        }
        final String name = pName.getText().trim();
        final ItemCategory category = (ItemCategory) pCategory.getSelectedItem();
        final String desc = pDesc.getText().trim();
        final String tags = pTags.getText().trim();
        final double price = parsePrice(pPrice.getText());
        UiTasks.run(this, fb,
                () -> itemService.publishItem(uid(), name, category, desc, price, tags),
                item -> {
                    fb.success("已发布 " + UiFormat.id(item.getId()) + "「" + item.getName() + "」");
                    pName.setText("");
                    pDesc.setText("");
                    pPrice.setText("");
                    pTags.setText("");
                    publishForm.clearErrors();
                    afterMutation();
                });
    }

    // ---------- 业务流：检索 ----------

    private void favoriteSelected() {
        long id = UiUtils.selectedId(searchTable);
        if (id <= 0) {
            fb.error("请先选择要收藏的物品");
            return;
        }
        String label = itemLabel(selectedName(searchTable, 1), id);
        if (favoriteState) {
            if (!UiComponents.confirm(this, "取消收藏",
                    "确认取消收藏物品 " + label + " 吗？该物品将从「我的收藏」中移除。")) {
                return;
            }
            mutate(() -> favoriteService.remove(uid(), id), "已取消收藏 " + label,
                    () -> favoriteService.add(uid(), id), "已重新收藏 " + label);
        } else {
            mutate(() -> favoriteService.add(uid(), id), "已收藏 " + label,
                    () -> favoriteService.remove(uid(), id), "已撤销收藏 " + label);
        }
    }

    private void initiateIntent() {
        long id = UiUtils.selectedId(searchTable);
        if (id <= 0) {
            fb.error("请先选择物品");
            return;
        }
        String label = itemLabel(selectedName(searchTable, 1), id);
        if (!UiComponents.confirm(this, "发起流转意向",
                "确认对物品 " + label + " 发起流转意向？发起后卖家将在「收到的请求」中看到该请求。")) {
            return;
        }
        UiTasks.run(this, fb, () -> {
            circulationService.initiate(uid(), id);
            return Boolean.TRUE;
        }, ignored -> {
            fb.success("已对 " + label + " 发起意向，请等待卖家处理");
            refreshSent();
            afterMutation();
        });
    }

    private void viewDetail() {
        long id = UiUtils.selectedId(searchTable);
        if (id <= 0) {
            fb.error("请先选择物品");
            return;
        }
        UiTasks.run(this, fb, () -> {
            names.invalidate();
            names.load();
            Item item = itemService.getItem(id);
            return new String[]{
                    "物品编号：" + UiFormat.id(item.getId()),
                    "名称：" + item.getName(),
                    "分类：" + item.getCategory().getLabel(),
                    "价格：" + UiFormat.price(item.getPrice()),
                    "状态：" + item.getStatus().getLabel(),
                    "发布者：" + names.userName(item.getOwnerId()),
                    "标签：" + item.getTags(),
                    "发布时间：" + UiFormat.timestamp(item.getCreatedAt()),
                    "描述：" + (item.getDescription() == null ? "" : item.getDescription())
            };
        }, lines -> JOptionPane.showMessageDialog(this, UiComponents.infoPanel(lines),
                "物品详情", JOptionPane.INFORMATION_MESSAGE));
    }

    // ---------- 业务流：我的物品 ----------

    private void editSelected() {
        long id = UiUtils.selectedId(mineTable);
        if (id <= 0) {
            fb.error("请先选择要修改的物品");
            return;
        }
        UiTasks.run(this, fb, () -> itemService.getItem(id), item -> {
            if (!item.isOwnedBy(uid())) {
                fb.error("无权修改该物品");
                return;
            }
            ItemEditDialog dialog = new ItemEditDialog(this, item);
            dialog.setVisible(true);
            if (!dialog.isConfirmed()) {
                return;
            }
            final String name = dialog.getItemName();
            final ItemCategory category = dialog.getCategory();
            final String desc = dialog.getDescription();
            final String tags = dialog.getTags();
            final double price;
            try {
                price = dialog.getPrice();
            } catch (NumberFormatException ex) {
                fb.error("价格格式错误，请输入数字");
                return;
            }
            mutate(() -> itemService.updateItem(uid(), id, name, category, desc, price, tags),
                    "已修改「" + item.getName() + "」" + UiFormat.id(id), null, null);
        });
    }

    private void delist() {
        long id = UiUtils.selectedId(mineTable);
        if (id <= 0) {
            fb.error("请先选择要下架的物品");
            return;
        }
        String label = itemLabel(selectedName(mineTable, 1), id);
        if (!UiComponents.confirmDestructive(this, "下架物品",
                "确认下架 " + label + " 吗？下架后物品不再出现在检索结果中，且不可通过界面恢复。")) {
            return;
        }
        mutate(() -> itemService.delistItem(uid(), id), "已下架 " + label, null, null);
    }

    // ---------- 业务流：我的收藏 ----------

    private void removeFavorite() {
        long id = UiUtils.selectedId(favoriteTable);
        if (id <= 0) {
            fb.error("请先选择要取消收藏的物品");
            return;
        }
        String label = itemLabel(selectedName(favoriteTable, 1), id);
        if (!UiComponents.confirmDestructive(this, "取消收藏",
                "确认取消收藏 " + label + " 吗？该物品会立即移出收藏夹；提示中的「撤销」仅在短时间内有效。")) {
            return;
        }
        mutate(() -> favoriteService.remove(uid(), id), "已取消收藏 " + label,
                () -> favoriteService.add(uid(), id), "已重新收藏 " + label);
    }

    // ---------- 业务流：供需流转 ----------

    private void cancelSentIntent() {
        long id = UiUtils.selectedId(sentTable);
        if (id <= 0) {
            fb.error("请先选择要取消的意向");
            return;
        }
        String label = itemLabel(selectedName(sentTable, 1), id);
        if (!UiComponents.confirmDestructive(this, "取消意向",
                "确认取消对 " + label + " 的流转意向（记录 " + UiFormat.id(id)
                        + "）吗？取消后卖家不再看到该请求，且无法恢复。")) {
            return;
        }
        mutate(() -> circulationService.cancel(uid(), id),
                "已取消对 " + label + " 的意向", null, null);
    }

    private void confirmReceived() {
        long id = UiUtils.selectedId(receivedTable);
        if (id <= 0) {
            fb.error("请先选择要处理的请求");
            return;
        }
        String label = itemLabel(selectedName(receivedTable, 1), id);
        if (!UiComponents.confirm(this, "确认成交",
                "确认 " + label + " 的流转请求（记录 " + UiFormat.id(id)
                        + "）成交吗？成交后物品将标记为已成交，双方可在「信用评价」中评价。")) {
            return;
        }
        mutate(() -> circulationService.confirm(uid(), id),
                "已确认成交 " + label, null, null);
    }

    private void cancelReceived() {
        long id = UiUtils.selectedId(receivedTable);
        if (id <= 0) {
            fb.error("请先选择要处理的请求");
            return;
        }
        String label = itemLabel(selectedName(receivedTable, 1), id);
        if (!UiComponents.confirmDestructive(this, "拒绝请求",
                "确认拒绝 " + label + " 的流转请求（记录 " + UiFormat.id(id)
                        + "）吗？拒绝后该请求将被取消，且无法恢复。")) {
            return;
        }
        mutate(() -> circulationService.cancel(uid(), id),
                "已拒绝 " + label + " 的请求", null, null);
    }

    // ---------- 业务流：评价 ----------

    private void evaluateSelected() {
        long recordId = UiUtils.selectedId(pendingEvalTable);
        if (recordId <= 0) {
            fb.error("请先选择待评价的订单");
            return;
        }
        UiTasks.run(this, fb, () -> {
            names.invalidate();
            names.load();
            CirculationRecord record = circulationService.getRecord(recordId);
            long other = record.getBuyerId() == uid() ? record.getSellerId() : record.getBuyerId();
            return new EvalTarget(names.userName(other), names.itemName(record.getItemId()));
        }, target -> {
            EvaluationDialog dialog = new EvaluationDialog(this, target.targetName());
            dialog.setVisible(true);
            if (!dialog.isConfirmed()) {
                return;
            }
            final int score = dialog.getScore();
            final String comment = dialog.getComment();
            String item = target.itemName();
            if (!UiComponents.confirm(this, "提交评价",
                    "确认对「" + item + "」与「" + target.targetName() + "」的成交订单 "
                            + UiFormat.id(recordId) + " 提交 " + UiFormat.stars(score)
                            + " 评价吗？评价提交后不可修改。")) {
                return;
            }
            mutate(() -> evaluationService.evaluate(uid(), recordId, score, comment),
                    "评价成功 " + UiFormat.stars(score), null, null);
        });
    }

    // ---------- 通用帮助方法 ----------

    /** 所有 service 增删改都走这里：后台执行，成功后单 toast（可撤销）并刷新登记视图。 */
    private void mutate(Runnable work, String message, Runnable inverse, String undoMessage) {
        UiTasks.run(this, fb, () -> {
            work.run();
            return Boolean.TRUE;
        }, ignored -> {
            if (inverse == null) {
                fb.success(message);
            } else {
                fb.success(message, "撤销", () -> mutate(inverse, undoMessage, null, null));
            }
            afterMutation();
        });
    }

    private void afterMutation() {
        names.invalidate();
        refresher.afterMutation();
    }

    private void focusSearch() {
        if (tabs.getSelectedIndex() != TAB_SEARCH) {
            // 切页由 ViewRefresher 触发 search()，避免重复查询
            tabs.setSelectedIndex(TAB_SEARCH);
        } else {
            search();
        }
        sKeyword.requestFocusInWindow();
    }

    private void focusPublish() {
        tabs.setSelectedIndex(TAB_PUBLISH);
        pName.requestFocusInWindow();
    }

    private void onSearchSelection() {
        long id = UiUtils.selectedId(searchTable);
        updateSearchActions();
        if (id <= 0) {
            favoriteState = false;
            searchFavoriteButton.setText("★ 收藏");
            return;
        }
        UiTasks.run(this, fb, () -> favoriteService.isFavorite(uid(), id), fav -> {
            favoriteState = Boolean.TRUE.equals(fav);
            searchFavoriteButton.setText(favoriteState ? "✓ 已收藏" : "★ 收藏");
            searchFavoriteButton.setToolTipText(favoriteState ? "取消该物品的收藏" : "收藏该物品");
        });
    }

    private void updateSearchActions() {
        boolean selected = UiUtils.selectedId(searchTable) > 0;
        searchFavoriteButton.setEnabled(selected);
        searchDetailButton.setEnabled(selected);
        String status = selectedStatus(searchTable, 4);
        searchIntentButton.setEnabled(selected && ItemStatus.AVAILABLE.getLabel().equals(status));
        searchIntentButton.setToolTipText(selected && !ItemStatus.AVAILABLE.getLabel().equals(status)
                ? "仅可对在售物品发起意向" : "对选中的在售物品发起流转意向");
    }

    private void updateMineActions() {
        boolean selected = UiUtils.selectedId(mineTable) > 0;
        mineEditButton.setEnabled(selected);
        mineDelistButton.setEnabled(selected && !ItemStatus.REMOVED.getLabel()
                .equals(selectedStatus(mineTable, 4)));
    }

    private void updateSentActions() {
        boolean selected = UiUtils.selectedId(sentTable) > 0;
        sentCancelButton.setEnabled(selected && CirculationStatus.PENDING.getLabel()
                .equals(selectedStatus(sentTable, 3)));
    }

    private void updateReceivedActions() {
        boolean selected = UiUtils.selectedId(receivedTable) > 0;
        boolean pending = selected && CirculationStatus.PENDING.getLabel()
                .equals(selectedStatus(receivedTable, 3));
        receivedConfirmButton.setEnabled(pending);
        receivedRejectButton.setEnabled(pending);
    }

    private static void accessible(javax.swing.AbstractButton button, String name, String tip, int mnemonic) {
        button.setToolTipText(tip);
        UiKeys.mnemonic(button, mnemonic, name);
        UiKeys.describe(button, tip);
    }

    private long uid() {
        return currentUser.getId();
    }

    private static String itemLabel(String name, long id) {
        return "「" + (name == null || name.isEmpty() ? "物品" : name) + "」" + UiFormat.id(id);
    }

    private static String selectedName(JTable table, int column) {
        return selectedValue(table, column);
    }

    private static String selectedStatus(JTable table, int column) {
        return selectedValue(table, column);
    }

    private static String selectedValue(JTable table, int column) {
        int row = UiUtils.selectedModelRow(table);
        if (row < 0 || column < 0 || column >= table.getModel().getColumnCount()) {
            return "";
        }
        Object value = table.getModel().getValueAt(row, column);
        return value == null ? "" : value.toString();
    }

    private Object[] searchRow(Item it) {
        return new Object[]{UiFormat.id(it.getId()), it.getName(), it.getCategory().getLabel(),
                UiFormat.price(it.getPrice()), it.getStatus().getLabel(), it.getTags(),
                names.userName(it.getOwnerId())};
    }

    private static Object[] itemRow(Item it) {
        return new Object[]{UiFormat.id(it.getId()), it.getName(), it.getCategory().getLabel(),
                UiFormat.price(it.getPrice()), it.getStatus().getLabel()};
    }

    private static String[] categoryLabels() {
        ItemCategory[] values = ItemCategory.values();
        String[] labels = new String[values.length + 1];
        labels[0] = "全部";
        for (int i = 0; i < values.length; i++) {
            labels[i + 1] = values[i].getLabel();
        }
        return labels;
    }

    private static ItemCategory categoryOf(String label) {
        if (label == null) {
            return null;
        }
        for (ItemCategory category : ItemCategory.values()) {
            if (category.getLabel().equals(label)) {
                return category;
            }
        }
        return null;
    }

    /** FormBuilder 内联规则：留空合法，其余交由 ValidationUtils 拒绝 NaN / Infinity / 负数。 */
    private boolean validPriceText(String text) {
        String s = text == null ? "" : text.trim();
        if (s.isEmpty()) {
            return true;
        }
        ValidationUtils.validatePrice(Double.parseDouble(s));
        return true;
    }

    private static double parsePrice(String text) {
        String s = text == null ? "" : text.trim();
        return s.isEmpty() ? 0.0 : Double.parseDouble(s);
    }

    private static Double parseOptional(JTextField field) {
        String s = field.getText().trim();
        return s.isEmpty() ? null : Double.parseDouble(s);
    }
}
