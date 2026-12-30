package com.xtjm.fusionstatusbar;

import android.content.SharedPreferences;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** User-owned control-center tile composition and visual parameters. */
final class ControlCenterConfig {
    static final String KEY_LANDSCAPE_PLAN = "control_center_landscape_plan";
    static final String KEY_LANDSCAPE_SIDES = "control_center_landscape_sides";
    static final String KEY_COLLAPSE_MEDIA = "control_center_collapse_media";
    static final String KEY_FOLDED_PLAN = "control_center_folded_plan";
    static final String KEY_LANDSCAPE_FOLDED_PLAN = "control_center_landscape_folded_plan";
    static final String KEY_SNAP_GUIDES = "control_center_snap_guides";
    static final String KEY_SAMPLE_GLASS_BACKDROP = "control_center_sample_glass_backdrop";
    static final String KEY_SOFT_REFRACTION_PERCENT = "control_center_soft_refraction_percent";
    static final String KEY_HIGHLIGHT_REFRACTION_PERCENT = "control_center_highlight_refraction_percent";
    static final String KEY_ADAPTIVE_REFRACTION_PERCENT = "control_center_adaptive_refraction_percent";
    static final int DEFAULT_REFRACTION_PERCENT = 100;
    static final int MAX_REFRACTION_PERCENT = 200;
    static final String KEY_UNIFIED_GLASS = "control_center_unified_glass";
    static final String KEY_GLASS_BASE_PERCENT = "control_center_glass_base_percent";
    static final String KEY_GLASS_TINT_PERCENT = "control_center_glass_tint_percent";
    static final String KEY_GLASS_EDGE_PERCENT = "control_center_glass_edge_percent";
    static final int DEFAULT_GLASS_BASE_PERCENT = 10;
    static final int DEFAULT_GLASS_TINT_PERCENT = 12;
    static final int DEFAULT_GLASS_EDGE_PERCENT = 100;
    static final int MAX_GLASS_EDGE_PERCENT = 200;
    static final String KEY_SHORTCUT_ACTIONS = "control_center_shortcut_actions";
    static final String KEY_ENABLED = "control_center_custom_enabled";
    static final String KEY_ORDER = "control_center_tile_order";
    static final String KEY_HIDDEN = "control_center_hidden_tiles";
    static final String KEY_COLUMNS = "control_center_columns";
    static final String KEY_TILE_SCALE = "control_center_tile_scale";
    static final String KEY_CORNER_RADIUS = "control_center_corner_radius";
    static final String KEY_SPACING = "control_center_spacing";
    static final String KEY_STYLE = "control_center_tile_style";
    static final String KEY_LAYOUT = "control_center_tile_layout";
    static final String KEY_LAYOUT_PLAN = "control_center_layout_plan";
    static final String KEY_COMPONENT_ORDER = "control_center_component_order";
    static final String KEY_COMPONENT_PLACEMENT = "control_center_component_placement";
    static final String KEY_BACKGROUND_BLUR = "control_center_background_blur";
    static final String KEY_CARD_BLUR = "control_center_card_blur";
    static final String KEY_TILE_BLUR = "control_center_tile_blur";
    static final String KEY_SURFACE = "control_center_surface";
    static final String KEY_BORDER_ENABLED = "control_center_border_enabled";
    static final String KEY_BORDER_WIDTH = "control_center_border_width";
    static final String KEY_HIDE_DATE = "control_center_hide_date";
    static final String KEY_HIDE_CARRIER = "control_center_hide_carrier";
    static final String KEY_HIDE_EDIT_BUTTON = "control_center_hide_edit_button";

    static final String DEFAULT_ORDER =
            "cell,wifi,bt,airplane,mute,flashlight,screenshot,batterysaver,rotation,controls,"
                    + "custom(com.miui.screenrecorder/.service.QuickService),hotspot,satellite";

    final boolean enabled;
    final String order;
    final String hidden;
    final int columns;
    final int tileScale;
    final int cornerRadius;
    final int spacing;
    final int style;
    final String layout;
    final String layoutPlan;
    final String componentOrder;
    final String componentPlacement;
    final int backgroundBlur, cardBlur, tileBlur;
    final ControlCenterSurface surface;
    final boolean borderEnabled;
    final int borderWidthDp;
    final SystemSurfaceConfig systemSurfaces;
    final boolean hideDate;
    final boolean hideCarrier;
    final boolean hideEditButton;
    final String landscapePlan;
    final String landscapeSides;
    private final Map<String, String> panelOverrides;
    final boolean collapseMedia;
    final String foldedPlan;
    final String landscapeFoldedPlan;
    final boolean snapGuides;
    final boolean sampleGlassBackdrop;
    final boolean unifiedGlass;
    final int glassBasePercent, glassTintPercent, glassEdgePercent;
    final String shortcutActions;
    private final Refraction refraction;

    private record Refraction(int soft, int highlight, int adaptive) {
        static final Refraction DEFAULTS = new Refraction(DEFAULT_REFRACTION_PERCENT,
                DEFAULT_REFRACTION_PERCENT, DEFAULT_REFRACTION_PERCENT);

        Refraction {
            soft = Math.max(0, Math.min(MAX_REFRACTION_PERCENT, soft));
            highlight = Math.max(0, Math.min(MAX_REFRACTION_PERCENT, highlight));
            adaptive = Math.max(0, Math.min(MAX_REFRACTION_PERCENT, adaptive));
        }
    }

    int refractionPercent() {
        return switch (surface) {
            case SOFT_GLASS -> refraction.soft;
            case HIGHLIGHT_GLASS -> refraction.highlight;
            case ADAPTIVE_GLASS -> refraction.adaptive;
            default -> 0;
        };
    }

