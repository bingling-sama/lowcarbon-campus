package com.campus.lowcarbon.gui;

import com.campus.lowcarbon.exception.ServiceException;
import com.campus.lowcarbon.gui.theme.DesignFonts;
import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ThemeAware;
import com.campus.lowcarbon.gui.ui.FormBuilder;
import com.campus.lowcarbon.gui.ui.GradientPanel;
import com.campus.lowcarbon.gui.ui.UiComponents;
import com.campus.lowcarbon.gui.ui.UiFeedback;
import com.campus.lowcarbon.gui.ui.UiFormat;
import com.campus.lowcarbon.gui.ui.UiKeys;
import com.campus.lowcarbon.gui.ui.VButton;
import com.campus.lowcarbon.gui.ui.VCard;
import com.campus.lowcarbon.model.User;
import com.campus.lowcarbon.service.UserService;
import com.campus.lowcarbon.util.ValidationUtils;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 登录 / 注册窗口：设计系统渐变横幅与卡片、内联规则提示、状态栏反馈。
 *
 * <p>登录只校验用户名与密码；昵称、确认密码仅注册时校验。回车键按当前输入位置提交
 * （登录字段提交登录，注册字段提交注册），服务错误以内联帮助文字 + 状态栏呈现。
 */
public final class LoginFrame extends JFrame {

    private static final int LOGIN_WINDOW_W = 460;

    private final UserService userService = new UserService();
    private final UiFeedback fb;
    private final FormBuilder loginForm = new FormBuilder();
    private final FormBuilder registerForm = new FormBuilder();

    private final JTextField usernameField = UiComponents.input("请输入用户名", 18);
    private final JPasswordField passwordField = UiComponents.password("请输入密码");
    private final JTextField nicknameField = UiComponents.input("请输入昵称（仅注册时填写）", 18);
    private final JPasswordField confirmField = UiComponents.password("请再次输入密码（仅注册时填写）");
    private final char hiddenEcho = passwordField.getEchoChar();

    private final VButton loginButton = UiComponents.primary("登录");
    private final VButton registerButton = UiComponents.outline("注册");
    private final VButton themeButton =
            UiComponents.button(themeLabel(), VButton.Variant.GHOST, VButton.Size.SMALL);
    private final VButton passwordToggle =
            UiComponents.button("显示密码", VButton.Variant.GHOST, VButton.Size.SMALL);
    // 主题切换会由 UiTheme 重装各窗口的 UI 输入/动作映射，因此监听里重新绑定快捷键。
    private final Consumer<DesignTokens> themeListener = tokens -> {
        updateThemeButton();
        bindKeys();
    };

    private String serviceError;
    private JComponent serviceErrorField;
    private boolean submitting;
    private boolean passwordVisible;

    public LoginFrame() {
        super("低碳校园资源循环流转系统");
        // 状态栏与反馈实例在搭建界面前创建，保证任何失败路径都有落点。
        fb = new UiFeedback(this);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        buildForm();

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildHero(), BorderLayout.NORTH);
        root.add(buildCardWrapper(), BorderLayout.CENTER);
        root.add(fb.statusBar(), BorderLayout.SOUTH);
        setContentPane(root);
        UiComponents.windowDefaults(this, LOGIN_WINDOW_W, DesignMetrics.S96 * 7);

