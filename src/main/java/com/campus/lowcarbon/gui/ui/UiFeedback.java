package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.UiTheme;
import com.campus.lowcarbon.gui.theme.DesignFonts;
import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ShadowBorder;
import com.campus.lowcarbon.gui.theme.ThemeAware;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.Border;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

/**
 * 统一的界面反馈：底部状态条 + 唯一的轻量 Toast。
 *
 * <p>状态条常驻 BorderLayout.SOUTH，显示最近一条消息与「已更新 HH:mm:ss」；Toast 用于
 * 成功 / 普通提示 / 错误，带可选的「撤销」一次性动作，约 3 秒后自动消失。所有取色都在
 * 绘制时从 {@link DesignTokens} 读取，状态色统一来自 statusBg/statusFg(tone)，因此切换
 * 亮暗主题不会出现过期颜色。不使用动画 spinner，busy 仅改变光标与状态文字。
 */
public final class UiFeedback implements ThemeAware {

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int TOAST_MILLIS = 3000;
    private static final int TOAST_MAX_TEXT_W = DesignMetrics.S96 * 5;
    private static final String UPDATED_PREFIX = "已更新 ";
    private static final String BUSY_SUFFIX = "处理中…";
    private static final String DEFAULT_UNDO = "撤销";

    private final Window owner;
    private final StatusBar bar;
    private final Consumer<DesignTokens> themeListener = this::onThemeChanged;
    private final WindowListener ownerWindowListener;
    private final ComponentListener ownerComponentListener;
    private final Timer dismissTimer;

    private volatile boolean disposed;
    private boolean busy;
    private Cursor cursorBeforeBusy;
    private String busyMessage = "";
    private String lastMessage = "";
    private String lastStamp = "";
    private DesignTokens.StatusTone lastTone = DesignTokens.StatusTone.NEUTRAL;

    /** 只有一个 JWindow，连续消息只更新内容并重启计时器。 */
    private JWindow toast;
    private ToastPanel toastPanel;
    private MessageLabel messageLabel;
    private UndoAction undoAction;
    private boolean translucent;
    private Runnable activeUndo;
    private boolean undoUsed;

