package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.content.res.Configuration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public final class SceneConfigTest {
    private static final String PLAYER = "com.example.player";
    private static final int PORTRAIT = Configuration.ORIENTATION_PORTRAIT;
    private static final int LANDSCAPE = Configuration.ORIENTATION_LANDSCAPE;

    private static SceneConfig.Rule rule(String target, int start, int end, int orientation, int rows, String preset) {
        return new SceneConfig.Rule(target, start, end, orientation, rows, null, 0, 0, preset);
    }

    @Test public void exactPackageWinsAndTheTwoSurfacesMatchIndependentlyAcrossMidnight() {
        String id = UUID.randomUUID().toString();
        var current = ControlCenterConfig.defaults().withEnabled(true).withColumns(4);
        var night = new LayoutPresetStore.Preset(id, "夜间", current.withColumns(6), false);
        var fallback = rule("", 0, 0, 0, 1, "");
        var timed = rule("", 22 * 60, 7 * 60, 0, 2, id);
        var category = rule(SceneConfig.VIDEO, 0, 0, 0, 1, "");
        var exact = rule(PLAYER, 0, 0, LANDSCAPE, 2, "");
        var scenes = SceneConfig.create(false, false, ShortcutTileAction.none(),
                List.of(fallback, timed, category, exact, rule(PLAYER, 0, 0, LANDSCAPE, 1, "")), List.of(night));
        FusionConfig original = FusionConfig.defaults().withControlCenter(current).withScenes(scenes).withRevision(77);
        var combined = scenes.select(new SceneConfig.Environment(PLAYER, SceneConfig.VIDEO, 22 * 60, LANDSCAPE));
        assertSame(exact, combined.status());
        assertSame(timed, combined.panel());
        FusionConfig active = combined.apply(original);
        assertTrue(active.doubleRow);
        assertEquals(6, active.controlCenter.columns);
        assertEquals(77, active.revision);
        assertSame(category, scenes.select(new SceneConfig.Environment(PLAYER, SceneConfig.VIDEO, 12, PORTRAIT)).status());
        assertSame(timed, scenes.select(new SceneConfig.Environment("", "", 419, PORTRAIT)).panel());
        FusionConfig morning = scenes.select(new SceneConfig.Environment("", "", 420, PORTRAIT)).apply(original);
        assertFalse(morning.doubleRow);
        assertEquals(4, morning.controlCenter.columns);
        assertSame(current, original.controlCenter);
        assertNull(scenes.presetChanged(id, null).select(new SceneConfig.Environment("", "", 50, LANDSCAPE)).panel());
    }

    @Test public void embeddedGlassPresetsKeepCustomAndLegacyRefractionAcrossBackupImport() throws Exception {
        var current = ControlCenterConfig.defaults().withEnabled(true).withSampleGlassBackdrop(true);
        var preset = new LayoutPresetStore.Preset("glass", "Glass", current
                .withSurface(ControlCenterSurface.HIGHLIGHT_GLASS).withRefractionPercent(150), false);
        var scenes = SceneConfig.create(false, false, ShortcutTileAction.none(),
                List.of(rule(PLAYER, 0, 0, 0, 1, preset.id)), List.of(preset));
        JSONObject config = new JSONObject(new String(ConfigurationBackupCodec.encode(
                FusionConfig.defaults().withControlCenter(current).withScenes(scenes)), StandardCharsets.UTF_8))
                .getJSONObject("config");
        var environment = new SceneConfig.Environment(PLAYER, "", 60, PORTRAIT);
        for (int expected : new int[] {150, 100}) {
            var imported = ConfigurationBackupCodec.decode(config.toString().getBytes(StandardCharsets.UTF_8));
            var active = imported.scenes.select(environment).apply(imported).controlCenter;
            assertEquals(ControlCenterSurface.HIGHLIGHT_GLASS, active.surface);
            assertEquals(expected, active.refractionPercent());
            assertFalse(active.sampleGlassBackdrop);
            var encoded = new org.json.JSONArray(config.getString(FusionConfig.KEY_SCENES));
            encoded.getJSONArray(5).getJSONArray(0).getJSONObject(3)
                    .remove(ControlCenterConfig.KEY_HIGHLIGHT_REFRACTION_PERCENT);
            config.put(FusionConfig.KEY_SCENES, encoded.toString());
        }
    }

    @Test public void sceneAndBackupPreserveTheUnifiedGlassPreset() throws Exception {
        var glass = ControlCenterConfig.defaults().withEnabled(true).withSurface(ControlCenterSurface.HIGHLIGHT_GLASS)
                .withUnifiedGlass(true).withGlassLevels(25, 7, 160);
        var preset = new LayoutPresetStore.Preset("glass", "Glass", glass, false);
        var scenes = SceneConfig.create(false, false, ShortcutTileAction.none(),
                List.of(rule(PLAYER, 0, 0, 0, 1, preset.id)), List.of(preset));
        var base = ConfigurationBackupCodec.decode(ConfigurationBackupCodec.encode(
                FusionConfig.defaults().withControlCenter(ControlCenterConfig.defaults().withEnabled(true))
                        .withScenes(scenes)));
        var active = base.scenes.select(new SceneConfig.Environment(PLAYER, "", 60, PORTRAIT)).apply(base).controlCenter;
        assertTrue(active.usesUnifiedGlass());
        assertEquals(25, active.glassBasePercent);
        assertEquals(7, active.glassTintPercent);
        assertEquals(160, active.glassEdgePercent);
        assertFalse(base.controlCenter.unifiedGlass);
    }

    @Test public void sceneUsesSamplingConsentFromTheGlobalSettings() {
        var local = ControlCenterConfig.defaults().withEnabled(true);
        var panel = rule(PLAYER, 0, 0, 0, 1, "glass");
        for (boolean consent : new boolean[] {false, true}) {
            var preset = new LayoutPresetStore.Preset("glass", "Glass", local.withSampleGlassBackdrop(!consent)
                    .withSurface(ControlCenterSurface.ADAPTIVE_GLASS), false);
            var scenes = SceneConfig.create(false, false, ShortcutTileAction.none(), List.of(panel), List.of(preset));
            var base = FusionConfig.defaults().withControlCenter(local.withSampleGlassBackdrop(consent)).withScenes(scenes);
            var active = scenes.select(new SceneConfig.Environment(PLAYER, "", 60, PORTRAIT)).apply(base);
            assertEquals(ControlCenterSurface.ADAPTIVE_GLASS, active.controlCenter.surface);
            assertEquals(consent, active.controlCenter.sampleGlassBackdrop);
        }
    }

    @Test public void namedLauncherOverridesTheDesktopCategoryAndUsesTheSavedCanvasMode() {
        var mode = new ControlCenterLayoutPlan.Mode(4, List.of(
                ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 1, 1)));
        var plan = ControlCenterLayoutPlan.of(mode, mode.withColumns(3));
        var preset = new LayoutPresetStore.Preset("one", "夜间", ControlCenterConfig.defaults()
                .withLayoutPlan(plan.encode()).withLandscapePlan(plan.forPublication(false).encode()), true);
        var exact = rule("com.miui.home", 0, 0, 0, 2, preset.id);
        var scenes = SceneConfig.create(false, false, ShortcutTileAction.none(),
                List.of(rule(SceneConfig.HOME, 0, 0, 0, 1, ""), exact), List.of(preset));
        var base = FusionConfig.defaults().withControlCenter(ControlCenterConfig.defaults().withEnabled(true)).withScenes(scenes);
        var effective = scenes.select(new SceneConfig.Environment("com.miui.home", SceneConfig.HOME, 0, 1)).apply(base);
        assertTrue(effective.doubleRow);
        assertEquals(3, ControlCenterLayoutPlan.decode(effective.controlCenter.layoutPlan).runtimeMode(false).columns);
        assertEquals(4, ControlCenterLayoutPlan.decode(effective.controlCenter.landscapePlan).runtimeMode(true).columns);
    }

    @Test public void aBrokenSceneReturnsToGlobalAndDoesNotRetryOnEveryTick() {
        var scenes = SceneConfig.create(false, false, ShortcutTileAction.none(),
                List.of(rule("", 0, 0, 0, 2, "")), List.of());
        var base = FusionConfig.defaults().withScenes(scenes);
        var seen = new java.util.ArrayList<Boolean>();
        var runtime = new SceneRuntime(new android.os.Handler(android.os.Looper.getMainLooper()), config -> {
            seen.add(config.doubleRow);
            if (config.doubleRow) throw new IllegalStateException("invalid host layout");
        });
        runtime.configure(RuntimeEnvironment.getApplication(), getClass().getClassLoader(), base);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(120));
        assertEquals(List.of(true, false), seen);
        runtime.configure(RuntimeEnvironment.getApplication(), getClass().getClassLoader(), FusionConfig.defaults());
        assertEquals(List.of(true, false, false), seen);
    }

    @Test public void storedScenesStayAvailableWhenFrozenAndAreNotLostByUnrelatedEdits() throws Exception {
        var base = FusionConfig.defaults().withDoubleRow(true).withFusionPosition(0, 1)
                .withStatusBarHeight(60).withElementPosition(0, 1, 1);
        var rule = new SceneConfig.Rule(SceneConfig.HOME, 0, 0, 0, 3, SceneConfig.Layout.capture(base),
                1 << TelemetryConfig.NET_SPEED, 1 << SceneConfig.WEATHER, "night");
        var preset = new LayoutPresetStore.Preset("night", "夜间", ControlCenterConfig.defaults().withColumns(5), false);
        var scenes = SceneConfig.create(true, true, ShortcutTileAction.app(PLAYER), List.of(rule), List.of(preset));
        FusionConfig source = FusionConfig.defaults().withScenes(scenes).withHideGestureLine(true).withIconScale(110)
                .withFusionChargingIcon(true).withStatusClockSizeSp(16).withShowWeather(true)
                .withControlCenter(ControlCenterConfig.defaults().withEnabled(true)).withRevision(34);
        Context context = new android.content.ContextWrapper(RuntimeEnvironment.getApplication()) {
            @Override public String getPackageName() { return "com.android.systemui"; }
        };
        FusionConfig restored = ConfigurationBackupCodec.decode(ConfigurationBackupCodec.encode(source));
        assertEquals(source.scenes.encoded, restored.scenes.encoded);
        assertTrue(RuntimeConfigCache.write(context, restored));
        FusionConfig cached = FusionConfig.readFromProvider(context, () -> {
            throw new AssertionError("disabled module queried");
        }, true);
        assertNotNull(cached);
        assertEquals(PLAYER, cached.scenes.hold.value());
        assertTrue(cached.scenes.doubleTapLock && cached.scenes.swipeBrightness);
        var applied = cached.scenes.select(new SceneConfig.Environment("com.android.launcher", SceneConfig.HOME, 0, 1))
                .apply(cached);
        assertEquals(SceneConfig.Layout.capture(base), SceneConfig.Layout.capture(applied));
        assertTrue(applied.telemetry.enabled(TelemetryConfig.NET_SPEED));
        assertFalse(applied.showWeather);
        assertEquals(5, applied.controlCenter.columns);
        assertEquals(34, applied.revision);
        assertTrue(cached.showWeather);
        assertEquals("白天", cached.scenes.presetChanged("night", "白天").presets.get("night").name);
        assertTrue(cached.scenes.presetChanged("night", null).rules.get(0).presetId().isEmpty());
    }

    @Test public void fullRuleListSharesItsTwoLargePresetsAcrossFreezeAndBackup() throws Exception {
        String id = ShortcutTileConfig.newId();
        var action = ShortcutTileAction.link("reader://open?search=" + "q".repeat(21500)
                + "#Intent;package=org.example.reader;end", false);
        var binding = new ShortcutTileConfig.Binding("书架", "star", 0xff314678,
                action, action, ShortcutTileAction.none());
        var mode = new ControlCenterLayoutPlan.Mode(4, List.of(
                ControlCenterLayoutPlan.Item.tile(id, 0, 0, 1, 1)));
        var encoded = ControlCenterLayoutPlan.of(mode, mode).encode();
        var panel = ControlCenterConfig.defaults().withEnabled(true)
                .withLayoutPlan(encoded).withLandscapePlan(encoded)
                .withShortcutActions(ShortcutTileConfig.put("", id, binding));
        var presets = List.of(new LayoutPresetStore.Preset("a", "阅读", panel, false),
                new LayoutPresetStore.Preset("b", "通勤", panel, true));
        var rules = new java.util.ArrayList<SceneConfig.Rule>();
        for (int i = 0; i < SceneConfig.MAX_RULES; i++) {
            rules.add(rule("com.example.app" + i, 0, 0, 0, 1, i % 2 == 0 ? "a" : "b"));
        }
        var scenes = SceneConfig.create(false, false, ShortcutTileAction.none(), rules, presets);
        var config = FusionConfig.defaults().withControlCenter(panel).withScenes(scenes);
        assertTrue(scenes.encoded.length() > 80 * 1024);
        assertTrue(FusionConfigStore.encode(config).getBytes(StandardCharsets.UTF_8).length < FusionConfigStore.MAX_BYTES);
        var restored = ConfigurationBackupCodec.decode(ConfigurationBackupCodec.encode(config));
        Context host = RuntimeEnvironment.getApplication();
        assertTrue(RuntimeConfigCache.write(host, restored));
        var cached = RuntimeConfigCache.read(host);
        assertEquals(SceneConfig.MAX_RULES, cached.scenes.rules.size());
        assertEquals(2, cached.scenes.presets.size());
        var active = cached.scenes.select(new SceneConfig.Environment("com.example.app31", "", 12, 1)).apply(cached);
        assertEquals(binding, ShortcutTileConfig.read(active.controlCenter.shortcutActions).get(id));
        assertTrue(ControlCenterLayoutPlan.decode(active.controlCenter.layoutPlan).runtimeUsesCompact(false));
        assertEquals(encoded, active.controlCenter.landscapePlan);
    }

    @Test public void previousCompleteBackupsHaveNoAutomaticRulesOrGestureOverrides() throws Exception {
        FusionConfig previous = FusionConfig.defaults().withDoubleRow(true).withIconScale(112);
        var config = new JSONObject(FusionConfigStore.encode(previous));
        for (String key : previous.toBundle().keySet()) {
            if (key.startsWith("telemetry_adaptive_") || key.equals(FusionConfig.KEY_SCENES)
                    || List.of(ControlCenterConfig.KEY_LANDSCAPE_PLAN, ControlCenterConfig.KEY_LANDSCAPE_SIDES,
                    ControlCenterConfig.KEY_SHORTCUT_ACTIONS, ControlCenterConfig.KEY_COLLAPSE_MEDIA,
                    ControlCenterConfig.KEY_SNAP_GUIDES).contains(key)) config.remove(key);
        }
        FusionConfig loaded = ConfigurationBackupCodec.decode(config.toString().getBytes(StandardCharsets.UTF_8));
        assertTrue(loaded.doubleRow);
        assertEquals(112, loaded.iconScale);
        assertFalse(loaded.scenes.gesturesEnabled());
        assertTrue(loaded.scenes.rules.isEmpty());
        assertEquals(TelemetryConfig.Adaptive.OFF, loaded.telemetry.adaptive);
        config.put(FusionConfig.KEY_SCENES, "broken");
        assertThrows(IOException.class, () -> ConfigurationBackupCodec.decode(config.toString().getBytes(StandardCharsets.UTF_8)));
        assertSame(SceneConfig.DEFAULT, FusionConfigStore.decode(config.toString()).scenes);
    }

    @Test public void gestureEditsAndGuidesAreIndependentOfGridRebinding() {
        FusionConfig before = FusionConfig.defaults();
        RuntimeConfigDiff diff = RuntimeConfigDiff.between(before, before.withScenes(
                SceneConfig.create(true, false, ShortcutTileAction.none(), List.of(), List.of()))
                .withControlCenter(before.controlCenter.withSnapGuides(true)));
        assertFalse(diff.statusBar);
        assertFalse(diff.controlCenter());
        assertTrue(RuntimeConfigDiff.between(before,
                before.withControlCenter(before.controlCenter.withCollapseMedia(true))).controlCenterLayout);
        assertFalse(RuntimeConfigDiff.materialsChanged(before.controlCenter, before.controlCenter.withCollapseMedia(true)));
        assertTrue(RuntimeConfigDiff.materialsChanged(before.controlCenter, before.controlCenter.withBlur(10, 20, 30)));
    }
}
