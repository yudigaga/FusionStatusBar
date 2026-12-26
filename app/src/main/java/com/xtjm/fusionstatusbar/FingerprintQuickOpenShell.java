package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.media.AudioManager;
import android.os.Binder;
import android.os.Bundle;
import android.view.KeyEvent;

enum FingerprintQuickOpenShell {
    NOTIFICATIONS("cmd statusbar expand-notifications", R.string.fingerprint_shell_notifications),
    SETTINGS("cmd statusbar expand-settings", R.string.fingerprint_shell_settings),
    MEDIA_TOGGLE("cmd media_session dispatch play-pause", R.string.fingerprint_shell_media_toggle),
    MEDIA_NEXT("cmd media_session dispatch next", R.string.fingerprint_shell_media_next),
    MEDIA_PREVIOUS("cmd media_session dispatch previous", R.string.fingerprint_shell_media_previous);

    static final String METHOD = "fingerprint_quick_open_shell";
    private static final String KEY_SLOT = "slot";
    private static final String KEY_SUCCESS = "success";
    private static final String PREFIX = "shell ";
    private final String command;
    private final int label;

    FingerprintQuickOpenShell(String command, int label) {
        this.command = command;
        this.label = label;
    }

    String input() { return PREFIX + command; }

    int labelRes() { return label; }

    static boolean isShell(String value) {
        return value != null && (value.equals("shell") || value.startsWith(PREFIX));
    }

    static FingerprintQuickOpenShell parse(String value) {
        if (!isShell(value)) return null;
        for (FingerprintQuickOpenShell action : values()) {
            if (action.input().equals(value)) return action;
        }
        return null;
    }

    boolean request(Context context, int slot) {
        Bundle args = new Bundle();
        args.putInt(KEY_SLOT, slot);
        Bundle result = context.getContentResolver().call(FingerprintQuickOpenConfig.contentUri(),
                METHOD, name(), args);
        return result != null && result.getBoolean(KEY_SUCCESS);
    }

    static Bundle executeSaved(Context context, String expected, Bundle args) {
        int slot = args == null ? -1 : args.getInt(KEY_SLOT, -1);
        long identity = Binder.clearCallingIdentity();
        try {
            FingerprintQuickOpenShell action = resolveSaved(context, slot, expected);
            if (action == null) return null;
            // Only enum constants define executable text. The caller supplies a slot and an action ID.
            boolean success = action.execute();
            Bundle result = new Bundle();
            result.putBoolean(KEY_SUCCESS, success);
            return result;
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    static FingerprintQuickOpenShell resolveSaved(Context context, int slot, String expected) {
        if (!BuildConfig.APPLICATION_ID.equals(context.getPackageName())
                || slot < 0 || slot >= FingerprintQuickOpenConfig.MAX_ENTRIES) return null;
        if (!FingerprintQuickOpenExecution.unlocked(context)) return null;
        FingerprintQuickOpenConfig saved = FingerprintQuickOpenConfig.read(context);
        if (!saved.enabled() || slot >= saved.entries().size()) return null;
        FingerprintQuickOpenShell action = parse(saved.entries().get(slot).uri());
        if (action == null || !action.name().equals(expected)) return null;
        return FingerprintQuickOpenExecution.unlocked(context) ? action : null;
    }

    boolean execute() {
        return MainActivity.runRootCommand("/system/bin/" + command);
    }

    boolean executeInHost(Context host) {
        try {
            switch (this) {
                case NOTIFICATIONS -> DesktopSystemActionReceiver.callStatusBar(host, "expandNotificationsPanel");
                case SETTINGS -> DesktopSystemActionReceiver.callStatusBar(host, "expandSettingsPanel", new Object[]{null});
                case MEDIA_TOGGLE -> mediaKey(host, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
                case MEDIA_NEXT -> mediaKey(host, KeyEvent.KEYCODE_MEDIA_NEXT);
                case MEDIA_PREVIOUS -> mediaKey(host, KeyEvent.KEYCODE_MEDIA_PREVIOUS);
            }
            return true;
        } catch (Exception unavailable) {
            ModuleLog.w(FusionModule.TAG, "fingerprint system action failed: " + unavailable.getClass().getSimpleName());
            return false;
        }
    }

    private static void mediaKey(Context host, int key) {
        AudioManager audio = host.getSystemService(AudioManager.class);
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
    }

    static Bitmap icon(Context context) {
        Bitmap image = Bitmap.createBitmap(context.getResources().getDisplayMetrics(), 96, 96, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(0xFF29445C);
        canvas.drawRoundRect(0, 0, 96, 96, 23, 23, paint);
        paint.setColor(Color.WHITE);
        paint.setStrokeWidth(7);
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(23, 31, 40, 48, paint);
        canvas.drawLine(40, 48, 23, 65, paint);
        canvas.drawLine(48, 65, 73, 65, paint);
        return image;
    }
}
