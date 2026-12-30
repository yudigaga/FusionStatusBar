package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.Base64;
import android.view.View;

import java.io.ByteArrayOutputStream;

/** Shared canvas content; the host grid supplies clipping and interaction. */
@android.annotation.SuppressLint("ViewConstructor")
final class ShortcutTileView extends View {
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint image = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect bounds = new Rect();
    private ShortcutTileConfig.Binding data;
    private Bitmap bitmap;
    private String caption = "";
    private boolean unifiedGlass;

    void setUnifiedGlass(boolean enabled, int foreground) {
        int color = enabled ? foreground : Color.WHITE;
        if (unifiedGlass == enabled && text.getColor() == color) return;
        unifiedGlass = enabled;
        text.setColor(color);
        invalidate();
    }

    ShortcutTileView(Context context) {
        super(context);
        setBackgroundColor(Color.TRANSPARENT);
        text.setTextAlign(Paint.Align.CENTER);
        text.setColor(Color.WHITE);
        text.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
    }

    void bind(ShortcutTileConfig.Binding binding) {
        if (binding.equals(data)) return;
        if (data == null || !data.icon().equals(binding.icon()) || !data.single().equals(binding.single()))
            bitmap = icon(getContext(), binding.icon(), binding.single());
        data = binding;
        setContentDescription(binding.name());
        updateGeometry();
        invalidate();
    }

    static String importIcon(Context context, Uri source) {
        Bitmap bitmap = FingerprintQuickOpenIcon.decode(FingerprintQuickOpenIcon.importImage(context, source));
        if (bitmap == null) return "";
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        if (!bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 84, bytes)) return "";
        String encoded = Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP);
        return encoded.length() <= 24576 ? "@" + encoded : "";
    }

    static int iconLabel(String key) {
        return switch (key) {
            case "star" -> R.string.shortcut_tile_star;
            case "scan" -> R.string.shortcut_tile_scan;
            case "camera" -> R.string.shortcut_tile_camera;
            case "search" -> R.string.shortcut_tile_search_icon;
            case "location" -> R.string.shortcut_tile_location;
            case "calendar" -> R.string.shortcut_tile_calendar;
            default -> R.string.shortcut_tile_auto;
        };
    }

    static Bitmap icon(Context context, String key, ShortcutTileAction action) {
        if (key.startsWith("@") && key.length() <= 24577) {
            try {
                byte[] bytes = Base64.decode(key.substring(1), Base64.NO_WRAP);
                var size = new BitmapFactory.Options();
                size.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(bytes, 0, bytes.length, size);
                if (size.outWidth == 96 && size.outHeight == 96 && "image/webp".equals(size.outMimeType)) {
                    Bitmap decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    if (decoded != null) return decoded;
                }
            } catch (IllegalArgumentException badImage) {
                ModuleLog.w(FusionModule.TAG, "Invalid shortcut icon");
            }
        }
        String packageName = key.equals("auto") ? action.packageName() : "";
        if (!packageName.isEmpty()) {
            try {
                return FingerprintQuickOpenIcon.render(context.getPackageManager()
                        .getApplicationIcon(packageName).mutate());
            } catch (PackageManager.NameNotFoundException unavailable) {
                // Keep the action editable when its app is uninstalled.
            }
        }
        int icon = switch (key) {
            case "star" -> android.R.drawable.btn_star_big_on;
            case "scan" -> android.R.drawable.ic_menu_crop;
            case "camera" -> android.R.drawable.ic_menu_camera;
            case "search" -> android.R.drawable.ic_menu_search;
            case "location" -> android.R.drawable.ic_menu_mylocation;
            case "calendar" -> android.R.drawable.ic_menu_month;
            default -> android.R.drawable.ic_menu_manage;
        };
        Drawable symbol = context.getDrawable(icon).mutate();
        symbol.setTint(Color.WHITE);
        return FingerprintQuickOpenIcon.render(symbol);
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) { updateGeometry(); }

    private void updateGeometry() {
        if (data == null || getWidth() <= 0 || getHeight() <= 0) return;
        float density = getResources().getDisplayMetrics().density;
        int width = getWidth(), height = getHeight();
        boolean wide = width >= height * 1.45f;
        text.setTextSize(Math.min(height * .23f, (wide ? 14 : 12) * getResources().getDisplayMetrics().scaledDensity));
        int size = Math.round(Math.min(38 * density, Math.min(width, height) * .44f));
        int left = wide ? Math.round(14 * density) : (width - size) / 2;
        int top = wide ? (height - size) / 2 : Math.round((height - size - text.getTextSize() * 1.45f) / 2);
        bounds.set(left, top, left + size, top + size);
        text.setTextAlign(wide ? Paint.Align.LEFT : Paint.Align.CENTER);
        caption = TextUtils.ellipsize(data.name(), text, Math.max(1f, wide ? width - bounds.right - 22 * density
                : width * .78f), TextUtils.TruncateAt.END).toString();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (data == null || bitmap == null) return;
        if (!unifiedGlass) canvas.drawColor(data.color());
        canvas.drawBitmap(bitmap, null, bounds, image);
        boolean wide = text.getTextAlign() == Paint.Align.LEFT;
        float x = wide ? bounds.right + 10 * getResources().getDisplayMetrics().density : getWidth() / 2f;
        float y = wide ? (getHeight() - text.ascent() - text.descent()) / 2f
                : bounds.bottom + text.getTextSize() * 1.1f;
        canvas.drawText(caption, x, y, text);
        if (isPressed()) canvas.drawColor(0x26000000);
    }
}
