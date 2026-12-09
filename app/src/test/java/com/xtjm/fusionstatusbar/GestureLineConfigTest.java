package com.xtjm.fusionstatusbar;

import android.os.Bundle;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class GestureLineConfigTest {
    private static final String KEY = "hide_gesture_line";

    @Test public void legacyConfigKeepsTheGestureLineVisible() {
        assertFalse(FusionConfig.fromBundle(new Bundle()).toBundle().getBoolean(KEY));
    }

    @Test public void hidingTheGestureLineSurvivesOtherEditsAndBackup() throws Exception {
        Bundle settings = new Bundle();
        settings.putBoolean(KEY, true);
        FusionConfig edited = FusionConfig.fromBundle(settings)
                .withStatusBarHeight(60)
                .withSystemIconVisibilityMask(0)
                .withRevision(7);
        FusionConfig restored = ConfigurationBackupCodec.decode(ConfigurationBackupCodec.encode(edited));
        assertTrue(restored.toBundle().getBoolean(KEY));
    }
}
