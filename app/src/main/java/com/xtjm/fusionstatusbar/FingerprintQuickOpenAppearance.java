package com.xtjm.fusionstatusbar;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;

import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory;

import java.util.List;

/** The preview and the native panel share the same geometry around the fingerprint sensor. */
final class FingerprintQuickOpenAppearance extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RadialGradient light;
    private final RectF arc;
    private final float x;
    private final float y;
    private final float density;
    private float progress = 1f;
    private int alpha = 255;

    FingerprintQuickOpenAppearance(float x, float y, float radius, float density) {
        this.x = x;
        this.y = y;
        this.density = density;
        arc = new RectF(x - radius, y - radius, x + radius, y + radius);
        light = new RadialGradient(x, y, radius * 2.3f,
                new int[] {0xD6386385, 0xC9213A58, 0xAC101A2B}, new float[] {0f, .48f, 1f},
                Shader.TileMode.CLAMP);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override public void draw(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(light);
        paint.setAlpha(alpha);
        canvas.drawRect(getBounds(), paint);
        paint.setShader(null);
        paint.setColor(0xFFB6E8FF);
        paint.setAlpha(Math.round(alpha * .12f * progress));
        canvas.drawCircle(x, y, 24 * density, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(density);
        paint.setAlpha(Math.round(alpha * .48f * progress));
        canvas.drawArc(arc, 270 - 90 * progress, 180 * progress, false, paint);
        canvas.drawCircle(x, y, 24 * density, paint);
        paint.setStrokeWidth(1.4f * density);
        paint.setAlpha(Math.round(alpha * .92f * progress));
        for (int ring = 0; ring < 3; ring++) {
            float halfWidth = (4 + ring * 2.5f) * density;
            float halfHeight = (5.5f + ring * 2.5f) * density;
            canvas.drawArc(x - halfWidth, y - halfHeight, x + halfWidth, y + halfHeight,
                    146, 258, false, paint);
        }
    }

    @Override public void setAlpha(int value) {
        alpha = value;
        invalidateSelf();
    }

    @Override public void setColorFilter(ColorFilter filter) {
        paint.setColorFilter(filter);
        invalidateSelf();
    }

    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

    static void styleIcon(ImageView image, FingerprintQuickOpenHooks.Shortcut shortcut) {
        float density = image.getResources().getDisplayMetrics().density;
        GradientDrawable glass = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {0x65ECFAFF, 0x2F90B4D8});
        glass.setShape(GradientDrawable.OVAL);
        glass.setStroke(Math.max(1, Math.round(density)), 0x85DDF5FF);
        image.setBackground(glass);
        if (shortcut != null) {
            var icon = RoundedBitmapDrawableFactory.create(image.getResources(), shortcut.icon());
            icon.setCornerRadius(shortcut.icon().getWidth() * .26f);
            image.setImageDrawable(icon);
            int inset = Math.round(8 * density);
            image.setPadding(inset, inset, inset, inset);
        }
    }

    void show(View panel, List<ImageView> icons, int duration) {
        panel.setBackground(this);
        if (duration == 0 || !ValueAnimator.areAnimatorsEnabled()) return;
        ValueAnimator reveal = ValueAnimator.ofFloat(0f, 1f);
        reveal.setDuration(duration);
        reveal.setInterpolator(new DecelerateInterpolator(1.5f));
        reveal.addUpdateListener(animation -> {
            if (panel.getBackground() != this || !panel.isAttachedToWindow()) {
                animation.cancel();
                return;
            }
            progress = animation.getAnimatedFraction();
            for (int i = 0; i < icons.size(); i++) {
                ImageView icon = icons.get(i);
                float offset = Math.abs(i - (icons.size() - 1) / 2f) * .08f;
                int opacity = Math.round(255 * Math.max(0f, (progress - offset) / (1f - offset)));
                icon.setImageAlpha(opacity);
                icon.getBackground().setAlpha(opacity);
            }
            invalidateSelf();
        });
        reveal.start();
    }
}
