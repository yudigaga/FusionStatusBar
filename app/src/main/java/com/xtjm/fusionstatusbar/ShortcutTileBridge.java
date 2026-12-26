package com.xtjm.fusionstatusbar;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Looper;
import android.os.SystemClock;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

/** The launcher owns dynamic shortcut access; SystemUI handles only the fixed preset list. */
final class ShortcutTileBridge {
    private static final String LAUNCHER = "com.miui.home";
    private static final String LAUNCH = BuildConfig.APPLICATION_ID + ".action.TILE_SHORTCUT";
    private static final String TEST = BuildConfig.APPLICATION_ID + ".action.TEST_TILE_PRESET";
    private static final int SIGNED_SHORTCUT = -27;
    private static final AtomicBoolean launcherRegistered = new AtomicBoolean();
    private static final AtomicBoolean systemRegistered = new AtomicBoolean();

    private ShortcutTileBridge() { }

    static void registerLauncher(Context host) {
        register(host, LAUNCHER, LAUNCH, null, launcherRegistered);
    }

    static void registerSystemUi(Context host) {
        register(host, FingerprintQuickOpenRuntime.HOST, TEST, RuntimeConfigExchange.PUBLISH_PERMISSION, systemRegistered);
    }

    private static void register(Context context, String host, String action, String permission, AtomicBoolean registered) {
        if (!host.equals(context.getPackageName()) || !registered.compareAndSet(false, true)) return;
        try {
            context.registerReceiver(new BroadcastReceiver() {
                @Override public void onReceive(Context ignored, Intent request) {
                    if (!isOrderedBroadcast() || !host.equals(request.getPackage()) || !action.equals(request.getAction())) return;
                    setResultCode(receive(context, request));
                }
            }, new IntentFilter(action), permission, null, Context.RECEIVER_EXPORTED);
        } catch (RuntimeException failure) {
            registered.set(false);
            ModuleLog.w(FusionModule.TAG, "shortcut bridge unavailable: " + failure.getClass().getSimpleName());
        }
    }

    static int receive(Context host, Intent request) {
        if (!host.getPackageName().equals(request.getPackage()) || !FingerprintQuickOpenExecution.unlocked(host)) {
            return R.string.shortcut_tile_unavailable;
        }
        String encoded = request.getStringExtra("item");
        long time = request.getLongExtra("time", 0);
        if (encoded == null || encoded.length() > 8192 || time <= 0 || SystemClock.elapsedRealtime() < time
                || SystemClock.elapsedRealtime() - time > 3000) return R.string.shortcut_tile_failed;
        if (LAUNCHER.equals(host.getPackageName()) && LAUNCH.equals(request.getAction())) {
            if (!DesktopActionBridgeToken.verify(host, SIGNED_SHORTCUT, encoded, 0, time,
                    request.getStringExtra("nonce"), request.getStringExtra("signature"))) {
                return R.string.shortcut_tile_failed;
            }
            var target = ShortcutTileAction.decode(encoded);
            if (target.type() != DesktopConfig.ACTION_LAUNCH_SHORTCUT) return R.string.shortcut_tile_failed;
            return DesktopShortcutCatalog.launchFromLauncher(host, target.value())
                    ? R.string.shortcut_tile_submitted : R.string.shortcut_tile_failed;
        }
        if (FingerprintQuickOpenRuntime.HOST.equals(host.getPackageName()) && TEST.equals(request.getAction())) {
            return ShortcutTileExecutor.runPreset(host, ShortcutTileAction.decode(encoded));
        }
        return R.string.shortcut_tile_failed;
    }

    static int request(Context sender, ShortcutTileAction target, BooleanSupplier current) {
        if (Looper.myLooper() == Looper.getMainLooper()) return R.string.shortcut_tile_failed;
        String encoded = target.encode();
        boolean shortcut = target.type() == DesktopConfig.ACTION_LAUNCH_SHORTCUT;
        long timestamp = SystemClock.elapsedRealtime();
        Intent request = new Intent(shortcut ? LAUNCH : TEST)
                .setPackage(shortcut ? LAUNCHER : FingerprintQuickOpenRuntime.HOST)
                .putExtra("item", encoded).putExtra("time", timestamp);
        if (shortcut) {
            String nonce = UUID.randomUUID().toString();
            String signature = DesktopActionBridgeToken.sign(sender, SIGNED_SHORTCUT, encoded, 0, timestamp, nonce);
            if (signature == null) return R.string.shortcut_tile_unavailable;
            request.putExtra("nonce", nonce).putExtra("signature", signature);
        }
        if (!ShortcutTileExecutor.ready(sender, current)) return R.string.shortcut_tile_unavailable;
        AtomicInteger status = new AtomicInteger(R.string.shortcut_tile_failed);
        CountDownLatch sent = new CountDownLatch(1);
        sender.sendOrderedBroadcast(request, null, new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                status.set(getResultCode());
                sent.countDown();
            }
        }, null, R.string.shortcut_tile_unavailable, null, null);
        try {
            if (!sent.await(3500, TimeUnit.MILLISECONDS)) return R.string.shortcut_tile_timeout;
            int result = status.get();
            if (result == R.string.shortcut_tile_submitted || result == R.string.shortcut_tile_completed
                    || result == R.string.shortcut_tile_unavailable) return result;
            return R.string.shortcut_tile_failed;
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
            return R.string.shortcut_tile_timeout;
        }
    }
}