    ControlCenterConfig withRefractionPercent(int percent) {
        Refraction next = switch (surface) {
            case SOFT_GLASS -> new Refraction(percent, refraction.highlight, refraction.adaptive);
            case HIGHLIGHT_GLASS -> new Refraction(refraction.soft, percent, refraction.adaptive);
            case ADAPTIVE_GLASS -> new Refraction(refraction.soft, refraction.highlight, percent);
            default -> refraction;
        };
        return next.equals(refraction) ? this : options(landscapePlan, landscapeSides, collapseMedia,
                snapGuides, shortcutActions, sampleGlassBackdrop, next);
    }

    ControlCenterConfig resolveSurface(android.content.Context context) {
        ControlCenterSurface resolved = surface.resolve(context);
        return resolved == surface ? this : withSurface(resolved);
    }

    boolean usesUnifiedGlass() {
        return unifiedGlass && surface == ControlCenterSurface.HIGHLIGHT_GLASS;
    }

    boolean unifiedGlassChanged(ControlCenterConfig next) {
        return usesUnifiedGlass() != next.usesUnifiedGlass()
                || usesUnifiedGlass() && (glassBasePercent != next.glassBasePercent
                || glassTintPercent != next.glassTintPercent || glassEdgePercent != next.glassEdgePercent);
    }

    ControlCenterConfig withUnifiedGlass(boolean value) {
        return glassOptions(value, glassBasePercent, glassTintPercent, glassEdgePercent);
    }

    ControlCenterConfig withGlassLevels(int base, int tint, int edge) {
        return glassOptions(unifiedGlass, base, tint, edge);
    }

    private ControlCenterConfig glassOptions(boolean unified, int base, int tint, int edge) {
        return new ControlCenterConfig(enabled, order, hidden, columns, tileScale, cornerRadius,
                spacing, style, layout, layoutPlan, componentOrder, componentPlacement, backgroundBlur, cardBlur,
                tileBlur, surface, borderEnabled, borderWidthDp, systemSurfaces, hideDate, hideCarrier, hideEditButton,
                landscapePlan, landscapeSides, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop,
                refraction, foldedPlan, landscapeFoldedPlan, unified, base, tint, edge);
    }

    private ControlCenterConfig(boolean enabled, String order, String hidden, int columns,
            int tileScale, int cornerRadius, int spacing, int style, String layout) {
        this(enabled, order, hidden, columns, tileScale, cornerRadius, spacing, style, layout,
                "", "", "");
    }

    private ControlCenterConfig(boolean enabled, String order, String hidden, int columns,
            int tileScale, int cornerRadius, int spacing, int style, String layout,
            String layoutPlan, String componentOrder, String componentPlacement) {
        this(enabled, order, hidden, columns, tileScale, cornerRadius, spacing, style, layout,
                layoutPlan, componentOrder, componentPlacement, 100, 100, 100);
    }

    private ControlCenterConfig(boolean enabled, String order, String hidden, int columns,
            int tileScale, int cornerRadius, int spacing, int style, String layout,
            String layoutPlan, String componentOrder, String componentPlacement,
            int backgroundBlur, int cardBlur, int tileBlur) {
        this(enabled, order, hidden, columns, tileScale, cornerRadius, spacing, style, layout,
                layoutPlan, componentOrder, componentPlacement, backgroundBlur, cardBlur, tileBlur,
                ControlCenterSurface.DEFAULT);
    }

    private ControlCenterConfig(boolean enabled, String order, String hidden, int columns,
            int tileScale, int cornerRadius, int spacing, int style, String layout,
            String layoutPlan, String componentOrder, String componentPlacement,
            int backgroundBlur, int cardBlur, int tileBlur, ControlCenterSurface surface) {
        this(enabled, order, hidden, columns, tileScale, cornerRadius, spacing, style, layout,
                layoutPlan, componentOrder, componentPlacement, backgroundBlur, cardBlur, tileBlur,
                surface, false, 1);
    }

    private ControlCenterConfig(boolean enabled, String order, String hidden, int columns,
            int tileScale, int cornerRadius, int spacing, int style, String layout,
            String layoutPlan, String componentOrder, String componentPlacement,
            int backgroundBlur, int cardBlur, int tileBlur, ControlCenterSurface surface,
            boolean borderEnabled, int borderWidthDp) {
        this(enabled, order, hidden, columns, tileScale, cornerRadius, spacing, style, layout,
                layoutPlan, componentOrder, componentPlacement, backgroundBlur, cardBlur, tileBlur,
                surface, borderEnabled, borderWidthDp, SystemSurfaceConfig.defaults());
    }

    private ControlCenterConfig(boolean enabled, String order, String hidden, int columns,
            int tileScale, int cornerRadius, int spacing, int style, String layout,
            String layoutPlan, String componentOrder, String componentPlacement,
            int backgroundBlur, int cardBlur, int tileBlur, ControlCenterSurface surface,
            boolean borderEnabled, int borderWidthDp, SystemSurfaceConfig systemSurfaces) {
        this(enabled, order, hidden, columns, tileScale, cornerRadius, spacing, style, layout,
                layoutPlan, componentOrder, componentPlacement, backgroundBlur, cardBlur, tileBlur,
                surface, borderEnabled, borderWidthDp, systemSurfaces, false, false, false, "", "", false, false, "", false,
                Refraction.DEFAULTS, "", "", false,
                DEFAULT_GLASS_BASE_PERCENT, DEFAULT_GLASS_TINT_PERCENT, DEFAULT_GLASS_EDGE_PERCENT);
    }

