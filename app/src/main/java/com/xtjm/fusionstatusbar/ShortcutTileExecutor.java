package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import java.util.function.BooleanSupplier;

final class ShortcutTileExecutor {
    private ShortcutTileExecutor() { }

    static int execute(Context context, ShortcutTileAction action, BooleanSupplier stillCurrent) {
        if (action == null || action.isEmpty() || !action.valid()) return R.string.shortcut_tile_failed;
        boolean testing = BuildConfig.APPLICATION_ID.equals(context.getPackageName());
        if (!testing && !FingerprintQuickOpenRuntime.HOST.equals(context.getPackageName())) {
            return R.string.shortcut_tile_failed;
        }
        try {
            if (!ready(context, stillCurrent)) return R.string.shortcut_tile_unavailable;
            if (action.type() == DesktopConfig.ACTION_LAUNCH_SHORTCUT) {
                int response = ShortcutTileBridge.request(context, action, stillCurrent);
                if (!testing && response == R.string.shortcut_tile_submitted) collapse(context);
                return response;
            }
            if (action.type() != DesktopConfig.ACTION_LAUNCH_APP
                    && action.type() != DesktopConfig.ACTION_LAUNCH_ACTIVITY) {
                return testing ? ShortcutTileBridge.request(context, action, stillCurrent)
                        : runPreset(context, action);
            }
            Intent intent = action.type() == DesktopConfig.ACTION_LAUNCH_APP
                    ? new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(action.value())
                    : FingerprintQuickOpenIntent.parse(action.value());
            if (intent == null || BuildConfig.APPLICATION_ID.equals(intent.getPackage()) && !testing
                    && RuntimeConfigCache.settingsPackageDisabled(context)) return R.string.shortcut_tile_unavailable;
            int status = FingerprintQuickOpenTarget.prepareForLaunch(context, intent, testing, action.useRoot());
            if (status != R.string.fingerprint_quick_open_target_ready
                    && status != R.string.fingerprint_quick_open_target_root) return status;
            if (!ready(context, stillCurrent)) return R.string.shortcut_tile_unavailable;
            if (status == R.string.fingerprint_quick_open_target_root) {
                var entry = new FingerprintQuickOpenConfig.Entry(action.value(), "", "", true);
                int result = FingerprintQuickOpenRoot.launchBound(context, entry, stillCurrent);
                if (result == R.string.fingerprint_quick_open_submitted) {
                    if (!testing) collapse(context);
                    return R.string.shortcut_tile_submitted;
                }
                if (!testing && result == R.string.fingerprint_quick_open_root_failed)
                    return R.string.fingerprint_quick_open_host_root_failed;
                return result;
            }
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            if (!testing) collapse(context);
            return R.string.shortcut_tile_submitted;
        } catch (SecurityException denied) {
            return R.string.fingerprint_quick_open_target_permission;
        } catch (RuntimeException | LinkageError failure) {
            ModuleLog.w(FusionModule.TAG, "shortcut dispatch failed: " + failure.getClass().getSimpleName());
            return R.string.shortcut_tile_failed;
        }
    }

    static boolean ready(Context context, BooleanSupplier current) {
        return current.getAsBoolean() && !Thread.currentThread().isInterrupted()
                && FingerprintQuickOpenExecution.unlocked(context);
    }

    private static void collapse(Context context) {
        try {
            DesktopSystemActionReceiver.callStatusBar(context, "collapsePanels");
        } catch (Exception failure) {
            ModuleLog.w(FusionModule.TAG, "shortcut panel collapse unavailable: " + failure.getClass().getSimpleName());
        }
    }

    static int runPreset(Context context, ShortcutTileAction action) {
        if (!FingerprintQuickOpenRuntime.HOST.equals(context.getPackageName())
                || !FingerprintQuickOpenExecution.unlocked(context) || !action.valid()) return R.string.shortcut_tile_unavailable;
        try {
            if (action.type() == DesktopConfig.ACTION_TOGGLE) {
                String key = action.value().equals("6") ? Settings.System.SCREEN_BRIGHTNESS_MODE
                        : Settings.System.ACCELEROMETER_ROTATION;
                var resolver = context.getContentResolver();
                int before = Settings.System.getInt(resolver, key);
                int requested = before == 0 ? 1 : 0;
                if (!Settings.System.putInt(resolver, key, requested)) return R.string.shortcut_tile_failed;
                return Settings.System.getInt(resolver, key) == requested
                        ? R.string.shortcut_tile_completed : R.string.shortcut_tile_failed;
            }
            if (ShortcutTileAction.systemLabel(action.type()) == 0) return R.string.shortcut_tile_failed;
            DesktopSystemActionReceiver.executeChecked(context, action.type(), null, 0);
            return R.string.shortcut_tile_submitted;
        } catch (Exception failure) {
            ModuleLog.w(FusionModule.TAG, "shortcut preset unavailable: " + failure.getClass().getSimpleName());
            return R.string.shortcut_tile_failed;
        }
    }
}
