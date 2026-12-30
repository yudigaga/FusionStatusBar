package com.xtjm.fusionstatusbar;

import android.content.Context;
import androidx.core.graphics.ColorUtils;

/** Shared by the control center canvas and SystemUI. Layer opacity is applied by the host once. */
final class ControlCenterUnifiedGlass {
    private ControlCenterUnifiedGlass() { }

    static int base(Context context, ControlCenterConfig config) {
        return ControlCenterMaterials.color(ControlCenterSurface.night(context) ? 0xff212630 : 0xffffffff,
                config.glassBasePercent);
    }

    static int accent(String spec) {
        if ("cell".equals(spec)) return 0xff18c354;
        if ("autobrightness".equals(spec) || "flashlight".equals(spec)
                || "papermode".equals(spec)) return 0xffff9e00;
        if ("mute".equals(spec)) return 0xffff514b;
        return 0xff3482f6;
    }

    static int body(Context context, ControlCenterConfig config, boolean active, int accent) {
        int base = base(context, config);
        if (!active || config.glassTintPercent == 0) return base;
        return ColorUtils.compositeColors(ControlCenterMaterials.color(accent, config.glassTintPercent), base);
    }

    static int foreground(Context context, ControlCenterConfig config) {
        boolean light = config.glassBasePercent >= 55 ? !ControlCenterSurface.night(context)
                : Boolean.TRUE.equals(ControlCenterWallpaperTone.bright());
        return light ? 0xff202124 : 0xffffffff;
    }

    static int progress(Context context, ControlCenterConfig config) {
        return progress(foreground(context, config));
    }

    static int progress(int neutralForeground) {
        return ControlCenterMaterials.color(neutralForeground, 48);
    }

    static int edge(ControlCenterConfig config, int strength) {
        return config.usesUnifiedGlass() ? Math.round(strength * config.glassEdgePercent / 100f) : strength;
    }
}
