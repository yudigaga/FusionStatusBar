package com.xtjm.fusionstatusbar;

import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item;
import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Mode;

import org.junit.Test;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

import static com.xtjm.fusionstatusbar.ControlCenterFootprint.bit;
import static com.xtjm.fusionstatusbar.ControlCenterFootprint.rectangle;
import static com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.FOLLOW_OUTER_RADIUS;
import static org.junit.Assert.*;

public class ControlCenterInnerCornerRadiusPlanTest {
    private final Item group = Item.group("group:tools", ControlCenterGroupData.empty().add("wifi"),
            1, 2, 2, 2);
    private final Item elbow = group.withFootprint(2, 2, rectangle(2, 2) ^ bit(1, 1));

    @Test public void existingRectangleAndFootprintBytesAreStableWithFollowEnabled() {
        String v6 = "CCLP2:Q0NMUAYEAAEDAAAcAAAAAAEAAgICAAtncm91cDp0b29scwAAAAEBAQAEd2lmaQAADAwBZAQAAAA";
        String v7 = "CCLP2:Q0NMUAcEAAEDAAAcAAAAAAEAAgICAAtncm91cDp0b29scwAAAAEBAQAEd2lmaQAADAwBZAAAAAAAAABDBAAAAA";
        for (String encoded : List.of(v6, v7)) {
            var plan = ControlCenterLayoutPlan.decode(encoded);
            assertEquals(FOLLOW_OUTER_RADIUS, plan.regular.items.get(0).innerCornerRadius);
            assertEquals(encoded, plan.encode());
        }
        var restored = elbow.withInnerCornerRadius(0).withInnerCornerRadius(FOLLOW_OUTER_RADIUS);
        assertEquals(v7, ControlCenterLayoutPlan.blank(4).withItem(false, restored).encode());
        assertEquals(v6, ControlCenterLayoutPlan.blank(4).withItem(false,
                elbow.withInnerCornerRadius(12).withFootprint(2, 2, 0)).encode());
    }

    @Test public void itemCopiesKeepIndependentInnerRadiusUntilReturningToARectangle() {
        var item = elbow.withInnerCornerRadius(0).withShape(ControlCenterLayoutPlan.Shape.RECTANGLE, 37)
                .withPosition(0, 0).withSize(2, 2).withDirection(ControlCenterLayoutPlan.Direction.VERTICAL)
                .withGroup(elbow.group.add("bt")).withHidden(true).withLocked(true).withZIndex(5)
                .withFootprint(3, 3, rectangle(3, 3) ^ bit(1, 1));
        assertEquals(0, item.innerCornerRadius);
        assertEquals(37, item.cornerRadius);
        assertEquals(FOLLOW_OUTER_RADIUS, item.withFootprint(3, 3, 0).innerCornerRadius);
        var rectangle = item.withFootprint(3, 3, rectangle(3, 3));
        assertEquals(FOLLOW_OUTER_RADIUS, rectangle.innerCornerRadius);
        assertEquals(37, rectangle.cornerRadius);
        assertEquals(FOLLOW_OUTER_RADIUS, rectangle.withFootprint(2, 2, elbow.footprint).innerCornerRadius);
        assertThrows(IllegalArgumentException.class, () -> group.withInnerCornerRadius(0));
        assertThrows(IllegalArgumentException.class, () ->
                Item.tile("wifi", 0, 0, 1, 1).withInnerCornerRadius(12));
        assertThrows(IllegalArgumentException.class, () -> elbow.withInnerCornerRadius(-2));
        assertThrows(IllegalArgumentException.class, () -> elbow.withInnerCornerRadius(65));
    }

    @Test public void eitherCanvasCanSelectTheNewEncodingIncludingExplicitZero() {
        for (boolean compact : new boolean[]{false, true}) {
            for (int inner : new int[]{0, 17, 64}) {
                var automatic = Item.group("group:auto", ControlCenterGroupData.empty(), 0, 0, 2, 2)
                        .withFootprint(2, 2, elbow.footprint);
                String encoded = ControlCenterLayoutPlan.blank(4)
                        .withItem(!compact, group).withItem(compact, automatic)
                        .withItem(compact, elbow.withInnerCornerRadius(inner)).forPublication(compact).encode();
                assertEquals(8, Base64.getUrlDecoder().decode(encoded.substring(6))[4]);
                var plan = ControlCenterLayoutPlan.decode(encoded);
                assertEquals(encoded, plan.encode());
                assertEquals(FOLLOW_OUTER_RADIUS, plan.mode(!compact).items.get(0).innerCornerRadius);
                var active = plan.resolveForRuntime(!compact, List.of()).items;
                assertEquals(FOLLOW_OUTER_RADIUS, active.get(0).innerCornerRadius);
                assertEquals(inner, active.get(1).innerCornerRadius);
                assertEquals(28, active.get(1).cornerRadius);
            }
        }
    }

    @Test public void corruptRadiiAndManualValuesWithoutACutoutAreRejected() {
        String encoded = ControlCenterLayoutPlan.blank(4).withItem(true, elbow.withInnerCornerRadius(0)).encode();
        byte[] bytes = Base64.getUrlDecoder().decode(encoded.substring(6));
        for (int value : new int[]{-128, -2, 65, 127}) {
            byte[] invalid = bytes.clone();
            invalid[invalid.length - 2] = (byte) value;
            assertNull(decode(invalid));
        }
        for (long mask : new long[]{0, rectangle(2, 2)}) {
            byte[] invalid = bytes.clone();
            ByteBuffer.wrap(invalid).putLong(invalid.length - 10, mask);
            assertNull(decode(invalid));
        }
        assertNull(decode(Arrays.copyOf(bytes, bytes.length - 2)));
    }

    @Test public void automaticAndManualFoldingUseTheLiveGroupStyle() {
        var media = Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2);
        var source = new Mode(4, List.of(media, elbow.withInnerCornerRadius(0)));
        var automatic = ControlCenterMediaLayout.folded(source).items.get(0);
        assertEquals(0, automatic.y);
        assertEquals(0, automatic.innerCornerRadius);
        var manual = new Mode(4, List.of(automatic.withPosition(2, 1)));
        var settings = ControlCenterFoldedLayout.save(ControlCenterConfig.defaults(), false, false, manual);
        assertEquals(0, ControlCenterLayoutPlan.decode(settings.foldedPlan).regular.items.get(0).innerCornerRadius);
        var changed = new Mode(4, List.of(media, elbow.withInnerCornerRadius(64)));
        var resolved = ControlCenterFoldedLayout.resolve(changed, settings, false, false).items.get(0);
        assertEquals(2, resolved.x);
        assertEquals(1, resolved.y);
        assertEquals(64, resolved.innerCornerRadius);
    }

    private static ControlCenterLayoutPlan decode(byte[] bytes) {
        return ControlCenterLayoutPlan.decode("CCLP2:" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
    }
}
