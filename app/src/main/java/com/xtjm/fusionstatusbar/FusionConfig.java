package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;

/** Shared display and status-bar layout settings. */
public final class FusionConfig {
    public static final String CONTENT_URI_STRING =
            "content://" + BuildConfig.APPLICATION_ID + ".config/settings";
    static final String CONTROL_CENTER_PREVIEW_URI_STRING =
            "content://" + BuildConfig.APPLICATION_ID + ".config/control_center_preview";
    public static final String METHOD_GET = "get";
    static final String METHOD_REPORT_APPLIED = "report_applied";
    static final String KEY_REVISION = "config_revision";
    static final String METHOD_PREVIEW_REQUEST = "control_center_preview_request";
    static final String METHOD_PREVIEW_STATE = "control_center_preview_state";
    static final String METHOD_PREVIEW_READY = "control_center_preview_ready";
    static final String METHOD_PREVIEW_CATALOG = "control_center_preview_catalog";
    static final String METHOD_PREVIEW_CLEAR = "control_center_preview_clear";
    static final String KEY_PREVIEW_REQUEST = "preview_request_generation";
    static final String KEY_PREVIEW_READY = "preview_ready_generation";
    static final String KEY_PREVIEW_LAYOUT = "preview_layout";
    static final String KEY_PREVIEW_CATALOG = "preview_tile_catalog";
    static final String KEY_PREVIEW_URI = "preview_uri";
    static final String KEY_SCHEMA_VERSION = "config_schema_version";
    static final int CONFIG_SCHEMA_VERSION = 7;

    public static final int SIDE_LEFT = 0;
    public static final int SIDE_RIGHT = 1;
    public static final int MAX_SPAN_OFFSET_DP = 24;
    public static final int ICON_NETWORK_SPEED = 1;
    public static final int ICON_BLUETOOTH = 1 << 1;
    public static final int ICON_LOCATION = 1 << 2;
    public static final int ICON_PRIVACY = 1 << 3;
    public static final int ICON_VPN = 1 << 4;
    public static final int ICON_HOTSPOT = 1 << 5;
    public static final int ICON_VOLUME = 1 << 6;
    public static final int ICON_ZEN = 1 << 7;
    public static final int ICON_ALARM = 1 << 8;
    public static final int ICON_ROAMING = 1 << 9;
    public static final int ICON_HEADSET = 1 << 10;
    public static final int ICON_PHONE = 1 << 11;
    public static final int ICON_TABLET = 1 << 12;
    public static final int ICON_PC = 1 << 13;
    public static final int ICON_TV = 1 << 14;
    public static final int ICON_CAR = 1 << 15;
    public static final int ICON_SPEAKER = 1 << 16;
    public static final int ICON_GLASSES = 1 << 17;
    public static final int ICON_CAMERA = 1 << 18;
    public static final int SYSTEM_ICON_ALL = (1 << 19) - 1;
    public static final int DEFAULT_SYSTEM_ICON_MASK = SYSTEM_ICON_ALL
            & ~(ICON_PRIVACY | ICON_ALARM);

    static final String KEY_ICON_SCALE = "icon_scale";
    static final String KEY_STROKE_SCALE = "stroke_scale";
    static final String KEY_LEGACY_BATTERY_SCALE = "battery_scale";
    static final String KEY_DOUBLE_ROW = "double_row";
    static final String KEY_DOUBLE_ROW_SIDE = "double_row_side";
    static final String KEY_SPAN_ROWS = "all_icons_span_rows";
    static final String KEY_SPAN_OFFSET_X = "span_offset_x";
    static final String KEY_SPAN_OFFSET_Y = "span_offset_y";
    static final String KEY_CUSTOM_CLOCK = "custom_clock";
    static final String KEY_CLOCK_PATTERN = "clock_pattern";
    static final String KEY_SHOW_WEATHER = "show_weather";
    static final String KEY_WIFI_ICON = "wifi_icon";
    static final String KEY_STATUSBAR_HEIGHT = "statusbar_height";
    static final String KEY_STATUS_CLOCK_SIZE = "status_clock_size_sp";
    static final String KEY_CLOCK_SIDE = "clock_side";
    static final String KEY_CLOCK_ROW = "clock_row";
    static final String KEY_NOTIFICATION_SIDE = "notification_side";
    static final String KEY_NOTIFICATION_ROW = "notification_row";
    static final String KEY_SYSTEM_SIDE = "system_side";
    static final String KEY_SYSTEM_ROW = "system_row";
    static final String KEY_FUSION_SIDE = "fusion_side";
    static final String KEY_FUSION_ROW = "fusion_row";
    static final String KEY_SYSTEM_ICON_SCALE = "system_icon_scale";
    static final String KEY_NOTIFICATION_ICON_SCALE = "notification_icon_scale";
    static final String KEY_SYSTEM_ICON_MASK = "system_icon_visibility_mask";
    static final String KEY_HIDE_GESTURE_LINE = "hide_gesture_line";
    static final String KEY_SCENES = "interface_scenes";

