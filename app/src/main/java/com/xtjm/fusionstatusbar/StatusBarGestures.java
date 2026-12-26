package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;

final class StatusBarGestures implements View.OnAttachStateChangeListener {
    private static final RuntimeWorkQueue ACTIONS = new RuntimeWorkQueue("fusion-bar-gesture", 1);
    private static WeakReference<View> owner = new WeakReference<>(null);
    private static StatusBarGestures current;
    private static boolean installed;
    private final Tracker tracker;
    private final WeakReference<View> root;
    private final Runnable hold = this::onHold;
    private SceneConfig settings;
    private Brightness brightness;
    private boolean sendingCancel;

    static void install(Class<?> phone, SystemMenuHooks.Registrar registrar) {
        if (phone == null || installed) return;
        try {
            installed = registrar.install("status-bar-gestures",
                    phone.getDeclaredMethod("onTouchEvent", MotionEvent.class), chain -> {
                if (!(chain.getThisObject() instanceof View view) || !(chain.getArg(0) instanceof MotionEvent event)) {
                    return chain.proceed();
                }
                SceneConfig config = SystemUiHooks.effectiveConfig().scenes;
                if (!config.gesturesEnabled() && current == null) return chain.proceed();
                try {
                    if (owner.get() != view) {
                        reset();
                        current = new StatusBarGestures(view);
                        owner = new WeakReference<>(view);
                    }
                    if (current.accept(view, event, config)) return true;
                } catch (RuntimeException | LinkageError failure) {
                    if (current != null) current.cancel();
                    ModuleLog.w(FusionModule.TAG, "status gesture failed", failure);
                }
                return chain.proceed();
            });
        } catch (NoSuchMethodException unavailable) {
            ModuleLog.w(FusionModule.TAG, "status touch handler unavailable", unavailable);
        }
    }

    private StatusBarGestures(View view) {
        root = new WeakReference<>(view);
        view.addOnAttachStateChangeListener(this);
        ViewConfiguration cfg = ViewConfiguration.get(view.getContext());
        tracker = new Tracker(cfg.getScaledTouchSlop(), cfg.getScaledDoubleTapSlop(),
                ViewConfiguration.getDoubleTapTimeout(), ViewConfiguration.getLongPressTimeout());
    }

    static void reset() {
        if (current == null) return;
        current.cancel();
        View view = owner.get();
        if (view != null) view.removeOnAttachStateChangeListener(current);
        owner.clear();
        current = null;
    }

    @Override public void onViewAttachedToWindow(View view) { }
    @Override public void onViewDetachedFromWindow(View view) {
        if (current == this) reset();
    }

    private boolean accept(View view, MotionEvent event, SceneConfig config) {
        if (sendingCancel) return false;
        int action = event.getActionMasked();
        if (!config.gesturesEnabled() || settings != config) {
            cancel();
            settings = config;
            if (!config.gesturesEnabled()) return false;
        }
        if (action == MotionEvent.ACTION_DOWN) {
            cancelPending();
            if (!available(view) || occupied(view, (int) event.getRawX(), (int) event.getRawY())) {
                cancel();
                return false;
            }
            tracker.begin(event.getEventTime(), event.getX(), event.getY());
            if (config.doubleTapLock && tracker.secondTap()) cancelNativeTap(view, event);
            if (!config.hold.isEmpty()) view.postDelayed(hold, tracker.holdMs);
            return false;
        }
        if (!tracker.tracking) return false;
        boolean taken = tracker.taken;
        if (action == MotionEvent.ACTION_CANCEL || event.getPointerCount() > 1) {
            cancel();
            return taken;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            boolean wasSliding = tracker.sliding;
            if (!tracker.move(event.getX(), event.getY(), config.swipeBrightness)) {
                if (!tracker.tracking) view.removeCallbacks(hold);
                return taken;
            }
            view.removeCallbacks(hold);
            if (!wasSliding) {
                if (!available(view) || (brightness = Brightness.open(view)) == null) {
                    cancel();
                    return false;
                }
                cancelNative(view, event.getDownTime());
            }
            float delta = (event.getX() - tracker.x) / Math.max(1f, view.getWidth() * .8f);
            brightness.change(delta);
            return true;
        }
        if (action == MotionEvent.ACTION_UP) {
            view.removeCallbacks(hold);
            boolean tap = tracker.finish(event.getEventTime(), event.getX(), event.getY());
            if (brightness != null) {
                brightness.end(available(view));
                brightness = null;
            }
            if (tap && config.doubleTapLock && available(view)) {
                cancelNative(view, event.getDownTime());
                dispatch(view, ShortcutTileAction.system(DesktopConfig.ACTION_LOCK_DEVICE));
                return true;
            }
        }
        return taken;
    }

    private void onHold() {
        View view = root.get();
        if (view == null || settings != SystemUiHooks.effectiveConfig().scenes || !available(view)
                || !tracker.takeHold()) return;
        try {
            cancelNative(view, tracker.downAt);
            dispatch(view, settings.hold);
        } catch (RuntimeException | LinkageError failure) {
            cancel();
            ModuleLog.w(FusionModule.TAG, "status hold failed", failure);
        }
    }

