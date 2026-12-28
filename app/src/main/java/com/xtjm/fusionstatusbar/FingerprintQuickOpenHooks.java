package com.xtjm.fusionstatusbar;

import android.app.ActivityManager;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.os.UserHandle;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.ImageView;
import android.widget.Toast;

import com.xtjm.fusionstatusbar.FingerprintQuickOpenTarget.Reason;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.WeakHashMap;
import java.util.function.Consumer;

final class FingerprintQuickOpenHooks {
    private static final String FOD = "com.miui.keyguard.biometrics.fod.";
    private static final String ITEM = FOD + "item.";
    private static final String[] ITEM_TYPES = {"WechatPayItem", "WechatScanItem", "XiaoaiItem",
            "AlipayPayItem", "AlipayScanItem", "QrCodeItem", "SearchItem", "AddEventItem"};

    record Shortcut(int slot, FingerprintQuickOpenConfig.Entry entry, String label, Bitmap icon, Reason reason) { }
    private record Prepared(FingerprintQuickOpenConfig settings, Map<Integer, Shortcut> shortcuts) { }
    private record PanelGeometry(Field finger, Field radius) { }

    private final Map<Object, Shortcut> customItems = Collections.synchronizedMap(new WeakHashMap<>());
    private Handler worker;
    private Runnable refresh;
    private boolean registered;
    private final RuntimeWorkQueue actions = new RuntimeWorkQueue("fusion-fingerprint-selection", 2);
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile Prepared prepared;
    private volatile boolean installed;
    private boolean started;
    private Consumer<String> report;
    private String lastPreparation;
    private PanelGeometry geometry;

    boolean install(ClassLoader loader, SystemMenuHooks.Registrar registrar, Consumer<String> report) {
        if (installed) return true;
        this.report = report;
        try {
            Class<?> panel = Class.forName(FOD + "MiuiGxzwQuickOpenView", false, loader);
            Class<?> item = Class.forName(ITEM + "IQuickOpenItem", false, loader);
            Field items = panel.getField("mQuickOpenItemList");
            Field showing = panel.getField("mShowed");
            Method viewOf = item.getMethod("getView");
            Method currentUser = ActivityManager.class.getDeclaredMethod("getCurrentUser");
            Set<Class<?>> supportedItems = installLabels(loader, registrar);
            if (supportedItems.isEmpty()) return false;
            installAppearance(panel, registrar);

            if (!registrar.install("fingerprint-quick-open-select",
                    panel.getDeclaredMethod("handleQucikOpenItemTouchUp", item), chain -> {
                        Object selected = chain.getArg(0);
                        Shortcut shortcut = customItems.get(selected);
                        Prepared snapshot = prepared;
                        if (shortcut == null) {
                            if (snapshot != null && snapshot.settings().enabled()) report.accept("selection native item");
                            return chain.proceed();
                        }
                        View view = (View) chain.getThisObject();
                        try {
                            Context context = view.getContext();
                            Shortcut current = snapshot == null ? null : snapshot.shortcuts().get(shortcut.slot());
                            if (!showing.getBoolean(view)
                                    || !(items.get(view) instanceof List<?> currentItems)
                                    || !currentItems.contains(selected)
                                    || current == null || !current.entry().equals(shortcut.entry())) {
                                report.accept("selection expired");
                                return null;
                            }
                            if (!unlockedPrimaryUser(context, currentUser)) {
                                report.accept("selection awaiting system unlock");
                                return null;
                            }
                            dispatch(context.getApplicationContext(), current);
                        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
                            ModuleLog.w(FusionModule.TAG, "fingerprint quick open activity unavailable", unavailable);
                        }
                        return null;
                    })) return false;

            installed = registrar.install("fingerprint-quick-open-panel",
                    panel.getDeclaredMethod("startShowQuickOpenItemAnimation"), chain -> {
                        Object result = chain.proceed();
                        if (chain.getThisObject() instanceof View view && showing.getBoolean(view)
                                && primaryUser(currentUser) && items.get(view) instanceof List<?> nativeItems) {
                            start(view.getContext());
                            if (prepared == null && started) requestRefresh();
                            renderPanel(view, new ArrayList<>(nativeItems), showing, items,
                                    currentUser, viewOf, supportedItems);
                        }
                        return result;
                    });
            if (installed) FingerprintQuickOpenTiming.install(loader, registrar, () -> {
                Prepared snapshot = prepared;
                return snapshot == null || snapshot.shortcuts().isEmpty() ? null : snapshot.settings();
            });
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unsupported) {
            ModuleLog.w(FusionModule.TAG, "fingerprint quick open panel unavailable", unsupported);
        }
        return installed;
    }

