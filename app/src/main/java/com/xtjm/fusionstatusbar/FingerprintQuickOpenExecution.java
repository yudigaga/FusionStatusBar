package com.xtjm.fusionstatusbar;

import android.app.KeyguardManager;
import android.app.PendingIntent;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.os.UserManager;

final class FingerprintQuickOpenExecution {
    private FingerprintQuickOpenExecution() { }

    static boolean unlocked(Context context) {
        UserManager users = context.getSystemService(UserManager.class);
        KeyguardManager keyguard = context.getSystemService(KeyguardManager.class);
        return users != null && users.isUserUnlocked() && users.isSystemUser() && users.isUserForeground()
                && keyguard != null && !keyguard.isDeviceLocked() && !keyguard.isKeyguardLocked();
    }

    static int test(Context context, FingerprintQuickOpenConfig.Entry draft) {
        if (!BuildConfig.APPLICATION_ID.equals(context.getPackageName())) {
            return R.string.fingerprint_quick_open_launch_failed;
        }
        if (!draft.isValid() || draft.isEmpty()) {
            return FingerprintQuickOpenShell.isShell(draft.uri())
                    ? R.string.fingerprint_shell_invalid : R.string.fingerprint_quick_open_invalid_uri;
        }
        return execute(context, draft, null);
    }

    static int launchSaved(Context context, int slot, FingerprintQuickOpenConfig.Entry entry) {
        return execute(context, entry, slot);
    }

    private static int execute(Context context, FingerprintQuickOpenConfig.Entry entry, Integer savedSlot) {
        try {
            if (!unlocked(context)) return R.string.fingerprint_quick_open_unlock_required;
            FingerprintQuickOpenShell action = FingerprintQuickOpenShell.parse(entry.uri());
            if (savedSlot != null && FingerprintQuickOpenRuntime.HOST.equals(context.getPackageName())
                    && RuntimeConfigCache.settingsPackageDisabled(context)) {
                return launchCached(context, savedSlot, entry, action);
            }
            if (action != null) {
                boolean success = savedSlot == null ? action.execute() : action.request(context, savedSlot);
                return success ? R.string.fingerprint_shell_success : R.string.fingerprint_shell_failed;
            }
            Intent intent = FingerprintQuickOpenIntent.parse(entry.uri());
            if (savedSlot != null) {
                return launchSavedIntent(context, savedSlot, entry, intent);
            }
            int status = FingerprintQuickOpenTarget.prepareForLaunch(context, intent, true, entry.useRoot());
            if (status == R.string.fingerprint_quick_open_target_root) {
                return FingerprintQuickOpenRoot.launch(context, entry, null);
            }
            if (status != R.string.fingerprint_quick_open_target_ready) return status;
            if (!unlocked(context)) return R.string.fingerprint_quick_open_unlock_required;
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return R.string.fingerprint_quick_open_submitted;
        } catch (ActivityNotFoundException unavailable) {
            return R.string.fingerprint_quick_open_target_missing;
        } catch (SecurityException denied) {
            return R.string.fingerprint_quick_open_target_permission;
        } catch (PendingIntent.CanceledException | RuntimeException unavailable) {
            ModuleLog.w(FusionModule.TAG, "fingerprint quick open launch failed: "
                    + unavailable.getClass().getSimpleName());
            return R.string.fingerprint_quick_open_launch_failed;
        }
    }

    private static int launchCached(Context host, int slot, FingerprintQuickOpenConfig.Entry entry,
            FingerprintQuickOpenShell action) {
        if (!FingerprintQuickOpenRuntime.matches(host, slot, entry)) return R.string.fingerprint_quick_open_launch_failed;
        if (action != null) {
            return action.executeInHost(host) ? R.string.fingerprint_shell_success
                    : R.string.fingerprint_quick_open_host_action_failed;
        }
        Intent intent = FingerprintQuickOpenIntent.parse(entry.uri());
        if (intent == null || BuildConfig.APPLICATION_ID.equals(intent.getPackage())) {
            return R.string.fingerprint_quick_open_target_app_disabled;
        }
        int status = FingerprintQuickOpenTarget.prepareForLaunch(host, intent, false, entry.useRoot());
        if (status == R.string.fingerprint_quick_open_target_root) {
            int result = FingerprintQuickOpenRoot.launch(host, entry, slot);
            return result == R.string.fingerprint_quick_open_root_failed
                    ? R.string.fingerprint_quick_open_host_root_failed : result;
        }
        if (status != R.string.fingerprint_quick_open_target_ready) return status;
        if (!FingerprintQuickOpenRuntime.matches(host, slot, entry)) return R.string.fingerprint_quick_open_launch_failed;
        host.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        return R.string.fingerprint_quick_open_submitted;
    }

    private static int launchSavedIntent(Context context, int slot, FingerprintQuickOpenConfig.Entry entry,
            Intent intent) throws PendingIntent.CanceledException {
        var request = FingerprintQuickOpenTarget.requestImportedLaunch(context, slot, entry);
        if (request != null && request.frozen()) {
            if (!unlocked(context)) return R.string.fingerprint_quick_open_unlock_required;
            int status = FingerprintQuickOpenTarget.prepareForLaunch(context, intent, false, entry.useRoot());
            if (status != R.string.fingerprint_quick_open_target_ready
                    && status != R.string.fingerprint_quick_open_target_root) return status;
            // Thawing takes time. A slot may have been disabled or edited in the meantime.
            request = FingerprintQuickOpenTarget.requestImportedLaunch(context, slot, entry);
        }
        if (request != null && request.rootResult() != 0) return request.rootResult();
        if (!unlocked(context)) return R.string.fingerprint_quick_open_unlock_required;
        if (request == null || request.launch() == null) {
            if (request != null && request.frozen()) return R.string.fingerprint_quick_open_thaw_failed;
            var target = FingerprintQuickOpenTarget.inspectTarget(context, intent, entry.useRoot());
            return target.activity() == null ? FingerprintQuickOpenTarget.statusRes(target.reason())
                    : R.string.fingerprint_quick_open_launch_failed;
        }
        FingerprintQuickOpenTarget.sendImportedLaunch(context, request.launch());
        return R.string.fingerprint_quick_open_submitted;
    }
}
