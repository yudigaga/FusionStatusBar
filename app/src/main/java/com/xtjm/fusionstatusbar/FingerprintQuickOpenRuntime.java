package com.xtjm.fusionstatusbar;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.UserManager;

import java.util.function.Consumer;

final class FingerprintQuickOpenRuntime {
    static final String HOST = "com.android.systemui";
    private static final String PUBLISH = BuildConfig.APPLICATION_ID + ".action.PUBLISH_FINGERPRINT";
    private static final String PREFS = "fusion_fingerprint_runtime";
    private static final String CONFIG = "snapshot";
    private static final String INSTALL = "installed";

    private FingerprintQuickOpenRuntime() { }

    static void publish(Context module, FingerprintQuickOpenConfig config, Consumer<Boolean> onStored) {
        if (!BuildConfig.APPLICATION_ID.equals(module.getPackageName())) return;
        try {
            Intent intent = new Intent(PUBLISH).setPackage(HOST)
                    .addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY)
                    .putExtra(CONFIG, config.encode());
            module.sendOrderedBroadcast(intent, null, new BroadcastReceiver() {
                @Override public void onReceive(Context ignored, Intent completed) {
                    if (onStored != null) onStored.accept(getResultCode() == Activity.RESULT_OK);
                }
            }, null, Activity.RESULT_CANCELED, null, null);
        } catch (RuntimeException unavailable) {
            ModuleLog.w(FusionModule.TAG, "fingerprint publication failed: " + unavailable.getClass().getSimpleName());
            if (onStored != null) onStored.accept(false);
        }
    }

    static boolean register(Context host, Handler worker, Runnable onStored) {
        if (!HOST.equals(host.getPackageName())) return false;
        try {
            host.registerReceiver(new BroadcastReceiver() {
                @Override public void onReceive(Context context, Intent intent) {
                    if (!PUBLISH.equals(intent.getAction()) || !HOST.equals(intent.getPackage())) return;
                    if (store(host, intent.getStringExtra(CONFIG))) {
                        if (isOrderedBroadcast()) setResultCode(Activity.RESULT_OK);
                        onStored.run();
                    }
                }
            }, new IntentFilter(PUBLISH), RuntimeConfigExchange.PUBLISH_PERMISSION, worker, Context.RECEIVER_EXPORTED);
            return true;
        } catch (RuntimeException unavailable) {
            ModuleLog.w(FusionModule.TAG, "fingerprint receiver registration failed", unavailable);
            return false;
        }
    }

    static FingerprintQuickOpenConfig load(Context host) {
        if (!canRead(host)) return null;
        if (!RuntimeConfigCache.settingsPackageDisabled(host)) {
            var current = FingerprintQuickOpenConfig.readFromProvider(host);
            if (current != null) {
                write(host, current);
                return current;
            }
        }
        return cached(host);
    }

    static boolean store(Context host, String encoded) {
        if (!canRead(host)) return false;
        var config = FingerprintQuickOpenConfig.decode(encoded);
        return config != null && write(host, config);
    }

    static boolean matches(Context host, int slot, FingerprintQuickOpenConfig.Entry expected) {
        if (slot < 0 || !canRead(host) || !RuntimeConfigCache.settingsPackageDisabled(host)
                || !FingerprintQuickOpenExecution.unlocked(host)) return false;
        var snapshot = cached(host);
        return snapshot != null && snapshot.enabled() && slot < snapshot.entries().size()
                && snapshot.entries().get(slot).equals(expected) && !expected.isEmpty();
    }

    private static boolean canRead(Context host) {
        if (!HOST.equals(host.getPackageName())) return false;
        UserManager users = host.getSystemService(UserManager.class);
        return users != null && users.isSystemUser() && users.isUserUnlocked();
    }

    private static SharedPreferences preferences(Context host) {
        return host.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // A new install with the same package name must not inherit an earlier install's actions.
    private static long installation(Context host) throws PackageManager.NameNotFoundException {
        return host.getPackageManager().getPackageInfo(BuildConfig.APPLICATION_ID,
                PackageManager.MATCH_DISABLED_COMPONENTS).firstInstallTime;
    }

    private static boolean write(Context host, FingerprintQuickOpenConfig config) {
        try {
            if (!config.enabled()) return clear(host);
            long installed = installation(host);
            var prefs = preferences(host);
            String raw = config.encode();
            if (prefs.getLong(INSTALL, -1L) == installed && raw.equals(prefs.getString(CONFIG, null))) return true;
            return prefs.edit().putLong(INSTALL, installed).putString(CONFIG, raw).commit();
        } catch (PackageManager.NameNotFoundException | RuntimeException unavailable) {
            ModuleLog.w(FusionModule.TAG, "fingerprint snapshot write failed: " + unavailable.getClass().getSimpleName());
            return false;
        }
    }

    private static FingerprintQuickOpenConfig cached(Context host) {
        try {
            var prefs = preferences(host);
            if (prefs.getLong(INSTALL, -1L) != installation(host)) return null;
            return FingerprintQuickOpenConfig.decode(prefs.getString(CONFIG, null));
        } catch (PackageManager.NameNotFoundException | RuntimeException unavailable) {
            ModuleLog.w(FusionModule.TAG, "fingerprint snapshot unavailable: " + unavailable.getClass().getSimpleName());
            return null;
        }
    }

    static boolean clear(Context host) {
        if (!HOST.equals(host.getPackageName())) return false;
        return preferences(host).edit().clear().commit();
    }
}