    private void dispatch(Context context, Shortcut shortcut) {
        long selectedAt = SystemClock.elapsedRealtime();
        boolean queued = actions.execute(Long.toString(SystemClock.elapsedRealtimeNanos()), () -> {
            if (SystemClock.elapsedRealtime() - selectedAt > 2000) {
                report.accept("selection expired in queue");
                return;
            }
            int status = FingerprintQuickOpenExecution.launchSaved(context, shortcut.slot(), shortcut.entry());
            boolean success = status == R.string.fingerprint_quick_open_submitted
                    || status == R.string.fingerprint_shell_success;
            report.accept("selection slot=" + (shortcut.slot() + 1) + " status=" + ModuleStrings.get(context, status));
            if (!success) showFailure(context, status);
        });
        if (!queued) showFailure(context, R.string.fingerprint_quick_open_launch_failed);
    }

    private void showFailure(Context context, int status) {
        String text = ModuleStrings.get(context, status);
        main.post(() -> Toast.makeText(context, text, Toast.LENGTH_SHORT).show());
    }

    private void installAppearance(Class<?> panel, SystemMenuHooks.Registrar registrar) {
        try {
            geometry = new PanelGeometry(panel.getField("mFingerRect"), panel.getField("mCicleRadius"));
            Field title = panel.getField("mTitleContainer");
            registrar.install("fingerprint-quick-open-title-motion",
                    panel.getDeclaredMethod("showTitle", String.class, String.class), chain -> {
                        Object result = chain.proceed();
                        if (chain.getThisObject() instanceof View view
                                && view.getBackground() instanceof FingerprintQuickOpenAppearance
                                && title.get(view) instanceof View label) {
                            Prepared snapshot = prepared;
                            boolean animate = snapshot != null && snapshot.settings().expandDurationMs() > 0
                                    && chain.getArg(0) instanceof String text && !text.isEmpty();
                            label.animate().cancel();
                            label.setAlpha(animate ? 0f : 1f);
                            label.setTranslationY(animate ? 6 * view.getResources().getDisplayMetrics().density : 0f);
                            if (animate) label.animate().alpha(1f).translationY(0f).setDuration(140).start();
                        }
                        return result;
                    });
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            ModuleLog.w(FusionModule.TAG, "fingerprint quick open appearance unavailable", unavailable);
        }
    }

    private void renderPanel(View view, List<?> nativeItems, Field showing, Field items,
            Method currentUser, Method viewOf, Set<Class<?>> supportedItems) {
        FingerprintQuickOpenPanelRender.whenReady(() -> {
            try {
                return showing.getBoolean(view) && nativeItems.equals(items.get(view));
            } catch (IllegalAccessException unavailable) {
                ModuleLog.w(FusionModule.TAG, "fingerprint quick open panel state unavailable", unavailable);
                return false;
            }
        }, () -> {
            Prepared snapshot = prepared;
            if (snapshot == null) return FingerprintQuickOpenPanelRender.Readiness.WAITING;
            if (!snapshot.settings().enabled()) {
                report.accept("panel native=" + nativeItems.size() + " custom=0 feature disabled");
                return FingerprintQuickOpenPanelRender.Readiness.STOP;
            }
            if (snapshot.shortcuts().isEmpty()) {
                report.accept("panel native=" + nativeItems.size() + " custom=0 no available targets");
                return FingerprintQuickOpenPanelRender.Readiness.STOP;
            }
            try {
                return view.isAttachedToWindow() && unlockedPrimaryUser(view.getContext(), currentUser)
                        ? FingerprintQuickOpenPanelRender.Readiness.READY
                        : FingerprintQuickOpenPanelRender.Readiness.WAITING;
            } catch (ReflectiveOperationException | RuntimeException unavailable) {
                ModuleLog.w(FusionModule.TAG, "fingerprint quick open unlock state unavailable", unavailable);
                return FingerprintQuickOpenPanelRender.Readiness.STOP;
            }
        }, () -> {
            Prepared snapshot = prepared;
            if (snapshot == null) return;
            try {
                int applied = 0;
                List<ImageView> icons = new ArrayList<>(nativeItems.size());
                for (int index = 0; index < nativeItems.size(); index++) {
                    Object nativeItem = nativeItems.get(index);
                    if (nativeItem == null || !(viewOf.invoke(nativeItem) instanceof ImageView image)) continue;
                    icons.add(image);
                    int slot = FingerprintQuickOpenConfig.previewSlotForNative(index, nativeItems.size());
                    Shortcut shortcut = snapshot.shortcuts().get(slot);
                    if (shortcut != null && supportedItems.contains(nativeItem.getClass())) {
                        image.setImageBitmap(shortcut.icon());
                        customItems.put(nativeItem, shortcut);
                        applied++;
                    }
                }
                if (applied > 0) applyAppearance(view, nativeItems, icons, snapshot.settings().expandDurationMs());
                report.accept("panel native=" + nativeItems.size() + " custom=" + applied);
            } catch (ReflectiveOperationException | RuntimeException unavailable) {
                ModuleLog.w(FusionModule.TAG, "fingerprint quick open icon update failed", unavailable);
            }
        }, main::postDelayed, () -> report.accept(prepared == null
                ? "panel config unavailable" : "panel unlock wait timed out"));
    }

