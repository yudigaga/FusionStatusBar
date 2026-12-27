package com.xtjm.fusionstatusbar;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Rules refer to embedded presets so a frozen settings package need not be queried. */
final class SceneConfig {
    static final String HOME = "@home", GAME = "@game", VIDEO = "@video";
    static final int WEATHER = 3;
    static final int MAX_RULES = 32;
    static final int MAX_LENGTH = 128 * 1024;
    static final SceneConfig DEFAULT = new SceneConfig(false, false, ShortcutTileAction.none(), List.of(), Map.of(), "");
    final boolean doubleTapLock;
    final boolean swipeBrightness;
    final ShortcutTileAction hold;
    final List<Rule> rules;
    final Map<String, LayoutPresetStore.Preset> presets;
    final String encoded;

    record Environment(String app, String category, int minute, int orientation) { }

    record Layout(boolean twoRows, boolean span, int height, int clock, int notices, int system, int fusion) {
        static Layout capture(FusionConfig source) {
            return new Layout(source.doubleRow, source.spanRows, source.statusBarHeight,
                    source.clockSide * 2 + source.clockRow, source.notificationSide * 2 + source.notificationRow,
                    source.systemSide * 2 + source.systemRow, source.fusionSide * 2 + source.fusionRow);
        }

        FusionConfig apply(FusionConfig base) {
            return base.withDoubleRow(twoRows).withSpanRows(span).withStatusBarHeight(height)
                    .withElementPosition(0, clock / 2, clock % 2).withElementPosition(1, notices / 2, notices % 2)
                    .withElementPosition(2, system / 2, system % 2).withFusionPosition(fusion / 2, fusion % 2);
        }

        JSONArray json() {
            return new JSONArray().put(twoRows).put(span).put(height).put(clock).put(notices).put(system).put(fusion);
        }

        static Layout from(JSONArray a) throws JSONException {
            if (a == null) return null;
            if (a.length() != 7 || a.getInt(2) != FusionConfig.clampStatusBarHeight(a.getInt(2))) {
                throw new JSONException("invalid_scene_layout");
            }
            for (int i = 3; i < 7; i++) if (a.getInt(i) < 0 || a.getInt(i) > 3) {
                throw new JSONException("invalid_scene_position");
            }
            return new Layout(a.getBoolean(0), a.getBoolean(1), a.getInt(2),
                    a.getInt(3), a.getInt(4), a.getInt(5), a.getInt(6));
        }
    }

    record Rule(String target, int start, int end, int orientation, int rows, Layout layout,
            int show, int hide, String presetId) {
        Rule {
            if (!(target.isEmpty() || target.equals(HOME) || target.equals(GAME) || target.equals(VIDEO)
                    || DesktopConfig.isValidPackageName(target)) || start < 0 || end < 0 || start >= 1440 || end >= 1440
                    || orientation < 0 || orientation > 2 || rows < 0 || rows > 3 || (rows == 3) != (layout != null)
                    || (show & hide) != 0 || ((show | hide) & ~15) != 0 || presetId.length() > 64) {
                throw new IllegalArgumentException("invalid_scene_rule");
            }
        }

        int score(Environment env) {
            if (orientation != 0 && env.orientation() != orientation) return -1;
            if (start != end && !(start < end ? env.minute() >= start && env.minute() < end
                    : env.minute() >= start || env.minute() < end)) return -1;
            if (target.isEmpty()) return start == end ? 0 : 1;
            if (target.equals(env.app())) return 3;
            return target.equals(env.category()) ? 2 : -1;
        }

        boolean changesStatus() { return rows != 0 || show != 0 || hide != 0; }

        FusionConfig applyStatus(FusionConfig base) {
            FusionConfig value = layout != null ? layout.apply(base) : rows == 0 ? base : base.withDoubleRow(rows == 2);
            TelemetryConfig telemetry = value.telemetry;
            for (int i = 0; i < TelemetryConfig.COUNT; i++) {
                if (((show | hide) & (1 << i)) != 0) telemetry = telemetry.withEnabled(i, (show & (1 << i)) != 0);
            }
            if (telemetry != value.telemetry) value = value.withTelemetry(telemetry);
            if (((show | hide) & (1 << WEATHER)) != 0) value = value.withShowWeather((show & (1 << WEATHER)) != 0);
            return value;
        }

        JSONArray json() {
            return new JSONArray().put(target).put(start).put(end).put(orientation).put(rows)
                    .put(layout == null ? JSONObject.NULL : layout.json()).put(show).put(hide).put(presetId);
        }
    }

    record Selection(Rule status, Rule panel) {
        FusionConfig apply(FusionConfig base) {
            FusionConfig value = status == null ? base : status.applyStatus(base);
            LayoutPresetStore.Preset preset = panel == null ? null : base.scenes.presets.get(panel.presetId);
            if (preset != null && base.controlCenter.enabled) {
                value = value.withControlCenter(preset.config.withEnabled(true)
                        .withSampleGlassBackdrop(base.controlCenter.sampleGlassBackdrop)
                        .withSystemSurfaces(base.controlCenter.systemSurfaces));
            }
            return value.revision == base.revision ? value : value.withRevision(base.revision);
        }
    }

