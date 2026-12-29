package com.xtjm.fusionstatusbar;

import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item;
import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Mode;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class ControlCenterFoldedLayoutTest {
    private final Item media = Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2);
    private final Item wifi = Item.tile("wifi", 0, 2, 1, 1);
    private final Item bt = Item.tile("bt", 1, 2, 1, 1);
    private final Mode source = new Mode(4, List.of(media, wifi, bt));
    private final Mode manual = new Mode(4, List.of(wifi.withPosition(2, 1), bt.withPosition(0, 0)));
    private final ControlCenterConfig base = ControlCenterConfig.defaults().withCollapseMedia(true)
            .withLayoutPlan(ControlCenterLayoutPlan.of(source, source).encode());

    @Test public void resettingOneCanvasPreservesOtherModesAndPlayback() {
        var settings = ControlCenterFoldedLayout.save(base, false, false, manual);
        settings = ControlCenterFoldedLayout.save(settings, false, true, manual);
        settings = ControlCenterFoldedLayout.save(settings.withLandscapePlan(base.layoutPlan), true, false, manual);
        var reset = ControlCenterFoldedLayout.reset(settings, false, false);
        assertEquals(base.layoutPlan, reset.layoutPlan);
        assertEquals(base.layoutPlan, reset.landscapePlan);
        assertNull(ControlCenterFoldedLayout.customPositions(reset, false, false, 4));
        assertNotNull(ControlCenterFoldedLayout.customPositions(reset, false, true, 4));
        assertNotNull(ControlCenterFoldedLayout.customPositions(reset, true, false, 4));
        assertNull(ControlCenterFoldedLayout.customPositions(reset, true, false, 5));
        assertEquals(0, find(ControlCenterFoldedLayout.resolve(source, reset, false, false), "wifi").x);
        assertEquals(2, find(ControlCenterFoldedLayout.resolve(source, reset, false, true), "wifi").x);
        assertEquals(2, find(ControlCenterFoldedLayout.resolve(source, reset, true, false), "wifi").x);
    }

    @Test public void newTilesYieldToManualPositionsAndAbsentTilesStayAbsent() {
        var settings = ControlCenterFoldedLayout.save(base, false, false, manual);
        var current = new Mode(4, List.of(media, wifi.withShape(ControlCenterLayoutPlan.Shape.CIRCLE, 0),
                Item.tile("mute", 2, 1, 1, 1)));
        var result = ControlCenterFoldedLayout.resolve(current, settings, false, false);
        assertTrue(result.validate().isEmpty());
        assertEquals(2, result.items.size());
        assertEquals(2, find(result, "wifi").x);
        assertEquals(1, find(result, "wifi").y);
        assertEquals(ControlCenterLayoutPlan.Shape.CIRCLE, find(result, "wifi").shape);
        assertNotNull(find(result, "mute"));
        assertEquals(2, wifi.y);
    }

    @Test public void lockedAndResizedItemsFollowCurrentGeometry() {
        var settings = ControlCenterFoldedLayout.save(base, false, false, manual);
        var locked = bt.withPosition(2, 1).withLocked(true);
        var current = new Mode(4, List.of(media, wifi, locked));
        var result = ControlCenterFoldedLayout.resolve(current, settings, false, false);
        assertTrue(result.validate().isEmpty());
        assertEquals(2, find(result, "bt").x);
        assertEquals(1, find(result, "bt").y);
        assertNull(ControlCenterFoldedLayout.move(result, "bt", 0, 1));
        assertNull(ControlCenterFoldedLayout.move(result, "wifi", 2, 1));
        var wider = new Mode(4, List.of(media, wifi.withSize(3, 1)));
        assertEquals(3, find(ControlCenterFoldedLayout.resolve(wider, settings, false, false), "wifi").width);
        var otherPanel = new Mode(4, List.of(bt));
        assertSame(otherPanel, ControlCenterFoldedLayout.resolve(otherPanel, settings, true, false));
    }

    @Test public void manualCanvasesKeepTheFullOrShortenedCardAtTheirChosenPosition() {
        var card = wifi.withSize(3, 1);
        var current = new Mode(4, List.of(media, card));
        var full = ControlCenterFoldedLayout.save(base, false, false,
                new Mode(4, List.of(card.withPosition(1, 1))));
        var preserved = find(ControlCenterFoldedLayout.resolve(current, full, false, false), card.id);
        assertEquals(1, preserved.x);
        assertEquals(1, preserved.y);
        assertEquals(3, preserved.width);
        var auto = ControlCenterFoldedLayout.reset(full, false, false);
        var folded = ControlCenterFoldedLayout.resolve(current, auto, false, false);
        assertEquals(2, find(folded, card.id).width);
        var manual = ControlCenterFoldedLayout.save(auto, false, false,
                ControlCenterFoldedLayout.move(folded, card.id, 2, 1));
        var restored = find(ControlCenterFoldedLayout.resolve(current, manual, false, false), card.id);
        assertEquals(2, restored.x);
        assertEquals(1, restored.y);
        assertEquals(2, restored.width);
        assertEquals(3, card.width);
    }

    @Test public void swapUsesOriginalSlotEvenWhenEarlierCellsAreEmpty() {
        var swapped = ControlCenterFoldedLayout.move(manual, "bt", 2, 1);
        assertTrue(swapped.validate().isEmpty());
        assertEquals(0, find(swapped, "wifi").x);
        assertEquals(0, find(swapped, "wifi").y);
        assertEquals(2, find(swapped, "bt").x);
        assertEquals(1, find(swapped, "bt").y);
        var moved = ControlCenterFoldedLayout.move(swapped, "bt", 3, 3);
        assertEquals(3, find(moved, "bt").x);
        assertEquals(3, find(moved, "bt").y);
    }

    private static Item find(Mode mode, String id) {
        return mode.items.stream().filter(item -> item.id.equals(id)).findFirst().orElseThrow();
    }
}
