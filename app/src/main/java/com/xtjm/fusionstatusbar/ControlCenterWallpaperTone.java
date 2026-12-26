package com.xtjm.fusionstatusbar;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import java.util.ArrayList;
import java.util.WeakHashMap;

/** One wallpaper palette subscription per process, shared by attached consumers. */
final class ControlCenterWallpaperTone {
    private static final WeakHashMap<View, Boolean> owners = new WeakHashMap<>();
    private static WallpaperManager manager;
    private static Boolean bright;
    private static final WallpaperManager.OnColorsChangedListener listener = (colors, which) -> {
        if (manager != null && (which & WallpaperManager.FLAG_SYSTEM) != 0) update(colors);
    };

    private ControlCenterWallpaperTone() { }

    static Boolean bright() { return bright; }

    static void watch(View view) {
        if (owners.put(view, Boolean.TRUE) != null || manager != null) return;
        WallpaperManager source = view.getContext().getSystemService(WallpaperManager.class);
        if (source == null) return;
        try {
            source.addOnColorsChangedListener(listener, new Handler(Looper.getMainLooper()));
            manager = source;
            update(source.getWallpaperColors(WallpaperManager.FLAG_SYSTEM));
        } catch (RuntimeException unavailable) {
            ModuleLog.w(FusionModule.TAG, "control-center wallpaper colors unavailable", unavailable);
        }
    }

    static void unwatch(View view) {
        if (owners.remove(view) == null || !owners.isEmpty()) return;
        if (manager != null) {
            WallpaperManager active = manager;
            manager = null;
            RuntimeCleanup.run("control-center wallpaper colors", () -> active.removeOnColorsChangedListener(listener));
        }
        bright = null;
    }

    static void update(WallpaperColors colors) {
        Boolean next = null;
        if (colors != null) {
            float luminance = Color.luminance(colors.getPrimaryColor().toArgb());
            next = luminance >= (Boolean.TRUE.equals(bright) ? .29f : .36f);
        }
        if (java.util.Objects.equals(bright, next)) return;
        bright = next;
        for (View owner : new ArrayList<>(owners.keySet())) {
            if (owner instanceof ControlCenterGridEditor editor) editor.refreshGlassTone();
            else if (owner != null) owner.postInvalidateOnAnimation();
        }
    }
}