    private ControlCenterConfig(boolean enabled, String order, String hidden, int columns,
            int tileScale, int cornerRadius, int spacing, int style, String layout,
            String layoutPlan, String componentOrder, String componentPlacement,
            int backgroundBlur, int cardBlur, int tileBlur, ControlCenterSurface surface,
            boolean borderEnabled, int borderWidthDp, SystemSurfaceConfig systemSurfaces,
            boolean hideDate, boolean hideCarrier, boolean hideEditButton, String landscapePlan, String landscapeSides,
            boolean collapseMedia, boolean snapGuides, String shortcutActions, boolean sampleGlassBackdrop,
            Refraction refraction, String foldedPlan, String landscapeFoldedPlan,
            boolean unifiedGlass, int glassBasePercent, int glassTintPercent, int glassEdgePercent) {
        this.enabled = enabled;
        this.order = normalizeList(order, DEFAULT_ORDER);
        this.hidden = normalizeList(hidden, "");
        this.columns = Math.max(3, Math.min(6, columns));
        this.tileScale = Math.max(70, Math.min(130, tileScale));
        this.cornerRadius = Math.max(0, Math.min(32, cornerRadius));
        this.spacing = Math.max(0, Math.min(24, spacing));
        this.style = Math.max(0, Math.min(2, style));
        this.layout = ControlCenterTileLayout.normalize(layout);
        this.layoutPlan = ControlCenterLayoutPlan.normalize(layoutPlan);
        this.componentOrder = normalizeList(componentOrder, "");
        this.componentPlacement = normalizePlacement(componentPlacement);
        this.backgroundBlur = Math.max(0, Math.min(100, backgroundBlur));
        this.cardBlur = Math.max(0, Math.min(100, cardBlur));
        this.tileBlur = Math.max(0, Math.min(100, tileBlur));
        this.surface = surface == null ? ControlCenterSurface.DEFAULT : surface;
        this.borderEnabled = borderEnabled;
        this.borderWidthDp = Math.max(1, Math.min(4, borderWidthDp));
        this.systemSurfaces = systemSurfaces == null ? SystemSurfaceConfig.defaults() : systemSurfaces;
        this.hideDate = hideDate;
        this.hideCarrier = hideCarrier;
        this.hideEditButton = hideEditButton;
        this.landscapePlan = ControlCenterLayoutPlan.normalize(landscapePlan);
        panelOverrides = parsePanelOverrides(this.landscapePlan, landscapeSides);
        this.landscapeSides = serializePlacement(panelOverrides);
        this.collapseMedia = collapseMedia;
        this.foldedPlan = foldedPlan;
        this.landscapeFoldedPlan = this.landscapePlan.isEmpty() ? "" : landscapeFoldedPlan;
        this.snapGuides = snapGuides;
        this.sampleGlassBackdrop = sampleGlassBackdrop;
        this.unifiedGlass = unifiedGlass;
        this.glassBasePercent = Math.max(0, Math.min(100, glassBasePercent));
        this.glassTintPercent = Math.max(0, Math.min(100, glassTintPercent));
        this.glassEdgePercent = Math.max(0, Math.min(MAX_GLASS_EDGE_PERCENT, glassEdgePercent));
        this.refraction = refraction;
        this.shortcutActions = ShortcutTileConfig.normalize(shortcutActions);
    }

    static ControlCenterConfig defaults() {
        return new ControlCenterConfig(false, DEFAULT_ORDER, "", 4, 100, 18, 4, 0, "");
    }

    static ControlCenterConfig fromBundle(Bundle values) {
        if (values == null) return defaults();
        ControlCenterConfig fallback = defaults();
        return new ControlCenterConfig(values.getBoolean(KEY_ENABLED, fallback.enabled),
                values.getString(KEY_ORDER, fallback.order),
                values.getString(KEY_HIDDEN, fallback.hidden),
                values.getInt(KEY_COLUMNS, fallback.columns),
                values.getInt(KEY_TILE_SCALE, fallback.tileScale),
                values.getInt(KEY_CORNER_RADIUS, fallback.cornerRadius),
                values.getInt(KEY_SPACING, fallback.spacing),
                values.getInt(KEY_STYLE, fallback.style),
                values.getString(KEY_LAYOUT, fallback.layout),
                values.getString(KEY_LAYOUT_PLAN, fallback.layoutPlan),
                values.getString(KEY_COMPONENT_ORDER, fallback.componentOrder),
                values.getString(KEY_COMPONENT_PLACEMENT, fallback.componentPlacement),
                values.getInt(KEY_BACKGROUND_BLUR, 100), values.getInt(KEY_CARD_BLUR, 100), values.getInt(KEY_TILE_BLUR, 100),
                ControlCenterSurface.fromOrdinal(values.getInt(KEY_SURFACE, 0)),
                values.getBoolean(KEY_BORDER_ENABLED, false), values.getInt(KEY_BORDER_WIDTH, 1),
                SystemSurfaceConfig.fromBundle(values), values.getBoolean(KEY_HIDE_DATE, false),
                values.getBoolean(KEY_HIDE_CARRIER, false), values.getBoolean(KEY_HIDE_EDIT_BUTTON, false),
                values.getString(KEY_LANDSCAPE_PLAN, ""), values.getString(KEY_LANDSCAPE_SIDES, ""),
                values.getBoolean(KEY_COLLAPSE_MEDIA, false), values.getBoolean(KEY_SNAP_GUIDES, false),
                values.getString(KEY_SHORTCUT_ACTIONS, ""), values.getBoolean(KEY_SAMPLE_GLASS_BACKDROP, false),
                new Refraction(values.getInt(KEY_SOFT_REFRACTION_PERCENT, DEFAULT_REFRACTION_PERCENT),
                        values.getInt(KEY_HIGHLIGHT_REFRACTION_PERCENT, DEFAULT_REFRACTION_PERCENT),
                        values.getInt(KEY_ADAPTIVE_REFRACTION_PERCENT, DEFAULT_REFRACTION_PERCENT)),
                normalizeFoldedPlan(values.getString(KEY_FOLDED_PLAN, "")),
                normalizeFoldedPlan(values.getString(KEY_LANDSCAPE_FOLDED_PLAN, "")),
                values.getBoolean(KEY_UNIFIED_GLASS, false), values.getInt(KEY_GLASS_BASE_PERCENT, DEFAULT_GLASS_BASE_PERCENT),
                values.getInt(KEY_GLASS_TINT_PERCENT, DEFAULT_GLASS_TINT_PERCENT),
                values.getInt(KEY_GLASS_EDGE_PERCENT, DEFAULT_GLASS_EDGE_PERCENT));
    }

