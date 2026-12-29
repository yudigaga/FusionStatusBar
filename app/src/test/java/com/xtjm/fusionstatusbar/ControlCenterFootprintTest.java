package com.xtjm.fusionstatusbar;

import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item;
import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Mode;

import org.junit.Test;

import java.nio.ByteBuffer;
import java.util.Base64;
import java.util.List;

import static com.xtjm.fusionstatusbar.ControlCenterFootprint.bit;
import static com.xtjm.fusionstatusbar.ControlCenterFootprint.rectangle;
import static com.xtjm.fusionstatusbar.ControlCenterFootprint.valid;
import static org.junit.Assert.*;

public class ControlCenterFootprintTest {
    private static final long RING = rectangle(3, 3) ^ bit(1, 1);
    private final Item group = Item.group("group:tools", ControlCenterGroupData.empty().add("wifi"),
            1, 2, 2, 2);

    @Test public void fixedStrideAllowsConnectedHolesAndAllSixRows() {
        assertEquals(1L << 35, bit(5, 5));
        assertEquals((1L << 36) - 1, rectangle(6, 6));
        assertTrue(valid(1, 1, 0));
        assertTrue(valid(6, 6, rectangle(6, 6) ^ bit(4, 4)));
        assertTrue(valid(3, 3, RING));
        assertFalse(valid(0, 1, 0));
        assertFalse(valid(1, 7, 0));
        assertFalse(valid(3, 3, RING | bit(3, 1)));
        assertFalse(valid(3, 3, RING | Long.MIN_VALUE));
        assertFalse(valid(3, 3, rectangle(2, 3)));
        assertFalse(valid(3, 3, rectangle(3, 2) << 6));
        assertFalse(valid(2, 2, bit(0, 0) | bit(1, 1)));
        assertFalse(valid(6, 2, bit(5, 0) | bit(0, 1)));
    }

    @Test public void geometrySurvivesAllItemCopiesAndExplicitlyReturnsToARectangle() {
        var edited = group.withShape(ControlCenterLayoutPlan.Shape.CAPSULE, 17)
                .withFootprint(3, 3, RING);
        assertEquals(ControlCenterLayoutPlan.Shape.RECTANGLE, edited.shape);
        assertEquals(17, edited.cornerRadius);
        var copy = edited.withPosition(0, 1).withSize(3, 3)
                .withDirection(ControlCenterLayoutPlan.Direction.VERTICAL)
                .withGroup(edited.group.add("bt")).withLocked(true).withHidden(true)
                .withZIndex(5).withShape(ControlCenterLayoutPlan.Shape.RECTANGLE, 12);
        assertEquals(RING, copy.footprint);
        assertTrue(copy.occupies(2, 1));
        assertFalse(copy.occupies(1, 1));
        assertFalse(copy.occupies(-1, 1));
        assertFalse(copy.occupies(0, 3));
        assertEquals(3, copy.withSize(2, 2).width);
        var restored = copy.withFootprint(2, 2, rectangle(2, 2));
        assertEquals(0L, restored.footprint);
        assertTrue(restored.occupies(1, 1));
        assertEquals(12, restored.cornerRadius);
        assertEquals(2, restored.width);
        assertThrows(IllegalArgumentException.class, () -> group.withFootprint(3, 3, bit(1, 1)));
        assertThrows(IllegalArgumentException.class, () -> group.withFootprint(7, 2, 0));
        assertThrows(IllegalStateException.class, () ->
                Item.tile("wifi", 0, 0, 3, 3).withFootprint(3, 3, RING));
    }

    @Test public void rectangularGroupKeepsItsVersionSixEncoding() {
        String fixture = "CCLP2:Q0NMUAYEAAEDAAAcAAAAAAEAAgICAAtncm91cDp0b29scwAAAAEBAQAEd2lmaQAADAwBZAQAAAA";
        assertEquals(fixture, ControlCenterLayoutPlan.blank(4).withItem(false, group).encode());
        var plan = ControlCenterLayoutPlan.decode(fixture);
        assertEquals(0L, plan.regular.items.get(0).footprint);
        assertEquals(fixture, plan.encode());
    }

    @Test public void mixedModesRoundTripAndRejectAnInvalidStoredMask() {
        var ring = group.withFootprint(3, 3, RING).withLocked(true);
        String encoded = ControlCenterLayoutPlan.blank(4).withItem(false, group)
                .withItem(true, ring).forPublication(true).encode();
        var plan = ControlCenterLayoutPlan.decode(encoded);
        assertEquals(0L, plan.regular.items.get(0).footprint);
        var active = plan.runtimeMode(false).items.get(0);
        assertEquals(RING, active.footprint);
        assertEquals(ring.group, active.group);
        assertTrue(active.locked);
        assertEquals(encoded, ControlCenterLayoutPlan.normalize(encoded));
        var filtered = plan.resolveVisible(true, List.of()).items.get(0);
        assertTrue(filtered.group.members.isEmpty());
        assertEquals(RING, filtered.footprint);
        byte[] bytes = Base64.getUrlDecoder().decode(encoded.substring(6));
        assertEquals(7, bytes[4]);
        ByteBuffer.wrap(bytes).putLong(bytes.length - 9, bit(0, 0) | bit(2, 2));
        assertNull(ControlCenterLayoutPlan.decode(
                "CCLP2:" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)));
    }

    @Test public void narrowingTheCanvasKeepsTheEntireFootprintAndRepositionsIt() {
        long cells = rectangle(5, 2) ^ bit(3, 1);
        var original = new Mode(6, List.of(group.withFootprint(5, 2, cells)));
        var narrow = original.withColumns(3);
        assertEquals(5, original.minimumColumns());
        assertEquals(5, narrow.columns);
        var result = ControlCenterLayoutPlan.of(narrow, narrow).resolve(false, null).mode;
        assertTrue(result.validate().isEmpty());
        assertEquals(0, result.items.get(0).x);
        assertEquals(cells, result.items.get(0).footprint);
        assertEquals(1, original.items.get(0).x);
        assertEquals(3, new Mode(6, List.of(group.withSize(6, 2))).minimumColumns());
    }
}
