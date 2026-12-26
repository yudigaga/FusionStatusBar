package com.xtjm.fusionstatusbar;

import android.graphics.Color;
import android.widget.TextView;

/** Follow the region selected by SystemUI. Keep colored accents and their alpha intact. */
final class StatusBarContrast {
    private StatusBarContrast() { }

    static int shadow(int tint) {
        int red = Color.red(tint), green = Color.green(tint), blue = Color.blue(tint);
        if (Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue)) > 18
                || Color.alpha(tint) == 0) return Color.TRANSPARENT;
        return green >= 128 ? 0x99000000 : 0x99ffffff;
    }

    static void apply(TextView view, int color) {
        float density = view.getResources().getDisplayMetrics().density;
        if (color == Color.TRANSPARENT) {
            view.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT);
        } else {
            view.setShadowLayer(0.85f * density, 0f, 0.3f * density, color);
        }
    }
}
