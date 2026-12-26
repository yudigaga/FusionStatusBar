package com.xtjm.fusionstatusbar;

import android.graphics.Canvas;
import android.graphics.Paint;

import java.util.List;

/** Snaps the floating card only to coordinates the grid can actually commit. */
final class ControlCenterSnapGuide {
    private int snapped = -1;
    private float line = Float.NaN;
    private float before, start, end, after;

    void clear() {
        snapped = -1;
        line = Float.NaN;
        before = Float.NaN;
    }

    float align(List<ControlCenterGridEditor.Cell> cells, ControlCenterGridEditor.Cell moving,
            boolean horizontal, int index, int crossIndex, int extent, float offset,
            int pitch, int gap, int threshold) {
        int origin = horizontal ? moving.x : moving.y;
        int span = horizontal ? moving.width : moving.height;
        int crossSpan = horizontal ? moving.height : moving.width;
        int target = (index - origin) * pitch;
        int tolerance = Math.min(pitch / 3, snapped == index ? threshold * 2 : threshold);
        clear();
        if (Math.abs(offset - target) > tolerance) return offset;

        int next = index + span;
        int previousEnd = -1, nextStart = Integer.MAX_VALUE;
        boolean center = index + next == extent;
        boolean leading = index == 0, trailing = next == extent;
        for (var other : cells) {
            if (other == moving || other.hidden) continue;
            int first = horizontal ? other.x : other.y;
            int last = first + (horizontal ? other.width : other.height);
            leading |= first == index;
            trailing |= last == next;
            center |= first + last == index + next;
            int cross = horizontal ? other.y : other.x;
            if (cross + (horizontal ? other.height : other.width) <= crossIndex
                    || cross >= crossIndex + crossSpan) continue;
            if (last <= index) previousEnd = Math.max(previousEnd, last);
            if (first >= next) nextStart = Math.min(nextStart, first);
        }
        start = index * pitch;
        end = next * pitch - gap;
        if (center) line = (start + end) / 2f;
        else if (leading) line = start;
        else if (trailing) line = end;
        if (previousEnd >= 0 && nextStart != Integer.MAX_VALUE && index - previousEnd == nextStart - next) {
            before = previousEnd * pitch - gap;
            after = nextStart * pitch;
        }
        if (Float.isNaN(line) && Float.isNaN(before)) return offset;
        snapped = index;
        return target;
    }

    void draw(Canvas canvas, Paint paint, boolean horizontal, int crossLength, float cross, int tick) {
        if (snapped < 0) return;
        if (!Float.isNaN(line)) stroke(canvas, paint, horizontal, line, 0, line, crossLength);
        if (Float.isNaN(before)) return;
        stroke(canvas, paint, horizontal, before, cross, start, cross);
        stroke(canvas, paint, horizontal, end, cross, after, cross);
        tick(canvas, paint, horizontal, before, cross, tick);
        tick(canvas, paint, horizontal, start, cross, tick);
        tick(canvas, paint, horizontal, end, cross, tick);
        tick(canvas, paint, horizontal, after, cross, tick);
    }

    private static void tick(Canvas canvas, Paint paint, boolean horizontal, float x, float y, int half) {
        stroke(canvas, paint, horizontal, x, y - half, x, y + half);
    }

    private static void stroke(Canvas canvas, Paint paint, boolean horizontal, float x, float y, float x2, float y2) {
        if (horizontal) canvas.drawLine(x, y, x2, y2, paint);
        else canvas.drawLine(y, x, y2, x2, paint);
    }
}
