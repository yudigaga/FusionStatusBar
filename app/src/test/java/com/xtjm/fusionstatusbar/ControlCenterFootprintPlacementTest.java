package com.xtjm.fusionstatusbar;

import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item;
import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Mode;

import org.junit.Test;

import java.util.List;

import static com.xtjm.fusionstatusbar.ControlCenterFootprint.bit;
import static com.xtjm.fusionstatusbar.ControlCenterFootprint.rectangle;
import static org.junit.Assert.*;

public class ControlCenterFootprintPlacementTest {
    private final Item ring = Item.group("group:tools", ControlCenterGroupData.empty(), 0, 0, 3, 3)
            .withFootprint(3, 3, rectangle(3, 3) ^ bit(1, 1));
    private final Item corner = ring.withFootprint(2, 2, rectangle(2, 2) ^ bit(0, 0));
    private final Item media = Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2);
    private final Item wifi = Item.tile("wifi", 0, 0, 1, 1);

    @Test public void firstFreeSlotCanBeInsideAGroupAndSurvivesSerialization() {
        var mode = new Mode(3, List.of(ring, wifi.withPosition(-1, -1)));
        var initial = ControlCenterLayoutPlan.of(mode, mode);
        var resolved = initial.resolve(false, null);
        assertEquals(List.of("wifi"), resolved.movedIds);
        assertPosition(resolved.mode, "wifi", 1, 1);
        var restored = ControlCenterLayoutPlan.decode(initial.encode());
        assertPosition(restored.regular, "wifi", 1, 1);
        assertEquals(ring.footprint, restored.regular.items.get(0).footprint);
        var blocked = new Mode(3, List.of(ring, wifi.withPosition(2, 1)));
        assertEquals("COLLISION", blocked.validate().get(0).code);
        assertPosition(ControlCenterLayoutPlan.of(blocked, blocked).resolve(false, null).mode,
                "wifi", 1, 1);
    }

    @Test public void aLockedGroupReservesOnlyItsCellsAndALockedTileCanStayInsideAHole() {
        var mode = new Mode(4, List.of(ring.withLocked(true), wifi.withPosition(3, 0)));
        var intoHole = ControlCenterGridPlacement.place(mode, wifi.withPosition(1, 1));
        assertPosition(intoHole, "wifi", 1, 1);
        assertNull(ControlCenterGridPlacement.place(mode, wifi.withPosition(0, 1)));
        var tileLocked = new Mode(4, List.of(ring.withPosition(0, 3),
                wifi.withPosition(1, 1).withLocked(true)));
        assertPosition(ControlCenterGridPlacement.place(tileLocked, ring), ring.id, 0, 0);
        assertNull(ControlCenterGridPlacement.place(tileLocked, ring.withPosition(1, 0)));
    }

    @Test public void foldingReusesEachReleasedCellIncludingAnInsetFirstRow() {
        var fixed = Item.tile("bt", 1, 2, 1, 1).withLocked(true);
        var mode = new Mode(4, List.of(media, wifi.withPosition(0, 2),
                corner.withPosition(1, 2), fixed, Item.tile("mute", 3, 2, 1, 1),
                Item.tile("flashlight", 3, 3, 1, 1)));
        assertTrue(mode.validate().isEmpty());
        var folded = ControlCenterMediaLayout.folded(mode);
        assertPosition(folded, "wifi", 0, 0);
        assertPosition(folded, corner.id, 0, 0);
        assertPosition(folded, "bt", 1, 2);
        assertPosition(folded, "mute", 0, 2);
        assertPosition(folded, "flashlight", 2, 2);
    }

    @Test public void foldedSwapsDistinguishTheTileAndTheLockedGroupAtTheSameOrigin() {
        var bt = Item.tile("bt", 3, 1, 1, 1);
        var manual = new Mode(4, List.of(wifi, corner.withLocked(true), bt));
        var swapped = ControlCenterFoldedLayout.move(manual, "bt", 0, 0);
        assertPosition(swapped, corner.id, 0, 0);
        assertPosition(swapped, "wifi", 3, 1);
        assertPosition(swapped, "bt", 0, 0);
        assertNull(ControlCenterFoldedLayout.move(manual, "bt", 1, 0));
        var withoutTile = new Mode(4, List.of(bt, corner.withLocked(true)));
        assertPosition(ControlCenterFoldedLayout.move(withoutTile, "bt", 0, 0), "bt", 0, 0);
    }

    @Test public void aChangedOutlineDoesNotDisplaceTheManualTileInAnOldCutout() {
        var manual = new Mode(4, List.of(corner, wifi));
        var settings = ControlCenterFoldedLayout.save(ControlCenterConfig.defaults(), false, false, manual);
        var flipped = corner.withFootprint(2, 2, rectangle(2, 2) ^ bit(1, 1));
        var source = new Mode(4, List.of(media, flipped.withPosition(0, 2),
                wifi.withPosition(2, 2), Item.tile("bt", 0, 0, 1, 1).withHidden(true)));
        var result = ControlCenterFoldedLayout.resolve(source, settings, false, false);
        assertEquals(2, result.items.size());
        assertPosition(result, "wifi", 0, 0);
        assertPosition(result, flipped.id, 1, 0);
        assertEquals(flipped.footprint, result.items.get(1).footprint);
    }

    private static void assertPosition(Mode mode, String id, int x, int y) {
        assertNotNull(mode);
        assertTrue(mode.validate().isEmpty());
        var item = mode.items.stream().filter(candidate -> candidate.id.equals(id)).findFirst().orElseThrow();
        assertEquals(id, x, item.x);
        assertEquals(id, y, item.y);
    }
}