    static ControlCenterConfig read(SharedPreferences values) {
        ControlCenterConfig fallback = defaults();
        return new ControlCenterConfig(values.getBoolean(KEY_ENABLED, fallback.enabled),
                values.getString(KEY_ORDER, fallback.order),
                values.getString(KEY_HIDDEN, fallback.hidden),
                values.getInt(KEY_COLUMNS, fallback.columns),
                values.getInt(KEY_TILE_SCALE, fallback.tileScale),
                values.getInt(KEY_CORNER_RADIUS, fallback.cornerRadius),
                values.getInt(KEY_SPACING, fallback.spacing),
                values.getInt(KEY_STYLE, fallback.style),
                values.getString(KEY_LAYOUT, fallback.layout),
                values.getString(KEY_LAYOUT_PLAN, fallback.layoutPlan),
                values.getString(KEY_COMPONENT_ORDER, fallback.componentOrder),
                values.getString(KEY_COMPONENT_PLACEMENT, fallback.componentPlacement),
                values.getInt(KEY_BACKGROUND_BLUR, 100), values.getInt(KEY_CARD_BLUR, 100), values.getInt(KEY_TILE_BLUR, 100),
                ControlCenterSurface.fromOrdinal(values.getInt(KEY_SURFACE, 0)),
                values.getBoolean(KEY_BORDER_ENABLED, false), values.getInt(KEY_BORDER_WIDTH, 1),
                SystemSurfaceConfig.read(values), values.getBoolean(KEY_HIDE_DATE, false),
                values.getBoolean(KEY_HIDE_CARRIER, false), values.getBoolean(KEY_HIDE_EDIT_BUTTON, false),
                values.getString(KEY_LANDSCAPE_PLAN, ""), values.getString(KEY_LANDSCAPE_SIDES, ""),
                values.getBoolean(KEY_COLLAPSE_MEDIA, false), values.getBoolean(KEY_SNAP_GUIDES, false),
                values.getString(KEY_SHORTCUT_ACTIONS, ""), values.getBoolean(KEY_SAMPLE_GLASS_BACKDROP, false),
                new Refraction(values.getInt(KEY_SOFT_REFRACTION_PERCENT, DEFAULT_REFRACTION_PERCENT),
                        values.getInt(KEY_HIGHLIGHT_REFRACTION_PERCENT, DEFAULT_REFRACTION_PERCENT),
                        values.getInt(KEY_ADAPTIVE_REFRACTION_PERCENT, DEFAULT_REFRACTION_PERCENT)),
                normalizeFoldedPlan(values.getString(KEY_FOLDED_PLAN, "")),
                normalizeFoldedPlan(values.getString(KEY_LANDSCAPE_FOLDED_PLAN, "")),
                values.getBoolean(KEY_UNIFIED_GLASS, false), values.getInt(KEY_GLASS_BASE_PERCENT, DEFAULT_GLASS_BASE_PERCENT),
                values.getInt(KEY_GLASS_TINT_PERCENT, DEFAULT_GLASS_TINT_PERCENT),
                values.getInt(KEY_GLASS_EDGE_PERCENT, DEFAULT_GLASS_EDGE_PERCENT));
    }

    void writeTo(Bundle values) {
        values.putBoolean(KEY_ENABLED, enabled);
        values.putString(KEY_ORDER, order);
        values.putString(KEY_HIDDEN, hidden);
        values.putInt(KEY_COLUMNS, columns);
        values.putInt(KEY_TILE_SCALE, tileScale);
        values.putInt(KEY_CORNER_RADIUS, cornerRadius);
        values.putInt(KEY_SPACING, spacing);
        values.putInt(KEY_STYLE, style);
        values.putString(KEY_LAYOUT, layout);
        values.putString(KEY_LAYOUT_PLAN, layoutPlan);
        values.putString(KEY_COMPONENT_ORDER, componentOrder);
        values.putString(KEY_COMPONENT_PLACEMENT, componentPlacement);
        values.putInt(KEY_BACKGROUND_BLUR, backgroundBlur);
        values.putInt(KEY_CARD_BLUR, cardBlur);
        values.putInt(KEY_TILE_BLUR, tileBlur);
        values.putInt(KEY_SURFACE, surface.ordinal());
        values.putBoolean(KEY_BORDER_ENABLED, borderEnabled);
        values.putInt(KEY_BORDER_WIDTH, borderWidthDp);
        values.putBoolean(KEY_HIDE_DATE, hideDate);
        values.putBoolean(KEY_HIDE_CARRIER, hideCarrier);
        values.putBoolean(KEY_HIDE_EDIT_BUTTON, hideEditButton);
        values.putString(KEY_LANDSCAPE_PLAN, landscapePlan);
        values.putString(KEY_LANDSCAPE_SIDES, landscapeSides);
        values.putBoolean(KEY_COLLAPSE_MEDIA, collapseMedia);
        values.putString(KEY_FOLDED_PLAN, foldedPlan);
        values.putString(KEY_LANDSCAPE_FOLDED_PLAN, landscapeFoldedPlan);
        values.putBoolean(KEY_SNAP_GUIDES, snapGuides);
        values.putBoolean(KEY_SAMPLE_GLASS_BACKDROP, sampleGlassBackdrop);
        values.putBoolean(KEY_UNIFIED_GLASS, unifiedGlass);
        values.putInt(KEY_GLASS_BASE_PERCENT, glassBasePercent);
        values.putInt(KEY_GLASS_TINT_PERCENT, glassTintPercent);
        values.putInt(KEY_GLASS_EDGE_PERCENT, glassEdgePercent);
        values.putInt(KEY_SOFT_REFRACTION_PERCENT, refraction.soft);
        values.putInt(KEY_HIGHLIGHT_REFRACTION_PERCENT, refraction.highlight);
        values.putInt(KEY_ADAPTIVE_REFRACTION_PERCENT, refraction.adaptive);
        values.putString(KEY_SHORTCUT_ACTIONS, shortcutActions);
        systemSurfaces.writeTo(values);
    }

