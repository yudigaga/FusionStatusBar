package com.xtjm.fusionstatusbar;

import android.os.Bundle;
import android.util.JsonReader;
import android.util.JsonToken;
import org.json.JSONException;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Objects;
import java.util.Set;

/** Strict, bounded interchange format; the permissive on-device migration reader is separate. */
final class ConfigurationBackupCodec {
    static final int MAX_BYTES = FusionConfigStore.MAX_BYTES + 32 * 1024;
    private static final String FORMAT = "fusion-statusbar-config";

    private ConfigurationBackupCodec() { }

    static byte[] encode(FusionConfig config) throws IOException {
        try {
            JSONObject settings = new JSONObject(FusionConfigStore.encode(config));
            settings.remove(ControlCenterConfig.KEY_SAMPLE_GLASS_BACKDROP);
            JSONObject document = new JSONObject().put("format", FORMAT).put("version", 1)
                    .put("config", settings);
            byte[] bytes = document.toString().getBytes(StandardCharsets.UTF_8);
            if (bytes.length > MAX_BYTES) throw new IOException("backup_too_large");
            return bytes;
        } catch (JSONException error) { throw new IOException("backup_encoding_failed", error); }
    }

    static FusionConfig read(InputStream input) throws IOException {
        if (input == null) throw new IOException("missing_document");
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int count;
        while ((count = input.read(chunk)) != -1) {
            if (buffer.size() + count > MAX_BYTES) throw new IOException("backup_too_large");
            buffer.write(chunk, 0, count);
        }
        return decode(buffer.toByteArray());
    }

    static FusionConfig decode(byte[] bytes) throws IOException {
        return decode(bytes, false);
    }

    static FusionConfig decode(byte[] bytes, boolean localRecovery) throws IOException {
        if (bytes == null || bytes.length == 0 || bytes.length > MAX_BYTES) throw new IOException("invalid_backup_size");
        try {
            JSONObject document = parseObject(strictText(bytes));
            JSONObject config;
            if (document.has("format")) {
                if (document.length() != 3 || !FORMAT.equals(document.get("format"))
                        || !Integer.valueOf(1).equals(document.get("version"))) throw new IOException("unsupported_backup_format");
                config = document.getJSONObject("config");
            } else {
                // Earlier releases stored a bare configuration object. Its schema controls migration.
                config = document;
            }
            return configFromJson(config, false, localRecovery);
        } catch (JSONException | IllegalArgumentException error) { throw new IOException("invalid_backup", error); }
    }

    static JSONObject configJson(ControlCenterConfig config) throws JSONException {
        Bundle values = new Bundle();
        config.writeTo(values);
        values.remove(ControlCenterConfig.KEY_SAMPLE_GLASS_BACKDROP);
        // Embedded scene presets must keep their canonical JSON when old settings use defaults.
        if (!config.hideEditButton) values.remove(ControlCenterConfig.KEY_HIDE_EDIT_BUTTON);
        if (!config.unifiedGlass) values.remove(ControlCenterConfig.KEY_UNIFIED_GLASS);
        if (config.glassBasePercent == ControlCenterConfig.DEFAULT_GLASS_BASE_PERCENT)
            values.remove(ControlCenterConfig.KEY_GLASS_BASE_PERCENT);
        if (config.glassTintPercent == ControlCenterConfig.DEFAULT_GLASS_TINT_PERCENT)
            values.remove(ControlCenterConfig.KEY_GLASS_TINT_PERCENT);
        if (config.glassEdgePercent == ControlCenterConfig.DEFAULT_GLASS_EDGE_PERCENT)
            values.remove(ControlCenterConfig.KEY_GLASS_EDGE_PERCENT);
        if (config.foldedPlan.isEmpty()) values.remove(ControlCenterConfig.KEY_FOLDED_PLAN);
        if (config.landscapeFoldedPlan.isEmpty()) values.remove(ControlCenterConfig.KEY_LANDSCAPE_FOLDED_PLAN);
        for (String key : new String[] {ControlCenterConfig.KEY_SOFT_REFRACTION_PERCENT,
                ControlCenterConfig.KEY_HIGHLIGHT_REFRACTION_PERCENT,
                ControlCenterConfig.KEY_ADAPTIVE_REFRACTION_PERCENT}) {
            if (values.getInt(key) == ControlCenterConfig.DEFAULT_REFRACTION_PERCENT) values.remove(key);
        }
        JSONObject result = new JSONObject();
        for (String key : new java.util.TreeSet<>(values.keySet())) result.put(key, values.get(key));
        return result;
    }

    static ControlCenterConfig controlCenterFromJson(JSONObject object) throws IOException {
        try { return configFromJson(object, true, false).controlCenter; }
        catch (JSONException error) { throw new IOException("invalid_preset", error); }
    }