    public final int iconScale;
    public final long revision;
    public final int strokeScale;
    public final boolean doubleRow;
    public final int doubleRowSide;
    public final boolean spanRows;
    public final int spanOffsetX;
    public final int spanOffsetY;
    public final boolean customClock;
    public final String clockPattern;
    public final boolean showWeather;
    final TelemetryConfig telemetry;
    final NotificationClockConfig notificationClock;
    final ControlCenterConfig controlCenter;
    final FusionContentConfig fusionContent;
    public final boolean wifiIcon;
    public final int statusBarHeight;
    public final int statusClockSizeSp;
    public final int clockSide;
    public final int clockRow;
    public final int notificationSide;
    public final int notificationRow;
    public final int systemSide;
    public final int systemRow;
    public final int fusionSide;
    public final int fusionRow;
    public final int systemIconScale;
    public final int notificationIconScale;
    public final int systemIconVisibilityMask;
    final boolean hideGestureLine;
    final SceneConfig scenes;

    public FusionConfig(int iconScale, int strokeScale, boolean doubleRow, int doubleRowSide,
            boolean spanRows, boolean wifiIcon, int statusBarHeight, int clockSide, int clockRow,
            int notificationSide, int notificationRow, int systemSide, int systemRow,
            int spanOffsetX, int spanOffsetY, boolean customClock, String clockPattern,
            boolean showWeather, TelemetryConfig telemetry) {
        this(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows, wifiIcon,
                statusBarHeight, clockSide, clockRow, notificationSide, notificationRow,
                systemSide, systemRow, systemSide, systemRow, 100, 100, spanOffsetX,
                spanOffsetY, customClock, clockPattern, showWeather, telemetry);
    }

    FusionConfig(int iconScale, int strokeScale, boolean doubleRow, int doubleRowSide,
            boolean spanRows, boolean wifiIcon, int statusBarHeight, int clockSide, int clockRow,
            int notificationSide, int notificationRow, int systemSide, int systemRow,
            int fusionSide, int fusionRow, int systemIconScale, int notificationIconScale,
            int spanOffsetX, int spanOffsetY, boolean customClock, String clockPattern,
            boolean showWeather, TelemetryConfig telemetry,
            NotificationClockConfig notificationClock) {
        this(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows, wifiIcon,
                statusBarHeight, clockSide, clockRow, notificationSide, notificationRow,
                systemSide, systemRow, fusionSide, fusionRow, systemIconScale,
                notificationIconScale, spanOffsetX, spanOffsetY, customClock, clockPattern,
                showWeather, telemetry, notificationClock, ControlCenterConfig.defaults());
    }

    FusionConfig(int iconScale, int strokeScale, boolean doubleRow, int doubleRowSide,
            boolean spanRows, boolean wifiIcon, int statusBarHeight, int clockSide, int clockRow,
            int notificationSide, int notificationRow, int systemSide, int systemRow,
            int fusionSide, int fusionRow, int systemIconScale, int notificationIconScale,
            int spanOffsetX, int spanOffsetY, boolean customClock, String clockPattern,
            boolean showWeather, TelemetryConfig telemetry,
            NotificationClockConfig notificationClock, ControlCenterConfig controlCenter) {
        this(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows, wifiIcon,
                statusBarHeight, clockSide, clockRow, notificationSide, notificationRow,
                systemSide, systemRow, fusionSide, fusionRow, systemIconScale,
                notificationIconScale, spanOffsetX, spanOffsetY, customClock, clockPattern,
                showWeather, telemetry, notificationClock, controlCenter, 0, 0L,
                FusionContentConfig.defaults());
    }

    private FusionConfig(int iconScale, int strokeScale, boolean doubleRow, int doubleRowSide,
            boolean spanRows, boolean wifiIcon, int statusBarHeight, int clockSide, int clockRow,
            int notificationSide, int notificationRow, int systemSide, int systemRow,
            int fusionSide, int fusionRow, int systemIconScale, int notificationIconScale,
            int spanOffsetX, int spanOffsetY, boolean customClock, String clockPattern,
            boolean showWeather, TelemetryConfig telemetry,
            NotificationClockConfig notificationClock, ControlCenterConfig controlCenter,
            int statusClockSizeSp, long revision, FusionContentConfig fusionContent) {
        this(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows, wifiIcon,
                statusBarHeight, clockSide, clockRow, notificationSide, notificationRow,
                systemSide, systemRow, fusionSide, fusionRow, systemIconScale,
                notificationIconScale, spanOffsetX, spanOffsetY, customClock, clockPattern,
                showWeather, telemetry, notificationClock, controlCenter, statusClockSizeSp,
                revision, fusionContent, DEFAULT_SYSTEM_ICON_MASK, false, SceneConfig.DEFAULT);
    }

