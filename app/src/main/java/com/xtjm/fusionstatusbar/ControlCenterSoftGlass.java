package com.xtjm.fusionstatusbar;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;

/** Static reflection above the native blurred surface, independent of the touch target. */
final class ControlCenterSoftGlass {
    private static final Map<View, WeakReference<State>> STATES = new WeakHashMap<>();

    private ControlCenterSoftGlass() { }

    static void apply(View view, boolean enabled, int strength) {
        apply(view, ControlCenterSurface.SOFT_GLASS, enabled, strength);
    }

    static void apply(View view, ControlCenterSurface surface, boolean enabled, int strength) {
        apply(view, view, surface, enabled, strength);
    }

    static void apply(View view, View host, ControlCenterSurface surface, boolean enabled, int strength) {
        if (view == null) return;
        State state = current(view);
        if (state != null && (!enabled || strength <= 0 || state.drawable.host.get() != host)) {
            view.removeOnLayoutChangeListener(state);
            view.removeOnAttachStateChangeListener(state);
            View previous = state.drawable.host.get();
            if (previous != null) previous.getOverlay().remove(state.drawable);
            STATES.remove(view);
            state = null;
        }
        if (!enabled || strength <= 0) return;
        if (state == null) {
            state = new State(view, host);
            STATES.put(view, new WeakReference<>(state));
            view.addOnLayoutChangeListener(state);
            view.addOnAttachStateChangeListener(state);
            host.getOverlay().add(state.drawable);
        }
        state.drawable.configure(view, strength, surface);
    }

    /** Refresh retained overlays, including grid decorations outside material registration. */
    static void refreshTheme() {
        for (View view : new ArrayList<>(STATES.keySet())) {
            if (view == null) continue;
            State state = current(view);
            if (state != null) state.drawable.updateBounds(view);
        }
    }

    private static State current(View view) {
        WeakReference<State> reference = STATES.get(view);
        return reference == null ? null : reference.get();
    }

    /** Keep reflection above a newly added solid border without rebuilding its shader. */
    static void bringToFront(View view) {
        State state = current(view);
        if (state == null || state.drawable.host.get() != view) return;
        view.getOverlay().remove(state.drawable);
        view.getOverlay().add(state.drawable);
    }

    private static final class State implements View.OnLayoutChangeListener,
            View.OnAttachStateChangeListener {
        final GlassDrawable drawable;

        State(View view, View host) { drawable = new GlassDrawable(view, host); }

        @Override public void onLayoutChange(View view, int left, int top, int right, int bottom,
                int oldLeft, int oldTop, int oldRight, int oldBottom) {
            drawable.updateBounds(view);
        }

        @Override public void onViewAttachedToWindow(View view) {
            // A panel retained overnight can otherwise reuse its old hardware display list.
            drawable.updateBounds(view);
        }

        @Override public void onViewDetachedFromWindow(View view) { }
    }

