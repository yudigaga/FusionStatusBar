package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.os.Bundle;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static com.xtjm.fusionstatusbar.ControlCenterConfig.KEY_HIDE_EDIT_BUTTON;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class ControlCenterHideEditButtonConfigTest {
    @Test public void settingIsIndependentOfHeaderVisibilityAndLayoutReset() {
        var defaults = ControlCenterConfig.defaults();
        assertFalse(defaults.hideEditButton);
        var hidden = defaults.withHideEditButton(true);
        assertFalse(hidden.enabled);
        assertFalse(hidden.hideDate);
        assertFalse(hidden.hideCarrier);
        String plan = ControlCenterLayoutPlan.blank(4).withItem(false,
                ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 1, 1)).encode();
        var changed = hidden.withEnabled(true).withSpacing(8).withLayoutPlan(plan)
                .withLandscapePlan(plan).withFoldedPlan(false, plan).withFoldedPlan(true, plan)
                .withCollapseMedia(true).withSnapGuides(true).withComponentOrder(ControlCenterComponentSpec.MEDIA)
                .withComponentSide(ControlCenterComponentSpec.MEDIA, "right")
                .withBlur(95, 85, 75).withSurface(ControlCenterSurface.SOFT_GLASS)
                .withRefractionPercent(110).withGlobalBorder(true, 2)
                .withSystemSurfaces(SystemSurfaceConfig.defaults()).withHideDate(true).withHideCarrier(true);
        assertTrue(changed.hideEditButton);
        assertTrue(changed.withHideDate(false).withHideCarrier(false).hideEditButton);
        var cleared = changed.clearCustomization();
        assertFalse(cleared.hasLayoutPlanOverride());
        assertTrue(cleared.hideEditButton);
        var visible = cleared.withHideEditButton(false);
        assertFalse(visible.hideEditButton);
        assertTrue(visible.hideDate);
        assertTrue(visible.hideCarrier);
        assertTrue(ControlCenterEditorSession.sameConfig(changed,
                changed.withHideEditButton(false).withHideEditButton(true)));
    }

    @Test public void draftAndDeviceStorageRoundTripBothSwitchStates() {
        var base = ControlCenterConfig.defaults();
        var hidden = base.withHideEditButton(true);
        var session = new ControlCenterEditorSession(base);
        assertTrue(session.edit(hidden));
        var restored = ControlCenterEditorSession.restore(base, session.serialize());
        assertTrue(restored.draft().hideEditButton);
        assertTrue(restored.undo());
        assertFalse(restored.draft().hideEditButton);
        assertTrue(restored.redo());
        assertTrue(restored.draft().hideEditButton);

        Context context = RuntimeEnvironment.getApplication();
        var prefs = context.getSharedPreferences("edit_button_visibility", Context.MODE_PRIVATE);
        var bundle = new Bundle();
        assertFalse(ControlCenterConfig.fromBundle(bundle).hideEditButton);
        assertFalse(ControlCenterConfig.read(prefs).hideEditButton);
        for (var settings : List.of(hidden, base)) {
            settings.writeTo(bundle);
            assertEquals(settings.hideEditButton, ControlCenterConfig.fromBundle(bundle).hideEditButton);
            var editor = prefs.edit();
            settings.writeTo(editor);
            assertTrue(editor.commit());
            assertEquals(settings.hideEditButton, ControlCenterConfig.read(prefs).hideEditButton);
        }
        assertTrue(RuntimeConfigCache.write(context, FusionConfig.defaults().withControlCenter(hidden)));
        assertTrue(RuntimeConfigCache.read(context).controlCenter.hideEditButton);
    }

    @Test public void olderBackupsDefaultToVisibleAndNewBackupsValidateTheBoolean() throws Exception {
        var panel = ControlCenterConfig.defaults().withHideCarrier(true).withHideEditButton(true);
        byte[] backup = ConfigurationBackupCodec.encode(FusionConfig.defaults().withControlCenter(panel));
        assertTrue(ConfigurationBackupCodec.decode(backup).controlCenter.hideEditButton);
        var document = new JSONObject(new String(backup, StandardCharsets.UTF_8));
        var settings = document.getJSONObject("config");
        settings.remove(KEY_HIDE_EDIT_BUTTON);
        var older = ConfigurationBackupCodec.decode(document.toString().getBytes(StandardCharsets.UTF_8));
        assertTrue(older.controlCenter.hideCarrier);
        assertFalse(older.controlCenter.hideEditButton);
        settings.put(KEY_HIDE_EDIT_BUTTON, "true");
        assertThrows(IOException.class, () ->
                ConfigurationBackupCodec.decode(document.toString().getBytes(StandardCharsets.UTF_8)));
    }

    @Test public void scenePresetsRetainCanonicalDefaultsAndApplyExplicitHiding() throws Exception {
        var base = ControlCenterConfig.defaults().withEnabled(true);
        var hidden = base.withHideEditButton(true);
        var legacy = ConfigurationBackupCodec.configJson(hidden);
        assertTrue(legacy.getBoolean(KEY_HIDE_EDIT_BUTTON));
        legacy.remove(KEY_HIDE_EDIT_BUTTON);
        assertEquals(legacy.toString(), ConfigurationBackupCodec.configJson(base).toString());
        assertFalse(ConfigurationBackupCodec.controlCenterFromJson(legacy).hideEditButton);
        var rule = new SceneConfig.Rule(SceneConfig.HOME, 0, 0, 0, 0, null, 0, 0, "home");
        var env = new SceneConfig.Environment("com.android.launcher", SceneConfig.HOME, 0, 1);
        for (var panel : List.of(base, hidden)) {
            var preset = new LayoutPresetStore.Preset("home", "桌面", panel, false);
            var scenes = SceneConfig.create(false, false, ShortcutTileAction.none(), List.of(rule), List.of(preset));
            assertEquals(panel.hideEditButton, scenes.encoded.contains(KEY_HIDE_EDIT_BUTTON));
            var source = FusionConfig.defaults().withControlCenter(base).withScenes(scenes);
            var loaded = ConfigurationBackupCodec.decode(ConfigurationBackupCodec.encode(source));
            assertEquals(scenes.encoded, loaded.scenes.encoded);
            assertEquals(panel.hideEditButton, loaded.scenes.select(env).apply(loaded).controlCenter.hideEditButton);
        }
    }
}
