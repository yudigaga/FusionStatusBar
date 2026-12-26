package com.xtjm.fusionstatusbar;

import android.app.ActivityManager;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.PowerManager;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.lang.ref.WeakReference;
import java.util.Calendar;
import java.util.List;
import java.util.function.Consumer;

final class SceneRuntime {
    private final Handler main;
    private final Consumer<FusionConfig> apply;
    private final RuntimeWorkQueue worker = new RuntimeWorkQueue("fusion-scenes", 1);
    private final Runnable sample = this::sample;
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context ignored, Intent intent) { schedule(); }
    };
    private WeakReference<Context> host = new WeakReference<>(null);
    private FusionConfig base;
    private SceneConfig.Selection active;
    private String top = "";
    private String category = "";
    private boolean watching;
    private boolean checkApp;
    private Object listener;
    private Object registry;
    private Method unregister;
    private int generation;

    SceneRuntime(Handler main, Consumer<FusionConfig> apply) {
        this.main = main;
        this.apply = apply;
    }

    void configure(Context context, ClassLoader loader, FusionConfig config) {
        base = config;
        generation++;
        main.removeCallbacks(sample);
        if (context == null || config.scenes.rules.isEmpty()) {
            stop();
            apply.accept(config);
            return;
        }
        if (host.get() != null && host.get() != context) stop();
        host = new WeakReference<>(context);
        if (!watching) {
            IntentFilter filter = new IntentFilter(Intent.ACTION_TIME_TICK);
            filter.addAction(Intent.ACTION_TIME_CHANGED);
            filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
            filter.addAction(Intent.ACTION_CONFIGURATION_CHANGED);
            filter.addAction(Intent.ACTION_USER_PRESENT);
            filter.addAction(Intent.ACTION_SCREEN_ON);
            filter.addAction(Intent.ACTION_SCREEN_OFF);
            try {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
                watching = true;
            } catch (RuntimeException error) {
                ModuleLog.w(FusionModule.TAG, "scene events unavailable", error);
            }
        }
        checkApp = config.scenes.rules.stream().anyMatch(rule -> !rule.target().isEmpty());
        if (!checkApp) {
            detachTasks();
            top = category = "";
        } else if (listener == null) {
            attachTasks(loader);
        }
        refresh(true);
        schedule();
    }

    private void attachTasks(ClassLoader loader) {
        try {
            String baseName = "com.android.systemui.shared.system.TaskStackChangeListener";
            Class<?> type = SystemUiHooks.findClassQuiet(baseName, loader);
            Class<?> listeners = SystemUiHooks.findClassQuiet(baseName + "s", loader);
            if (type == null || listeners == null || !type.isInterface()) return;
            Object manager = listeners.getField("INSTANCE").get(null);
            Object proxy = Proxy.newProxyInstance(loader, new Class<?>[]{type}, (self, method, args) -> {
                switch (method.getName()) {
                    case "hashCode": return System.identityHashCode(self);
                    case "equals": return self == args[0];
                    case "toString": return "FusionSceneListener";
                    case "onTaskMovedToFront": case "onTaskStackChanged": case "onTaskRemoved":
                        schedule();
                }
                return method.getReturnType() == boolean.class ? Boolean.FALSE : null;
            });
            unregister = listeners.getMethod("unregisterTaskStackListener", type);
            listeners.getMethod("registerTaskStackListener", type).invoke(manager, proxy);
            registry = manager;
            listener = proxy;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            ModuleLog.w(FusionModule.TAG, "scene task listener unavailable", unavailable);
        }
    }

    private void detachTasks() {
        if (listener == null) return;
        try {
            unregister.invoke(registry, listener);
        } catch (ReflectiveOperationException | RuntimeException error) {
            ModuleLog.w(FusionModule.TAG, "scene task cleanup failed", error);
        }
        listener = registry = null;
        unregister = null;
    }

    private void stop() {
        Context context = host.get();
        if (watching && context != null) {
            try { context.unregisterReceiver(receiver); }
            catch (IllegalArgumentException error) { ModuleLog.w(FusionModule.TAG, "scene receiver released", error); }
        }
        watching = checkApp = false;
        detachTasks();
        top = category = "";
        active = null;
        host.clear();
    }

    private void schedule() {
        main.removeCallbacks(sample);
        main.postDelayed(sample, 70L);
    }

    private void sample() {
        Context context = host.get();
        if (context == null) return;
        int ticket = ++generation;
        boolean interactive = context.getSystemService(PowerManager.class).isInteractive();
        if (!watching || interactive && checkApp && listener == null) main.postDelayed(sample, 2000L);
        if (!interactive || !checkApp) {
            top = category = "";
            refresh(false);
            return;
        }
        worker.execute("focus", () -> {
            String pkg = "", kind = "";
            try {
                KeyguardManager lock = context.getSystemService(KeyguardManager.class);
                if (lock != null && !lock.isKeyguardLocked()) {
                    List<ActivityManager.RunningTaskInfo> tasks =
                            context.getSystemService(ActivityManager.class).getRunningTasks(1);
                    ComponentName component = tasks.isEmpty() ? null : tasks.get(0).topActivity;
                    if (component != null) {
                        pkg = component.getPackageName();
                        kind = category(context.getPackageManager(), pkg);
                    }
                }
            } catch (RuntimeException error) {
                ModuleLog.w(FusionModule.TAG, "scene foreground unavailable: " + error.getClass().getSimpleName());
            }
            String name = pkg, group = kind;
            main.post(() -> {
                if (ticket != generation || context != host.get()) return;
                top = name;
                category = group;
                refresh(false);
            });
        });
    }

    private String category(PackageManager pm, String pkg) {
        var home = pm.resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                PackageManager.MATCH_DEFAULT_ONLY);
        if (home != null && home.activityInfo != null && pkg.equals(home.activityInfo.packageName)) return SceneConfig.HOME;
        try {
            int kind = pm.getApplicationInfo(pkg, 0).category;
            if (kind == ApplicationInfo.CATEGORY_GAME) return SceneConfig.GAME;
            if (kind == ApplicationInfo.CATEGORY_VIDEO) return SceneConfig.VIDEO;
            return "";
        } catch (PackageManager.NameNotFoundException missing) { return ""; }
    }

    private void refresh(boolean force) {
        Context context = host.get();
        if (context == null) return;
        Calendar now = Calendar.getInstance();
        var selection = base.scenes.select(new SceneConfig.Environment(top, category,
                now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE),
                context.getResources().getConfiguration().orientation));
        if (!force && selection.equals(active)) return;
        try {
            apply.accept(selection.apply(base));
            active = selection;
        } catch (RuntimeException | LinkageError failure) {
            ModuleLog.w(FusionModule.TAG, "scene application failed", failure);
            // Retry this selection when its configuration or matching rule changes.
            active = selection;
            RuntimeCleanup.run("restore global scene", () -> apply.accept(base));
        }
    }
}