        getRootPane().setDefaultButton(loginButton);
        bindKeys();
        UiTheme.addThemeListener(themeListener);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                requestExit();
            }

            @Override
            public void windowClosed(WindowEvent e) {
                UiTheme.removeThemeListener(themeListener);
                fb.dispose();
            }
        });

        pack();
        setLocationRelativeTo(null);
        setResizable(false);
        SwingUtilities.invokeLater(usernameField::requestFocusInWindow);
    }

    // ---------- 界面搭建 ----------

    private JComponent buildHero() {
        GradientPanel hero = new GradientPanel();
        hero.setLayout(new BorderLayout());
        hero.setBorder(BorderFactory.createEmptyBorder(DesignMetrics.S32, DesignMetrics.S24,
                DesignMetrics.S32, DesignMetrics.S24));
        hero.setPreferredSize(new Dimension(LOGIN_WINDOW_W, DesignMetrics.S128 + DesignMetrics.S16));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        JLabel title = new HeroLabel("低碳校园资源循环流转系统",
                DesignFonts.TextRole.DISPLAY, 0.45f, DesignTokens::onPrimary);
        JLabel subtitle = new HeroLabel("闲置物品循环 · 低碳生活 · 绿色校园",
                DesignFonts.TextRole.BODY_LARGE, 0.85f,
                () -> DesignTokens.withAlpha(DesignTokens.onPrimary(), 0.88f));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(DesignMetrics.S8));
        content.add(subtitle);
        hero.add(content, BorderLayout.CENTER);
        return hero;
    }

    private JComponent buildCardWrapper() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(BorderFactory.createEmptyBorder(DesignMetrics.S24, DesignMetrics.S24,
                DesignMetrics.S24, DesignMetrics.S24));
        wrapper.add(buildCard(), new GridBagConstraints());
        return wrapper;
    }

    private JComponent buildCard() {
        VCard card = new VCard(DesignMetrics.R_XL, DesignMetrics.Elevation.OVERLAY,
                DesignMetrics.PAD_LG);
        card.setLayout(new BorderLayout(DesignMetrics.S16, DesignMetrics.S16));
        card.add(buildCardHeader(), BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(wide(loginForm.panel()));
        content.add(wide(UiComponents.caption("以下两项仅注册时填写，登录时会自动忽略")));
        content.add(wide(registerForm.panel()));
        content.add(wide(buildActionRow()));
        content.add(wide(UiComponents.urgency("登录后即可发布闲置，越早流转越低碳")));
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildCardHeader() {
        JPanel header = new JPanel(new BorderLayout(DesignMetrics.S16, 0));
        header.setOpaque(false);
        header.add(UiComponents.sectionTitle("账号登录", "填写昵称与确认密码即可注册"),
                BorderLayout.CENTER);
        header.add(themeButton, BorderLayout.EAST);
        return header;
    }

    private JComponent buildActionRow() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, DesignMetrics.S16, 0));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createEmptyBorder(DesignMetrics.S8, 0, 0, 0));
        actions.add(loginButton);
        actions.add(registerButton);
        actions.add(passwordToggle);
        return actions;
    }

    /** BoxLayout 纵向堆叠时让子面板横向填满卡片内容区。 */
    private static <T extends JComponent> T wide(T component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        return component;
    }

    private void buildForm() {
        loginForm.row("用户名", usernameField, "3-20 位字母、数字或下划线")
                .rule(usernameField, this::checkUsername, "用户名须为3-20位字母、数字或下划线");
        loginForm.row("密码", passwordField, "6-32 位")
                .rule(passwordField, this::checkPassword, "密码长度须为6-32位");
        registerForm.row("昵称", nicknameField, "≤30 字，仅注册时填写")
                .rule(nicknameField, this::checkNickname, "昵称不能为空且不超过30字");
        registerForm.row("确认密码", confirmField, "仅注册时填写，需与密码一致")
                .rule(confirmField, this::checkConfirm, "请再次输入相同密码");

        loginButton.addActionListener(e -> login());
        registerButton.addActionListener(e -> register());
        themeButton.addActionListener(e -> toggleTheme());
        passwordToggle.addActionListener(e -> togglePassword());
        // 回车按输入位置提交：登录字段提交登录，注册字段提交注册。
        usernameField.addActionListener(e -> login());
        passwordField.addActionListener(e -> login());
        nicknameField.addActionListener(e -> register());
        confirmField.addActionListener(e -> register());

        clearErrorOnEdit(usernameField);
        clearErrorOnEdit(passwordField);
        clearErrorOnEdit(nicknameField);
        clearErrorOnEdit(confirmField);

        describeFields();
        describeButtons();
        updateThemeButton();
        setPasswordVisible(false);
    }

    private void bindKeys() {
        UiKeys.shortcut(getRootPane(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                "login.escape", this::requestExit);
        UiKeys.mnemonic(loginButton, KeyEvent.VK_L, "登录按钮");
        UiKeys.mnemonic(registerButton, KeyEvent.VK_R, "注册按钮");
        UiKeys.mnemonic(themeButton, KeyEvent.VK_T, "切换主题按钮");
        UiKeys.mnemonic(passwordToggle, KeyEvent.VK_S, "显示或隐藏密码按钮");
    }

    private void describeFields() {
        usernameField.setToolTipText("3-20 位字母、数字或下划线，登录与注册共用");
        UiKeys.describe(usernameField, "用户名输入框，3-20 位字母、数字或下划线");
        passwordField.setToolTipText("密码长度 6-32 位，可用右侧按钮显示或隐藏");
        UiKeys.describe(passwordField, "密码输入框，遮蔽显示，长度 6-32 位");
        nicknameField.setToolTipText("昵称不超过 30 字，仅注册时填写");
        UiKeys.describe(nicknameField, "昵称输入框，仅注册时必填，不超过 30 字");
        confirmField.setToolTipText("仅注册时填写，需与密码一致");
        UiKeys.describe(confirmField, "确认密码输入框，仅注册时必填，需与密码一致");
    }

    private void describeButtons() {
        loginButton.setToolTipText("按回车键登录，登录字段内回车同样有效");
        UiKeys.describe(loginButton, "使用用户名与密码登录系统");
        registerButton.setToolTipText("填写昵称与确认密码后注册新账号");
        UiKeys.describe(registerButton, "以当前用户名、密码、昵称注册学生账号");
        passwordToggle.setToolTipText("显示或隐藏密码与确认密码");
        UiKeys.describe(passwordToggle, "切换密码与确认密码的明文显示");
    }

    // ---------- 校验与内联提示 ----------

    private boolean checkUsername(String value) {
        failOnServiceError(usernameField);
        ValidationUtils.validateUsername(value);
        return true;
    }

    private boolean checkPassword(String value) {
        failOnServiceError(passwordField);
        ValidationUtils.validatePassword(value);
        return true;
    }

    private boolean checkNickname(String value) {
        failOnServiceError(nicknameField);
        ValidationUtils.validateNickname(value);
        return true;
    }

    private boolean checkConfirm(String value) {
        failOnServiceError(confirmField);
        if (!value.equals(new String(passwordField.getPassword()))) {
            throw new ServiceException("两次输入的密码不一致");
        }
        return true;
    }

    /** 把服务异常复用到 FormBuilder 的帮助文字，避免另起模态错误框。 */
    private void failOnServiceError(JComponent field) {
        if (serviceErrorField == field && serviceError != null && !serviceError.isBlank()) {
            throw new ServiceException(serviceError);
        }
    }

    /** 登录只校验登录表单；注册同时校验两个表单，保证所有错误一次显示。 */
    private boolean validateForm(boolean forRegister) {
        boolean registerOk = !forRegister || registerForm.validateAll();
        boolean loginOk = loginForm.validateAll();
        return registerOk && loginOk;
    }

    private void clearServiceError() {
        if (serviceError != null) {
            // 错误提示曾覆盖过可访问描述，恢复字段原有的说明。
            describeFields();
        }
        serviceError = null;
        serviceErrorField = null;
    }

    private void clearErrorOnEdit(JTextField field) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                clearServiceError();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                clearServiceError();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                clearServiceError();
            }
        });
    }

    private void surfaceError(ServiceException e, JComponent field) {
        String message = e.getMessage() == null || e.getMessage().isBlank()
                ? "操作失败，请稍后重试" : e.getMessage();
        serviceError = message;
        serviceErrorField = field;
        if (field == usernameField || field == passwordField) {
            loginForm.validateAll();
        } else {
            registerForm.validateAll();
        }
        UiKeys.describe(field, "错误提示：" + message);
        fb.error(message);
    }

    // ---------- 交互动作 ----------

    private boolean beginSubmit() {
        if (submitting) {
            return false;
        }
        submitting = true;
        return true;
    }

    private void login() {
        if (!beginSubmit()) {
            return;
        }
        try {
            clearServiceError();
            if (!validateForm(false)) {
                fb.error("请按提示修正登录信息后重试");
                return;
            }
            try {
                User user = userService.login(usernameField.getText().trim(),
                        new String(passwordField.getPassword()));
                JFrame next = user.isAdmin() ? new AdminFrame(user) : new MainFrame(user);
                next.setVisible(true);
                closeFrame();
            } catch (ServiceException e) {
                surfaceError(e, passwordField);
            }
        } finally {
            submitting = false;
        }
    }

    private void register() {
        if (!beginSubmit()) {
            return;
        }
        try {
            clearServiceError();
            if (!validateForm(true)) {
                fb.error("请按提示修正注册信息后重试");
                return;
            }
            String username = usernameField.getText().trim();
            String nickname = nicknameField.getText().trim();
            if (!UiComponents.confirm(this, "确认注册",
                    "确认以用户名「" + username + "」注册新账号吗？注册后昵称「" + nickname
                            + "」将展示给校内其他用户，账号创建后即可登录。")) {
                return;
            }
            try {
                User user = userService.register(username,
                        new String(passwordField.getPassword()), nickname);
                loginForm.clearErrors();
                registerForm.clearErrors();
                clearPasswords();
                fb.success("注册成功，用户 " + UiFormat.id(user.getId()) + " 请登录");
                usernameField.requestFocusInWindow();
            } catch (ServiceException e) {
                surfaceError(e, usernameField);
            }
        } finally {
            submitting = false;
        }
    }

    private void closeFrame() {
        UiTheme.removeThemeListener(themeListener);
        fb.dispose();
        dispose();
    }

    private void requestExit() {
        if (UiComponents.confirm(this, "退出系统",
                "确定要退出「低碳校园资源循环流转系统」吗？退出登录窗口后将关闭当前程序，未提交的输入不会保存。")) {
            closeFrame();
        }
    }

    private void clearPasswords() {
        setPasswordVisible(false);
        passwordField.setText("");
        confirmField.setText("");
    }

    private void toggleTheme() {
        UiTheme.toggle();
        updateThemeButton();
    }

    private static String themeLabel() {
        return UiTheme.isDark() ? "切换亮色" : "切换暗色";
    }

    private void updateThemeButton() {
        boolean dark = UiTheme.isDark();
        themeButton.setText(themeLabel());
        themeButton.setToolTipText(dark ? "当前为暗色模式，点击切换到亮色模式"
                : "当前为亮色模式，点击切换到暗色模式");
        UiKeys.describe(themeButton, dark ? "当前为暗色模式，点击切换到亮色模式"
                : "当前为亮色模式，点击切换到暗色模式");
    }

    private void togglePassword() {
        setPasswordVisible(!passwordVisible);
    }

    private void setPasswordVisible(boolean visible) {
        passwordVisible = visible;
        char echo = visible ? '\0' : hiddenEcho;
        passwordField.setEchoChar(echo);
        confirmField.setEchoChar(echo);
        passwordToggle.setText(visible ? "隐藏密码" : "显示密码");
        passwordToggle.setToolTipText(visible ? "当前密码可见，点击隐藏密码"
                : "当前密码已隐藏，点击显示密码");
        UiKeys.describe(passwordToggle, visible ? "隐藏密码与确认密码的明文"
                : "显示密码与确认密码的明文");
    }

    /** 横幅文字：Poppins 角色字体 + onPrimary 语义色，绘制时重新取色。 */
    private static final class HeroLabel extends JLabel implements ThemeAware {
        private final DesignFonts.TextRole role;
        private final float scale;
        private final Supplier<Color> foreground;

        HeroLabel(String text, DesignFonts.TextRole role, float scale, Supplier<Color> foreground) {
            super(text);
            this.role = role;
            this.scale = scale;
            this.foreground = foreground;
            setOpaque(false);
            setFont(DesignFonts.of(role, scale));
        }

        @Override
        public Color getForeground() {
            return foreground == null ? DesignTokens.onPrimary() : foreground.get();
        }

        @Override
        public void updateUI() {
            super.updateUI();
            if (role != null) {
                setFont(DesignFonts.of(role, scale));
            }
        }

        @Override
        public void onThemeChanged(DesignTokens tokens) {
            repaint();
        }
    }
}
