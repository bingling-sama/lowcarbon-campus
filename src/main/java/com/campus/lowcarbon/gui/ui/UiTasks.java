package com.campus.lowcarbon.gui.ui;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.awt.Cursor;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 后台任务与界面反馈的桥接：{@link SwingWorker} 在 EDT 之外执行耗时操作，
 * 完成后回到 EDT 调用成功 / 失败回调并恢复等待光标。
 *
 * <p>失败路径只给出友好提示（不清理任何表格模型或业务状态），自定义 onError 可追加处理。
 */
public final class UiTasks {

    private static final String BUSY_TEXT = "正在处理…";
    private static final String FAIL_TEXT = "操作失败，请稍后重试";
    private static final String CANCEL_TEXT = "操作已取消，请重试";
    private static final Map<Component, BusyState> BUSY = new WeakHashMap<>();

    private static final class BusyState {
        private Cursor previous;
        private int depth;
    }

    private UiTasks() {
    }

    public static <T> void run(Component owner, UiFeedback fb,
                               Supplier<T> work, Consumer<T> onSuccess) {
        run(owner, fb, work, onSuccess, null);
    }

    public static <T> void run(Component owner, UiFeedback fb, Supplier<T> work,
                               Consumer<T> onSuccess, Consumer<Exception> onError) {
        Objects.requireNonNull(work, "work");
        start(owner, fb, work, onSuccess, onError);
    }

    /** 无返回值且自定义错误处理的便捷重载。 */
    public static void run(Component owner, UiFeedback fb, Runnable work,
                           Runnable onSuccess, Consumer<Exception> onError) {
        Objects.requireNonNull(work, "work");
        run(owner, fb, () -> {
            work.run();
            return null;
        }, ignored -> {
            if (onSuccess != null) {
                onSuccess.run();
            }
        }, onError);
    }

    /** 无返回值的便捷重载。 */
    public static void run(Component owner, UiFeedback fb, Runnable work, Runnable onSuccess) {
        run(owner, fb, work, onSuccess, null);
    }

    private static <T> void start(Component owner, UiFeedback fb, Supplier<T> work,
                                  Consumer<T> onSuccess, Consumer<Exception> onError) {
        if (SwingUtilities.isEventDispatchThread()) {
            startOnEdt(owner, fb, work, onSuccess, onError);
        } else {
            SwingUtilities.invokeLater(() -> startOnEdt(owner, fb, work, onSuccess, onError));
        }
    }

    private static <T> void startOnEdt(Component owner, UiFeedback fb, Supplier<T> work,
                                       Consumer<T> onSuccess, Consumer<Exception> onError) {
        beginBusy(owner);
        if (fb != null) {
            fb.busy(BUSY_TEXT);
        }
        SwingWorker<T, Void> worker = new SwingWorker<>() {
            @Override
            protected T doInBackground() {
                return work.get();
            }

            @Override
            protected void done() {
                // SwingWorker.done() 总在 EDT 上执行
                try {
                    T result = get();
                    finish();
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (ExecutionException e) {
                    Exception ex = asException(e.getCause());
                    finish();
                    fail(fb, onError, ex, friendly(ex));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    finish();
                    fail(fb, onError, e, CANCEL_TEXT);
                } catch (CancellationException e) {
                    finish();
                    fail(fb, onError, e, CANCEL_TEXT);
                }
            }

            private void finish() {
                // 先结束反馈的 busy 光标，再恢复组件原光标，避免覆盖顺序问题
                if (fb != null) {
                    fb.clear();
                }
                endBusy(owner);
            }
        };
        worker.execute();
    }

    private static void beginBusy(Component owner) {
        if (owner == null) {
            return;
        }
        BusyState state = BUSY.computeIfAbsent(owner, key -> new BusyState());
        if (state.depth == 0) {
            state.previous = owner.getCursor();
            owner.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
        state.depth++;
    }

    private static void endBusy(Component owner) {
        if (owner == null) {
            return;
        }
        BusyState state = BUSY.get(owner);
        if (state == null) {
            return;
        }
        state.depth--;
        if (state.depth <= 0) {
            BUSY.remove(owner);
            owner.setCursor(state.previous == null ? Cursor.getDefaultCursor() : state.previous);
        }
    }

    private static Exception asException(Throwable cause) {
        if (cause instanceof Exception e) {
            return e;
        }
        return cause == null ? new Exception(FAIL_TEXT) : new Exception(cause);
    }

    private static void fail(UiFeedback fb, Consumer<Exception> onError, Exception ex, String message) {
        if (fb != null) {
            fb.error(message);
        }
        if (onError != null) {
            onError.accept(ex);
        }
    }

    /** 空安全、去除换行并限长，避免把技术堆栈直接抛给用户。 */
    private static String friendly(Exception ex) {
        if (ex == null || ex.getMessage() == null || ex.getMessage().isBlank()) {
            return FAIL_TEXT;
        }
        String message = ex.getMessage().replaceAll("\\s+", " ").trim();
        if (message.length() > 120) {
            message = message.substring(0, 120) + "…";
        }
        return "操作失败：" + message;
    }
}
