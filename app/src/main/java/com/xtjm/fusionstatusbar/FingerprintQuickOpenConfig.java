package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

record FingerprintQuickOpenConfig(boolean enabled, List<Entry> entries, int showDelayMs, int expandDurationMs) {
    static final int MAX_ENTRIES = 5;
    static final int MIN_SHOW_DELAY_MS = 400;
    static final int DEFAULT_SHOW_DELAY_MS = 500;
    static final int MAX_SHOW_DELAY_MS = 1000;
    static final int DEFAULT_EXPAND_DURATION_MS = 260;
    static final int MAX_EXPAND_DURATION_MS = 600;
    static final int MAX_ACTIVITY_LENGTH = 256;
    static final int MAX_URI_LENGTH = 24 * 1024;
    static final int MAX_LABEL_LENGTH = 48;
    static final String METHOD_GET = "fingerprint_quick_open_get";
    private static final String PREFS = "fingerprint_quick_open";
    private static final String KEY_CONFIG = "config";
    private static final int MAX_ENCODED_LENGTH = 448 * 1024;
    private static final FingerprintQuickOpenConfig DEFAULT =
            new FingerprintQuickOpenConfig(false, List.of());

    FingerprintQuickOpenConfig {
        entries = List.copyOf(entries);
        if (showDelayMs < MIN_SHOW_DELAY_MS || showDelayMs > MAX_SHOW_DELAY_MS) showDelayMs = DEFAULT_SHOW_DELAY_MS;
        if (expandDurationMs < 0 || expandDurationMs > MAX_EXPAND_DURATION_MS) {
            expandDurationMs = DEFAULT_EXPAND_DURATION_MS;
        }
    }

    FingerprintQuickOpenConfig(boolean enabled, List<Entry> entries) {
        this(enabled, entries, DEFAULT_SHOW_DELAY_MS, DEFAULT_EXPAND_DURATION_MS);
    }

    record Entry(String uri, String label, String icon, boolean useRoot) {
        static final Entry EMPTY = new Entry("", "", "");

        Entry(String uri, String label, String icon) {
            this(uri, label, icon, false);
        }

        boolean isEmpty() {
            return uri.isEmpty();
        }

        String packageName() {
            var intent = FingerprintQuickOpenIntent.parse(uri);
            return intent == null ? "" : intent.getPackage();
        }

        boolean isValid() {
            if (isEmpty()) return label.isEmpty() && icon.isEmpty() && !useRoot;
            if (label.length() > MAX_LABEL_LENGTH || icon.length() > FingerprintQuickOpenIcon.MAX_ENCODED_LENGTH) {
                return false;
            }
            return isValidUri(uri) || !useRoot && FingerprintQuickOpenShell.parse(uri) != null;
        }
    }

    static Uri contentUri() {
        return Uri.parse("content://" + BuildConfig.APPLICATION_ID + ".config/fingerprint_quick_open");
    }

    static int previewSlotForNative(int index, int count) {
        if (count >= MAX_ENTRIES) return index;
        // The native panel uses 60° spacing when it has fewer than five items.
        double angle = (index - (count - 1) / 2.0) * 60.0;
        return (int) Math.round((angle + 90.0) / 45.0);
    }

    static boolean isValidUri(String value) {
        return FingerprintQuickOpenIntent.parse(value) != null;
    }

    static boolean isIntentUri(String value) {
        return FingerprintQuickOpenIntent.isIntentUri(value);
    }

    static boolean isValidDataUri(String value) {
        String scheme;
        // Android permits a scheme without a number or path, e.g. the dialer link "tel:".
        if (value.endsWith(":") && value.matches("[A-Za-z][A-Za-z0-9+.-]*:")) {
            scheme = value.substring(0, value.length() - 1);
        } else {
            try {
                URI uri = new URI(value);
                if (!uri.isAbsolute() || uri.getRawSchemeSpecificPart().isEmpty()) return false;
                scheme = uri.getScheme();
            } catch (URISyntaxException malformed) {
                return false;
            }
        }
        return switch (scheme.toLowerCase(Locale.ROOT)) {
            case "android-app", "content", "data", "file", "intent", "javascript" -> false;
            default -> true;
        };
    }