    static final class GlassDrawable extends Drawable {
        private static final float[] BAND_WIDTHS = {1f, .80f, .64f, .50f, .38f, .28f, .20f, .125f};
        private static final float[] SOFT_OPACITY = {.018f, .038f, .052f, .09f, .11f, .14f, .17f, .21f};
        private static final float[] HIGHLIGHT_OPACITY = {.012f, .023f, .036f, .054f, .094f, .15f, .26f, .49f};
        private static final float[] ADAPTIVE_OPACITY = {.016f, .03f, .045f, .066f, .095f, .14f, .22f, .38f};
        // The main glint and the weaker return share one contour, including on OEM paths.
        private static final float[] REFLECTION_STOPS = {0f, .10f, .27f, .46f, .62f, .81f, .94f, 1f};
        private static final int[] SOFT = {0xe6ffffff, 0xf8ffffff, 0xc0f4faff, 0x50dceaff,
                0x19dceaff, 0x59edf7ff, 0xa2ffffff, 0x80ffffff};
        private static final int[] HIGHLIGHT_DAY = {0xa8ffffff, 0xffffffff, 0xb6ffffff, 0x34ffffff,
                0x06ffffff, 0x32ffffff, 0x9effffff, 0x54ffffff};
        private static final int[] HIGHLIGHT_NIGHT = {0x9effffff, 0xe6ffffff, 0x9bffffff, 0x33ffffff,
                0x09ffffff, 0x2affffff, 0x86ffffff, 0x4bffffff};
        private static final int[] ADAPTIVE_LIGHT = {0xe6f2fbff, 0xffffffff, 0xd6ffffff, 0x786c9bc9,
                0x5a5982af, 0x55e0faff, 0xcaffffff, 0x9ee1f5ff};
        private static final int[] ADAPTIVE_DARK = {0xaedeedff, 0xe7ffffff, 0xace9f7ff, 0x42b5d7ff,
                0x12aacbfc, 0x46b7e2ff, 0xacecfcff, 0x63cceaff};
        private final WeakReference<View> owner;
        private final WeakReference<View> host;
        private final android.graphics.Matrix trackTransform;
        private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ControlCenterSurfaceShape shape = new ControlCenterSurfaceShape();
        private ControlCenterGlassHighlight highlight;
        private int width = -1, height = -1, strength = -1;
        private int shaderStrength = -1;
        private float shaderDensity = Float.NaN;
        private int[] shaderColors;
        private float[] bandOpacity;
        private ControlCenterSurface style = ControlCenterSurface.DEFAULT;
        private int drawableAlpha = 255;

        GlassDrawable(View view) {
            this(view, view);
        }

        private GlassDrawable(View view, View overlayHost) {
            owner = new WeakReference<>(view);
            host = view == overlayHost ? owner : new WeakReference<>(overlayHost);
            trackTransform = view == overlayHost ? null : new android.graphics.Matrix();
            rim.setStyle(Paint.Style.STROKE);
        }

        void configure(View view, int value, ControlCenterSurface surface) {
            configure(view, value, surface, true);
        }

        void configureBackground(View view, int value, ControlCenterSurface surface) {
            configure(view, value, surface, false);
        }

        private void configure(View view, int value, ControlCenterSurface surface, boolean viewBounds) {
            strength = Math.max(0, Math.min(surface == ControlCenterSurface.HIGHLIGHT_GLASS ? 200 : 100, value));
            style = surface;
            if (viewBounds) updateBounds(view);
            else updateSize(view, Math.max(0, width), Math.max(0, height));
        }

        void updateBounds(View view) {
            updateSize(view, view.getWidth(), view.getHeight());
        }

        private void updateSize(View view, int nextWidth, int nextHeight) {
            // Resolve at the consumer even when its root changed configuration earlier.
            boolean dark = style == ControlCenterSurface.HIGHLIGHT_GLASS ? ControlCenterSurface.night(view.getContext())
                    : style.resolve(view.getContext()) == ControlCenterSurface.SOFT_GLASS;
            int[] colors = switch (style) {
                case HIGHLIGHT_GLASS -> dark ? HIGHLIGHT_NIGHT : HIGHLIGHT_DAY;
                case ADAPTIVE_GLASS -> dark ? ADAPTIVE_DARK : ADAPTIVE_LIGHT;
                default -> SOFT;
            };
            float nextDensity = view.getResources().getDisplayMetrics().density;
            if (nextWidth == width && nextHeight == height && strength == shaderStrength
                    && colors == shaderColors
                    && Float.compare(nextDensity, shaderDensity) == 0
                    && (nextWidth <= 0 || nextHeight <= 0 || rim.getShader() != null)) return;
            width = nextWidth;
            height = nextHeight;
            shaderStrength = strength;
            shaderDensity = nextDensity;
            shaderColors = colors;
            setBounds(0, 0, nextWidth, nextHeight);
            updateShader();
            invalidateSelf();
        }

