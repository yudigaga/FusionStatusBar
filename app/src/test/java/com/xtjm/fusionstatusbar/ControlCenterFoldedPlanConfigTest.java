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

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class ControlCenterFoldedPlanConfigTest {
    private static ControlCenterConfig panel() {
        var mode = new ControlCenterLayoutPlan.Mode(4, List.of(
                ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2),
                ControlCenterLayoutPlan.Item.tile("bt", 0, 2, 1, 1)));
        var plan = ControlCenterLayoutPlan.of(mode, mode).forPublication(false);
        return ControlCenterConfig.defaults().withEnabled(true).withLayoutPlan(plan.encode())
                .withCollapseMedia(true);
    }

    private static String positions(boolean compact, int column) {
        return ControlCenterLayoutPlan.blank(4).withItem(compact,
                ControlCenterLayoutPlan.Item.tile("bt", column, 0, 1, 1)).encode();
    }

    @Test public void automaticModeAndLandscapeInheritanceAreIndependentOfPlayback() {
        var base = panel();
        assertTrue(base.foldedPlanFor(false).isEmpty());
        String portrait = positions(false, 1);
        var shared = base.withFoldedPlan(false, portrait);
        assertEquals(portrait, shared.foldedPlanFor(true));
        assertTrue(ControlCenterLayoutPlan.decode(shared.foldedPlan).compact.items.isEmpty());

        var independent = shared.withLandscapePlan(base.layoutPlan);
        assertTrue(independent.foldedPlanFor(true).isEmpty());
        String landscape = positions(true, 2);
        var edited = independent.withFoldedPlan(true, landscape)
                .withCollapseMedia(false).withSpacing(8).withCollapseMedia(true);
        assertEquals(landscape, edited.foldedPlanFor(true));
        assertEquals(portrait, edited.foldedPlanFor(false));
        assertEquals(base.layoutPlan, edited.layoutPlan);
        assertEquals(base.layoutPlan, edited.landscapePlan);
        var merged = edited.withLandscapePlan("");
        assertTrue(merged.landscapeFoldedPlan.isEmpty());
        assertEquals(portrait, merged.foldedPlanFor(true));
        var automatic = merged.withFoldedPlan(false, ControlCenterLayoutPlan.blank(4).encode());
        assertTrue(automatic.foldedPlan.isEmpty());
        assertTrue(automatic.foldedPlanFor(true).isEmpty());
    }

    @Test public void manualPositionsSurviveDraftHistoryAndPublicationStorage() throws Exception {
        var base = panel();
        var settings = base.withLandscapePlan(base.layoutPlan)
                .withFoldedPlan(false, positions(false, 3)).withFoldedPlan(true, positions(false, 2));
        var session = new ControlCenterEditorSession(base);
        session.edit(settings);
        session.edit(settings.withFoldedPlan(false, ""));
        var restored = ControlCenterEditorSession.restore(base, session.serialize());
        assertTrue(restored.undo());
        assertTrue(ControlCenterEditorSession.sameConfig(settings, restored.draft()));
        assertTrue(restored.redo());
        assertTrue(restored.draft().foldedPlan.isEmpty());
        assertEquals(settings.landscapeFoldedPlan, restored.draft().landscapeFoldedPlan);

        Bundle values = new Bundle();
        settings.writeTo(values);
        assertTrue(ControlCenterEditorSession.sameConfig(settings, ControlCenterConfig.fromBundle(values)));
        Context context = RuntimeEnvironment.getApplication();
        var prefs = context.getSharedPreferences("folded_plan", Context.MODE_PRIVATE);
        var editor = prefs.edit();
        settings.writeTo(editor);
        assertTrue(editor.commit());
        assertTrue(ControlCenterEditorSession.sameConfig(settings, ControlCenterConfig.read(prefs)));
        var preset = ConfigurationBackupCodec.controlCenterFromJson(ConfigurationBackupCodec.configJson(settings));
        assertTrue(ControlCenterEditorSession.sameConfig(settings, preset));
        var full = FusionConfig.defaults().withControlCenter(settings);
        var loaded = ConfigurationBackupCodec.decode(ConfigurationBackupCodec.encode(full));
        assertTrue(RuntimeConfigCache.write(context, loaded));
        assertTrue(ControlCenterEditorSession.sameConfig(settings, RuntimeConfigCache.read(context).controlCenter));
    }

    @Test public void olderBackupsKeepAutomaticPlacementAndRejectCorruptOverrides() throws Exception {
        var base = panel();
        var preset = ConfigurationBackupCodec.configJson(base);
        assertFalse(preset.has(ControlCenterConfig.KEY_FOLDED_PLAN));
        assertFalse(preset.has(ControlCenterConfig.KEY_LANDSCAPE_FOLDED_PLAN));
        var backup = new JSONObject(FusionConfigStore.encode(FusionConfig.defaults().withControlCenter(base)));
        backup.remove(ControlCenterConfig.KEY_FOLDED_PLAN);
        backup.remove(ControlCenterConfig.KEY_LANDSCAPE_FOLDED_PLAN);
        var loaded = ConfigurationBackupCodec.decode(backup.toString().getBytes(StandardCharsets.UTF_8));
        assertTrue(ControlCenterEditorSession.sameConfig(base, loaded.controlCenter));
        preset.put(ControlCenterConfig.KEY_FOLDED_PLAN, "broken");
        assertThrows(IOException.class, () -> ConfigurationBackupCodec.controlCenterFromJson(preset));
        backup.put(ControlCenterConfig.KEY_LANDSCAPE_PLAN, base.layoutPlan);
        backup.put(ControlCenterConfig.KEY_LANDSCAPE_FOLDED_PLAN, "broken");
        assertThrows(IOException.class, () -> ConfigurationBackupCodec.decode(
                backup.toString().getBytes(StandardCharsets.UTF_8)));
    }

    @Test public void movingEitherFoldedCanvasInvalidatesOnlyLayout() {
        var base = panel();
        var settings = base.withLandscapePlan(base.layoutPlan);
        var before = FusionConfig.defaults().withControlCenter(settings);
        for (boolean horizontal : new boolean[]{false, true}) {
            var after = before.withControlCenter(settings.withFoldedPlan(horizontal, positions(false, 2)));
            var changes = RuntimeConfigDiff.between(before, after);
            assertTrue(changes.controlCenterLayout);
            assertFalse(changes.controlCenterMaterials);
            assertFalse(changes.statusBar);
        }
    }
}
