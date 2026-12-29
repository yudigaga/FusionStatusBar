package com.xtjm.fusionstatusbar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.IOException;
import java.util.Base64;

import static com.xtjm.fusionstatusbar.ControlCenterFootprint.bit;
import static com.xtjm.fusionstatusbar.ControlCenterFootprint.rectangle;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class ControlCenterInnerCornerRadiusPersistenceTest {
    private static String canvas(int inner, boolean folded) {
        var group = ControlCenterLayoutPlan.Item.group("group:tools", ControlCenterGroupData.empty()
                .add("wifi"), 0, folded ? 0 : 2, 2, 2)
                .withFootprint(2, 2, rectangle(2, 2) ^ bit(1, 1)).withInnerCornerRadius(inner);
        var plan = ControlCenterLayoutPlan.blank(4).withItem(true, group);
        if (!folded) {
            plan = plan.withItem(true, ControlCenterLayoutPlan.Item.component(
                    ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2));
        }
        return plan.forPublication(true).encode();
    }

    @Test public void historyAndBackupsKeepIndependentPortraitAndLandscapeChoices() throws Exception {
        var base = ControlCenterConfig.defaults().withEnabled(true).withCollapseMedia(true)
                .withLayoutPlan(canvas(ControlCenterLayoutPlan.FOLLOW_OUTER_RADIUS, false));
        var changed = base.withLayoutPlan(canvas(0, false)).withFoldedPlan(false, canvas(0, true))
                .withLandscapePlan(canvas(64, false)).withFoldedPlan(true, canvas(64, true));
        var history = new ControlCenterEditorSession(base);
        assertTrue(history.edit(changed));
        var restored = ControlCenterEditorSession.restore(base, history.serialize());
        assertTrue(restored.undo());
        assertTrue(ControlCenterEditorSession.sameConfig(base, restored.draft()));
        assertTrue(restored.redo());
        assertTrue(ControlCenterEditorSession.sameConfig(changed, restored.draft()));
        var preset = ConfigurationBackupCodec.controlCenterFromJson(ConfigurationBackupCodec.configJson(changed));
        assertTrue(ControlCenterEditorSession.sameConfig(changed, preset));
        byte[] backup = ConfigurationBackupCodec.encode(FusionConfig.defaults().withControlCenter(changed));
        var saved = ConfigurationBackupCodec.decode(backup).controlCenter;
        assertTrue(ControlCenterEditorSession.sameConfig(changed, saved));
        for (boolean landscape : new boolean[]{false, true}) {
            var mode = ControlCenterLayoutPlan.decode(saved.planFor(landscape)).compact;
            var folded = ControlCenterFoldedLayout.resolve(mode, saved, landscape, true);
            assertEquals(landscape ? 64 : 0, folded.items.get(0).innerCornerRadius);
        }
    }

    @Test public void invalidInnerRadiusRejectsThePresetIncludingFoldedOverrides() throws Exception {
        String encoded = canvas(0, true);
        byte[] bytes = Base64.getUrlDecoder().decode(encoded.substring(6));
        bytes[bytes.length - 2] = 65;
        String invalid = "CCLP2:" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        for (String key : new String[]{ControlCenterConfig.KEY_LAYOUT_PLAN, ControlCenterConfig.KEY_FOLDED_PLAN}) {
            var preset = ConfigurationBackupCodec.configJson(ControlCenterConfig.defaults()
                    .withLayoutPlan(canvas(0, false))).put(key, invalid);
            assertThrows(IOException.class, () -> ConfigurationBackupCodec.controlCenterFromJson(preset));
        }
    }
}