    private void applyAppearance(View view, List<?> items, List<ImageView> icons, int duration)
            throws IllegalAccessException {
        AccessibilityManager accessibility = view.getContext().getSystemService(AccessibilityManager.class);
        if (geometry == null || accessibility == null || accessibility.isTouchExplorationEnabled()
                || icons.size() != items.size() || !(geometry.finger().get(view) instanceof RectF finger)) return;
        float radius = geometry.radius().getFloat(view);
        if (radius <= 0) return;
        for (int i = 0; i < icons.size(); i++) {
            FingerprintQuickOpenAppearance.styleIcon(icons.get(i), customItems.get(items.get(i)));
        }
        new FingerprintQuickOpenAppearance(finger.centerX(), finger.centerY(), radius,
                view.getResources().getDisplayMetrics().density).show(view, icons, duration);
    }

    private Set<Class<?>> installLabels(ClassLoader loader, SystemMenuHooks.Registrar registrar) {
        Set<Class<?>> supported = new HashSet<>();
        for (String name : ITEM_TYPES) {
            try {
                Class<?> type = Class.forName(ITEM + name, false, loader);
                Method title = type.getDeclaredMethod("getTitle");
                Method subtitle = type.getDeclaredMethod("getSubTitle");
                boolean titleInstalled = registrar.install("fingerprint-quick-open-title-" + name, title, chain -> {
                    Shortcut shortcut = customItems.get(chain.getThisObject());
                    return shortcut == null ? chain.proceed() : shortcut.label();
                });
                if (titleInstalled && registrar.install("fingerprint-quick-open-subtitle-" + name, subtitle, chain ->
                        customItems.containsKey(chain.getThisObject()) ? "" : chain.proceed())) {
                    supported.add(type);
                }
            } catch (ReflectiveOperationException | LinkageError unsupported) {
                ModuleLog.w(FusionModule.TAG, "fingerprint quick open item unavailable: " + name, unsupported);
            }
        }
        return supported;
    }

