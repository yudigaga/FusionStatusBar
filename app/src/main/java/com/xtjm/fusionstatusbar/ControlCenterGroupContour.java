package com.xtjm.fusionstatusbar;

import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.Rect;
import android.graphics.Region;

import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item;

import java.util.Map;

/** Shared local geometry for grouped cards, including interior holes. */
final class ControlCenterGroupContour {
    private static final float ARC_INSET = (float) (1 - Math.sqrt(.5));

    private ControlCenterGroupContour() { }

    static boolean usesContour(Item item) {
        return item != null && (item.footprint != 0 || !item.cornerRadii.isEmpty());
    }

    static boolean contains(Item item, int width, int height, int gap, float x, float y,
            float radiusPx, float pixelsPerDp) {
        if (x < 0 || y < 0 || x >= width || y >= height) return false;
        if (!usesContour(item)) return true;
        Path path = new Path();
        build(path, item, width, height, gap, radiusPx, pixelsPerDp);
        Region region = new Region();
        region.setPath(path, new Region(0, 0, width, height));
        return region.contains((int) x, (int) y);
    }

    static void build(Path out, Item item, int width, int height, int gap, float radiusPx, float pixelsPerDp) {
        build(out, item, width, height, gap, radiusPx, pixelsPerDp, null);
    }

    static void build(Path out, Item item, int width, int height, int gap, float radiusPx, float pixelsPerDp,
            Map<Integer, PointF> anchors) {
        out.rewind();
        if (anchors != null) anchors.clear();
        if (width <= 0 || height <= 0) return;
        if (item.footprint == 0) {
            float[] radii = rectangleRadii(item, width, height, radiusPx, pixelsPerDp, anchors);
            out.addRoundRect(0, 0, width, height, radii, Path.Direction.CW);
            return;
        }
        int pitchX = (width + gap) / item.width, pitchY = (height + gap) / item.height;
        float limit = Math.min(pitchX - gap, pitchY - gap) * .5f;
        float radius = Math.min(radiusPx, limit);

        boolean follow = item.innerCornerRadius == ControlCenterLayoutPlan.FOLLOW_OUTER_RADIUS;
        float inner = follow ? radius : Math.min(item.innerCornerRadius * pixelsPerDp, limit);
        if (follow && gap > 0) inner = Math.min(inner, 4f * gap);

        // Gap strips connect two cells. A gap intersection fills only when all four meet.
        int step = gap > 0 ? 2 : 1;
        int[] xs = axis(item.width, width, gap, step);
        int[] ys = axis(item.height, height, gap, step);
        int stride = xs.length;
        int[] edges = new int[stride * ys.length];
        for (int y = 0; y < ys.length - 1; y++) {
            for (int x = 0; x < xs.length - 1; x++) {
                int left = x / step, right = (x + step - 1) / step;
                int top = y / step, bottom = (y + step - 1) / step;
                if (!item.occupies(left, top) || !item.occupies(right, top)
                        || !item.occupies(left, bottom) || !item.occupies(right, bottom)) continue;
                int i = y * stride + x;
                edge(edges, i, i + 1, 0);
                edge(edges, i + 1, i + 1 + stride, 1);
                edge(edges, i + 1 + stride, i + stride, 2);
                edge(edges, i + stride, i, 3);
            }
        }

        int[] offsets = {1, stride, -1, -stride};
        int[] dx = {1, 0, -1, 0}, dy = {0, 1, 0, -1};
        for (int start = 0; start < edges.length; start++) {
            while (edges[start] != 0) {
                int current = start;
                int initial = Integer.numberOfTrailingZeros(edges[start]), direction = initial;
                boolean first = true;
                do {
                    edges[current] &= ~(1 << direction);
                    current += offsets[direction];
                    int turn = (direction + 1) & 3;
                    int next = current == start ? initial : (edges[current] & (1 << turn)) != 0
                            ? turn : Integer.numberOfTrailingZeros(edges[current]);
                    if (next == direction) continue;
                    int ix = current % stride, iy = current / stride;
                    float x = xs[ix], y = ys[iy];
                    boolean concave = next != turn;
                    int key = ControlCenterCorners.key((ix + step - 1) / step, (iy + step - 1) / step,
                            direction, concave);
                    Integer override = item.cornerRadii.get(key);
                    float r = override != null ? Math.min(override * pixelsPerDp, limit) : concave ? inner : radius;
                    // A quadratic fillet reaches r/4 into the gap.
                    float fillet = concave ? Math.min(r, 4f * gap) : r;
                    float a = x - dx[direction] * r, b = y - dy[direction] * r;
                    if (first) out.moveTo(a, b);
                    else out.lineTo(a, b);
                    first = false;
                    float diagonal = .05f * (r - fillet) - .25f * fillet;
                    if (anchors != null) anchors.put(key, new PointF(x + diagonal * (dx[direction] - dx[next]),
                            y + diagonal * (dy[direction] - dy[next])));
                    if (r > fillet) {
                        insetCorner(out, x, y, dx[direction], dy[direction], dx[next], dy[next], fillet, r, diagonal);
                    } else {
                        out.quadTo(x, y, x + dx[next] * r, y + dy[next] * r);
                    }
                    direction = next;
                } while (current != start);
                out.close();
            }
        }
    }

