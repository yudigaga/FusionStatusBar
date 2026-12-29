package com.xtjm.fusionstatusbar;

import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item;
import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Shape;

import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.xtjm.fusionstatusbar.ControlCenterCorners.*;
import static com.xtjm.fusionstatusbar.ControlCenterFootprint.bit;
import static com.xtjm.fusionstatusbar.ControlCenterFootprint.rectangle;
import static org.junit.Assert.*;

public class ControlCenterCornersTest {
    private final Item group = Item.group("group:tools", ControlCenterGroupData.empty(), 0, 0, 2, 2);
    private final Item elbow = group.withFootprint(2, 2, rectangle(2, 2) ^ bit(1, 1));

    @Test public void orderedTurnsIncludeTheReversedBoundaryOfAHole() {
        var ring = group.withFootprint(3, 3, rectangle(3, 3) ^ bit(1, 1));
        assertEquals(List.of(
                key(0, 0, 3, false), key(3, 0, 0, false),
                key(1, 1, 2, true), key(2, 1, 3, true),
                key(1, 2, 1, true), key(2, 2, 0, true),
                key(0, 3, 2, false), key(3, 3, 1, false)), keys(ring));
        assertEquals(391, key(6, 6, 3, true));
        for (int k : keys(ring)) assertEquals(k, key(x(k), y(k), incoming(k), inner(k)));
    }

    @Test public void diagonalContactsKeepSeparateConvexCorners() {
        var touching = group.withFootprint(3, 3, rectangle(3, 3) ^ bit(0, 0) ^ bit(1, 1));
        int sw = key(1, 1, 0, false), ne = key(1, 1, 2, false);
        assertEquals(List.of(sw, ne), keys(touching).stream()
                .filter(k -> x(k) == 1 && y(k) == 1).toList());
        var styled = touching.withCornerRadii(Map.of(sw, 0, ne, 64));
        assertEquals(Map.of(key(2, 1, 1, false), 0, key(2, 1, 3, false), 64),
                rotate(styled.cornerRadii, 3));
    }

    @Test public void clockwiseRotationRepositionsBothDirectionsOnANonSquareShape() {
        var source = group.withFootprint(3, 2, rectangle(3, 2) ^ bit(2, 1)).withCornerRadii(
                Map.of(key(0, 0, 3, false), 0, key(2, 1, 2, true), 13, key(3, 1, 1, false), 64));
        var rotated = source.withFootprint(2, 3, rectangle(2, 3) ^ bit(0, 2))
                .withCornerRadii(rotate(source.cornerRadii, source.height));
        assertEquals(Map.of(key(2, 0, 0, false), 0, key(1, 2, 3, true), 13,
                key(1, 3, 2, false), 64), rotated.cornerRadii);
        assertEquals(source.cornerRadii, rotate(rotate(rotate(rotated.cornerRadii, 3), 2), 3));
    }

    @Test public void aResizedRectangleKeepsTheFourAssignmentsBySide() {
        var styled = group.withCornerRadii(Map.of(key(0, 0, 3, false), 1, key(2, 0, 0, false), 2,
                key(0, 2, 2, false), 3, key(2, 2, 1, false), 4));
        assertEquals(Map.of(key(0, 0, 3, false), 1, key(6, 0, 0, false), 2,
                        key(0, 5, 2, false), 3, key(6, 5, 1, false), 4),
                styled.withSize(6, 5).cornerRadii);
        assertEquals(styled.cornerRadii, styled.withSize(1, 1)
                .withFootprint(2, 2, rectangle(2, 2)).cornerRadii);
        for (Shape shape : List.of(Shape.CIRCLE, Shape.CAPSULE)) {
            var rounded = styled.withShape(shape, 12);
            assertTrue(keys(rounded).isEmpty());
            assertTrue(rounded.withShape(Shape.RECTANGLE, 12).cornerRadii.isEmpty());
            assertThrows(IllegalArgumentException.class, () -> rounded.withCornerRadii(styled.cornerRadii));
        }
    }

    @Test public void changesToAnOutlineKeepOnlyMatchingPositionsTypesAndDirections() {
        int common = key(0, 0, 3, false), inner = key(1, 1, 2, true);
        var styled = elbow.withCornerRadii(Map.of(common, 21, inner, 5, key(1, 2, 1, false), 15));
        var copy = styled.withPosition(3, 4).withState(true, true, 7)
                .withDirection(ControlCenterLayoutPlan.Direction.VERTICAL)
                .withGroup(styled.group.add("wifi")).withShape(Shape.RECTANGLE, 44).withInnerCornerRadius(28);
        assertEquals(styled.cornerRadii, copy.cornerRadii);
        var flipped = copy.withFootprint(2, 2, rectangle(2, 2) ^ bit(1, 0));
        assertTrue(keys(flipped).contains(key(1, 1, 1, true)));
        assertEquals(Map.of(common, 21), flipped.cornerRadii);
        assertEquals(Map.of(common, 21), copy.withFootprint(2, 2, 0).cornerRadii);
    }

    @Test public void overridesAreImmutableAndLimitedToActualGroupCorners() {
        int top = key(0, 0, 3, false);
        var source = new HashMap<>(Map.of(top, 0));
        var styled = group.withCornerRadii(source);
        source.clear();
        assertEquals(Map.of(top, 0), styled.cornerRadii);
        assertThrows(UnsupportedOperationException.class, () -> styled.cornerRadii.clear());
        assertTrue(styled.withCornerRadii(Map.of()).cornerRadii.isEmpty());
        for (int value : new int[]{-1, 65}) {
            assertThrows(IllegalArgumentException.class, () -> group.withCornerRadii(Map.of(top, value)));
        }
        for (int invalid : new int[]{-1, 392, key(0, 0, 3, true), key(0, 0, 2, false), key(1, 0, 0, false)}) {
            assertThrows(IllegalArgumentException.class, () -> group.withCornerRadii(Map.of(invalid, 8)));
        }
        var tile = Item.tile("wifi", 0, 0, 1, 1);
        assertTrue(keys(tile).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> tile.withCornerRadii(Map.of(top, 13)));
    }
}