    private static FusionConfig configFromJson(JSONObject object, boolean controlCenterOnly,
            boolean localRecovery) throws IOException, JSONException {
        Bundle expected = FusionConfig.defaults().toBundle();
        if (controlCenterOnly) {
            expected.clear();
            ControlCenterConfig.defaults().writeTo(expected);
        }
        int schema = 0;
        if (!controlCenterOnly && object.has(FusionConfig.KEY_SCHEMA_VERSION)) {
            Object value = object.get(FusionConfig.KEY_SCHEMA_VERSION);
            if (!(value instanceof Integer)) throw new IOException("invalid_config_schema");
            schema = (Integer) value;
            if (schema < 0 || schema > FusionConfig.CONFIG_SCHEMA_VERSION) throw new IOException("unsupported_config_schema");
        }
        boolean current = controlCenterOnly || schema == FusionConfig.CONFIG_SCHEMA_VERSION;
        // Earlier complete snapshots predate these optional global appearance settings.
        int expectedFields = expected.size()
                - (object.has(ControlCenterConfig.KEY_SURFACE) ? 0 : 1)
                - (object.has(ControlCenterConfig.KEY_BORDER_ENABLED) ? 0 : 1)
                - (object.has(ControlCenterConfig.KEY_BORDER_WIDTH) ? 0 : 1);
        for (String key : new String[] {SystemSurfaceConfig.KEY_POWER_MENU,
                SystemSurfaceConfig.KEY_VOLUME_DIALOG, SystemSurfaceConfig.KEY_NOTIFICATIONS,
                SystemSurfaceConfig.KEY_HEADS_UP, SystemSurfaceConfig.KEY_EXTENDED_POWER_MENU,
                SystemSurfaceConfig.KEY_COMPACT_VOLUME}) {
            if (!object.has(key)) expectedFields--;
        }
        if (!controlCenterOnly) {
            // New optional fusion settings retain the original behavior in earlier complete backups.
            for (String key : new String[] {FusionContentConfig.KEY_WIFI_OFFSET_Y_PERCENT,
                    FusionContentConfig.KEY_MOBILE_OFFSET_Y_PERCENT,
                    FusionContentConfig.KEY_CHARGING_ICON, FusionConfig.KEY_HIDE_GESTURE_LINE}) {
                if (!object.has(key)) expectedFields--;
            }
        }
        for (String key : expected.keySet()) {
            if (!object.has(key) && (key.startsWith("telemetry_adaptive_")
                    || key.equals(FusionConfig.KEY_SCENES)
                    || key.equals(ControlCenterConfig.KEY_LANDSCAPE_PLAN)
                    || key.equals(ControlCenterConfig.KEY_LANDSCAPE_SIDES)
                    || key.equals(ControlCenterConfig.KEY_HIDE_EDIT_BUTTON)
                    || key.equals(ControlCenterConfig.KEY_COLLAPSE_MEDIA)
                    || key.equals(ControlCenterConfig.KEY_FOLDED_PLAN)
                    || key.equals(ControlCenterConfig.KEY_LANDSCAPE_FOLDED_PLAN)
                    || key.equals(ControlCenterConfig.KEY_SNAP_GUIDES)
                    || key.equals(ControlCenterConfig.KEY_SAMPLE_GLASS_BACKDROP)
                    || key.equals(ControlCenterConfig.KEY_UNIFIED_GLASS)
                    || key.equals(ControlCenterConfig.KEY_GLASS_BASE_PERCENT)
                    || key.equals(ControlCenterConfig.KEY_GLASS_TINT_PERCENT)
                    || key.equals(ControlCenterConfig.KEY_GLASS_EDGE_PERCENT)
                    || key.equals(ControlCenterConfig.KEY_SOFT_REFRACTION_PERCENT)
                    || key.equals(ControlCenterConfig.KEY_HIGHLIGHT_REFRACTION_PERCENT)
                    || key.equals(ControlCenterConfig.KEY_ADAPTIVE_REFRACTION_PERCENT)
                    || key.equals(ControlCenterConfig.KEY_SHORTCUT_ACTIONS))) expectedFields--;
        }
        if (current && object.length() != expectedFields) throw new IOException("incomplete_configuration");
        if (!current) {
            expected.putInt(FusionConfig.KEY_LEGACY_BATTERY_SCALE, 100);
            for (int i = 0; i < 5; i++) {
                expected.putBoolean("telemetry_enabled_" + i, false);
                expected.putInt("telemetry_position_" + i, 0);
            }
        }
        Bundle values = new Bundle();
        int settings = 0;
        Iterator<String> keys = object.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            if (!expected.containsKey(key)) throw new IOException("unknown_configuration_field");
            Object type = expected.get(key), value = object.get(key);
            if (type instanceof Boolean && value instanceof Boolean) values.putBoolean(key, (Boolean) value);
            else if (type instanceof Integer && value instanceof Integer) values.putInt(key, (Integer) value);
            else if (type instanceof Long && (value instanceof Integer || value instanceof Long)) values.putLong(key, ((Number) value).longValue());
            else if (type instanceof String && value instanceof String && ((String) value).length() <= 128 * 1024) values.putString(key, (String) value);
            else throw new IOException("invalid_configuration_type");
            // Only the local undo snapshot may restore this device's sampling consent.
            if (!localRecovery && key.equals(ControlCenterConfig.KEY_SAMPLE_GLASS_BACKDROP)) values.remove(key);
            else if (!key.equals(FusionConfig.KEY_SCHEMA_VERSION) && !key.equals(FusionConfig.KEY_REVISION)) settings++;
        }
        if (settings == 0) throw new IOException("empty_configuration");
        String layout = values.getString(ControlCenterConfig.KEY_LAYOUT_PLAN, "");
        if (!layout.isEmpty() && ControlCenterLayoutPlan.decode(layout) == null) throw new IOException("invalid_layout_plan");
        String landscape = values.getString(ControlCenterConfig.KEY_LANDSCAPE_PLAN, "");
        if (!landscape.isEmpty() && ControlCenterLayoutPlan.decode(landscape) == null) throw new IOException("invalid_landscape_plan");
        String actions = values.getString(ControlCenterConfig.KEY_SHORTCUT_ACTIONS, "");
        if (!actions.isEmpty() && !ShortcutTileConfig.valid(actions)) throw new IOException("invalid_tile_actions");
        FusionConfig normalized = FusionConfig.fromBundle(values);
        Bundle canonical = normalized.toBundle();
        for (String key : values.keySet()) {
            if (key.equals(FusionConfig.KEY_SCHEMA_VERSION) || key.equals(ControlCenterConfig.KEY_LAYOUT_PLAN)
                    || key.equals(FusionConfig.KEY_LEGACY_BATTERY_SCALE) || key.startsWith("telemetry_enabled_")
                    || key.startsWith("telemetry_position_")) continue;
            if (!Objects.equals(values.get(key), canonical.get(key))) throw new IOException("invalid_configuration_value");
        }
        if (values.containsKey(FusionConfig.KEY_LEGACY_BATTERY_SCALE)) {
            int scale = values.getInt(FusionConfig.KEY_LEGACY_BATTERY_SCALE);
            if (scale != FusionConfig.defaults().withIconScale(scale).iconScale) throw new IOException("invalid_configuration_value");
        }
        return normalized;
    }

    static String strictText(byte[] bytes) throws IOException {
        try {
            return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException error) { throw new IOException("invalid_utf8", error); }
    }

    static JSONObject parseObject(String text) throws IOException {
        try (JsonReader reader = new JsonReader(new StringReader(text))) {
            reader.setLenient(false);
            JSONObject result = readObject(reader, 0);
            if (reader.peek() != JsonToken.END_DOCUMENT) throw new IOException("trailing_json");
            return result;
        } catch (JSONException | IllegalStateException error) { throw new IOException("invalid_json", error); }
    }

    private static JSONObject readObject(JsonReader reader, int depth) throws IOException, JSONException {
        if (depth > 4) throw new IOException("json_too_deep");
        JSONObject result = new JSONObject();
        Set<String> seen = new HashSet<>();
        reader.beginObject();
        while (reader.hasNext()) {
            String key = reader.nextName();
            if (key.length() > 128 || !seen.add(key) || seen.size() > 256) throw new IOException("invalid_json_field");
            result.put(key, readValue(reader, depth + 1));
        }
        reader.endObject();
        return result;
    }

    private static Object readValue(JsonReader reader, int depth) throws IOException, JSONException {
        if (depth > 4) throw new IOException("json_too_deep");
        switch (reader.peek()) {
            case BEGIN_OBJECT: return readObject(reader, depth);
            case BEGIN_ARRAY:
                JSONArray array = new JSONArray();
                reader.beginArray();
                while (reader.hasNext()) {
                    if (array.length() >= 256) throw new IOException("invalid_json_array");
                    array.put(readValue(reader, depth + 1));
                }
                reader.endArray();
                return array;
            case BOOLEAN: return reader.nextBoolean();
            case STRING: return reader.nextString();
            case NUMBER:
                String number = reader.nextString();
                if (!number.matches("-?(0|[1-9][0-9]*)")) throw new IOException("invalid_integer");
                try {
                    long value = Long.parseLong(number);
                    if (value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE) return Integer.valueOf((int) value);
                    return Long.valueOf(value);
                } catch (NumberFormatException error) { throw new IOException("integer_out_of_range", error); }
            default: throw new IOException("invalid_json_value");
        }
    }
}