    static float[] rectangleRadii(Item item, int width, int height, float radiusPx, float pixelsPerDp,
            Map<Integer, PointF> anchors) {
        float[] radii = new float[8];
        float limit = Math.min(width, height) * .5f;
        for (int i = 0; i < 4; i++) {
            boolean right = i == 1 || i == 2, bottom = i >= 2;
            int key = ControlCenterCorners.key(right ? item.width : 0, bottom ? item.height : 0, (i + 3) & 3, false);
            Integer override = item.cornerRadii.get(key);
            float radius = Math.min(override == null ? radiusPx : override * pixelsPerDp, limit);
            radii[2 * i] = radii[2 * i + 1] = radius;
            if (anchors != null) {
                float inset = radius * ARC_INSET;
                anchors.put(key, new PointF(right ? width - inset : inset, bottom ? height - inset : inset));
            }
        }
        return radii;
    }

    static void rectanglePadding(Rect padding, Item item, int width, int height, float radiusPx, float pixelsPerDp) {
        float[] radii = rectangleRadii(item, width, height, radiusPx, pixelsPerDp, null);
        // Keep the normalized member grid inside all four arcs, even for very small custom slots.
        padding.set((int) Math.ceil(ARC_INSET * Math.max(radii[0], radii[6])),
                (int) Math.ceil(ARC_INSET * Math.max(radii[0], radii[2])),
                (int) Math.ceil(ARC_INSET * Math.max(radii[2], radii[4])),
                (int) Math.ceil(ARC_INSET * Math.max(radii[4], radii[6])));
    }

    private static void insetCorner(Path out, float x, float y, int inX, int inY, int outX, int outY,
            float fillet, float radius, float diagonal) {
        // Split the gap-limited quadratic at its midpoint and elevate each half to a cubic.
        // The remaining radius bends each half towards occupied cells, keeping the shared tangent.
        float inset = radius - fillet;
        float tangent = 2f / 3f * fillet + .6f * inset;
        float along = 5f / 12f * fillet + .3f * inset;
        float across = fillet / 12f - .4f * inset;
        out.cubicTo(x - tangent * inX, y - tangent * inY,
                x - along * inX + across * outX, y - along * inY + across * outY,
                x + diagonal * (inX - outX), y + diagonal * (inY - outY));
        out.cubicTo(x - across * inX + along * outX, y - across * inY + along * outY,
                x + tangent * outX, y + tangent * outY, x + radius * outX, y + radius * outY);
    }

    private static int[] axis(int count, int size, int gap, int step) {
        int[] points = new int[(count - 1) * step + 2];
        for (int cell = 0; cell < count; cell++) {
            points[cell * step] = cell * (size + gap) / count;
            points[cell * step + 1] = (cell + 1) * (size + gap) / count - gap;
        }
        return points;
    }

    private static void edge(int[] edges, int from, int to, int dir) {
        int reverse = 1 << (dir ^ 2);
        if ((edges[to] & reverse) != 0) edges[to] &= ~reverse;
        else edges[from] |= 1 << dir;
    }

    static Rect member(Item item, int index, int width, int height, int gap, float radiusPx,
            int padding, float pixelsPerDp) {
        int cells = Long.bitCount(item.footprint), count = item.group.members.size();
        int slot = 0, perCell = count / cells, extra = count % cells;
        int entries = perCell + (extra > 0 ? 1 : 0);
        while (index >= entries) {
            index -= entries;
            slot++;
            entries = perCell + (slot < extra ? 1 : 0);
        }
        long remaining = item.footprint;
        for (int i = 0; i < slot; i++) remaining &= remaining - 1;
        int bit = Long.numberOfTrailingZeros(remaining);
        int x = bit % ControlCenterLayoutPlan.MAX_COLUMNS, y = bit / ControlCenterLayoutPlan.MAX_COLUMNS;
        for (var corner : item.cornerRadii.entrySet()) {
            int key = corner.getKey();
            int cx = ControlCenterCorners.x(key) - x, cy = ControlCenterCorners.y(key) - y;
            if (cx < 0 || cx > 1 || cy < 0 || cy > 1) continue;
            int incoming = cy == 0 ? (cx == 0 ? 3 : 0) : (cx == 0 ? 2 : 1);
            if (ControlCenterCorners.inner(key) || ControlCenterCorners.incoming(key) == incoming)
                radiusPx = Math.max(radiusPx, corner.getValue() * pixelsPerDp);
        }
        int left = x * (width + gap) / item.width, right = (x + 1) * (width + gap) / item.width - gap;
        int top = y * (height + gap) / item.height, bottom = (y + 1) * (height + gap) / item.height - gap;
        int side = Math.min(right - left, bottom - top);
        int inset = Math.max(Math.min(padding, side / 10), (int) Math.ceil(Math.min(radiusPx, side / 2f) / 4f));
        int span = bottom - top - 2 * inset;
        left += inset;
        top += inset;
        int from = top + index * span / entries;
        return new Rect(left, from, Math.max(left + 1, right - inset),
                Math.max(from + 1, top + (index + 1) * span / entries));
    }
}