    void writeTo(SharedPreferences.Editor editor) {
        editor.putBoolean(KEY_ENABLED, enabled);
        editor.putString(KEY_ORDER, order);
        editor.putString(KEY_HIDDEN, hidden);
        editor.putInt(KEY_COLUMNS, columns);
        editor.putInt(KEY_TILE_SCALE, tileScale);
        editor.putInt(KEY_CORNER_RADIUS, cornerRadius);
        editor.putInt(KEY_SPACING, spacing);
        editor.putInt(KEY_STYLE, style);
        editor.putString(KEY_LAYOUT, layout);
        editor.putString(KEY_LAYOUT_PLAN, layoutPlan);
        editor.putString(KEY_COMPONENT_ORDER, componentOrder);
        editor.putString(KEY_COMPONENT_PLACEMENT, componentPlacement);
        editor.putInt(KEY_BACKGROUND_BLUR, backgroundBlur);
        editor.putInt(KEY_CARD_BLUR, cardBlur);
        editor.putInt(KEY_TILE_BLUR, tileBlur);
        editor.putInt(KEY_SURFACE, surface.ordinal());
        editor.putBoolean(KEY_BORDER_ENABLED, borderEnabled);
        editor.putInt(KEY_BORDER_WIDTH, borderWidthDp);
        editor.putBoolean(KEY_HIDE_DATE, hideDate);
        editor.putBoolean(KEY_HIDE_CARRIER, hideCarrier);
        editor.putBoolean(KEY_HIDE_EDIT_BUTTON, hideEditButton);
        editor.putString(KEY_LANDSCAPE_PLAN, landscapePlan);
        editor.putString(KEY_LANDSCAPE_SIDES, landscapeSides);
        editor.putBoolean(KEY_COLLAPSE_MEDIA, collapseMedia);
        editor.putString(KEY_FOLDED_PLAN, foldedPlan);
        editor.putString(KEY_LANDSCAPE_FOLDED_PLAN, landscapeFoldedPlan);
        editor.putBoolean(KEY_SNAP_GUIDES, snapGuides);
        editor.putBoolean(KEY_SAMPLE_GLASS_BACKDROP, sampleGlassBackdrop);
        editor.putBoolean(KEY_UNIFIED_GLASS, unifiedGlass);
        editor.putInt(KEY_GLASS_BASE_PERCENT, glassBasePercent);
        editor.putInt(KEY_GLASS_TINT_PERCENT, glassTintPercent);
        editor.putInt(KEY_GLASS_EDGE_PERCENT, glassEdgePercent);
        editor.putInt(KEY_SOFT_REFRACTION_PERCENT, refraction.soft);
        editor.putInt(KEY_HIGHLIGHT_REFRACTION_PERCENT, refraction.highlight);
        editor.putInt(KEY_ADAPTIVE_REFRACTION_PERCENT, refraction.adaptive);
        editor.putString(KEY_SHORTCUT_ACTIONS, shortcutActions);
        systemSurfaces.writeTo(editor);
    }

    ControlCenterConfig withLandscapePlan(String value) {
        return options(value, landscapeSides, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop, refraction);
    }

    ControlCenterConfig withLandscapeSides(String value) {
        return options(landscapePlan, value, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop, refraction);
    }

    private static Map<String, String> parsePanelOverrides(String encoded, String sides) {
        LinkedHashMap<String, String> result = new LinkedHashMap<>();
        if (sides == null || sides.isEmpty() || encoded.isEmpty()) return result;
        ControlCenterLayoutPlan plan = ControlCenterLayoutPlan.decode(encoded);
        if (plan == null) return result;
        Set<String> ids = new LinkedHashSet<>();
        for (boolean compact : new boolean[]{false, true}) {
            for (var item : plan.mode(compact).items) ids.add(panelKey(compact, item.id));
        }
        for (String assignment : sides.split(",")) {
            String[] pair = assignment.split("=", 2);
            if (pair.length == 2 && ids.contains(pair[0])
                    && ("left".equals(pair[1]) || "right".equals(pair[1]))) result.put(pair[0], pair[1]);
        }
        return result;
    }

    private static String panelKey(boolean compact, String id) {
        return (compact ? "c:" : "r:") + id;
    }

    String landscapeSide(boolean compact, String id) {
        return panelOverrides.getOrDefault(panelKey(compact, id), "");
    }

    ControlCenterConfig withLandscapeSide(boolean compact, String id, String side) {
        Map<String, String> next = new LinkedHashMap<>(panelOverrides);
        String key = panelKey(compact, id);
        if ("left".equals(side) || "right".equals(side)) next.put(key, side);
        else next.remove(key);
        return withLandscapeSides(serializePlacement(next));
    }

    ControlCenterConfig withCollapseMedia(boolean value) {
        return options(landscapePlan, landscapeSides, value, snapGuides, shortcutActions, sampleGlassBackdrop, refraction);
    }

    ControlCenterConfig withSnapGuides(boolean value) {
        return options(landscapePlan, landscapeSides, collapseMedia, value, shortcutActions, sampleGlassBackdrop, refraction);
    }

    ControlCenterConfig withSampleGlassBackdrop(boolean value) {
        return options(landscapePlan, landscapeSides, collapseMedia, snapGuides, shortcutActions, value, refraction);
    }

    ControlCenterConfig withShortcutActions(String value) {
        return options(landscapePlan, landscapeSides, collapseMedia, snapGuides, value, sampleGlassBackdrop, refraction);
    }