    static FingerprintQuickOpenConfig read(Context context) {
        if (BuildConfig.APPLICATION_ID.equals(context.getPackageName())) return readStored(context);
        FingerprintQuickOpenConfig received = readFromProvider(context);
        return received == null ? DEFAULT : received;
    }

    static FingerprintQuickOpenConfig readFromProvider(Context context) {
        try {
            Bundle result = context.getContentResolver().call(contentUri(), METHOD_GET, null, null);
            return result == null ? null : decode(result.getString(KEY_CONFIG));
        } catch (RuntimeException unavailable) {
            ModuleLog.w(FusionModule.TAG, "fingerprint quick open config unavailable",
                    unavailable);
            return null;
        }
    }

    boolean save(Context context) {
        if (!BuildConfig.APPLICATION_ID.equals(context.getPackageName())
                || entries.size() > MAX_ENTRIES || entries.stream().anyMatch(entry -> !entry.isValid())) {
            return false;
        }
        String encoded = encode();
        if (encoded.length() > MAX_ENCODED_LENGTH) return false;
        boolean saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_CONFIG, encoded).commit();
        if (saved) context.getContentResolver().notifyChange(contentUri(), null);
        return saved;
    }

    static Bundle readStoredBundle(Context context) {
        return readStored(context).toBundle();
    }

    private static FingerprintQuickOpenConfig readStored(Context context) {
        String raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CONFIG, null);
        FingerprintQuickOpenConfig config = decode(raw);
        return config == null ? DEFAULT : config;
    }

    private Bundle toBundle() {
        Bundle values = new Bundle();
        values.putString(KEY_CONFIG, encode());
        return values;
    }

    String encode() {
        try {
            JSONArray items = new JSONArray();
            for (Entry entry : entries) {
                items.put(new JSONObject().put("uri", entry.uri())
                        .put("label", entry.label()).put("icon", entry.icon()).put("useRoot", entry.useRoot()));
            }
            return new JSONObject().put("enabled", enabled).put("entries", items)
                    .put("showDelayMs", showDelayMs).put("expandDurationMs", expandDurationMs).toString();
        } catch (JSONException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    static FingerprintQuickOpenConfig decode(String raw) {
        if (raw == null || raw.length() > MAX_ENCODED_LENGTH) return null;
        try {
            JSONObject config = new JSONObject(raw);
            if (!(config.get("enabled") instanceof Boolean enabled)) return null;
            JSONArray items = config.getJSONArray("entries");
            if (items.length() > MAX_ENTRIES) return null;
            List<Entry> entries = new ArrayList<>(items.length());
            for (int index = 0; index < items.length(); index++) {
                JSONObject item = items.getJSONObject(index);
                if (!(item.get("uri") instanceof String uri)
                        || !(item.get("label") instanceof String label)) return null;
                Object icon = item.opt("icon");
                if (icon != null && !(icon instanceof String)) return null;
                Entry entry = isIntentUri(uri) || FingerprintQuickOpenShell.isShell(uri)
                        ? new Entry(uri, label, icon == null ? "" : (String) icon,
                                Boolean.TRUE.equals(item.opt(item.has("useRoot") ? "useRoot" : "allowPrivate"))) : Entry.EMPTY;
                if (!entry.isValid()) return null;
                entries.add(entry);
            }
            return new FingerprintQuickOpenConfig(enabled, entries,
                    config.optInt("showDelayMs", DEFAULT_SHOW_DELAY_MS),
                    config.optInt("expandDurationMs", DEFAULT_EXPAND_DURATION_MS));
        } catch (JSONException malformed) {
            return null;
        }
    }
}