    private FusionConfig(int iconScale, int strokeScale, boolean doubleRow, int doubleRowSide,
            boolean spanRows, boolean wifiIcon, int statusBarHeight, int clockSide, int clockRow,
            int notificationSide, int notificationRow, int systemSide, int systemRow,
            int fusionSide, int fusionRow, int systemIconScale, int notificationIconScale,
            int spanOffsetX, int spanOffsetY, boolean customClock, String clockPattern,
            boolean showWeather, TelemetryConfig telemetry,
            NotificationClockConfig notificationClock, ControlCenterConfig controlCenter,
            int statusClockSizeSp, long revision, FusionContentConfig fusionContent,
            int systemIconVisibilityMask, boolean hideGestureLine, SceneConfig scenes) {
        this.scenes = scenes;
        this.revision = Math.max(0L, revision);
        this.iconScale = clampScale(iconScale);
        this.strokeScale = clampScale(strokeScale);
        this.doubleRow = doubleRow;
        this.doubleRowSide = normalizeSide(doubleRowSide);
        this.spanRows = spanRows;
        this.spanOffsetX = clampSpanOffset(spanOffsetX);
        this.spanOffsetY = clampSpanOffset(spanOffsetY);
        this.customClock = customClock;
        this.clockPattern = clockPattern == null ? ClockTextFormatter.DEFAULT_PATTERN
                : clockPattern.substring(0,
                        Math.min(clockPattern.length(), ClockTextFormatter.MAX_PATTERN_LENGTH));
        this.showWeather = showWeather;
        this.telemetry = telemetry == null ? TelemetryConfig.defaults() : telemetry;
        this.notificationClock = notificationClock == null
                ? NotificationClockConfig.defaults() : notificationClock;
        this.controlCenter = controlCenter == null
                ? ControlCenterConfig.defaults() : controlCenter;
        this.fusionContent = fusionContent == null ? FusionContentConfig.defaults() : fusionContent;
        this.wifiIcon = wifiIcon;
        this.statusBarHeight = clampStatusBarHeight(statusBarHeight);
        this.statusClockSizeSp = clampStatusClockSize(statusClockSizeSp);
        this.clockSide = normalizeSide(clockSide);
        this.clockRow = normalizeRow(clockRow);
        this.notificationSide = normalizeSide(notificationSide);
        this.notificationRow = normalizeRow(notificationRow);
        this.systemSide = normalizeSide(systemSide);
        this.systemRow = normalizeRow(systemRow);
        this.fusionSide = normalizeSide(fusionSide);
        this.fusionRow = normalizeRow(fusionRow);
        this.systemIconScale = clampScale(systemIconScale);
        this.notificationIconScale = clampScale(notificationIconScale);
        this.systemIconVisibilityMask = systemIconVisibilityMask & SYSTEM_ICON_ALL;
        this.hideGestureLine = hideGestureLine;
    }

    FusionConfig(int iconScale, int strokeScale, boolean doubleRow, int doubleRowSide,
            boolean spanRows, boolean wifiIcon, int statusBarHeight, int clockSide, int clockRow,
            int notificationSide, int notificationRow, int systemSide, int systemRow,
            int fusionSide, int fusionRow, int systemIconScale, int notificationIconScale,
            int spanOffsetX, int spanOffsetY, boolean customClock, String clockPattern,
            boolean showWeather, TelemetryConfig telemetry) {
        this(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows, wifiIcon,
                statusBarHeight, clockSide, clockRow, notificationSide, notificationRow,
                systemSide, systemRow, fusionSide, fusionRow, systemIconScale,
                notificationIconScale, spanOffsetX, spanOffsetY, customClock, clockPattern,
                showWeather, telemetry, NotificationClockConfig.defaults());
    }

    public static FusionConfig defaults() {
        return new FusionConfig(100, 100, false, SIDE_RIGHT, false, true, 48,
                SIDE_LEFT, 0, SIDE_LEFT, 1, SIDE_RIGHT, 0, 0, 0,
                false, ClockTextFormatter.DEFAULT_PATTERN, false, TelemetryConfig.defaults());
    }

