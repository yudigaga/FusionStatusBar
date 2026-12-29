package com.xtjm.fusionstatusbar;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class ControlCenterMediaLayoutTest {
    @Test public void shortensOnlyTheThreeCellCardNeededToCloseARow() {
        var first = ControlCenterLayoutPlan.Item.tile("wifi", 0, 2, 3, 1);
        var second = ControlCenterLayoutPlan.Item.tile("cell", 0, 3, 3, 1);
        var source = fourColumns(first, tile("bt", 3, 2), second, tile("mute", 3, 3));
        var folded = ControlCenterMediaLayout.folded(source);
        assertTrue(folded.validate().isEmpty());
        assertEquals(2, assertPosition(folded, "wifi", 0, 0).width);
        assertPosition(folded, "bt", 0, 1);
        assertPosition(folded, "mute", 1, 1);
        assertEquals(3, assertPosition(folded, "cell", 0, 2).width);
        assertEquals(3, assertPosition(source, "wifi", 0, 2).width);
        assertEquals(3, assertPosition(source, "cell", 0, 3).width);
    }

    @Test public void aFullRowOfSmallTilesCanFillTheGapWithoutShrinkingTheCard() {
        var card = ControlCenterLayoutPlan.Item.tile("wifi", 0, 2, 3, 1);
        var source = fourColumns(card, tile("bt", 3, 2), tile("a", 0, 3), tile("b", 1, 3),
                tile("c", 2, 3), tile("d", 3, 3));
        var folded = ControlCenterMediaLayout.folded(source);
        assertTrue(folded.validate().isEmpty());
        assertEquals(3, assertPosition(folded, "wifi", 0, 2).width);
        assertPosition(folded, "d", 3, 2);
    }

    @Test public void laterShortcutsCanFinishTheRowAfterJustOneCardShortens() {
        var first = ControlCenterLayoutPlan.Item.tile("wifi", 0, 2, 3, 1);
        var second = ControlCenterLayoutPlan.Item.tile("cell", 0, 3, 3, 1);
        var source = fourColumns(first, second, tile("bt", 0, 4), tile("mute", 1, 4));
        var folded = ControlCenterMediaLayout.folded(source);
        assertTrue(folded.validate().isEmpty());
        assertEquals(2, assertPosition(folded, "wifi", 0, 0).width);
        assertEquals(3, assertPosition(folded, "cell", 0, 2).width);
        assertPosition(folded, "bt", 0, 1);
        assertPosition(folded, "mute", 1, 1);
    }

    @Test public void complementaryTilesKeepAWideCardAtFullWidth() {
        var group = ControlCenterLayoutPlan.Item.group("group:tools", ControlCenterGroupData.empty(),
                1, 2, 2, 2).withFootprint(2, 2, 67L).withCornerRadii(
                        java.util.Map.of(ControlCenterCorners.key(0, 0, 3, false), 21));
        var wide = ControlCenterLayoutPlan.Item.tile("wifi", 0, 4, 3, 1);
        var folded = ControlCenterMediaLayout.folded(fourColumns(tile("bt", 0, 2), group, wide));
        assertTrue(folded.validate().isEmpty());
        var moved = assertPosition(folded, group.id, 0, 0);
        assertEquals(group.footprint, moved.footprint);
        assertEquals(group.cornerRadii, moved.cornerRadii);
        assertPosition(folded, "bt", 1, 1);
        assertEquals(3, assertPosition(folded, "wifi", 0, 2).width);
    }

    @Test public void aCardCanShortenIntoTheRightmostTwoCellsButNeverIntoOne() {
        var media = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA, 2, 0, 2, 1);
        var card = ControlCenterLayoutPlan.Item.tile("wifi", 1, 1, 3, 1);
        var mode = new ControlCenterLayoutPlan.Mode(4, List.of(media, card));
        var compact = ControlCenterMediaLayout.folded(mode);
        assertEquals(2, assertPosition(compact, "wifi", 2, 0).width);
        var narrow = mode.withItems(List.of(media.withSize(1, 1), card));
        assertEquals(3, assertPosition(ControlCenterMediaLayout.folded(narrow), "wifi", 1, 1).width);
        var enough = mode.withItems(List.of(media.withSize(3, 1).withPosition(1, 0), card));
        assertEquals(3, assertPosition(ControlCenterMediaLayout.folded(enough), "wifi", 1, 0).width);
    }

    @Test public void lockedCardsAndNativeComponentsKeepTheirSpans() {
        var locked = ControlCenterLayoutPlan.Item.tile("wifi", 0, 2, 3, 1).withLocked(true);
        var devices = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.DEVICE_CENTER, 0, 3, 3, 1);
        var mode = fourColumns(locked, devices, tile("mute", 3, 3));
        var folded = ControlCenterMediaLayout.folded(mode);
        assertEquals(3, assertPosition(folded, locked.id, 0, 2).width);
        assertEquals(3, assertPosition(folded, devices.id, 0, 3).width);
        assertTrue(folded.validate().isEmpty());
    }

    private static ControlCenterLayoutPlan.Mode fourColumns(ControlCenterLayoutPlan.Item... extra) {
        var items = new java.util.ArrayList<>(List.of(extra));
        items.add(ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2));
        items.add(ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.BRIGHTNESS, 2, 0, 1, 2));
        items.add(ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.VOLUME, 3, 0, 1, 2));
        return new ControlCenterLayoutPlan.Mode(4, items);
    }

    @Test
    public void fourShortcutsCrossFullWidthCardInReadingOrderAndCloseTheirOldRow() {
        var media = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2);
        var brightness = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.BRIGHTNESS, 2, 0, 1, 2);
        var volume = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.VOLUME, 3, 0, 1, 2);
        var devices = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.DEVICE_CENTER, 0, 2, 4, 1);
        var controls = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.DEVICE_CONTROLS, 0, 4, 4, 1);
        var mode = new ControlCenterLayoutPlan.Mode(4, List.of(
                tile("mute", 3, 3), media, controls, tile("flashlight", 2, 3), brightness,
                tile("bt", 1, 3), volume, devices, tile("wifi", 0, 3)));

        var result = ControlCenterMediaLayout.folded(mode);
        assertTrue(result.validate().isEmpty());
        assertEquals(8, result.items.size());
        assertPosition(result, "wifi", 0, 0);
        assertPosition(result, "bt", 1, 0);
        assertPosition(result, "flashlight", 0, 1);
        assertPosition(result, "mute", 1, 1);
        assertPosition(result, brightness.id, 2, 0);
        assertPosition(result, volume.id, 3, 0);
        assertPosition(result, devices.id, 0, 2);
        assertPosition(result, controls.id, 0, 3);
        assertPosition(mode, media.id, 0, 0);
        assertPosition(mode, "mute", 3, 3);
        assertPosition(mode, controls.id, 0, 4);
    }

    @Test
    public void offCenterSlotKeepsItsNeighborsAndMovesPairsAndGroupsIntact() {
        var media = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA, 1, 1, 2, 2);
        var shortcut = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.FIVE_G, 0, 3, 1, 1);
        var pair = ControlCenterLayoutPlan.Item.pair("wifi", "cell",
                ControlCenterLayoutPlan.Direction.HORIZONTAL, 3, 3, 2, 1);
        var group = ControlCenterLayoutPlan.Item.group("group:tools",
                ControlCenterGroupData.empty().add("camera").add("flashlight"), 4, 4, 1, 1)
                .withShape(ControlCenterLayoutPlan.Shape.CAPSULE, 18).withZIndex(9);
        var mode = new ControlCenterLayoutPlan.Mode(5, List.of(
                tile("above", 0, 0), tile("neighbor", 0, 2), media, shortcut,
                tile("locked", 1, 3).withLocked(true), tile("hidden", 2, 3).withHidden(true), pair, group));

        var result = ControlCenterMediaLayout.folded(mode);
        assertTrue(result.validate().isEmpty());
        assertEquals(6, result.items.size());
        assertPosition(result, "above", 0, 0);
        assertPosition(result, "neighbor", 0, 2);
        assertPosition(result, "locked", 1, 3);
        assertPosition(result, shortcut.id, 1, 1);
        var movedGroup = assertPosition(result, group.id, 2, 1);
        assertSame(group.group, movedGroup.group);
        assertEquals(group.shape, movedGroup.shape);
        assertEquals(9, movedGroup.zIndex);
        var movedPair = assertPosition(result, pair.id, 1, 2);
        assertEquals(pair.specs(), movedPair.specs());
        assertEquals(2, movedPair.width);
    }

    @Test
    public void aTallSliderSlidesIntoTheReleasedCellButCannotJumpAcrossACard() {
        var media = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA, 1, 0, 1, 1);
        var brightness = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.BRIGHTNESS, 1, 1, 1, 3);
        var volume = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.VOLUME, 1, 5, 1, 2);
        var mode = new ControlCenterLayoutPlan.Mode(3, List.of(media, brightness,
                ControlCenterLayoutPlan.Item.tile("wide", 0, 4, 3, 1), volume, tile("wifi", 2, 7)));

        var result = ControlCenterMediaLayout.folded(mode);
        assertTrue(result.validate().isEmpty());
        assertPosition(result, brightness.id, 1, 0);
        assertPosition(result, "wifi", 1, 3);
        assertPosition(result, "wide", 0, 4);
        assertPosition(result, volume.id, 1, 5);
    }

    @Test
    public void partialRowPacksToTheLeftWithoutFillingUnrelatedGaps() {
        var media = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 1);
        var mode = new ControlCenterLayoutPlan.Mode(6, List.of(media, tile("a", 0, 1),
                tile("b", 1, 1), tile("c", 3, 1), tile("d", 4, 1), tile("e", 5, 1)));

        var result = ControlCenterMediaLayout.folded(mode);
        assertTrue(result.validate().isEmpty());
        assertPosition(result, "a", 0, 0);
        assertPosition(result, "b", 1, 0);
        assertPosition(result, "c", 0, 1);
        assertPosition(result, "d", 1, 1);
        assertPosition(result, "e", 3, 1);
    }

    @Test
    public void noVisibleMediaLeavesTheLayoutUnchanged() {
        var media = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2);
        var mode = new ControlCenterLayoutPlan.Mode(4, List.of(media.withHidden(true), tile("bt", 3, 5)));
        assertSame(mode, ControlCenterMediaLayout.folded(mode));
    }

    private static ControlCenterLayoutPlan.Item tile(String spec, int x, int y) {
        return ControlCenterLayoutPlan.Item.tile(spec, x, y, 1, 1);
    }

    private static ControlCenterLayoutPlan.Item assertPosition(ControlCenterLayoutPlan.Mode result,
            String id, int x, int y) {
        var item = result.items.stream().filter(value -> id.equals(value.id)).findFirst().orElseThrow();
        assertEquals(id, x, item.x);
        assertEquals(id, y, item.y);
        return item;
    }
}