    private ControlCenterConfig options(String landscapePlan, String landscapeSides,
            boolean collapseMedia, boolean snapGuides, String shortcutActions, boolean sampleGlassBackdrop,
            Refraction refraction) {
        return new ControlCenterConfig(enabled, order, hidden, columns, tileScale, cornerRadius,
                spacing, style, layout, layoutPlan, componentOrder, componentPlacement, backgroundBlur, cardBlur,
                tileBlur, surface, borderEnabled, borderWidthDp, systemSurfaces, hideDate, hideCarrier, hideEditButton,
                landscapePlan, landscapeSides, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop, refraction,
                foldedPlan, landscapeFoldedPlan, unifiedGlass, glassBasePercent, glassTintPercent, glassEdgePercent);
    }

    String planFor(boolean horizontal) {
        return horizontal && !landscapePlan.isEmpty() ? landscapePlan : layoutPlan;
    }

    String foldedPlanFor(boolean horizontal) {
        return horizontal && !landscapePlan.isEmpty() ? landscapeFoldedPlan : foldedPlan;
    }

    private static String normalizeFoldedPlan(String value) {
        ControlCenterLayoutPlan plan = ControlCenterLayoutPlan.decode(value);
        if (plan == null || (plan.regular.items.isEmpty() && plan.compact.items.isEmpty())) return "";
        return plan.encode();
    }

    ControlCenterConfig withFoldedPlan(boolean horizontal, String value) {
        String next = normalizeFoldedPlan(value);
        return new ControlCenterConfig(enabled, order, hidden, columns, tileScale, cornerRadius,
                spacing, style, layout, layoutPlan, componentOrder, componentPlacement, backgroundBlur, cardBlur,
                tileBlur, surface, borderEnabled, borderWidthDp, systemSurfaces, hideDate, hideCarrier, hideEditButton,
                landscapePlan, landscapeSides, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop, refraction,
                horizontal ? foldedPlan : next, horizontal ? next : landscapeFoldedPlan,
                unifiedGlass, glassBasePercent, glassTintPercent, glassEdgePercent);
    }

    ControlCenterConfig withEnabled(boolean value) {
        return copy(value, order, hidden, columns, tileScale, cornerRadius, spacing, style, layout);
    }

    ControlCenterConfig withOrder(String value) {
        return copy(enabled, value, hidden, columns, tileScale, cornerRadius, spacing, style, layout);
    }

    ControlCenterConfig withHidden(String value) {
        return copy(enabled, order, value, columns, tileScale, cornerRadius, spacing, style, layout);
    }

    ControlCenterConfig withColumns(int value) {
        ControlCenterConfig next = copy(enabled, order, hidden, value, tileScale, cornerRadius,
                spacing, style, layout);
        ControlCenterLayoutPlan plan = ControlCenterLayoutPlan.decode(layoutPlan);
        if (plan == null) return next;
        return next.withLayoutPlan(plan.withMode(false,
                plan.regular.withColumns(next.columns)).encode());
    }

    ControlCenterConfig withTileScale(int value) {
        return copy(enabled, order, hidden, columns, value, cornerRadius, spacing, style, layout);
    }

    ControlCenterConfig withCornerRadius(int value) {
        return copy(enabled, order, hidden, columns, tileScale, value, spacing, style, layout);
    }

    ControlCenterConfig withSpacing(int value) {
        return copy(enabled, order, hidden, columns, tileScale, cornerRadius, value, style, layout);
    }

    ControlCenterConfig withStyle(int value) {
        return copy(enabled, order, hidden, columns, tileScale, cornerRadius, spacing, value, layout);
    }

    ControlCenterConfig withTileLayout(String value) {
        return copy(enabled, order, hidden, columns, tileScale, cornerRadius, spacing, style, value);
    }

    ControlCenterConfig withLayoutPlan(String value) {
        return new ControlCenterConfig(enabled, order, hidden, columns, tileScale, cornerRadius,
                spacing, style, layout, value, componentOrder, componentPlacement, backgroundBlur, cardBlur, tileBlur,
                surface, borderEnabled, borderWidthDp, systemSurfaces, hideDate, hideCarrier, hideEditButton,
                landscapePlan, landscapeSides, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop, refraction,
                foldedPlan, landscapeFoldedPlan, unifiedGlass, glassBasePercent, glassTintPercent, glassEdgePercent);
    }

    ControlCenterConfig withComponentOrder(String value) {
        return new ControlCenterConfig(enabled, order, hidden, columns, tileScale, cornerRadius,
                spacing, style, layout, layoutPlan, value, componentPlacement, backgroundBlur, cardBlur, tileBlur,
                surface, borderEnabled, borderWidthDp, systemSurfaces, hideDate, hideCarrier, hideEditButton,
                landscapePlan, landscapeSides, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop, refraction,
                foldedPlan, landscapeFoldedPlan, unifiedGlass, glassBasePercent, glassTintPercent, glassEdgePercent);
    }

    ControlCenterConfig withBlur(int background, int card, int tile) {
        return new ControlCenterConfig(enabled, order, hidden, columns, tileScale, cornerRadius,
                spacing, style, layout, layoutPlan, componentOrder, componentPlacement, background, card, tile,
                surface, borderEnabled, borderWidthDp, systemSurfaces, hideDate, hideCarrier, hideEditButton,
                landscapePlan, landscapeSides, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop, refraction,
                foldedPlan, landscapeFoldedPlan, unifiedGlass, glassBasePercent, glassTintPercent, glassEdgePercent);
    }

    ControlCenterConfig withSurface(ControlCenterSurface value) {
        return new ControlCenterConfig(enabled, order, hidden, columns, tileScale, cornerRadius,
                spacing, style, layout, layoutPlan, componentOrder, componentPlacement,
                backgroundBlur, cardBlur, tileBlur, value, borderEnabled, borderWidthDp,
                systemSurfaces, hideDate, hideCarrier, hideEditButton,
                landscapePlan, landscapeSides, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop, refraction,
                foldedPlan, landscapeFoldedPlan, unifiedGlass, glassBasePercent, glassTintPercent, glassEdgePercent);
    }