    public UiFeedback(Window owner) {
        this.owner = owner;
        this.bar = new StatusBar();
        this.bar.putClientProperty(ThemeAware.class, this);
        this.dismissTimer = new Timer(TOAST_MILLIS, e -> hideToast());
        this.dismissTimer.setRepeats(false);
        this.ownerWindowListener = new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                dispose();
            }
        };
        this.ownerComponentListener = new ComponentAdapter() {
            @Override
            public void componentMoved(ComponentEvent e) {
                repositionToast();
            }

            @Override
            public void componentResized(ComponentEvent e) {
                repositionToast();
            }
        };
        if (owner != null) {
            owner.addWindowListener(ownerWindowListener);
            owner.addComponentListener(ownerComponentListener);
        }
        UiTheme.addThemeListener(themeListener);
    }

    /** 常驻状态条，放到窗口内容面板的 {@link BorderLayout#SOUTH}。 */
    public JComponent statusBar() {
        return bar;
    }

    public void success(String msg) {
        show(msg, DesignTokens.StatusTone.SUCCESS, null, null);
    }

    public void success(String msg, String undoLabel, Runnable undo) {
        show(msg, DesignTokens.StatusTone.SUCCESS, undoLabel, undo);
    }

    public void info(String msg) {
        show(msg, DesignTokens.StatusTone.INFO, null, null);
    }

    public void error(String msg) {
        show(msg, DesignTokens.StatusTone.ERROR, null, null);
    }

    /** 等待状态：仅切换光标与状态文字，不产生动画。 */
    public void busy(String msg) {
        onEdt(() -> {
            if (disposed) {
                return;
            }
            if (!busy) {
                busy = true;
                cursorBeforeBusy = owner == null ? null : owner.getCursor();
            }
            busyMessage = text(msg);
            if (owner != null) {
                owner.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
            }
            bar.repaint();
        });
    }

    /** 结束等待状态（恢复光标与状态栏），不影响正在显示的 Toast。 */
    public void clear() {
        onEdt(() -> {
            if (disposed || !busy) {
                return;
            }
            busy = false;
            busyMessage = "";
            if (owner != null) {
                owner.setCursor(cursorBeforeBusy == null ? Cursor.getDefaultCursor() : cursorBeforeBusy);
            }
            cursorBeforeBusy = null;
            bar.repaint();
        });
    }

    /** 关闭 Toast、停止计时器并移除主题/窗口监听器，避免窗口关闭后残留引用。 */
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        onEdt(() -> {
            dismissTimer.stop();
            if (owner != null) {
                owner.removeWindowListener(ownerWindowListener);
                owner.removeComponentListener(ownerComponentListener);
                if (busy) {
                    owner.setCursor(cursorBeforeBusy == null ? Cursor.getDefaultCursor() : cursorBeforeBusy);
                }
            }
            busy = false;
            cursorBeforeBusy = null;
            bar.putClientProperty(ThemeAware.class, null);
            UiTheme.removeThemeListener(themeListener);
            activeUndo = null;
            undoUsed = false;
            if (toast != null) {
                toast.setVisible(false);
                toast.dispose();
                toast = null;
                toastPanel = null;
                messageLabel = null;
                undoAction = null;
            }
        });
    }

    @Override
    public void onThemeChanged(DesignTokens tokens) {
        onEdt(() -> {
            bar.repaint();
            if (toast != null) {
                toast.repaint();
                toastPanel.repaint();
                messageLabel.repaint();
                undoAction.repaint();
            }
        });
    }

    // ---------- 内部流程 ----------

    private void show(String msg, DesignTokens.StatusTone tone, String undoLabel, Runnable undo) {
        onEdt(() -> {
            if (disposed) {
                return;
            }
            String message = text(msg);
            lastMessage = message;
            lastTone = tone == null ? DesignTokens.StatusTone.NEUTRAL : tone;
            lastStamp = CLOCK.format(LocalTime.now());
            bar.repaint();
            if (message.isEmpty() && undo == null) {
                hideToast();
                return;
            }
            ensureToast();
            messageLabel.setTone(lastTone);
            messageLabel.setMaxWidth(maxMessageWidth());
            messageLabel.setText(message);
            if (undo == null) {
                activeUndo = null;
                undoAction.setVisible(false);
            } else {
                activeUndo = undo;
                String label = text(undoLabel);
                undoAction.setTone(lastTone);
                undoAction.setLabel(label.isEmpty() ? DEFAULT_UNDO : label);
                undoAction.setVisible(true);
            }
            undoUsed = false;
            toastPanel.revalidate();
            positionToast();
            // 立即出现（不引入额外的显示延迟），随后 3 秒自动消失
            toast.setVisible(true);
            dismissTimer.restart();
        });
    }

    private void ensureToast() {
        if (toast != null) {
            return;
        }
        JWindow window = owner == null ? new JWindow() : new JWindow(owner);
        window.setFocusableWindowState(false);
        window.setAutoRequestFocus(false);
        try {
            window.setBackground(new Color(0, 0, 0, 0));
            translucent = true;
        } catch (RuntimeException ex) {
            // 平台不支持逐像素透明时退回矩形窗口，由内容面板在绘制时铺 token 背景色
            translucent = false;
        }
        ToastPanel panel = new ToastPanel();
        MessageLabel label = new MessageLabel();
        UndoAction action = new UndoAction();
        panel.setLayout(new BorderLayout(DesignMetrics.S16, 0));
        panel.add(label, BorderLayout.CENTER);
        panel.add(action, BorderLayout.EAST);
        window.setContentPane(panel);
        window.getRootPane().setOpaque(false);
        toast = window;
        toastPanel = panel;
        messageLabel = label;
        undoAction = action;
    }

    private void hideToast() {
        dismissTimer.stop();
        activeUndo = null;
        undoUsed = false;
        if (toast != null) {
            toast.setVisible(false);
        }
    }

    private void invokeUndo() {
        if (disposed) {
            return;
        }
        Runnable action = activeUndo;
        if (action == null || undoUsed) {
            return;
        }
        undoUsed = true;
        hideToast();
        try {
            action.run();
        } catch (RuntimeException ex) {
            error("撤销未完成，请重试");
        }
    }

    private void positionToast() {
        if (toast == null) {
            return;
        }
        toast.pack();
        int w = toast.getWidth();
        int h = toast.getHeight();
        GraphicsConfiguration gc = screenConfiguration();
        Rectangle screen = gc.getBounds();
        Insets screenInsets = Toolkit.getDefaultToolkit().getScreenInsets(gc);
        int left = screen.x + screenInsets.left;
        int right = screen.x + screen.width - screenInsets.right;
        int top = screen.y + screenInsets.top;
        int bottom = screen.y + screen.height - screenInsets.bottom;
        Point origin;
        int ownerWidth;
        int ownerHeight;
        if (owner != null) {
            origin = owner.isShowing() ? owner.getLocationOnScreen() : owner.getLocation();
            ownerWidth = owner.getWidth();
            ownerHeight = owner.getHeight();
        } else {
            origin = screen.getLocation();
            ownerWidth = screen.width;
            ownerHeight = screen.height;
        }
        int x = origin.x + (ownerWidth - w) / 2;
        int y = origin.y + ownerHeight - h - DesignMetrics.S48;
        x = Math.max(left, Math.min(x, Math.max(left, right - w)));
        y = Math.max(top, Math.min(y, Math.max(top, bottom - h)));
        toast.setLocation(x, y);
    }

    private void repositionToast() {
        if (toast != null && toast.isVisible()) {
            positionToast();
        }
    }

    private GraphicsConfiguration screenConfiguration() {
        GraphicsConfiguration gc = owner == null ? null : owner.getGraphicsConfiguration();
        return gc == null
                ? GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration()
                : gc;
    }

    private int maxMessageWidth() {
        int available = owner != null && owner.getWidth() > 0
                ? owner.getWidth() - DesignMetrics.S96 : TOAST_MAX_TEXT_W;
        return Math.max(DesignMetrics.S96, Math.min(TOAST_MAX_TEXT_W, available));
    }

    private static String text(String s) {
        return s == null ? "" : s.replaceAll("\\s+", " ").trim();
    }

    /** 按可用宽度截断文案，避免过长消息溢出状态条 / Toast。 */
    private static String fit(Graphics2D g2, String s, DesignFonts.TextRole role, float maxWidth) {
        if (s.isEmpty() || maxWidth <= 0) {
            return s;
        }
        if (DesignFonts.stringWidth(g2, s, role) <= maxWidth) {
            return s;
        }
        String ellipsis = "…";
        int end = s.length();
        while (end > 0 && DesignFonts.stringWidth(g2, s.substring(0, end) + ellipsis, role) > maxWidth) {
            end--;
        }
        return end > 0 ? s.substring(0, end) + ellipsis
                : DesignFonts.stringWidth(g2, ellipsis, role) <= maxWidth ? ellipsis : "";
    }

    private static void onEdt(Runnable task) {
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    // ---------- 常驻状态条 ----------

    private final class StatusBar extends JPanel {

        private StatusBar() {
            setOpaque(true);
            setLayout(null);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(0, DesignMetrics.S32);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            int w = getWidth();
            int h = getHeight();
            g2.setColor(DesignTokens.surface());
            g2.fillRect(0, 0, w, h);
            g2.setColor(DesignTokens.divider());
            g2.fillRect(0, 0, w, 1);
            String message;
            String stamp;
            DesignTokens.StatusTone tone;
            if (busy) {
                message = busyMessage;
                stamp = BUSY_SUFFIX;
                tone = DesignTokens.StatusTone.INFO;
            } else {
                message = lastMessage;
                stamp = lastStamp.isEmpty() ? "" : UPDATED_PREFIX + lastStamp;
                tone = lastTone;
            }
            if (message.isEmpty()) {
                g2.dispose();
                return;
            }
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            FontMetrics fm = getFontMetrics(DesignFonts.of(DesignFonts.TextRole.CAPTION));
            float baseline = (h - fm.getHeight()) / 2f + fm.getAscent();
            float x = DesignMetrics.PAD_MD;
            int dot = DesignMetrics.S8;
            g2.setColor(DesignTokens.statusBg(tone));
            g2.fillRoundRect((int) x, (h - dot) / 2, dot, dot, dot, dot);
            g2.setColor(DesignTokens.statusFg(tone));
            g2.drawRoundRect((int) x, (h - dot) / 2, dot, dot, dot, dot);
            x += dot + DesignMetrics.S8;
            float remaining = Math.max(0, w - x - DesignMetrics.PAD_MD);
            float stampWidth = stamp.isEmpty() ? 0
                    : DesignFonts.stringWidth(g2, stamp, DesignFonts.TextRole.CAPTION) + DesignMetrics.S16;
            g2.setColor(DesignTokens.statusFg(tone));
            String fitted = fit(g2, message, DesignFonts.TextRole.CAPTION,
                    Math.max(0, remaining - stampWidth));
            DesignFonts.drawString(g2, fitted, x, baseline, DesignFonts.TextRole.CAPTION);
            if (!stamp.isEmpty()) {
                g2.setColor(DesignTokens.textTertiary());
                DesignFonts.drawString(g2, stamp,
                        x + DesignFonts.stringWidth(g2, fitted, DesignFonts.TextRole.CAPTION) + DesignMetrics.S16,
                        baseline, DesignFonts.TextRole.CAPTION);
            }
            g2.dispose();
        }
    }

    // ---------- Toast ----------

    private final class ToastPanel extends JPanel {

        private final ShadowBorder shadow =
                new ShadowBorder(DesignMetrics.Elevation.OVERLAY, DesignMetrics.R_MEDIUM);

        private ToastPanel() {
            // 透明窗口下让 Swing 保留透明缓冲，圆角由 paintComponent 自行绘制/清屏
            setOpaque(false);
            Border padding = BorderFactory.createEmptyBorder(
                    DesignMetrics.S8, DesignMetrics.S16, DesignMetrics.S8, DesignMetrics.S16);
            setBorder(BorderFactory.createCompoundBorder(shadow, padding));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            int w = getWidth();
            int h = getHeight();
            if (translucent) {
                g2.setComposite(AlphaComposite.Clear);
                g2.fillRect(0, 0, w, h);
                g2.setComposite(AlphaComposite.SrcOver);
            } else {
                g2.setColor(DesignTokens.background());
                g2.fillRect(0, 0, w, h);
            }
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Insets in = shadow.getBorderInsets(this);
            int x = in.left;
            int y = in.top;
            int rw = Math.max(0, w - in.left - in.right);
            int rh = Math.max(0, h - in.top - in.bottom);
            g2.setColor(DesignTokens.surface());
            g2.fillRoundRect(x, y, rw, rh, DesignMetrics.R_MEDIUM, DesignMetrics.R_MEDIUM);
            g2.setColor(DesignTokens.border());
            g2.drawRoundRect(x, y, Math.max(0, rw - 1), Math.max(0, rh - 1),
                    DesignMetrics.R_MEDIUM, DesignMetrics.R_MEDIUM);
            g2.dispose();
        }
    }

    private final class MessageLabel extends JComponent {

        private String label = "";
        private DesignTokens.StatusTone tone = DesignTokens.StatusTone.NEUTRAL;
        private int maxWidth = TOAST_MAX_TEXT_W;

        private MessageLabel() {
            setOpaque(false);
        }

        private void setText(String value) {
            label = value;
            revalidate();
            repaint();
        }

        private void setTone(DesignTokens.StatusTone value) {
            tone = value == null ? DesignTokens.StatusTone.NEUTRAL : value;
            repaint();
        }

        private void setMaxWidth(int width) {
            maxWidth = Math.max(DesignMetrics.S96, width);
            revalidate();
        }

        private int prefix() {
            return DesignMetrics.S8 + DesignMetrics.S8;
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(DesignFonts.of(DesignFonts.TextRole.BODY_SMALL));
            int natural = (int) Math.ceil(DesignFonts.stringWidth(null, label, DesignFonts.TextRole.BODY_SMALL));
            return new Dimension(Math.max(prefix(), Math.min(maxWidth, natural + prefix())),
                    Math.max(fm.getHeight(), DesignMetrics.S24));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            FontMetrics fm = getFontMetrics(DesignFonts.of(DesignFonts.TextRole.BODY_SMALL));
            float baseline = (getHeight() - fm.getHeight()) / 2f + fm.getAscent();
            int dot = DesignMetrics.S8;
            int y = (getHeight() - dot) / 2;
            g2.setColor(DesignTokens.statusBg(tone));
            g2.fillRoundRect(0, y, dot, dot, dot, dot);
            g2.setColor(DesignTokens.statusFg(tone));
            g2.drawRoundRect(0, y, dot, dot, dot, dot);
            g2.setColor(DesignTokens.textPrimary());
            String fitted = fit(g2, label, DesignFonts.TextRole.BODY_SMALL,
                    Math.max(0, getWidth() - prefix()));
            DesignFonts.drawString(g2, fitted, prefix(), baseline, DesignFonts.TextRole.BODY_SMALL);
            g2.dispose();
        }
    }

    /** 令牌绘制的「撤销」动作标签，避免依赖其它组件的私有实现。 */
    private final class UndoAction extends JComponent {

        private String label = DEFAULT_UNDO;
        private DesignTokens.StatusTone tone = DesignTokens.StatusTone.NEUTRAL;
        private boolean hover;

        private UndoAction() {
            setOpaque(false);
            setFocusable(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setVisible(false);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    if (contains(e.getPoint())) {
                        invokeUndo();
                    }
                }
            });
        }

        private void setLabel(String value) {
            label = value;
            revalidate();
            repaint();
        }

        private void setTone(DesignTokens.StatusTone value) {
            tone = value == null ? DesignTokens.StatusTone.NEUTRAL : value;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(DesignFonts.of(DesignFonts.TextRole.BODY_SMALL));
            int w = (int) Math.ceil(DesignFonts.stringWidth(null, label, DesignFonts.TextRole.BODY_SMALL))
                    + DesignMetrics.PAD_MD;
            return new Dimension(w, Math.max(fm.getHeight(), DesignMetrics.BUTTON_SM));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(hover ? DesignTokens.statusBg(tone) : DesignTokens.surfaceAlt());
            g2.fillRoundRect(0, 0, w, h, DesignMetrics.R_MEDIUM, DesignMetrics.R_MEDIUM);
            g2.setColor(DesignTokens.border());
            g2.drawRoundRect(0, 0, Math.max(0, w - 1), Math.max(0, h - 1),
                    DesignMetrics.R_MEDIUM, DesignMetrics.R_MEDIUM);
            FontMetrics fm = getFontMetrics(DesignFonts.of(DesignFonts.TextRole.BODY_SMALL));
            float baseline = (h - fm.getHeight()) / 2f + fm.getAscent();
            g2.setColor(DesignTokens.statusFg(tone));
            DesignFonts.drawString(g2, label, DesignMetrics.S8, baseline, DesignFonts.TextRole.BODY_SMALL);
            g2.dispose();
        }
    }
}
