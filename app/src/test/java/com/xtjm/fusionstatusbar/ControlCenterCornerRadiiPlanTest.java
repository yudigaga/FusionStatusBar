package com.xtjm.fusionstatusbar;

import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item;
import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Mode;
import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Shape;

import org.junit.Test;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.xtjm.fusionstatusbar.ControlCenterCorners.key;
import static com.xtjm.fusionstatusbar.ControlCenterFootprint.bit;
import static com.xtjm.fusionstatusbar.ControlCenterFootprint.rectangle;
import static org.junit.Assert.*;

public class ControlCenterCornerRadiiPlanTest {
    private final Item group = Item.group("group:tools", ControlCenterGroupData.empty().add("wifi"),
            1, 2, 2, 2);
    private final Item elbow = group.withFootprint(2, 2, rectangle(2, 2) ^ bit(1, 1));
    private final int outer = key(0, 0, 3, false);
    private final int inner = key(1, 1, 2, true);

    @Test public void clearingOverridesRestoresExactPreviousLayoutBytes() {
        for (String fixture : List.of(
                "CCLP2:Q0NMUAYEAAEDAAAcAAAAAAEAAgICAAtncm91cDp0b29scwAAAAEBAQAEd2lmaQAADAwBZAQAAAA",
                "CCLP2:Q0NMUAcEAAEDAAAcAAAAAAEAAgICAAtncm91cDp0b29scwAAAAEBAQAEd2lmaQAADAwBZAAAAAAAAABDBAAAAA",
                "CCLP2:Q0NMUAgEAAEDAAAcAAAAAAEAAgICAAtncm91cDp0b29scwAAAAEBAQAEd2lmaQAADAwBZAAAAAAAAABDDQQAAAA")) {
            var legacy = ControlCenterLayoutPlan.decode(fixture);
            var original = legacy.regular.items.get(0);
            assertTrue(original.cornerRadii.isEmpty());
            assertEquals(fixture, legacy.encode());
            var edited = original.withCornerRadii(Map.of(outer, 0));
            var saved = legacy.withItem(false, edited).encode();
            assertEquals(9, bytes(saved)[4]);
            var decoded = ControlCenterLayoutPlan.decode(saved);
            var current = decoded.regular.items.get(0);
            assertEquals(Map.of(outer, 0), current.cornerRadii);
            assertEquals(fixture, decoded.withItem(false, current.withCornerRadii(Map.of())).encode());
        }
    }

    @Test public void bothModesSupportIndependentDefaultsAndExplicitValuesInCanonicalOrder() {
        var radii = new LinkedHashMap<Integer, Integer>();
        radii.put(inner, 64);
        radii.put(outer, 0);
        var custom = elbow.withCornerRadii(radii);
        var manual = Item.group("group:other", ControlCenterGroupData.empty(), 0, 0, 2, 2)
                .withFootprint(2, 2, elbow.footprint).withInnerCornerRadius(22);
        for (boolean compact : new boolean[]{false, true}) {
            var plan = ControlCenterLayoutPlan.blank(4).withItem(!compact, group)
                    .withItem(compact, manual).withItem(compact, custom).forPublication(compact);
            String encoded = plan.encode();
            assertEquals(9, bytes(encoded)[4]);
            var decoded = ControlCenterLayoutPlan.decode(encoded);
            assertEquals(encoded, decoded.encode());
            assertTrue(decoded.mode(!compact).items.get(0).cornerRadii.isEmpty());
            var active = decoded.resolveForRuntime(!compact, List.of()).items;
            assertEquals(22, active.get(0).innerCornerRadius);
            assertTrue(active.get(0).cornerRadii.isEmpty());
            assertEquals(List.of(outer, inner), List.copyOf(active.get(1).cornerRadii.keySet()));
            assertEquals(radii, active.get(1).cornerRadii);
            assertEquals(8, bytes(plan.withItem(compact, elbow).encode())[4]);
        }
    }

    @Test public void decoderRejectsDuplicatesInvalidTurnsUnsupportedShapesAndDamagedRecords() {
        var edited = elbow.withCornerRadii(Map.of(outer, 0, inner, 64));
        byte[] valid = bytes(ControlCenterLayoutPlan.blank(4).withItem(true, edited).encode());
        int count = valid.length - 8;
        assertEquals(2, valid[count]);
        for (int invalid : new int[]{outer, key(1, 1, 2, false), key(1, 1, 3, true), 65535}) {
            byte[] damaged = valid.clone();
            ByteBuffer.wrap(damaged).putShort(count + 4, (short) invalid);
            assertNull(decode(damaged));
        }
        byte[] badRadius = valid.clone();
        badRadius[count + 3] = 65;
        assertNull(decode(badRadius));
        byte[] badCount = valid.clone();
        badCount[count] = (byte) 255;
        assertNull(decode(badCount));
        byte[] badShape = valid.clone();
        badShape[13] = (byte) Shape.CAPSULE.ordinal();
        assertNull(decode(badShape));
        assertNull(decode(Arrays.copyOf(valid, valid.length - 2)));
    }

    @Test public void foldedPositionsDoNotReplaceCurrentPerCornerStyles() {
        var media = Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2);
        var current = elbow.withCornerRadii(Map.of(outer, 21, inner, 0));
        var mode = new Mode(4, List.of(media, current));
        var folded = ControlCenterMediaLayout.folded(mode);
        assertEquals(current.cornerRadii, folded.items.get(0).cornerRadii);
        var saved = elbow.withCornerRadii(Map.of(inner, 23)).withPosition(2, 3);
        var settings = ControlCenterFoldedLayout.save(ControlCenterConfig.defaults(), false, false,
                new Mode(4, List.of(saved)));
        var restored = ControlCenterFoldedLayout.resolve(mode, settings, false, false).items.get(0);
        assertEquals(2, restored.x);
        assertEquals(3, restored.y);
        assertEquals(current.cornerRadii, restored.cornerRadii);
    }

    private static byte[] bytes(String encoded) {
        return Base64.getUrlDecoder().decode(encoded.substring(6));
    }

    private static ControlCenterLayoutPlan decode(byte[] bytes) {
        return ControlCenterLayoutPlan.decode("CCLP2:" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
    }
}