    ControlCenterConfig withGlobalBorder(boolean enabled, int widthDp) {
        return new ControlCenterConfig(this.enabled, order, hidden, columns, tileScale, cornerRadius,
                spacing, style, layout, layoutPlan, componentOrder, componentPlacement,
                backgroundBlur, cardBlur, tileBlur, surface, enabled, widthDp, systemSurfaces,
                hideDate, hideCarrier, hideEditButton,
                landscapePlan, landscapeSides, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop, refraction,
                foldedPlan, landscapeFoldedPlan, unifiedGlass, glassBasePercent, glassTintPercent, glassEdgePercent);
    }

    ControlCenterConfig withSystemSurfaces(SystemSurfaceConfig value) {
        return new ControlCenterConfig(enabled, order, hidden, columns, tileScale, cornerRadius,
                spacing, style, layout, layoutPlan, componentOrder, componentPlacement,
                backgroundBlur, cardBlur, tileBlur, surface, borderEnabled, borderWidthDp, value,
                hideDate, hideCarrier, hideEditButton,
                landscapePlan, landscapeSides, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop, refraction,
                foldedPlan, landscapeFoldedPlan, unifiedGlass, glassBasePercent, glassTintPercent, glassEdgePercent);
    }

    ControlCenterConfig withHideDate(boolean value) {
        return new ControlCenterConfig(enabled, order, hidden, columns, tileScale, cornerRadius,
                spacing, style, layout, layoutPlan, componentOrder, componentPlacement,
                backgroundBlur, cardBlur, tileBlur, surface, borderEnabled, borderWidthDp,
                systemSurfaces, value, hideCarrier, hideEditButton,
                landscapePlan, landscapeSides, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop, refraction,
                foldedPlan, landscapeFoldedPlan, unifiedGlass, glassBasePercent, glassTintPercent, glassEdgePercent);
    }

    ControlCenterConfig withHideCarrier(boolean value) {
        return new ControlCenterConfig(enabled, order, hidden, columns, tileScale, cornerRadius,
                spacing, style, layout, layoutPlan, componentOrder, componentPlacement,
                backgroundBlur, cardBlur, tileBlur, surface, borderEnabled, borderWidthDp,
                systemSurfaces, hideDate, value, hideEditButton,
                landscapePlan, landscapeSides, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop, refraction,
                foldedPlan, landscapeFoldedPlan, unifiedGlass, glassBasePercent, glassTintPercent, glassEdgePercent);
    }

    ControlCenterConfig withHideEditButton(boolean value) {
        return new ControlCenterConfig(enabled, order, hidden, columns, tileScale, cornerRadius,
                spacing, style, layout, layoutPlan, componentOrder, componentPlacement,
                backgroundBlur, cardBlur, tileBlur, surface, borderEnabled, borderWidthDp,
                systemSurfaces, hideDate, hideCarrier, value,
                landscapePlan, landscapeSides, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop, refraction,
                foldedPlan, landscapeFoldedPlan, unifiedGlass, glassBasePercent, glassTintPercent, glassEdgePercent);
    }

    ControlCenterConfig withComponentSide(String spec, String side) {
        LinkedHashMap<String, String> values = parsePlacement(componentPlacement);
        String normalizedSpec = normalizeSpec(spec);
        String normalizedSide = side == null ? "" : side.trim().toLowerCase(Locale.ROOT);
        if (normalizedSpec.isEmpty() || (!"left".equals(normalizedSide)
                && !"right".equals(normalizedSide))) {
            values.remove(normalizedSpec);
        } else {
            values.put(normalizedSpec, normalizedSide);
        }
        return withComponentPlacement(serializePlacement(values));
    }

    String componentSide(String spec) {
        String normalizedSpec = normalizeSpec(spec);
        if (normalizedSpec.isEmpty()) return "";
        return parsePlacement(componentPlacement).getOrDefault(normalizedSpec, "");
    }

    ControlCenterConfig clearCustomization() {
        return new ControlCenterConfig(enabled, "", "", 4, 100, 0, 0, 0, "", "", "", "")
                .withSystemSurfaces(systemSurfaces).withHideDate(hideDate)
                .withHideCarrier(hideCarrier).withHideEditButton(hideEditButton);
    }

    boolean hasTileOrderOverride() {
        String normalizedDefault = normalizeList(DEFAULT_ORDER, "");
        return !hidden.isEmpty() || (!order.isEmpty() && !normalizedDefault.equals(order));
    }

    boolean hasLegacyLayoutOverride() {
        return hasTileOrderOverride() || !layout.isEmpty() || !componentOrder.isEmpty()
                || !componentPlacement.isEmpty();
    }

    boolean hasShapeOverride() {
        return !layout.isEmpty();
    }

    boolean hasLayoutPlanOverride() {
        return !layoutPlan.isEmpty() || !landscapePlan.isEmpty();
    }

    boolean hasGridOverride() {
        return columns != 4;
    }

    boolean hasVisualOverride() {
        return hasGridOverride() || tileScale != 100 || cornerRadius != 0 || spacing != 0
                || style != 0 || hasShapeOverride() || hasLayoutPlanOverride()
                || backgroundBlur != 100 || cardBlur != 100 || tileBlur != 100
                || surface != ControlCenterSurface.DEFAULT || borderEnabled;
    }

    int tileWidth(String spec) {
        return ControlCenterTileLayout.width(layout, spec, columns);
    }

    int tileHeight(String spec) {
        return ControlCenterTileLayout.height(layout, spec);
    }

    ControlCenterConfig withTileShape(String spec, int width, int height) {
        ControlCenterConfig next = withTileLayout(ControlCenterTileLayout.set(layout, spec,
                width, height, columns, ControlCenterComponentSpec.isSpecial(spec)));
        return next.withPlanShape(spec, next.tileWidth(spec), next.tileHeight(spec), true);
    }

    ControlCenterConfig withoutTileShape(String spec) {
        ControlCenterConfig next = withTileLayout(ControlCenterTileLayout.remove(layout, spec));
        boolean component = ControlCenterComponentSpec.isSpecial(spec);
        return next.withPlanShape(spec,
                component ? ControlCenterComponentSpec.defaultSpan(spec) : 1,
                component ? ControlCenterComponentSpec.defaultRows(spec) : 1, false);
    }

