package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.content.Intent;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

final class FingerprintQuickOpenRoot {
    // Wait for authorization before sending the Intent. The shell reads it as one argument, never as code.
    private static final String START_ACTIVITY =
            "[ \"$(/system/bin/id -u)\" = 0 ] || exit 1\n"
            + "printf R\n"
            + "IFS= read -r uri || exit 1\n"
            + "exec /system/bin/cmd activity start-activity --user 0 \"$uri\" >/dev/null 2>&1";

    private FingerprintQuickOpenRoot() { }

    private static boolean selected(Context context, FingerprintQuickOpenConfig.Entry entry, Integer slot) {
        if (!entry.useRoot()) return false;
        if (BuildConfig.APPLICATION_ID.equals(context.getPackageName())) {
            return slot == null || FingerprintQuickOpenTarget.savedEntry(context, slot, entry.uri(), true) != null;
        }
        return slot != null && FingerprintQuickOpenRuntime.matches(context, slot, entry);
    }

    static int launch(Context context, FingerprintQuickOpenConfig.Entry entry, Integer slot) {
        return launchBound(context, entry, () -> selected(context, entry, slot));
    }

    static int launchBound(Context context, FingerprintQuickOpenConfig.Entry entry, BooleanSupplier current) {
        if (!entry.useRoot() || !entry.isValid() || !current.getAsBoolean()
                || (!BuildConfig.APPLICATION_ID.equals(context.getPackageName())
                && !FingerprintQuickOpenRuntime.HOST.equals(context.getPackageName()))) {
            return R.string.fingerprint_quick_open_launch_failed;
        }
        if (!FingerprintQuickOpenExecution.unlocked(context)) return R.string.fingerprint_quick_open_unlock_required;
        Process process = null;
        try {
            process = new ProcessBuilder("su", "-c", START_ACTIVITY).start();
            try (InputStream ready = process.getInputStream(); OutputStream input = process.getOutputStream()) {
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
                while (ready.available() == 0) {
                    if (System.nanoTime() >= deadline || process.waitFor(30, TimeUnit.MILLISECONDS)) {
                        return R.string.fingerprint_quick_open_root_failed;
                    }
                }
                if (ready.read() != 'R') return R.string.fingerprint_quick_open_root_failed;
                int result = writeAuthorized(context, entry, current, input);
                if (result != R.string.fingerprint_quick_open_submitted) return result;
                return process.waitFor(8, TimeUnit.SECONDS) && process.exitValue() == 0
                        ? R.string.fingerprint_quick_open_submitted : R.string.fingerprint_quick_open_root_failed;
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return R.string.fingerprint_quick_open_root_failed;
        } catch (IOException unavailable) {
            return R.string.fingerprint_quick_open_root_failed;
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly();
        }
    }

    static int sendAuthorized(Context context, FingerprintQuickOpenConfig.Entry entry, Integer slot,
            OutputStream input) throws IOException {
        return writeAuthorized(context, entry, () -> selected(context, entry, slot), input);
    }

    private static int writeAuthorized(Context context, FingerprintQuickOpenConfig.Entry entry,
            BooleanSupplier current, OutputStream input) throws IOException {
        Intent intent = FingerprintQuickOpenIntent.parse(entry.uri());
        var target = FingerprintQuickOpenTarget.inspectTarget(context, intent, entry.useRoot());
        if (target.reason() != FingerprintQuickOpenTarget.Reason.ROOT) {
            return R.string.fingerprint_quick_open_launch_failed;
        }
        // Keep the resolved destination even if the system resolves the same link differently as root.
        if (intent.getComponent() == null) {
            intent.setClassName(target.activity().packageName, target.activity().name);
        }
        String uri = intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).toUri(Intent.URI_INTENT_SCHEME);
        if (uri.indexOf('\n') >= 0 || uri.indexOf('\r') >= 0 || uri.indexOf('\0') >= 0) {
            return R.string.fingerprint_quick_open_invalid_uri;
        }
        if (!FingerprintQuickOpenExecution.unlocked(context)) return R.string.fingerprint_quick_open_unlock_required;
        if (!current.getAsBoolean()) return R.string.fingerprint_quick_open_launch_failed;
        if (Thread.currentThread().isInterrupted()) return R.string.fingerprint_quick_open_launch_failed;
        input.write((uri + "\n").getBytes(StandardCharsets.UTF_8));
        input.flush();
        return R.string.fingerprint_quick_open_submitted;
    }
}
