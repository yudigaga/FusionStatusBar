package com.xtjm.fusionstatusbar;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Projects a resolved grid without changing the saved playback layout. */
final class ControlCenterMediaLayout {
    private static final Comparator<ControlCenterLayoutPlan.Item> READING_ORDER =
            Comparator.comparingInt((ControlCenterLayoutPlan.Item item) -> item.y)
                    .thenComparingInt(item -> item.x);

    private ControlCenterMediaLayout() { }

    static ControlCenterLayoutPlan.Mode folded(ControlCenterLayoutPlan.Mode mode) {
        ControlCenterLayoutPlan.Item media = null;
        var items = new ArrayList<ControlCenterLayoutPlan.Item>();
        for (var item : mode.items) {
            if (item.hidden) continue;
            if (ControlCenterComponentSpec.MEDIA.equals(item.firstSpec)) media = item;
            else items.add(item);
        }
        if (media == null) return mode;
        items.sort(READING_ORDER);

        var best = arrange(mode, media, items, 0);
        boolean corner = false, wide = false;
        for (var item : items) {
            if (item.locked || item.y < media.y + media.height) continue;
            corner |= isThreeCellCorner(item);
            wide |= canShorten(item);
        }
        if (!wide || media.width < 2) return best.mode;
        if (corner) {
            // A corner and its companion can fill the slot without shortening a wide card.
            var cornersFirst = new ArrayList<>(items);
            cornersFirst.sort(Comparator.comparingInt(item -> isThreeCellCorner(item) ? 0 : 1));
            best = best.prefer(arrange(mode, media, cornersFirst, 0));
        }
        best = best.prefer(tryShorterCards(mode, media, items));
        var cardsFirst = new ArrayList<>(items);
        cardsFirst.sort(Comparator.comparingInt(item -> canShorten(item) ? 0 : 1));
        if (!cardsFirst.equals(items)) best = best.prefer(tryShorterCards(mode, media, cardsFirst));
        return best.mode;
    }

    private static Projection tryShorterCards(ControlCenterLayoutPlan.Mode mode,
            ControlCenterLayoutPlan.Item media, List<ControlCenterLayoutPlan.Item> order) {
        var result = arrange(mode, media, order, order.size());
        // Later single tiles may finish the same gap without narrowing a second card.
        return result.shortened > 1 ? result.prefer(arrange(mode, media, order, 1)) : result;
    }

    private static boolean isThreeCellCorner(ControlCenterLayoutPlan.Item item) {
        return item.width == 2 && item.height == 2 && Long.bitCount(item.footprint) == 3;
    }

    private static boolean canShorten(ControlCenterLayoutPlan.Item item) {
        return item.width == 3 && item.height == 1 && !item.locked
                && item.type != ControlCenterLayoutPlan.Type.COMPONENT
                && item.shape != ControlCenterLayoutPlan.Shape.CIRCLE;
    }

    private record Projection(ControlCenterLayoutPlan.Mode mode, int rows, int holes, int shortened) {
        Projection prefer(Projection other) {
            if (other.rows != rows) return other.rows < rows ? other : this;
            if (other.holes != holes) return other.holes < holes ? other : this;
            return other.shortened < shortened ? other : this;
        }
    }

    private static Projection arrange(ControlCenterLayoutPlan.Mode mode, ControlCenterLayoutPlan.Item media,
            List<ControlCenterLayoutPlan.Item> order, int maxShortened) {
        var items = new ArrayList<>(order);
        int shortened = 0;
        // Only released cells can be reused. Gaps made by the user stay intact.
        int[] vacancies = new int[ControlCenterLayoutPlan.MAX_ROWS];
        int belowMedia = media.y + media.height;
        for (int y = media.y; y < belowMedia; y++) vacancies[y] = media.rowMask(y - media.y) << media.x;
        for (int y = media.y; y < vacancies.length; y++) {
            if (vacancies[y] == 0) continue;
            for (int x = 0; x < mode.columns; x++) {
                if ((vacancies[y] & (1 << x)) == 0) continue;
                for (int i = 0; i < items.size(); i++) {
                    var item = items.get(i);
                    if (item.locked || item.y < belowMedia || item.y < y) continue;
                    // Align the first occupied cell even when the upper-left corner is cut out.
                    int left = x - Integer.numberOfTrailingZeros(item.rowMask(0));
                    if (left < 0 || (item.y == y && item.x <= left)) continue;
                    var placed = item;
                    if (left + item.width > mode.columns || !fits(vacancies, item, left, y)) {
                        if (shortened >= maxShortened || !canShorten(item) || item.y == y
                                || ((vacancies[y] >>> left) & 3) != 3) continue;
                        placed = item.withSize(2, 1);
                        shortened++;
                    }
                    for (int row = 0; row < item.height; row++) {
                        vacancies[item.y + row] |= item.rowMask(row) << item.x;
                        vacancies[y + row] &= ~(placed.rowMask(row) << left);
                    }
                    items.set(i, placed.withPosition(left, y));
                    break;
                }
            }
        }
        items.sort(READING_ORDER);
        int rows = 0, holes = 0;
        for (var item : items) rows = Math.max(rows, item.y + item.height);
        for (int y = media.y; y < Math.min(rows, belowMedia); y++) holes += Integer.bitCount(vacancies[y]);
        return new Projection(mode.withItems(items), rows, holes, shortened);
    }

    private static boolean fits(int[] vacancies, ControlCenterLayoutPlan.Item item, int x, int y) {
        // Native components slide straight up. Shortcuts can cross a wide card.
        if (item.type == ControlCenterLayoutPlan.Type.COMPONENT
                && !ControlCenterComponentSpec.FIVE_G.equals(item.firstSpec)) {
            if (x != item.x) return false;
            int target = item.rowMask(0) << x;
            for (int row = y; row < item.y; row++) {
                if ((vacancies[row] & target) != target) return false;
            }
            return true;
        }
        for (int row = y; row < y + item.height; row++) {
            int free = vacancies[row];
            if (row >= item.y) free |= item.rowMask(row - item.y) << item.x;
            int target = item.rowMask(row - y) << x;
            if ((free & target) != target) return false;
        }
        return true;
    }
}
