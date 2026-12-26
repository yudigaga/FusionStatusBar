package com.xtjm.fusionstatusbar;

import android.app.ActivityOptions;
import android.app.KeyguardManager;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.UserManager;

import java.util.LinkedHashSet;
import java.util.List;

final class FingerprintQuickOpenTarget {
    enum Reason {
        READY, ROOT, FROZEN, INVALID_TARGET, MISSING, PRIVATE, PERMISSION,
        COMPONENT_DISABLED, PACKAGE_DISABLED, SUSPENDED
    }

    record Inspection(ActivityInfo activity, Reason reason) { }
    record LaunchRequest(PendingIntent launch, boolean frozen, int rootResult) { }

    static final String METHOD_IMPORTED_LAUNCH = "fingerprint_quick_open_imported_launch";
    private static final String KEY_SLOT = "slot";
    private static final String KEY_URI = "uri";
    private static final String KEY_USE_ROOT = "useRoot";
    private static final String KEY_ROOT_RESULT = "rootResult";
    private static final String KEY_LAUNCH = "launch";
    private static final String KEY_FROZEN = "frozen";
    private static final String CHANGE_ENABLED_STATE = "android.permission.CHANGE_COMPONENT_ENABLED_STATE";
    private static final int PREVIEW_FLAGS = PackageManager.MATCH_DISABLED_COMPONENTS
            | PackageManager.MATCH_DISABLED_UNTIL_USED_COMPONENTS;

    private FingerprintQuickOpenTarget() { }

    static int statusRes(Reason reason) {
        return switch (reason) {
            case READY -> R.string.fingerprint_quick_open_target_ready;
            case ROOT -> R.string.fingerprint_quick_open_target_root;
            case FROZEN -> R.string.fingerprint_quick_open_target_frozen;
            case INVALID_TARGET -> R.string.fingerprint_quick_open_invalid_uri;
            case MISSING -> R.string.fingerprint_quick_open_target_missing;
            case PRIVATE -> R.string.fingerprint_quick_open_target_private;
            case PERMISSION -> R.string.fingerprint_quick_open_target_permission;
            case COMPONENT_DISABLED -> R.string.fingerprint_quick_open_target_activity_disabled;
            case PACKAGE_DISABLED -> R.string.fingerprint_quick_open_target_app_disabled;
            case SUSPENDED -> R.string.fingerprint_quick_open_target_suspended;
        };
    }

    static ActivityInfo inspect(Context context, Intent intent) {
        return inspectTarget(context, intent).activity();
    }

    static List<String> matchingPackages(Context context, Intent intent) {
        PackageManager packages = context.getPackageManager();
        var matches = new LinkedHashSet<String>();
        for (ResolveInfo match : packages.queryIntentActivities(intent, PREVIEW_FLAGS | resolutionFlags(intent))) {
            ActivityInfo activity = match.activityInfo;
            if (activity == null || !activity.exported || !DesktopConfig.isValidPackageName(activity.packageName)
                    || matches.contains(activity.packageName)) continue;
            Intent bound = new Intent(intent).setPackage(activity.packageName);
            if (inspectTarget(context, bound).activity() != null) matches.add(activity.packageName);
        }
        return List.copyOf(matches);
    }

    private static int resolutionFlags(Intent intent) {
        // Launcher activities commonly omit CATEGORY_DEFAULT.
        return Intent.ACTION_MAIN.equals(intent.getAction()) && intent.hasCategory(Intent.CATEGORY_LAUNCHER)
                ? 0 : PackageManager.MATCH_DEFAULT_ONLY;
    }

    static Inspection inspectTarget(Context context, Intent intent) {
        return inspectTarget(context, intent, false);
    }

    static Inspection inspectTarget(Context context, Intent intent, boolean useRoot) {
        PackageManager packages = context.getPackageManager();
        Inspection metadata = inspectActivity(packages, intent, PREVIEW_FLAGS, useRoot);
        ActivityInfo target = metadata.activity();
        if (target == null) return metadata;
        try {
            int state = packages.getApplicationEnabledSetting(target.packageName);
            if (isFrozen(state)) return new Inspection(target, Reason.FROZEN);
            if (isEnabled(target.applicationInfo, state)) return metadata;
            return new Inspection(null, Reason.PACKAGE_DISABLED);
        } catch (IllegalArgumentException removed) {
            return new Inspection(null, Reason.MISSING);
        }
    }

