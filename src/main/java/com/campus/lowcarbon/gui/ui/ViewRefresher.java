package com.campus.lowcarbon.gui.ui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeListener;
import java.util.ArrayList;
import java.util.List;

/**
 * 视图刷新的统一登记处，解决标签页切换与增删改后数据过期的问题。
 *
 * <p>{@link #register(int, Runnable)} 的 tabIndex 为负表示与标签页无关的视图（总是刷新）；
 * {@link #registerHeader(Runnable)} 登记头部/统计区刷新。切页只刷新当前页与常刷视图，
 * {@link #afterMutation()} 与 {@link #refreshAll()} 刷新全部视图和头部。
 * 刷新过程带有重入保护：重入请求合并为一次后续刷新，避免递归与重复查询。
 */
public final class ViewRefresher {

    private static final Logger LOG = LoggerFactory.getLogger(ViewRefresher.class);

    private record Registration(int tabIndex, Runnable refresh) {
    }

    private final List<Registration> views = new ArrayList<>();
    private Runnable header;
    private JTabbedPane tabs;
    private ChangeListener changeListener;
    private boolean refreshing;
    private boolean pendingAll;
    private boolean pendingActive;
    /** 每次 attach/clear 递增，用于丢弃过期的初始刷新任务。 */
    private int generation;

    /** tabIndex < 0 的视图不绑定标签页，每次刷新都会执行。 */
    public void register(int tabIndex, Runnable refresh) {
        onEdt(() -> {
            if (refresh != null) {
                views.add(new Registration(tabIndex, refresh));
            }
        });
    }

    public void registerHeader(Runnable refresh) {
        onEdt(() -> header = refresh);
    }

    /** 绑定标签页并在内容就绪后做一次初始刷新；重复 attach 会先移除旧监听器。 */
    public void attach(JTabbedPane tabs) {
        onEdt(() -> {
            detach();
            this.tabs = tabs;
            generation++;
            pendingAll = false;
            pendingActive = false;
            if (tabs == null) {
                return;
            }
            changeListener = e -> refreshActive();
            tabs.addChangeListener(changeListener);
            int g = generation;
            SwingUtilities.invokeLater(() -> {
                if (g == generation && this.tabs == tabs) {
                    refreshActive();
                }
            });
        });
    }

    /** 刷新当前标签页、常刷视图与头部。 */
    public void refreshActive() {
        onEdt(() -> request(false));
    }

    /** 增删改之后的入口：刷新全部视图与头部。 */
    public void afterMutation() {
        refreshAll();
    }

    /** 刷新全部登记视图（含负索引视图）与头部。 */
    public void refreshAll() {
        onEdt(() -> request(true));
    }

    /** 移除监听器与全部登记项。 */
    public void clear() {
        onEdt(() -> {
            detach();
            views.clear();
            header = null;
            generation++;
            pendingAll = false;
            pendingActive = false;
        });
    }

    private void detach() {
        if (tabs != null && changeListener != null) {
            tabs.removeChangeListener(changeListener);
        }
        tabs = null;
        changeListener = null;
    }

    private void request(boolean all) {
        if (refreshing) {
            if (all) {
                pendingAll = true;
            } else {
                pendingActive = true;
            }
            return;
        }
        refreshing = true;
        try {
            if (all) {
                refreshAllNow();
            } else {
                refreshActiveNow();
            }
        } finally {
            refreshing = false;
            boolean againAll = pendingAll;
            boolean againActive = pendingActive && !againAll;
            pendingAll = false;
            pendingActive = false;
            // 合并重入请求，且延后到下一轮事件循环，确保不会递归刷新
            if (againAll) {
                SwingUtilities.invokeLater(this::refreshAll);
            } else if (againActive) {
                SwingUtilities.invokeLater(this::refreshActive);
            }
        }
    }

    private void refreshActiveNow() {
        int selected = tabs == null ? -1 : tabs.getSelectedIndex();
        for (Registration registration : List.copyOf(views)) {
            if (registration.tabIndex() < 0 || registration.tabIndex() == selected) {
                safeRun(registration.refresh());
            }
        }
        safeRun(header);
    }

    private void refreshAllNow() {
        for (Registration registration : List.copyOf(views)) {
            safeRun(registration.refresh());
        }
        safeRun(header);
    }

    private static void safeRun(Runnable refresh) {
        if (refresh == null) {
            return;
        }
        try {
            refresh.run();
        } catch (RuntimeException e) {
            // 单个视图刷新失败不影响其它视图
            LOG.warn("视图刷新失败", e);
        }
    }

    private static void onEdt(Runnable task) {
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }
}
