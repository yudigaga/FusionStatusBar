package com.xtjm.fusionstatusbar;

import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Logical vertices stay independent of cell size, spacing and screen density. */
final class ControlCenterCorners {
    private ControlCenterCorners() { }

    static int key(int x, int y, int incoming, boolean inner) {
        if (x < 0 || x > 6 || y < 0 || y > 6 || incoming < 0 || incoming > 3) {
            throw new IllegalArgumentException("Invalid corner coordinates");
        }
        return (y * 7 + x) * 8 + (inner ? 4 : 0) + incoming;
    }

    static int x(int key) { return (key / 8) % 7; }
    static int y(int key) { return key / 56; }
    static int incoming(int key) { return key & 3; }
    static boolean inner(int key) { return (key & 4) != 0; }

    static List<Integer> keys(Item item) {
        if (item.type != ControlCenterLayoutPlan.Type.GROUP
                || item.shape != ControlCenterLayoutPlan.Shape.RECTANGLE) return List.of();
        var result = new ArrayList<Integer>();
        for (int y = 0; y <= item.height; y++) {
            for (int x = 0; x <= item.width; x++) {
                // SW, NW, NE, SE correspond to incoming right, down, left, up on convex turns.
                int cells = (item.occupies(x - 1, y) ? 1 : 0)
                        | (item.occupies(x - 1, y - 1) ? 2 : 0)
                        | (item.occupies(x, y - 1) ? 4 : 0)
                        | (item.occupies(x, y) ? 8 : 0);
                int count = Integer.bitCount(cells);
                if (count == 1 || cells == 0b0101 || cells == 0b1010) {
                    // Two diagonally touching cells have separate convex turns at the same vertex.
                    for (int bits = cells; bits != 0; bits &= bits - 1) {
                        result.add(key(x, y, Integer.numberOfTrailingZeros(bits), false));
                    }
                } else if (count == 3) {
                    int missing = Integer.numberOfTrailingZeros(cells ^ 15);
                    result.add(key(x, y, (missing + 3) & 3, true));
                }
            }
        }
        return result;
    }

    static Map<Integer, Integer> rotate(Map<Integer, Integer> values, int oldHeight) {
        var result = new TreeMap<Integer, Integer>();
        values.forEach((k, radius) -> result.put(
                key(oldHeight - y(k), x(k), (incoming(k) + 1) & 3, inner(k)), radius));
        return result;
    }
}
