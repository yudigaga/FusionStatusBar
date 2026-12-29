package com.xtjm.fusionstatusbar;

import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item;
import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Mode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** Folded canvases retain their positions while tile content and styles follow the live panel. */
final class ControlCenterFoldedLayout {
    private ControlCenterFoldedLayout() { }

    static boolean containsMedia(Mode mode) {
        return mode.items.stream().anyMatch(item -> !item.hidden
                && ControlCenterComponentSpec.MEDIA.equals(item.firstSpec));
    }

    static Mode resolve(Mode mode, ControlCenterConfig settings, boolean horizontal, boolean compact) {
        if (!containsMedia(mode)) return mode;
        Mode automatic = ControlCenterMediaLayout.folded(mode);
        Mode manual = customPositions(settings, horizontal, compact, mode.columns);
        if (manual == null) return automatic;

        var positions = new HashMap<String, Item>();
        for (Item item : manual.items) if (!item.hidden) positions.put(item.id, item);
        var originals = new HashMap<String, Item>();
        for (Item item : mode.items) originals.put(item.id, item);
        var ordered = new ArrayList<Item>();
        var additions = new ArrayList<Item>();
        for (Item item : automatic.items) if (item.locked) ordered.add(item);
        for (Item item : automatic.items) {
            if (item.locked) continue;
            Item saved = positions.get(item.id);
            // A saved full-size card must not lose its position to an automatic resize.
            Item original = originals.get(item.id);
            if (saved != null && !sameFootprint(original, item) && !sameFootprint(saved, item)) item = original;
            if (saved != null && sameFootprint(saved, item)) {
                ordered.add(item.withPosition(saved.x, saved.y));
            } else {
                additions.add(item);
            }
        }
        // Resolve new or resized tiles after the manual positions and locked slots.
        ordered.addAll(additions);
        Mode proposed = mode.withItems(ordered);
        Mode result = ControlCenterLayoutPlan.of(proposed, proposed).resolve(false, null).mode;
        if (result.items.size() != automatic.items.size()) return automatic;
        return horizontal && settings.landscapePlan.isEmpty()
                ? ControlCenterLandscapeLayout.compactRows(result) : result;
    }

    static Mode customPositions(ControlCenterConfig settings, boolean horizontal, boolean compact, int columns) {
        var plan = ControlCenterLayoutPlan.decode(settings.foldedPlanFor(horizontal));
        if (plan == null) return null;
        Mode mode = plan.mode(compact);
        return mode.columns == columns && !mode.items.isEmpty() ? mode : null;
    }

    static Mode move(Mode mode, String id, int x, int y) {
        Item source = mode.items.stream().filter(item -> item.id.equals(id)).findFirst().orElse(null);
        if (source == null || source.locked) return null;
        if (source.x == x && source.y == y) return mode;
        // A control in a cutout can share the group's bounding-box origin.
        for (Item target : mode.items) {
            if (target.x != x || target.y != y || !sameFootprint(source, target)) continue;
            if (target.locked) return null;
            var items = new ArrayList<>(mode.items);
            items.set(items.indexOf(source), source.withPosition(x, y));
            items.set(items.indexOf(target), target.withPosition(source.x, source.y));
            return mode.withItems(items);
        }
        return ControlCenterGridPlacement.place(mode, source.withPosition(x, y));
    }

    private static boolean sameFootprint(Item a, Item b) {
        return a.width == b.width && a.height == b.height && a.footprint == b.footprint;
    }

    static ControlCenterConfig save(ControlCenterConfig settings, boolean horizontal, boolean compact,
            Mode positions) {
        var plan = ControlCenterLayoutPlan.decode(settings.foldedPlanFor(horizontal));
        if (plan == null) plan = ControlCenterLayoutPlan.blank(positions.columns);
        return settings.withFoldedPlan(horizontal, plan.withMode(compact, positions).encode());
    }

    static ControlCenterConfig reset(ControlCenterConfig settings, boolean horizontal, boolean compact) {
        var plan = ControlCenterLayoutPlan.decode(settings.foldedPlanFor(horizontal));
        if (plan == null) return settings;
        return save(settings, horizontal, compact, plan.mode(compact).withItems(List.of()));
    }
}
