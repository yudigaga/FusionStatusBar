package com.xtjm.fusionstatusbar;

import java.util.ArrayList;
import java.util.Comparator;

/** A temporary projection. Only columns vacated by the media tile move upwards. */
final class ControlCenterMediaLayout {
    private ControlCenterMediaLayout() { }

    static ControlCenterLayoutPlan.Mode folded(ControlCenterLayoutPlan.Mode mode) {
        ControlCenterLayoutPlan.Item media = null;
        for (var item : mode.items) {
            if (!item.hidden && ControlCenterComponentSpec.MEDIA.equals(item.firstSpec)) {
                media = item;
                break;
            }
        }
        if (media == null) return mode;
        var sorted = new ArrayList<>(mode.items);
        sorted.sort(Comparator.comparingInt(item -> item.y));
        var items = new ArrayList<ControlCenterLayoutPlan.Item>();
        int[] shift = new int[mode.columns];
        int[] bottom = new int[mode.columns];
        for (var item : sorted) {
            if (item.hidden) continue;
            int first = item.x, limit = first + item.width;
            if (item == media) {
                for (int x = first; x < limit; x++) shift[x] = item.height;
                continue;
            }
            int room = 0, floor = 0;
            for (int x = first; x < limit; x++) {
                room = Math.max(room, shift[x]);
                floor = Math.max(floor, bottom[x]);
            }
            int y = room == 0 ? item.y : Math.max(Math.max(floor, media.y), item.y - room);
            items.add(y == item.y ? item : item.withPosition(first, y));
            for (int x = first; x < limit; x++) {
                shift[x] = item.y - y;
                bottom[x] = y + item.height;
            }
        }
        return mode.withItems(items);
    }
}