    Selection select(Environment env) {
        Rule status = null, panel = null;
        int statusScore = -1, panelScore = -1;
        for (Rule rule : rules) {
            int score = rule.score(env);
            if (rule.changesStatus() && score > statusScore) { status = rule; statusScore = score; }
            if (presets.containsKey(rule.presetId) && score > panelScore) { panel = rule; panelScore = score; }
        }
        return new Selection(status, panel);
    }

    private SceneConfig(boolean taps, boolean slide, ShortcutTileAction hold, List<Rule> rules,
            Map<String, LayoutPresetStore.Preset> presets, String encoded) {
        this.doubleTapLock = taps;
        this.swipeBrightness = slide;
        this.hold = hold;
        this.rules = List.copyOf(rules);
        this.presets = Map.copyOf(presets);
        this.encoded = encoded;
    }

    boolean gesturesEnabled() { return doubleTapLock || swipeBrightness || !hold.isEmpty(); }

    static SceneConfig create(boolean taps, boolean slide, ShortcutTileAction hold,
            List<Rule> rules, List<LayoutPresetStore.Preset> available) {
        if (!taps && !slide && hold.isEmpty() && rules.isEmpty()) return DEFAULT;
        if (rules.size() > MAX_RULES || !hold.valid()) throw new IllegalArgumentException("invalid_scene");
        try {
            Map<String, LayoutPresetStore.Preset> used = new LinkedHashMap<>();
            JSONArray items = new JSONArray(), layouts = new JSONArray();
            for (Rule rule : rules) {
                items.put(rule.json());
                if (rule.presetId.isEmpty() || used.containsKey(rule.presetId)) continue;
                var preset = available.stream().filter(p -> p.id.equals(rule.presetId)).findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("missing_preset"));
                var portrait = ControlCenterLayoutPlan.decode(preset.config.layoutPlan);
                if (portrait != null && (portrait.runtimeLayout == ControlCenterLayoutPlan.RuntimeLayout.AUTOMATIC
                        || portrait.runtimeUsesCompact(false) != preset.compact)) {
                    var published = preset.config.withLayoutPlan(portrait.forPublication(preset.compact).encode());
                    preset = new LayoutPresetStore.Preset(preset.id, preset.name, published, preset.compact);
                }
                used.put(preset.id, preset);
                layouts.put(new JSONArray().put(preset.id).put(preset.name).put(preset.compact)
                        .put(ConfigurationBackupCodec.configJson(preset.config)));
            }
            String encoded = new JSONArray().put(1).put(taps).put(slide).put(hold.toJson())
                    .put(items).put(layouts).toString();
            if (encoded.length() > MAX_LENGTH) throw new IllegalArgumentException("scene_too_large");
            return new SceneConfig(taps, slide, hold, rules, used, encoded);
        } catch (JSONException invalid) {
            throw new IllegalArgumentException(invalid);
        }
    }

    SceneConfig presetChanged(String id, String newName) {
        if (!presets.containsKey(id)) return this;
        List<Rule> next = new ArrayList<>();
        List<LayoutPresetStore.Preset> retained = new ArrayList<>();
        for (var preset : presets.values()) {
            if (!id.equals(preset.id)) retained.add(preset);
            else if (newName != null) retained.add(new LayoutPresetStore.Preset(id, newName, preset.config, preset.compact));
        }
        for (Rule rule : rules) {
            if (newName != null || !rule.presetId.equals(id)) next.add(rule);
            else if (rule.changesStatus()) next.add(new Rule(rule.target, rule.start, rule.end,
                    rule.orientation, rule.rows, rule.layout, rule.show, rule.hide, ""));
        }
        return create(doubleTapLock, swipeBrightness, hold, next, retained);
    }

    static SceneConfig decode(String value) {
        if (value == null || value.isEmpty() || value.length() > MAX_LENGTH) return DEFAULT;
        try {
            JSONArray data = new JSONArray(value);
            if (data.length() != 6 || data.getInt(0) != 1) return DEFAULT;
            JSONArray items = data.getJSONArray(4), layouts = data.getJSONArray(5);
            if (items.length() > MAX_RULES || layouts.length() > MAX_RULES) return DEFAULT;
            List<Rule> rules = new ArrayList<>();
            for (int i = 0; i < items.length(); i++) {
                JSONArray a = items.getJSONArray(i);
                if (a.length() != 9) return DEFAULT;
                rules.add(new Rule(a.getString(0), a.getInt(1), a.getInt(2), a.getInt(3), a.getInt(4),
                        Layout.from(a.optJSONArray(5)), a.getInt(6), a.getInt(7), a.getString(8)));
            }
            List<LayoutPresetStore.Preset> presets = new ArrayList<>();
            for (int i = 0; i < layouts.length(); i++) {
                JSONArray a = layouts.getJSONArray(i);
                if (a.length() != 4 || a.getString(1).length() > LayoutPresetStore.MAX_NAME_LENGTH) return DEFAULT;
                presets.add(new LayoutPresetStore.Preset(a.getString(0), a.getString(1),
                        ConfigurationBackupCodec.controlCenterFromJson(a.getJSONObject(3)), a.getBoolean(2)));
            }
            return create(data.getBoolean(1), data.getBoolean(2), ShortcutTileAction.fromJson(data.getJSONArray(3)),
                    rules, presets);
        } catch (IOException | JSONException | IllegalArgumentException invalid) {
            return DEFAULT;
        }
    }
}