    static int prepareForLaunch(Context context, Intent intent, boolean testingDraft) {
        return prepareForLaunch(context, intent, testingDraft, false);
    }

    static int prepareForLaunch(Context context, Intent intent, boolean testingDraft, boolean useRoot) {
        Inspection target = inspectTarget(context, intent, useRoot);
        if (target.activity() == null) return statusRes(target.reason());
        String packageName = target.activity().packageName;
        PackageManager packages = context.getPackageManager();
        boolean frozen = target.reason() == Reason.FROZEN;
        if (frozen) {
            UserManager users = context.getSystemService(UserManager.class);
            if (users == null || users.hasUserRestriction(UserManager.DISALLOW_APPS_CONTROL)) {
                return R.string.fingerprint_quick_open_thaw_restricted;
            }
            try {
                if (context.checkSelfPermission(CHANGE_ENABLED_STATE) == PackageManager.PERMISSION_GRANTED) {
                    packages.setApplicationEnabledSetting(packageName, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
                            PackageManager.DONT_KILL_APP);
                } else if (!testingDraft || !restoreFromSettings(context, packageName)) {
                    return R.string.fingerprint_quick_open_thaw_failed;
                }
            } catch (SecurityException | IllegalArgumentException unavailable) {
                return R.string.fingerprint_quick_open_thaw_failed;
            }
        }
        return verifyEnabled(context, intent, frozen, useRoot);
    }

    private static int verifyEnabled(Context context, Intent intent, boolean justThawed, boolean useRoot) {
        PackageManager packages = context.getPackageManager();
        Inspection enabled = inspectActivity(packages, intent, 0, useRoot);
        if (enabled.activity() == null) {
            if (justThawed && enabled.reason() == Reason.MISSING) return R.string.fingerprint_quick_open_thaw_failed;
            return statusRes(enabled.reason());
        }
        int state = packages.getApplicationEnabledSetting(enabled.activity().packageName);
        if (!isEnabled(enabled.activity().applicationInfo, state)) {
            return justThawed ? R.string.fingerprint_quick_open_thaw_failed
                    : R.string.fingerprint_quick_open_target_app_disabled;
        }
        // Pin the final checked activity when the host itself will dispatch the shortcut.
        if (intent.getComponent() == null && (resolutionFlags(intent) == 0
                || FingerprintQuickOpenRuntime.HOST.equals(context.getPackageName()))) {
            intent.setClassName(enabled.activity().packageName, enabled.activity().name);
        }
        return statusRes(enabled.reason());
    }

    private static boolean restoreFromSettings(Context context, String packageName) {
        if (!BuildConfig.APPLICATION_ID.equals(context.getPackageName())
                || !FingerprintQuickOpenExecution.unlocked(context)
                || !DesktopConfig.isValidPackageName(packageName)) return false;
        // Only a package name returned by PackageManager reaches this fixed operation.
        return MainActivity.runRootCommand("/system/bin/pm default-state --user 0 " + packageName);
    }

    static LaunchRequest requestImportedLaunch(Context context, int slot, FingerprintQuickOpenConfig.Entry entry) {
        Bundle args = new Bundle();
        args.putInt(KEY_SLOT, slot);
        args.putString(KEY_URI, entry.uri());
        args.putBoolean(KEY_USE_ROOT, entry.useRoot());
        Bundle response = context.getContentResolver().call(FingerprintQuickOpenConfig.contentUri(),
                METHOD_IMPORTED_LAUNCH, null, args);
        if (response == null) return null;
        return new LaunchRequest(response.getParcelable(KEY_LAUNCH, PendingIntent.class),
                response.getBoolean(KEY_FROZEN), response.getInt(KEY_ROOT_RESULT));
    }

    static FingerprintQuickOpenConfig.Entry savedEntry(Context context, int slot, String uri, boolean useRoot) {
        FingerprintQuickOpenConfig config = FingerprintQuickOpenConfig.read(context);
        if (!config.enabled() || slot < 0 || slot >= config.entries().size()) return null;
        var entry = config.entries().get(slot);
        return entry.uri().equals(uri) && entry.useRoot() == useRoot ? entry : null;
    }

