package com.xtjm.fusionstatusbar;

import android.Manifest;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;
import java.util.concurrent.ForkJoinPool;

/** One in-memory background shared by both panels for one expansion. */
final class ControlCenterBackdrop extends BroadcastReceiver implements View.OnAttachStateChangeListener,
        ViewTreeObserver.OnPreDrawListener, KeyguardManager.KeyguardLockedStateListener {
    private static volatile WeakReference<ControlCenterBackdrop> active = new WeakReference<>(null);
    private static final WeakHashMap<ControlCenterRuntimeGrid.GridView, Matrix> grids = new WeakHashMap<>();
    private final View window;
    private final View root;
    private final int rotation, blur;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Rect bounds;
    private final int[] origin = new int[2];
    private final KeyguardManager lock;
    private final Matrix position = new Matrix();
    private Bitmap frame;

    private ControlCenterBackdrop(View window, int blur, Rect bounds) {
        this.window = window;
        this.root = window.getRootView();
        this.blur = blur;
        this.bounds = bounds;
        lock = window.getContext().getSystemService(KeyguardManager.class);
        rotation = window.getDisplay().getRotation();
    }

    private static boolean requested(ControlCenterConfig config) {
        return config != null && config.sampleGlassBackdrop && config.enabled
                && config.refractionPercent() > 0 && (config.cardBlur > 0 || config.tileBlur > 0)
                && (!config.layoutPlan.isEmpty() || !config.landscapePlan.isEmpty());
    }

    static void open(View window, ControlCenterConfig config) {
        if (!requested(config) || !window.isAttachedToWindow() || window.getDisplay() == null
                || window.getDisplay().getDisplayId() != Display.DEFAULT_DISPLAY
                || ControlCenterNativeMode.isEditing(window)) return;
        ControlCenterBackdrop prior = active.get();
        if (prior != null) {
            if (prior.window == window) return;
            prior.release();
        }
        Context context = window.getContext();
        boolean landscape = window.getResources().getConfiguration().orientation
                == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        if (config.planFor(landscape).isEmpty() || !ControlCenterBackdropFrame.allowed(context)) return;
        Rect bounds = context.getSystemService(WindowManager.class).getCurrentWindowMetrics().getBounds();
        Object surface = window.getRootSurfaceControl();
        if (surface == null || bounds.isEmpty() || bounds.left != 0 || bounds.top != 0) return;
        ControlCenterBackdrop session = new ControlCenterBackdrop(window, config.backgroundBlur, bounds);
        IntentFilter stop = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        stop.addAction("android.intent.action.USER_SWITCHED");
        context.registerReceiver(session, stop, Context.RECEIVER_NOT_EXPORTED);
        active = new WeakReference<>(session);
        try {
            if (!session.observeLock(true)) {
                session.release();
                return;
            }
            window.addOnAttachStateChangeListener(session);
            window.getViewTreeObserver().addOnPreDrawListener(session);
            ForkJoinPool.commonPool().execute(() -> session.load(context, surface));
        } catch (RuntimeException error) {
            session.release();
            throw error;
        }
    }

    // Only the SystemUI host can hold this system permission. Never subscribe from the editor.
    @android.annotation.SuppressLint("MissingPermission")
    private boolean observeLock(boolean enable) {
        Context context = window.getContext();
        if (context.checkSelfPermission(Manifest.permission.SUBSCRIBE_TO_KEYGUARD_LOCKED_STATE)
                != PackageManager.PERMISSION_GRANTED) return false;
        if (enable) lock.addKeyguardLockedStateListener(context.getMainExecutor(), this);
        else lock.removeKeyguardLockedStateListener(this);
        return true;
    }

    private void load(Context context, Object surface) {
        if (active.get() != this) return;
        try {
            Bitmap image = ControlCenterBackdropFrame.read(context, surface, bounds.width(), bounds.height(),
                    blur, () -> active.get() == this);
            if (image == null) return;
            if (active.get() != this || !main.post(() -> accept(image))) image.recycle();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            ModuleLog.w("FusionControlGrid", "Control center background unavailable", unavailable);
        }
    }

    private void accept(Bitmap image) {
        if (active.get() != this || !currentDisplay() || !ControlCenterBackdropFrame.allowed(window.getContext())) {
            image.recycle();
            return;
        }
        frame = image;
        invalidateGrids();
    }

    private void invalidateGrids() {
        for (var grid : grids.keySet()) if (grid.getRootView() == root) grid.backdropChanged();
    }

    static void track(ControlCenterRuntimeGrid.GridView grid) {
        if (!grids.containsKey(grid)) grids.put(grid, new Matrix());
    }

    static Bitmap frame(ControlCenterRuntimeGrid.GridView grid) {
        ControlCenterBackdrop session = active.get();
        if (session == null || grid.getRootView() != session.root || !grid.isAttachedToWindow()) return null;
        return session.frame;
    }

    static void forget(ControlCenterRuntimeGrid.GridView grid) {
        grids.remove(grid);
    }

    static void settingsChanged(ControlCenterConfig config) {
        ControlCenterBackdrop session = active.get();
        if (session != null && (!requested(config) || session.blur != config.backgroundBlur)) session.release();
    }

    static void close(View window) {
        ControlCenterBackdrop session = active.get();
        if (session != null && session.window == window) session.release();
    }

    private boolean currentDisplay() {
        Display display = window.getDisplay();
        root.getLocationOnScreen(origin);
        return window.isAttachedToWindow() && display != null && display.getDisplayId() == Display.DEFAULT_DISPLAY
                && display.getRotation() == rotation && window.getRootView() == root
                && root.getWidth() == bounds.width() && root.getHeight() == bounds.height()
                && origin[0] == 0 && origin[1] == 0;
    }

    @Override public boolean onPreDraw() {
        if (!currentDisplay()) {
            release();
        } else if (frame != null) {
            for (var entry : grids.entrySet()) {
                if (entry.getKey().getRootView() != root) continue;
                position.reset();
                entry.getKey().transformMatrixToGlobal(position);
                if (!position.equals(entry.getValue())) {
                    entry.getValue().set(position);
                    entry.getKey().invalidate();
                }
            }
        }
        return true;
    }

    @Override public void onReceive(Context context, Intent intent) { release(); }
    @Override public void onKeyguardLockedStateChanged(boolean locked) { if (locked) release(); }
    @Override public void onViewDetachedFromWindow(View view) { release(); }
    @Override public void onViewAttachedToWindow(View view) { }

    private void release() {
        if (active.get() != this) return;
        active.clear();
        window.removeOnAttachStateChangeListener(this);
        ViewTreeObserver observer = root.getViewTreeObserver();
        if (observer.isAlive()) observer.removeOnPreDrawListener(this);
        invalidateGrids();
        if (frame != null) {
            frame.recycle();
            frame = null;
        }
        RuntimeCleanup.run("glass keyguard listener", () -> observeLock(false));
        RuntimeCleanup.run("glass screen listener", () -> window.getContext().unregisterReceiver(this));
    }
}