    public static Uri contentUri() {
        return Uri.parse(CONTENT_URI_STRING);
    }

    static Uri controlCenterPreviewUri() {
        return Uri.parse(CONTROL_CENTER_PREVIEW_URI_STRING);
    }

    static Uri controlCenterPreviewUri(long generation) {
        return controlCenterPreviewUri().buildUpon()
                .appendQueryParameter("generation", Long.toString(generation)).build();
    }

    static long requestControlCenterPreview(Context context) {
        try {
            Bundle result = context.getContentResolver().call(controlCenterPreviewUri(),
                    METHOD_PREVIEW_REQUEST, null, null);
            long generation = result == null ? 0L
                    : result.getLong(KEY_PREVIEW_REQUEST, 0L);
            ModuleLog.i("FusionStatusBar", "control center preview request generation="
                    + generation);
            return generation;
        } catch (Throwable error) {
            ModuleLog.w("FusionStatusBar", "control center preview request failed: "
                    + error.getClass().getSimpleName());
            return 0L;
        }
    }

    static void clearControlCenterPreview(Context context) {
        try {
            context.getContentResolver().call(controlCenterPreviewUri(),
                    METHOD_PREVIEW_CLEAR, null, null);
        } catch (Throwable error) {
            ModuleLog.w("FusionStatusBar", "control center preview clear failed: "
                    + error.getClass().getSimpleName());
        }
    }

    static Bundle controlCenterPreviewState(Context context) {
        if (RuntimeConfigCache.settingsPackageDisabled(context)) return null;
        try {
            return context.getContentResolver().call(controlCenterPreviewUri(),
                    METHOD_PREVIEW_STATE, null, null);
        } catch (Throwable error) {
            ModuleLog.w("FusionStatusBar", "control center preview state failed: "
                    + error.getClass().getSimpleName());
            return null;
        }
    }

    static boolean markControlCenterPreviewReady(Context context, long generation, String layout) {
        return markControlCenterPreviewReady(context, generation, layout, "");
    }

    static boolean markControlCenterPreviewReady(Context context, long generation, String layout,
            String catalog) {
        try {
            Bundle values = new Bundle();
            values.putLong(KEY_PREVIEW_READY, generation);
            values.putString(KEY_PREVIEW_LAYOUT, layout == null ? "" : layout);
            values.putString(KEY_PREVIEW_CATALOG, catalog == null ? "" : catalog);
            Bundle result = context.getContentResolver().call(controlCenterPreviewUri(),
                    METHOD_PREVIEW_READY, null, values);
            return result != null && result.getLong(KEY_PREVIEW_READY, 0L) == generation;
        } catch (Throwable error) {
            ModuleLog.w("FusionStatusBar", "control center preview ready failed: "
                    + error.getClass().getSimpleName());
            return false;
        }
    }

    static boolean refreshControlCenterPreviewCatalog(Context context, long generation,
            String catalog) {
        try {
            Bundle values = new Bundle();
            values.putLong(KEY_PREVIEW_READY, generation);
            values.putString(KEY_PREVIEW_CATALOG, catalog == null ? "" : catalog);
            Bundle result = context.getContentResolver().call(controlCenterPreviewUri(),
                    METHOD_PREVIEW_CATALOG, null, values);
            return result != null && result.getLong(KEY_PREVIEW_READY, 0L) == generation;
        } catch (Throwable error) {
            ModuleLog.w("FusionStatusBar", "control center preview catalog refresh failed: "
                    + error.getClass().getSimpleName());
            return false;
        }
    }

    public static FusionConfig read(Context context) {
        if (context == null) return defaults();
        if (BuildConfig.APPLICATION_ID.equals(context.getPackageName()))
            return FusionConfigStore.read(context);
        FusionConfig cached = RuntimeConfigCache.read(context);
        return cached == null ? defaults() : cached;
    }

    static FusionConfig readFromProvider(Context context) {
        return readFromProvider(context, RuntimeConfigCache.settingsPackageDisabled(context));
    }

    static FusionConfig readFromProvider(Context context, boolean preferHostCache) {
        return readFromProvider(context, () -> {
            Bundle request = new Bundle();
            request.putString(FusionActivationStatus.KEY_RUNTIME_SESSION,
                    FusionActivationStatus.runtimeSession());
            return context.getContentResolver().call(contentUri(), METHOD_GET, null, request);
        }, preferHostCache);
    }

    interface ProviderReader { Bundle read() throws Exception; }

