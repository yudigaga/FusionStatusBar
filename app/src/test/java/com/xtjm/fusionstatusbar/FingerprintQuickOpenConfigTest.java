package com.xtjm.fusionstatusbar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import java.util.Collections;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class FingerprintQuickOpenConfigTest {
    private static final String LINK = "intent:#Intent;component=com.example.first/.Main;end";

    @Test public void preservesSlotPositionsAndOptionalLaunchDetails() {
        var config = new FingerprintQuickOpenConfig(true, List.of(
                FingerprintQuickOpenConfig.Entry.EMPTY,
                new FingerprintQuickOpenConfig.Entry(LINK, "乘车码", "cG5n")));

        assertEquals(config, FingerprintQuickOpenConfig.decode(config.encode()));
        assertEquals("com.example.first", config.entries().get(1).packageName());
    }

    @Test public void storesValidEntriesAndKeepsThemAfterInvalidUpdates() {
        Context context = RuntimeEnvironment.getApplication();
        assertFalse(FingerprintQuickOpenConfig.read(context).enabled());

        var valid = new FingerprintQuickOpenConfig(true, List.of(
                new FingerprintQuickOpenConfig.Entry(LINK, "", "")));
        var invalid = new FingerprintQuickOpenConfig(true, List.of(
                new FingerprintQuickOpenConfig.Entry("intent://open", "", "")));

        assertTrue(valid.save(context));
        assertFalse(invalid.save(context));
        assertEquals(valid, FingerprintQuickOpenConfig.read(context));
    }

    @Test public void loadsPreviouslySavedIntentSlots() {
        String saved = "{\"enabled\":true,\"entries\":[{\"package\":\"com.example.first\","
                + "\"activity\":\"\",\"uri\":\"" + LINK + "\",\"label\":\"Scan\",\"icon\":\"\"}]}";

        assertEquals(new FingerprintQuickOpenConfig(true, List.of(
                new FingerprintQuickOpenConfig.Entry(LINK, "Scan", ""))),
                FingerprintQuickOpenConfig.decode(saved));
    }

    @Test public void keepsExistingPrivatePageOptInsWhenSavingRootChoices() {
        String saved = "{\"enabled\":true,\"entries\":[{\"uri\":\"" + LINK
                + "\",\"label\":\"行程\",\"allowPrivate\":true}]}";
        var restored = FingerprintQuickOpenConfig.decode(saved);
        assertTrue(restored.entries().get(0).useRoot());
        assertEquals(restored, FingerprintQuickOpenConfig.decode(restored.encode()));
    }

    @Test public void restoresTimingAndKeepsValidSlotsIfTimingIsOutOfRange() {
        var slots = List.of(new FingerprintQuickOpenConfig.Entry(
                "#Intent;component=com.example.first/.Main;end", "Scan", ""));
        var value = new FingerprintQuickOpenConfig(true, slots, 400, 600);
        assertEquals(value, FingerprintQuickOpenConfig.decode(value.encode()));
        String invalid = value.encode().replace("\"showDelayMs\":400", "\"showDelayMs\":-1")
                .replace("\"expandDurationMs\":600", "\"expandDurationMs\":601");
        assertEquals(new FingerprintQuickOpenConfig(true, slots), FingerprintQuickOpenConfig.decode(invalid));
    }

    @Test public void mapsNativeSlotsToTheClosestPreviewPositions() {
        assertEquals(2, FingerprintQuickOpenConfig.previewSlotForNative(0, 1));
        assertEquals(1, FingerprintQuickOpenConfig.previewSlotForNative(0, 3));
        assertEquals(2, FingerprintQuickOpenConfig.previewSlotForNative(1, 3));
        assertEquals(3, FingerprintQuickOpenConfig.previewSlotForNative(2, 3));
        assertEquals(4, FingerprintQuickOpenConfig.previewSlotForNative(4, 5));
    }

    @Test public void rejectsOversizedOrMalformedUpdates() {
        var entry = new FingerprintQuickOpenConfig.Entry(LINK, "", "");
        var tooMany = new FingerprintQuickOpenConfig(true,
                Collections.nCopies(FingerprintQuickOpenConfig.MAX_ENTRIES + 1, entry));

        assertNull(FingerprintQuickOpenConfig.decode(tooMany.encode()));
        assertNull(FingerprintQuickOpenConfig.decode("{\"enabled\":true,\"entries\":[{}]}"));
        assertNull(FingerprintQuickOpenConfig.decode("{\"enabled\":\"true\",\"entries\":[]}"));
    }

}