    synchronized void start(Context context) {
        if (!installed || started && registered) return;
        Context app = context.getApplicationContext();
        if (app == null || !FingerprintQuickOpenRuntime.HOST.equals(app.getPackageName())) return;
        if (!started) {
            HandlerThread thread = new HandlerThread("fusion-fingerprint-quick-open");
            thread.start();
            worker = new Handler(thread.getLooper());
            refresh = () -> RuntimeCleanup.run("fingerprint preparation", () -> preparePanel(app));
        }
        registered = FingerprintQuickOpenRuntime.register(app, worker, this::requestRefresh);
        if (started) return;
        if (!RuntimeConfigCache.settingsPackageDisabled(app)) {
            try {
                app.getContentResolver().registerContentObserver(FingerprintQuickOpenConfig.contentUri(), false,
                        new ContentObserver(main) {
                            @Override public void onChange(boolean selfChange) { requestRefresh(); }
                        });
            } catch (RuntimeException unavailable) {
                ModuleLog.w(FusionModule.TAG, "fingerprint quick open config observer unavailable", unavailable);
            }
        }
        started = true;
        BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context ignored, Intent event) {
                if (event.getData() != null && BuildConfig.APPLICATION_ID.equals(event.getData().getSchemeSpecificPart())
                        && (Intent.ACTION_PACKAGE_DATA_CLEARED.equals(event.getAction())
                        || Intent.ACTION_PACKAGE_REMOVED.equals(event.getAction())
                        && !event.getBooleanExtra(Intent.EXTRA_REPLACING, false))) {
                    prepared = null;
                    worker.post(() -> RuntimeCleanup.run("fingerprint snapshot removal", () -> {
                        FingerprintQuickOpenRuntime.clear(app);
                        prepared = null;
                    }));
                    return;
                }
                requestRefresh();
            }
        };
        IntentFilter packages = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
        packages.addAction(Intent.ACTION_PACKAGE_CHANGED);
        packages.addAction(Intent.ACTION_PACKAGE_REMOVED);
        packages.addAction(Intent.ACTION_PACKAGE_DATA_CLEARED);
        packages.addDataScheme("package");
        try {
            app.registerReceiver(receiver, new IntentFilter(Intent.ACTION_USER_UNLOCKED), Context.RECEIVER_NOT_EXPORTED);
            app.registerReceiver(receiver, packages, Context.RECEIVER_NOT_EXPORTED);
        } catch (RuntimeException unavailable) {
            ModuleLog.w(FusionModule.TAG, "fingerprint quick open refresh receiver unavailable", unavailable);
        }
        requestRefresh();
    }

    private void requestRefresh() {
        worker.removeCallbacks(refresh);
        worker.post(refresh);
    }

    private void preparePanel(Context app) {
        FingerprintQuickOpenConfig settings = FingerprintQuickOpenRuntime.load(app);
        if (settings == null) {
            prepared = null;
            reportPreparation("config unavailable");
            return;
        }
        Map<Integer, Shortcut> shortcuts = new HashMap<>();
        StringJoiner unavailableSlots = new StringJoiner(",");
        int configured = 0;
        if (settings.enabled()) {
            for (int slot = 0; slot < settings.entries().size(); slot++) {
                FingerprintQuickOpenConfig.Entry entry = settings.entries().get(slot);
                if (entry.isEmpty()) continue;
                configured++;
                try {
                    Shortcut shortcut = prepare(app, slot, entry);
                    shortcuts.put(slot, shortcut);
                    if (shortcut.reason() != Reason.READY && shortcut.reason() != Reason.ROOT
                            && shortcut.reason() != Reason.FROZEN)
                        unavailableSlots.add((slot + 1) + ":" + shortcut.reason());
                } catch (RuntimeException unavailable) {
                    unavailableSlots.add((slot + 1) + ":lookup_failed");
                    ModuleLog.w(FusionModule.TAG, "fingerprint quick open target unavailable", unavailable);
                }
            }
        }
        prepared = new Prepared(settings, Map.copyOf(shortcuts));
        reportPreparation("config enabled=" + settings.enabled() + " configured=" + configured
                + " prepared=" + shortcuts.size() + " unavailable=" + unavailableSlots);
    }

    private void reportPreparation(String message) {
        if (!message.equals(lastPreparation)) {
            lastPreparation = message;
            report.accept(message);
        }
    }

    static Shortcut prepare(Context app, int slot, FingerprintQuickOpenConfig.Entry entry) {
        Bitmap icon = FingerprintQuickOpenIcon.decode(entry.icon());
        String label = entry.label();
        FingerprintQuickOpenShell shell = FingerprintQuickOpenShell.parse(entry.uri());
        if (shell != null) {
            if (label.isEmpty()) label = ModuleStrings.get(app, shell.labelRes());
            if (icon == null) icon = FingerprintQuickOpenShell.icon(app);
            return new Shortcut(slot, entry, label, icon, Reason.READY);
        }
        Intent intent = FingerprintQuickOpenIntent.parse(entry.uri());
        var inspection = FingerprintQuickOpenTarget.inspectTarget(app, intent, entry.useRoot());
        PackageManager packages = app.getPackageManager();
        if (label.isEmpty() || icon == null) {
            String packageName = intent.getPackage();
            try {
                ApplicationInfo info = inspection.activity() != null ? inspection.activity().applicationInfo
                        : packages.getApplicationInfo(packageName, PackageManager.MATCH_DISABLED_COMPONENTS);
                if (label.isEmpty()) label = packages.getApplicationLabel(info).toString();
                if (icon == null) {
                    Drawable drawable = packages.getApplicationIcon(info);
                    if (drawable != null) icon = FingerprintQuickOpenIcon.render(drawable);
                }
            } catch (PackageManager.NameNotFoundException removed) {
                if (label.isEmpty()) label = packageName;
            }
            if (icon == null) icon = FingerprintQuickOpenIcon.render(packages.getDefaultActivityIcon());
        }
        if (inspection.activity() == null) icon = FingerprintQuickOpenIcon.unavailable(icon);
        return new Shortcut(slot, entry, label, icon, inspection.reason());
    }

    static boolean unlockedPrimaryUser(Context context, Method currentUser)
            throws ReflectiveOperationException {
        if (!primaryUser(currentUser)) return false;
        KeyguardManager keyguard = context.getSystemService(KeyguardManager.class);
        return keyguard != null && !keyguard.isDeviceLocked();
    }

    private static boolean primaryUser(Method currentUser) throws ReflectiveOperationException {
        return UserHandle.getUserHandleForUid(Process.SYSTEM_UID).equals(Process.myUserHandle())
                && ((int) currentUser.invoke(null)) == 0;
    }
}