    static Bundle createImportedLaunch(Context context, Bundle args) {
        if (args == null) return null;
        int slot = args.getInt(KEY_SLOT, -1);
        String uri = args.getString(KEY_URI);
        if (slot < 0 || slot >= FingerprintQuickOpenConfig.MAX_ENTRIES || uri == null) return null;
        long callingIdentity = Binder.clearCallingIdentity();
        try {
            KeyguardManager keyguard = context.getSystemService(KeyguardManager.class);
            if (keyguard == null || keyguard.isDeviceLocked()) return null;
            var entry = savedEntry(context, slot, uri, args.getBoolean(KEY_USE_ROOT));
            if (entry == null) return null;
            Intent intent = FingerprintQuickOpenIntent.parse(entry.uri());
            Inspection target = inspectTarget(context, intent, entry.useRoot());
            if (target.activity() == null) return null;
            Bundle result = new Bundle();
            if (target.reason() == Reason.FROZEN) {
                result.putBoolean(KEY_FROZEN, true);
                return result;
            }
            int status = verifyEnabled(context, intent, false, entry.useRoot());
            if (status == R.string.fingerprint_quick_open_target_root) {
                result.putInt(KEY_ROOT_RESULT, FingerprintQuickOpenRoot.launch(context, entry, slot));
                return result;
            }
            if (status != R.string.fingerprint_quick_open_target_ready) return null;
            // Use the settings app's identity for target Activity permission checks.
            PendingIntent launch = PendingIntent.getActivity(context, slot,
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_CANCEL_CURRENT);
            result.putParcelable(KEY_LAUNCH, launch);
            return result;
        } finally {
            Binder.restoreCallingIdentity(callingIdentity);
        }
    }

    static void sendImportedLaunch(Context context, PendingIntent launch) throws PendingIntent.CanceledException {
        ActivityOptions options = ActivityOptions.makeBasic();
        if (Build.VERSION.SDK_INT >= 34) {
            options.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
        } else {
            options.setPendingIntentBackgroundActivityLaunchAllowed(true);
        }
        launch.send(context, 0, null, null, null, null, options.toBundle());
    }

    private static boolean isFrozen(int state) {
        return state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                || state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER;
    }

    private static boolean isEnabled(ApplicationInfo app, int state) {
        return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                || (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && app.enabled);
    }

    private static Inspection inspectActivity(PackageManager packages, Intent intent, int flags, boolean useRoot) {
        if (intent == null || intent.getPackage() == null && intent.getComponent() == null) {
            return new Inspection(null, Reason.INVALID_TARGET);
        }
        try {
            ComponentName component = intent.getComponent();
            if (component == null) {
                ResolveInfo resolved = packages.resolveActivity(intent, flags | resolutionFlags(intent));
                if (resolved == null || resolved.activityInfo == null
                        || !intent.getPackage().equals(resolved.activityInfo.packageName)) {
                    return new Inspection(null, Reason.MISSING);
                }
                component = new ComponentName(resolved.activityInfo.packageName, resolved.activityInfo.name);
            }
            if (!FingerprintQuickOpenIntent.allowsTarget(intent, component)) {
                return new Inspection(null, Reason.INVALID_TARGET);
            }
            ActivityInfo target = packages.getActivityInfo(component, flags);
            ApplicationInfo app = target.applicationInfo;
            if (app == null || (app.flags & ApplicationInfo.FLAG_INSTALLED) == 0) {
                return new Inspection(null, Reason.MISSING);
            }
            // The module creates the PendingIntent even when SystemUI performs the inspection.
            if (target.permission != null && packages.checkPermission(target.permission,
                    BuildConfig.APPLICATION_ID) != PackageManager.PERMISSION_GRANTED) {
                return new Inspection(null, Reason.PERMISSION);
            }
            if ((app.flags & ApplicationInfo.FLAG_SUSPENDED) != 0) {
                return new Inspection(null, Reason.SUSPENDED);
            }
            int state = packages.getComponentEnabledSetting(component);
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    || (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && target.enabled)) {
                if (!target.exported && (!useRoot || intent.getComponent() == null)) {
                    return new Inspection(null, Reason.PRIVATE);
                }
                return new Inspection(target, useRoot ? Reason.ROOT : Reason.READY);
            }
            return new Inspection(null, Reason.COMPONENT_DISABLED);
        } catch (PackageManager.NameNotFoundException | IllegalArgumentException removed) {
            return new Inspection(null, Reason.MISSING);
        }
    }
}