    private void dispatch(View view, ShortcutTileAction action) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        Context host = view.getContext().getApplicationContext();
        SceneConfig chosen = settings;
        ACTIONS.execute("status", () -> {
            int result = ShortcutTileExecutor.execute(host, action, () -> chosen == SystemUiHooks.effectiveConfig().scenes);
            if (result != R.string.shortcut_tile_completed && result != R.string.shortcut_tile_submitted) {
                view.post(() -> Toast.makeText(host, ModuleStrings.get(host, result), Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void cancelNative(View view, long down) {
        MotionEvent event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_CANCEL,
                tracker.x, tracker.y, 0);
        sendingCancel = true;
        try { view.onTouchEvent(event); }
        finally { sendingCancel = false; event.recycle(); }
    }

    // HyperOS handles its double tap on the second DOWN. Keep the separate shade handler active.
    static void cancelNativeTap(View view, MotionEvent down) {
        try {
            var field = RuntimeReflection.field(view.getClass(), "mStatusBarLongPressGestureDetector");
            Object holder = field == null ? null : field.get(view);
            if (holder == null) return;
            var detector = RuntimeReflection.field(holder.getClass(), "gestureDetector");
            if (detector == null || !(detector.get(holder) instanceof GestureDetector gestures)) return;
            MotionEvent cancel = MotionEvent.obtain(down);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            try { gestures.onTouchEvent(cancel); }
            finally { cancel.recycle(); }
        } catch (ReflectiveOperationException | RuntimeException unavailable) {
            ModuleLog.w(FusionModule.TAG, "native status tap unavailable", unavailable);
        }
    }

    private void cancelPending() {
        View view = root.get();
        if (view != null) view.removeCallbacks(hold);
        if (brightness != null) { brightness.end(false); brightness = null; }
    }

    private void cancel() { cancelPending(); tracker.cancel(); }

    private static boolean available(View view) {
        return view.isAttachedToWindow() && view.isShown()
                && FingerprintQuickOpenExecution.unlocked(view.getContext());
    }

    static boolean occupied(View root, int x, int y) {
        WindowInsets insets = root.getRootWindowInsets();
        if (insets != null && insets.getDisplayCutout() != null) {
            for (Rect rect : insets.getDisplayCutout().getBoundingRects()) if (rect.contains(x, y)) return true;
        }
        return childAt(root, x, y, new Rect());
    }

    private static boolean childAt(View view, int x, int y, Rect rect) {
        if (!(view instanceof ViewGroup group)) return false;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE || child.getAlpha() <= .01f
                    || !child.getGlobalVisibleRect(rect) || !rect.contains(x, y)) continue;
            if (child.isClickable() || child.isLongClickable() || child instanceof ImageView
                    || child instanceof TextView || child instanceof FusionIconView || child instanceof StatusPairView
                    || childAt(child, x, y, rect)) return true;
        }
        return false;
    }

    static final class Tracker {
        final int slop, doubleSlop, tapMs, holdMs;
        float x, y, lastX, lastY;
        long downAt, lastTap = -1;
        boolean tracking, taken, sliding;

        Tracker(int slop, int doubleSlop, int tapMs, int holdMs) {
            this.slop = slop; this.doubleSlop = doubleSlop; this.tapMs = tapMs; this.holdMs = holdMs;
        }
        void begin(long time, float x, float y) {
            this.x = x; this.y = y; downAt = time;
            tracking = true; taken = sliding = false;
        }
        boolean move(float nextX, float nextY, boolean enabled) {
            if (!tracking || taken) return sliding;
            float dx = Math.abs(nextX - x), dy = Math.abs(nextY - y);
            if (dx <= slop && dy <= slop) return false;
            if (!enabled || dy > slop || dx < 2 * dy) { cancel(); return false; }
            taken = sliding = true;
            lastTap = -1;
            return true;
        }
        boolean takeHold() {
            if (!tracking || taken) return false;
            taken = true; lastTap = -1;
            return true;
        }
        boolean finish(long time, float endX, float endY) {
            boolean tap = tracking && !taken && time - downAt < holdMs
                    && Math.hypot(endX - x, endY - y) <= slop;
            tracking = taken = sliding = false;
            if (!tap) { lastTap = -1; return false; }
            boolean twice = secondTap();
            lastX = x; lastY = y; lastTap = twice ? -1 : time;
            return twice;
        }
        boolean secondTap() {
            return lastTap >= 0 && downAt - lastTap <= tapMs && downAt >= lastTap
                    && Math.hypot(x - lastX, y - lastY) <= doubleSlop;
        }
        void cancel() { tracking = taken = sliding = false; lastTap = -1; }
    }

    private static final class Brightness {
        final DisplayManager service;
        final int display;
        final float start;
        final Method temporary, commit;
        float value;
        private Brightness(DisplayManager service, int display) throws ReflectiveOperationException {
            this.service = service; this.display = display;
            start = (float) DisplayManager.class.getMethod("getBrightness", int.class).invoke(service, display);
            temporary = DisplayManager.class.getMethod("setTemporaryBrightness", int.class, float.class);
            commit = DisplayManager.class.getMethod("setBrightness", int.class, float.class);
        }
        static Brightness open(View view) {
            try {
                Brightness b = new Brightness(view.getContext().getSystemService(DisplayManager.class),
                        view.getDisplay().getDisplayId());
                return Float.isFinite(b.start) && b.start >= 0 ? b : null;
            } catch (ReflectiveOperationException | RuntimeException failure) {
                ModuleLog.w(FusionModule.TAG, "status brightness unavailable", failure);
                return null;
            }
        }
        void change(float delta) {
            value = Math.max(.01f, Math.min(1f, start + delta));
            try { temporary.invoke(service, display, value); }
            catch (ReflectiveOperationException failure) { throw new IllegalStateException(failure); }
        }
        void end(boolean save) {
            try {
                if (save) commit.invoke(service, display, value);
            } catch (ReflectiveOperationException failure) {
                ModuleLog.w(FusionModule.TAG, "brightness commit failed", failure);
            } finally {
                RuntimeCleanup.run("reset temporary brightness", () -> temporary.invoke(service, display, Float.NaN));
            }
        }
    }
}