    static FusionConfig readFromProvider(Context context, ProviderReader reader,
            boolean preferHostCache) {
        if (context == null) return null;
        boolean hostContext = !BuildConfig.APPLICATION_ID.equals(context.getPackageName());
        if (hostContext && preferHostCache) {
            return RuntimeConfigCache.read(context);
        }
        try {
            Bundle values = reader.read();
            if (values != null) {
                if (hostContext) DesktopActionBridgeToken.cacheHostToken(context, values);
                FusionConfig loaded = fromBundle(values);
                if (hostContext) RuntimeConfigCache.write(context, loaded);
                return loaded;
            }
        } catch (Throwable error) {
            ModuleLog.w("FusionStatusBar", "config provider read failed: "
                    + error.getClass().getSimpleName());
        }
        if (hostContext) return RuntimeConfigCache.read(context);
        return null;
    }

    public static FusionConfig fromBundle(Bundle values) {
        FusionConfig fallback = defaults();
        if (values == null) {
            return fallback;
        }
        values = FusionConfigStore.sanitize(values);
        if (values.getInt(KEY_SCHEMA_VERSION, 0) > CONFIG_SCHEMA_VERSION) return fallback;
        return new FusionConfig(
                values.getInt(KEY_ICON_SCALE,
                        values.getInt(KEY_LEGACY_BATTERY_SCALE, fallback.iconScale)),
                values.getInt(KEY_STROKE_SCALE, fallback.strokeScale),
                values.getBoolean(KEY_DOUBLE_ROW, fallback.doubleRow),
                values.getInt(KEY_DOUBLE_ROW_SIDE, fallback.doubleRowSide),
                values.getBoolean(KEY_SPAN_ROWS, fallback.spanRows),
                values.getBoolean(KEY_WIFI_ICON, fallback.wifiIcon),
                values.getInt(KEY_STATUSBAR_HEIGHT, fallback.statusBarHeight),
                values.getInt(KEY_CLOCK_SIDE, fallback.clockSide),
                values.getInt(KEY_CLOCK_ROW, fallback.clockRow),
                values.getInt(KEY_NOTIFICATION_SIDE, fallback.notificationSide),
                values.getInt(KEY_NOTIFICATION_ROW, fallback.notificationRow),
                values.getInt(KEY_SYSTEM_SIDE, fallback.systemSide),
                values.getInt(KEY_SYSTEM_ROW, fallback.systemRow),
                values.getInt(KEY_FUSION_SIDE,
                        values.getInt(KEY_SYSTEM_SIDE, fallback.fusionSide)),
                values.getInt(KEY_FUSION_ROW,
                        values.getInt(KEY_SYSTEM_ROW, fallback.fusionRow)),
                values.getInt(KEY_SYSTEM_ICON_SCALE, fallback.systemIconScale),
                values.getInt(KEY_NOTIFICATION_ICON_SCALE, fallback.notificationIconScale),
                values.getInt(KEY_SPAN_OFFSET_X, fallback.spanOffsetX),
                values.getInt(KEY_SPAN_OFFSET_Y, fallback.spanOffsetY),
                values.getBoolean(KEY_CUSTOM_CLOCK, fallback.customClock),
                values.getString(KEY_CLOCK_PATTERN, fallback.clockPattern),
                values.getBoolean(KEY_SHOW_WEATHER, fallback.showWeather),
                TelemetryConfig.fromBundle(values), NotificationClockConfig.fromBundle(values),
                ControlCenterConfig.fromBundle(values))
                .withFusionContent(FusionContentConfig.fromBundle(values))
                .withStatusClockSizeSp(values.getInt(KEY_STATUS_CLOCK_SIZE,
                        fallback.statusClockSizeSp))
                .withSystemIconVisibilityMask(values.getInt(KEY_SYSTEM_ICON_MASK,
                        fallback.systemIconVisibilityMask))
                .withHideGestureLine(values.getBoolean(KEY_HIDE_GESTURE_LINE, false))
                .withScenes(SceneConfig.decode(values.getString(KEY_SCENES, "")))
                .withRevision(values.getLong(KEY_REVISION, 0L));
    }