    private ControlCenterConfig withPlanShape(String spec, int width, int height,
            boolean addMissing) {
        ControlCenterLayoutPlan plan = ControlCenterLayoutPlan.decode(layoutPlan);
        if (plan == null) return this;
        String normalized = normalizeSpec(spec);
        if (normalized.isEmpty() || normalized.length() > 128) return this;
        for (boolean compact : new boolean[] {false, true}) {
            ControlCenterLayoutPlan.Mode mode = plan.mode(compact);
            ArrayList<ControlCenterLayoutPlan.Item> items = new ArrayList<>();
            boolean found = false;
            for (ControlCenterLayoutPlan.Item item : mode.items) {
                if (item.containsSpec(normalized)) {
                    items.add(item.type == ControlCenterLayoutPlan.Type.GROUP ? item
                            : item.withSize(Math.min(mode.columns, width), height));
                    found = true;
                } else {
                    items.add(item);
                }
            }
            if (!found && addMissing) {
                int safeWidth = Math.min(mode.columns, width);
                items.add(ControlCenterComponentSpec.isSpecial(normalized)
                        ? ControlCenterLayoutPlan.Item.component(normalized,
                                ControlCenterLayoutPlan.UNPLACED,
                                ControlCenterLayoutPlan.UNPLACED, safeWidth, height)
                        : ControlCenterLayoutPlan.Item.tile(normalized,
                                ControlCenterLayoutPlan.UNPLACED,
                                ControlCenterLayoutPlan.UNPLACED, safeWidth, height));
            }
            plan = plan.withMode(compact, mode.withItems(items));
        }
        return withLayoutPlan(plan.encode());
    }

    boolean isHidden(String spec) {
        if (spec == null || spec.isEmpty()) return false;
        String normalized = canonicalSpec(spec.toLowerCase(Locale.ROOT));
        return new LinkedHashSet<>(Arrays.asList(hidden.split(","))).contains(normalized);
    }

    Set<String> orderedSpecs() {
        if (order.isEmpty()) return new LinkedHashSet<>();
        return new LinkedHashSet<>(Arrays.asList(order.split(",")));
    }

    private ControlCenterConfig copy(boolean nextEnabled, String nextOrder, String nextHidden,
            int nextColumns, int nextScale, int nextRadius, int nextSpacing, int nextStyle,
            String nextLayout) {
        return new ControlCenterConfig(nextEnabled, nextOrder, nextHidden, nextColumns,
                nextScale, nextRadius, nextSpacing, nextStyle, nextLayout, layoutPlan, componentOrder,
                componentPlacement, backgroundBlur, cardBlur, tileBlur, surface, borderEnabled, borderWidthDp,
                systemSurfaces, hideDate, hideCarrier, hideEditButton,
                landscapePlan, landscapeSides, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop, refraction,
                foldedPlan, landscapeFoldedPlan, unifiedGlass, glassBasePercent, glassTintPercent, glassEdgePercent);
    }

    private ControlCenterConfig withComponentPlacement(String value) {
        return new ControlCenterConfig(enabled, order, hidden, columns, tileScale, cornerRadius,
                spacing, style, layout, layoutPlan, componentOrder, value, backgroundBlur, cardBlur, tileBlur,
                surface, borderEnabled, borderWidthDp, systemSurfaces, hideDate, hideCarrier, hideEditButton,
                landscapePlan, landscapeSides, collapseMedia, snapGuides, shortcutActions, sampleGlassBackdrop, refraction,
                foldedPlan, landscapeFoldedPlan, unifiedGlass, glassBasePercent, glassTintPercent, glassEdgePercent);
    }

    private static String normalizeList(String value, String fallback) {
        if (value == null) return fallback;
        if (value.trim().isEmpty()) return "";
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String item : value.toLowerCase(Locale.ROOT).split(",")) {
            String trimmed = item.trim();
            String canonical = canonicalSpec(trimmed);
            if (!canonical.isEmpty() && canonical.length() <= 128) result.add(canonical);
        }
        return String.join(",", result);
    }

    private static String normalizePlacement(String value) {
        return serializePlacement(parsePlacement(value));
    }

    private static LinkedHashMap<String, String> parsePlacement(String value) {
        LinkedHashMap<String, String> result = new LinkedHashMap<>();
        if (value == null || value.trim().isEmpty()) return result;
        for (String entry : value.split(",")) {
            String[] pair = entry.trim().split("=", 2);
            if (pair.length != 2) continue;
            String spec = normalizeSpec(pair[0]);
            String side = pair[1].trim().toLowerCase(Locale.ROOT);
            if (ControlCenterComponentSpec.isSpecial(spec)
                    && ("left".equals(side) || "right".equals(side))) {
                result.put(spec, side);
            }
        }
        return result;
    }

    private static String serializePlacement(Map<String, String> values) {
        StringBuilder result = new StringBuilder();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (result.length() > 0) result.append(',');
            result.append(entry.getKey()).append('=').append(entry.getValue());
        }
        return result.toString();
    }

    private static String normalizeSpec(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    static String canonicalSpec(String value) {
        value = normalizeSpec(value);
        if (value.startsWith("custom(") && value.endsWith(")")) {
            int slash = value.indexOf('/', 7);
            if (slash > 7) {
                String packageName = value.substring(7, slash);
                String className = value.substring(slash + 1, value.length() - 1);
                if (className.startsWith(packageName + ".")) {
                    return "custom(" + packageName + "/" + className.substring(packageName.length()) + ")";
                }
            }
        }
        switch (value) {
            case "silent":
                return "mute";
            case "battery":
                return "batterysaver";
            case "location":
                return "gps";
            case "screenrecord":
                return "custom(com.miui.screenrecorder/.service.quickservice)";
            default:
                return value;
        }
    }
}