        private void updateShader() {
            if (width <= 0 || height <= 0) return;
            bandOpacity = switch (style) {
                case HIGHLIGHT_GLASS -> HIGHLIGHT_OPACITY;
                case ADAPTIVE_GLASS -> ADAPTIVE_OPACITY;
                default -> SOFT_OPACITY;
            };
            float depth = shaderDensity * (style == ControlCenterSurface.SOFT_GLASS ? 4.8f : 4.5f);
            // Preserve a diffuse shoulder beyond the two-pixel crest on low-density displays.
            if (style == ControlCenterSurface.HIGHLIGHT_GLASS) depth = Math.max(6f, depth);
            rim.setStrokeWidth(Math.min(depth, Math.min(width, height) * .115f));
            // A fixed direction in normalized bounds keeps wide cards and tall sliders aligned.
            float horizontalSlope = .36f / width;
            float verticalSlope = .64f / height;
            float lengthSquared = horizontalSlope * horizontalSlope + verticalSlope * verticalSlope;
            int[] colors = shaderColors.clone();
            for (int i = 0; i < colors.length; i++) {
                int alpha = Math.min(255, Math.round((colors[i] >>> 24) * strength / 100f));
                colors[i] = (alpha << 24) | (colors[i] & 0x00ffffff);
            }
            rim.setShader(new LinearGradient(0, 0, horizontalSlope / lengthSquared, verticalSlope / lengthSquared,
                    colors, REFLECTION_STOPS, Shader.TileMode.CLAMP));
        }

        @Override public void draw(Canvas canvas) {
            View view = owner.get();
            if (view == null) return;
            updateBounds(view);
            if (width <= 0 || height <= 0) return;
            if (!shape.resolve(view, 0f)) return;
            if (trackTransform == null) {
                drawSoftEdge(canvas);
                return;
            }
            // Paint above the progress sibling while retaining the animated track's own outline.
            View root = host.get();
            if (root == null) return;
            float opacity = 1f;
            trackTransform.reset();
            for (View current = view; current != root; current = (View) current.getParent()) {
                if (current.getVisibility() != View.VISIBLE || !(current.getParent() instanceof View parent)) return;
                opacity *= current.getAlpha();
                trackTransform.postConcat(current.getMatrix());
                trackTransform.postTranslate(current.getLeft() - parent.getScrollX(), current.getTop() - parent.getScrollY());
            }
            int saved = canvas.save();
            try {
                canvas.concat(trackTransform);
                rim.setAlpha(Math.round(drawableAlpha * opacity));
                drawSoftEdge(canvas);
            } finally {
                rim.setAlpha(drawableAlpha);
                canvas.restoreToCount(saved);
            }
        }

        /** Background-owned rendering inherits notification bounds, clipping and native fade. */
        void drawRoundRect(Canvas canvas, Rect bounds, float radius) {
            View view = owner.get();
            if (view == null || bounds.isEmpty() || strength <= 0) return;
            updateSize(view, bounds.width(), bounds.height());
            shape.roundRect(width, height, radius);
            int saved = canvas.save();
            canvas.translate(bounds.left, bounds.top);
            try { drawSoftEdge(canvas); }
            finally { canvas.restoreToCount(saved); }
        }

        private void drawSoftEdge(Canvas canvas) {
            if (drawableAlpha <= 0 || strength <= 0) return;
            if (canvas.isHardwareAccelerated() || style == ControlCenterSurface.HIGHLIGHT_GLASS) {
                if (highlight == null) highlight = new ControlCenterGlassHighlight();
                if (canvas.isHardwareAccelerated() && shape.drawHighlight(canvas, rim, highlight, style)) return;
                if (style == ControlCenterSurface.HIGHLIGHT_GLASS
                        && shape.drawContourHighlight(canvas, rim, highlight, width, height, owner.get())) return;
            }
            shape.drawInside(canvas, rim, BAND_WIDTHS, bandOpacity);
        }

        @Override public void setAlpha(int alpha) {
            if (drawableAlpha == alpha) return;
            drawableAlpha = alpha;
            rim.setAlpha(alpha);
            invalidateSelf();
        }

        @Override public void setColorFilter(ColorFilter filter) {
            if (rim.getColorFilter() == filter) return;
            rim.setColorFilter(filter);
            invalidateSelf();
        }

        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