    public Bundle toBundle() {
        Bundle values = new Bundle();
        values.putLong(KEY_REVISION, revision);
        values.putInt(KEY_SCHEMA_VERSION, CONFIG_SCHEMA_VERSION);
        values.putInt(KEY_ICON_SCALE, iconScale);
        values.putInt(KEY_STROKE_SCALE, strokeScale);
        values.putBoolean(KEY_DOUBLE_ROW, doubleRow);
        values.putInt(KEY_DOUBLE_ROW_SIDE, doubleRowSide);
        values.putBoolean(KEY_SPAN_ROWS, spanRows);
        values.putInt(KEY_SPAN_OFFSET_X, spanOffsetX);
        values.putInt(KEY_SPAN_OFFSET_Y, spanOffsetY);
        values.putBoolean(KEY_CUSTOM_CLOCK, customClock);
        values.putString(KEY_CLOCK_PATTERN, clockPattern);
        values.putBoolean(KEY_SHOW_WEATHER, showWeather);
        telemetry.writeTo(values);
        notificationClock.writeTo(values);
        controlCenter.writeTo(values);
        fusionContent.writeTo(values);
        values.putBoolean(KEY_WIFI_ICON, wifiIcon);
        values.putInt(KEY_STATUSBAR_HEIGHT, statusBarHeight);
        values.putInt(KEY_STATUS_CLOCK_SIZE, statusClockSizeSp);
        values.putInt(KEY_CLOCK_SIDE, clockSide);
        values.putInt(KEY_CLOCK_ROW, clockRow);
        values.putInt(KEY_NOTIFICATION_SIDE, notificationSide);
        values.putInt(KEY_NOTIFICATION_ROW, notificationRow);
        values.putInt(KEY_SYSTEM_SIDE, systemSide);
        values.putInt(KEY_SYSTEM_ROW, systemRow);
        values.putInt(KEY_FUSION_SIDE, fusionSide);
        values.putInt(KEY_FUSION_ROW, fusionRow);
        values.putInt(KEY_SYSTEM_ICON_SCALE, systemIconScale);
        values.putInt(KEY_NOTIFICATION_ICON_SCALE, notificationIconScale);
        values.putInt(KEY_SYSTEM_ICON_MASK, systemIconVisibilityMask);
        values.putBoolean(KEY_HIDE_GESTURE_LINE, hideGestureLine);
        values.putString(KEY_SCENES, scenes.encoded);
        return values;
    }

    private FusionConfig(FusionConfig source, long revision) {
        this(source.iconScale, source.strokeScale, source.doubleRow, source.doubleRowSide,
                source.spanRows, source.wifiIcon, source.statusBarHeight, source.clockSide,
                source.clockRow, source.notificationSide, source.notificationRow,
                source.systemSide, source.systemRow, source.fusionSide, source.fusionRow,
                source.systemIconScale, source.notificationIconScale, source.spanOffsetX,
                source.spanOffsetY, source.customClock, source.clockPattern, source.showWeather,
                source.telemetry, source.notificationClock, source.controlCenter,
                source.statusClockSizeSp, revision, source.fusionContent,
                source.systemIconVisibilityMask, source.hideGestureLine, source.scenes);
    }

    private FusionConfig(FusionConfig source, int statusClockSizeSp) {
        this(source.iconScale, source.strokeScale, source.doubleRow, source.doubleRowSide,
                source.spanRows, source.wifiIcon, source.statusBarHeight, source.clockSide,
                source.clockRow, source.notificationSide, source.notificationRow,
                source.systemSide, source.systemRow, source.fusionSide, source.fusionRow,
                source.systemIconScale, source.notificationIconScale, source.spanOffsetX,
                source.spanOffsetY, source.customClock, source.clockPattern, source.showWeather,
                source.telemetry, source.notificationClock, source.controlCenter,
                statusClockSizeSp, source.revision, source.fusionContent,
                source.systemIconVisibilityMask, source.hideGestureLine, source.scenes);
    }

    private FusionConfig(FusionConfig source, int statusClockSizeSp, int systemIconVisibilityMask,
            boolean hideGestureLine) {
        this(source.iconScale, source.strokeScale, source.doubleRow, source.doubleRowSide,
                source.spanRows, source.wifiIcon, source.statusBarHeight, source.clockSide,
                source.clockRow, source.notificationSide, source.notificationRow,
                source.systemSide, source.systemRow, source.fusionSide, source.fusionRow,
                source.systemIconScale, source.notificationIconScale, source.spanOffsetX,
                source.spanOffsetY, source.customClock, source.clockPattern, source.showWeather,
                source.telemetry, source.notificationClock, source.controlCenter,
                statusClockSizeSp, source.revision, source.fusionContent, systemIconVisibilityMask,
                hideGestureLine, source.scenes);
    }

    private FusionConfig preserveStatusClockSize(FusionConfig changed) {
        FusionConfig result = changed.statusClockSizeSp == statusClockSizeSp
                && changed.systemIconVisibilityMask == systemIconVisibilityMask
                && changed.hideGestureLine == hideGestureLine ? changed
                : new FusionConfig(changed, statusClockSizeSp, systemIconVisibilityMask,
                        hideGestureLine);
        result = result.withScenes(scenes);
        return result.fusionContent.sameAs(fusionContent)
                ? result : result.withFusionContent(fusionContent);
    }

