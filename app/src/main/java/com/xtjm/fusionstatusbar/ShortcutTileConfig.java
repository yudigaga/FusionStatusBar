package com.xtjm.fusionstatusbar;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;

/** Member specs remain stable when the canvas moves a tile into a pair or a group. */
final class ShortcutTileConfig {
    static final int MAX_LENGTH = 48 * 1024;
    static final int MAX_NAME = 48;
    static final String PREFIX = "fusion_shortcut_";
    static final int DEFAULT_COLOR = 0xff2867cf;
    static final String[] SYMBOLS = {"auto", "star", "scan", "camera", "search", "location", "calendar"};
    static final int[] COLORS = {DEFAULT_COLOR, 0xff7552c7, 0xff098575, 0xffc34d64, 0xffb06419, 0xff454c5e};
    enum Gesture { SINGLE, DOUBLE, HOLD }

    record Binding(String name, String icon, int color, ShortcutTileAction single,
                   ShortcutTileAction twice, ShortcutTileAction hold) {
        ShortcutTileAction action(Gesture gesture) {
            return switch (gesture) {
                case SINGLE -> single;
                case DOUBLE -> twice;
                case HOLD -> hold;
            };
        }
        boolean unbound() { return single.isEmpty() && twice.isEmpty() && hold.isEmpty(); }
        boolean valid(String id) {
            return id != null && !id.isBlank() && id.length() <= 128
                    && name != null && name.length() <= MAX_NAME && name.chars().noneMatch(Character::isISOControl)
                    && (java.util.Arrays.asList(SYMBOLS).contains(icon)
                        || icon != null && icon.startsWith("@") && icon.length() > 1 && icon.length() <= 24577)
                    && color >>> 24 == 255 && single.valid() && twice.valid() && hold.valid()
                    && (!isCustom(id) || !name.isBlank() && !single.isEmpty());
        }
        static Binding empty() {
            return new Binding("", "auto", DEFAULT_COLOR, ShortcutTileAction.none(),
                    ShortcutTileAction.none(), ShortcutTileAction.none());
        }
    }

    private ShortcutTileConfig() { }

    static String newId() { return PREFIX + UUID.randomUUID(); }
    static boolean isCustom(String id) { return id != null && id.startsWith(PREFIX); }

    static Map<String, Binding> read(String raw) {
        if (raw == null || raw.isEmpty()) return Map.of();
        if (raw.length() > MAX_LENGTH) return Map.of();
        try {
            JSONArray all = new JSONArray(raw);
            Map<String, Binding> values = new LinkedHashMap<>();
            for (int i = 0; i < all.length(); i++) {
                JSONArray row = all.getJSONArray(i);
                if (row.length() != 7 || !(row.opt(0) instanceof String id)
                        || !(row.opt(1) instanceof String name) || !(row.opt(2) instanceof String icon)
                        || !(row.opt(3) instanceof Integer color)) return Map.of();
                Binding binding = new Binding(name, icon, color, ShortcutTileAction.fromJson(row.getJSONArray(4)),
                        ShortcutTileAction.fromJson(row.getJSONArray(5)), ShortcutTileAction.fromJson(row.getJSONArray(6)));
                if (!binding.valid(id) || binding.unbound() || values.put(id, binding) != null) return Map.of();
            }
            return java.util.Collections.unmodifiableMap(values);
        } catch (JSONException invalid) {
            return Map.of();
        }
    }

    static boolean valid(String raw) { return raw != null && (raw.isEmpty() || !read(raw).isEmpty()); }
    static String normalize(String raw) { return valid(raw) ? raw : ""; }

    /** Null means the new binding would exceed the snapshot budget; preserve the editor's draft. */
    static String put(String raw, String id, Binding binding) {
        if (!binding.valid(id)) return null;
        Map<String, Binding> values = new LinkedHashMap<>(read(raw));
        if (binding.unbound()) values.remove(id); else values.put(id, binding);
        String encoded = encode(values);
        return encoded.length() > MAX_LENGTH ? null : encoded;
    }

    static ControlCenterConfig retainPlaced(ControlCenterConfig settings) {
        if (settings.shortcutActions.isEmpty()) return settings;
        Set<String> present = new HashSet<>();
        collect(present, settings.layoutPlan);
        collect(present, settings.landscapePlan);
        Map<String, Binding> values = new LinkedHashMap<>(read(settings.shortcutActions));
        if (!values.keySet().retainAll(present)) return settings;
        return settings.withShortcutActions(encode(values));
    }

    private static void collect(Set<String> present, String raw) {
        ControlCenterLayoutPlan plan = ControlCenterLayoutPlan.decode(raw);
        if (plan == null) return;
        for (var mode : new ControlCenterLayoutPlan.Mode[]{plan.regular, plan.compact}) {
            for (var item : mode.items) present.addAll(item.specs());
        }
    }

    private static String encode(Map<String, Binding> values) {
        if (values.isEmpty()) return "";
        JSONArray array = new JSONArray();
        values.forEach((id, b) -> array.put(new JSONArray().put(id).put(b.name).put(b.icon).put(b.color)
                .put(b.single.toJson()).put(b.twice.toJson()).put(b.hold.toJson())));
        return array.toString();
    }
}