    private FusionConfig(FusionConfig source, FusionContentConfig fusionContent) {
        this(source.iconScale, source.strokeScale, source.doubleRow, source.doubleRowSide,
                source.spanRows, source.wifiIcon, source.statusBarHeight, source.clockSide,
                source.clockRow, source.notificationSide, source.notificationRow,
                source.systemSide, source.systemRow, source.fusionSide, source.fusionRow,
                source.systemIconScale, source.notificationIconScale, source.spanOffsetX,
                source.spanOffsetY, source.customClock, source.clockPattern, source.showWeather,
                source.telemetry, source.notificationClock, source.controlCenter,
                source.statusClockSizeSp, source.revision, fusionContent,
                source.systemIconVisibilityMask, source.hideGestureLine, source.scenes);
    }

    FusionConfig withScenes(SceneConfig next) {
        if (scenes == next) return this;
        return new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide, notificationRow,
                systemSide, systemRow, fusionSide, fusionRow, systemIconScale, notificationIconScale,
                spanOffsetX, spanOffsetY, customClock, clockPattern, showWeather, telemetry,
                notificationClock, controlCenter, statusClockSizeSp, revision, fusionContent,
                systemIconVisibilityMask, hideGestureLine, next);
    }

    FusionConfig withHideGestureLine(boolean enabled) {
        return hideGestureLine == enabled ? this
                : new FusionConfig(this, statusClockSizeSp, systemIconVisibilityMask, enabled);
    }

    FusionConfig withFusionContent(FusionContentConfig value) {
        return new FusionConfig(this, value);
    }

    FusionConfig withFusionContentPosition(int part, int position) {
        return withFusionContent(fusionContent.withPosition(part, position));
    }

    FusionConfig withFusionContentScale(int part, int scale) {
        return withFusionContent(fusionContent.withScale(part, scale));
    }

    FusionConfig withFusionWifiOffsetYPercent(int value) {
        return withFusionContent(fusionContent.withWifiOffsetYPercent(value));
    }

    FusionConfig withFusionMobileOffsetYPercent(int value) {
        return withFusionContent(fusionContent.withMobileOffsetYPercent(value));
    }

    FusionConfig withFusionChargingIcon(boolean value) {
        return withFusionContent(fusionContent.withChargingIcon(value));
    }

    FusionConfig withRevision(long revision) {
        return new FusionConfig(this, revision);
    }

    public FusionConfig withIconScale(int value) {
        return preserveStatusClockSize(new FusionConfig(value, strokeScale, doubleRow, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, spanOffsetX, spanOffsetY,
                customClock, clockPattern, showWeather, telemetry, notificationClock,
                controlCenter));
    }

    public FusionConfig withStrokeScale(int value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, value, doubleRow, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, spanOffsetX, spanOffsetY,
                customClock, clockPattern, showWeather, telemetry, notificationClock,
                controlCenter));
    }

    public FusionConfig withDoubleRow(boolean value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, value, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, spanOffsetX, spanOffsetY,
                customClock, clockPattern, showWeather, telemetry, notificationClock,
                controlCenter));
    }

    public FusionConfig withDoubleRowSide(int value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, value, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, spanOffsetX, spanOffsetY,
                customClock, clockPattern, showWeather, telemetry, notificationClock,
                controlCenter));
    }

    public FusionConfig withSpanRows(boolean value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, value,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, spanOffsetX, spanOffsetY,
                customClock, clockPattern, showWeather, telemetry, notificationClock,
                controlCenter));
    }

    public FusionConfig withSpanOffsetX(int value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, value, spanOffsetY,
                customClock, clockPattern, showWeather, telemetry, notificationClock,
                controlCenter));
    }

    public FusionConfig withSpanOffsetY(int value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, spanOffsetX, value,
                customClock, clockPattern, showWeather, telemetry, notificationClock,
                controlCenter));
    }

    public FusionConfig withCustomClock(boolean value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, spanOffsetX, spanOffsetY,
                value, clockPattern, showWeather, telemetry, notificationClock,
                controlCenter));
    }

    public FusionConfig withClockPattern(String value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, spanOffsetX, spanOffsetY,
                customClock, value, showWeather, telemetry, notificationClock,
                controlCenter));
    }

    public FusionConfig withShowWeather(boolean value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, spanOffsetX, spanOffsetY,
                customClock, clockPattern, value, telemetry, notificationClock,
                controlCenter));
    }

    FusionConfig withTelemetry(TelemetryConfig value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, spanOffsetX, spanOffsetY,
                customClock, clockPattern, showWeather, value, notificationClock,
                controlCenter));
    }

    FusionConfig withNotificationClock(NotificationClockConfig value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, spanOffsetX, spanOffsetY,
                customClock, clockPattern, showWeather, telemetry, value, controlCenter));
    }

    FusionConfig withControlCenter(ControlCenterConfig value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, spanOffsetX, spanOffsetY,
                customClock, clockPattern, showWeather, telemetry, notificationClock, value));
    }

    public FusionConfig withWifiIcon(boolean value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows,
                value, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, spanOffsetX, spanOffsetY,
                customClock, clockPattern, showWeather, telemetry, notificationClock,
                controlCenter));
    }

    public FusionConfig withStatusBarHeight(int value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows,
                wifiIcon, value, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, spanOffsetX, spanOffsetY,
                customClock, clockPattern, showWeather, telemetry, notificationClock,
                controlCenter));
    }

    public FusionConfig withSystemPosition(int side, int row) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, side, row, fusionSide, fusionRow,
                systemIconScale, notificationIconScale, spanOffsetX, spanOffsetY,
                customClock, clockPattern, showWeather, telemetry, notificationClock,
                controlCenter));
    }

    public FusionConfig withFusionPosition(int side, int row) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, side, row,
                systemIconScale, notificationIconScale, spanOffsetX, spanOffsetY,
                customClock, clockPattern, showWeather, telemetry, notificationClock,
                controlCenter));
    }

    public FusionConfig withSystemIconScale(int value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                value, notificationIconScale, spanOffsetX, spanOffsetY,
                customClock, clockPattern, showWeather, telemetry, notificationClock,
                controlCenter));
    }

    public FusionConfig withNotificationIconScale(int value) {
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide, spanRows,
                wifiIcon, statusBarHeight, clockSide, clockRow, notificationSide,
                notificationRow, systemSide, systemRow, fusionSide, fusionRow,
                systemIconScale, value, spanOffsetX, spanOffsetY,
                customClock, clockPattern, showWeather, telemetry, notificationClock,
                controlCenter));
    }

    public FusionConfig withElementPosition(int element, int side, int row) {
        int nextClockSide = clockSide;
        int nextClockRow = clockRow;
        int nextNotificationSide = notificationSide;
        int nextNotificationRow = notificationRow;
        int nextSystemSide = systemSide;
        int nextSystemRow = systemRow;
        if (element == 0) {
            nextClockSide = side;
            nextClockRow = row;
        } else if (element == 1) {
            nextNotificationSide = side;
            nextNotificationRow = row;
        } else {
            nextSystemSide = side;
            nextSystemRow = row;
        }
        return preserveStatusClockSize(new FusionConfig(iconScale, strokeScale, doubleRow, doubleRowSide,
                spanRows, wifiIcon, statusBarHeight, nextClockSide, nextClockRow,
                nextNotificationSide, nextNotificationRow, nextSystemSide, nextSystemRow,
                fusionSide, fusionRow, systemIconScale, notificationIconScale,
                spanOffsetX, spanOffsetY, customClock, clockPattern, showWeather,
                telemetry, notificationClock, controlCenter));
    }

    public FusionConfig withStatusClockSizeSp(int value) {
        return new FusionConfig(this, clampStatusClockSize(value), systemIconVisibilityMask,
                hideGestureLine);
    }

    public FusionConfig withSystemIconVisibilityMask(int value) {
        return new FusionConfig(this, statusClockSizeSp, value & SYSTEM_ICON_ALL, hideGestureLine);
    }

    public FusionConfig withSystemIconEnabled(int icon, boolean enabled) {
        if ((icon & SYSTEM_ICON_ALL) == 0 || (icon & (icon - 1)) != 0
                || (icon & SYSTEM_ICON_ALL) != icon) {
            throw new IllegalArgumentException("invalid_system_icon");
        }
        int next = enabled ? systemIconVisibilityMask | icon : systemIconVisibilityMask & ~icon;
        return new FusionConfig(this, statusClockSizeSp, next, hideGestureLine);
    }

    public static int clampStatusClockSize(int value) {
        return value == 0 ? 0 : Math.max(8, Math.min(48, value));
    }

    public static int clampStatusBarHeight(int value) {
        return Math.max(32, Math.min(96, value));
    }

    static int clampScale(int value) {
        return Math.max(50, Math.min(150, value));
    }

    static int clampSpanOffset(int value) {
        return Math.max(-MAX_SPAN_OFFSET_DP, Math.min(MAX_SPAN_OFFSET_DP, value));
    }

    private static int normalizeSide(int value) {
        return value == SIDE_LEFT ? SIDE_LEFT : SIDE_RIGHT;
    }

    private static int normalizeRow(int value) {
        return value <= 0 ? 0 : 1;
    }
}
