package com.xtjm.fusionstatusbar;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.util.Log;
import android.view.View;
import android.view.ViewTreeObserver;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.WeakHashMap;

/** A lens drawn before the material and its contents. The surface owns no screen capture. */
final class ControlCenterLiquidGlass {
    private static final String PROGRAM = """
            uniform shader scene;
            uniform float2 extent;
            uniform float radius;
            uniform float depth;
            uniform float thickness;

            half4 main(float2 xy) {
                float2 center = extent * 0.5;
                float2 p = xy - center;
                float2 q = abs(p) - (center - radius);
                float2 corner = max(q, float2(0.0));
                float arc = length(corner);
                float d = radius - arc - min(max(q.x, q.y), 0.0);
                if (d <= 0.0 || d >= depth) return half4(0.0);

                float2 axis = q.x > q.y ? float2(1.0, 0.0) : float2(0.0, 1.0);
                float2 normal = sign(p) * (arc > 0.0001 ? corner / arc : axis);
                // A quarter-round shoulder bends the ray towards the center (air to glass).
                float si = 1.0 - d / depth;
                float st = si / 1.49;
                float ci = sqrt(max(0.0, 1.0 - si * si));
                float ct = sqrt(1.0 - st * st);
                float slope = (si * ct - ci * st) / (ci * ct + si * st);
                float2 uv = clamp(xy - normal * thickness * slope, float2(0.5), extent - 0.5);
                half4 bent = scene.eval(uv);
                half4 base = scene.eval(xy);
                // Window shadows and partially covered pixels are not backdrop textures.
                if (min(bent.a, base.a) < 0.995) return half4(0.0);
                float delta = length(float3(bent.rgb - base.rgb));
                float weight = smoothstep(0.008, 0.045, delta) * smoothstep(0.0, 1.0, d);
                return bent * half(weight);
            }
            """;

    private final Matrix transform = new Matrix();
    private final RectF frame = new RectF();
    private RuntimeShader shader;
    private RenderNode node;
    private Paint paint;
    private Bitmap source;
    private BitmapShader texture;
    private Matrix lastMapping;
    private float width, height, corner, depth, thickness;
    private Path rimClip;
    private float clipWidth, clipHeight, clipRadius, clipDepth;
    private boolean failed;

    static float strength(int materialStrength, int refractionPercent) {
        return materialStrength * refractionPercent / 100f;
    }

    void draw(Canvas canvas, View container, View target, float radiusPx, ControlCenterSurface style,
            float strength, float opacity, View backdrop) {
        draw(canvas, container, target, radiusPx, style, strength, opacity, backdrop, null);
    }

    void drawSampled(Canvas canvas, View container, View target, float radiusPx, ControlCenterSurface style,
            float strength, float opacity, Bitmap frame) {
        draw(canvas, container, target, radiusPx, style, strength, opacity, container.getRootView(), frame);
    }

    private void draw(Canvas canvas, View container, View target, float radiusPx, ControlCenterSurface style,
            float strength, float opacity, View backdrop, Bitmap sample) {
        if (failed || !canvas.isHardwareAccelerated() || strength <= 0 || !style.hasSoftGlassReflection()
                || target.getVisibility() != View.VISIBLE || target.getAlpha() <= 0f
                || target.getWidth() < 2 || target.getHeight() < 2 || opacity <= 0f) return;
        if (backdrop == null && Backdrop.SET == null) return;
        transform.reset();
        target.transformMatrixToGlobal(transform);
        container.transformMatrixToLocal(transform);
        frame.set(0, 0, target.getWidth(), target.getHeight());
        transform.mapRect(frame);
        if (frame.isEmpty() || canvas.quickReject(frame)) return;
        float alpha = opacity * target.getAlpha();
        int saved = canvas.save();
        try {
            if (backdrop != null) {
                canvas.concat(transform);
                if (sample == null) {
                    if (!(backdrop.getBackground() instanceof BitmapDrawable image)) return;
                    sample = image.getBitmap();
                    alpha *= image.getAlpha() / 255f;
                }
                drawBitmap(canvas, target, backdrop, sample, radiusPx, style, strength, alpha);
            } else {
                canvas.translate(frame.left, frame.top);
                float scale = Math.min(frame.width() / target.getWidth(), frame.height() / target.getHeight());
                drawHardware(canvas, container, frame.width(), frame.height(), scale * radiusPx,
                        style, strength, alpha, scale);
            }
        } finally { canvas.restoreToCount(saved); }
    }

    void drawBackground(Canvas canvas, View owner, Rect bounds, float radius, ControlCenterSurface style,
            float strength, float alpha) {
        if (failed || strength <= 0 || alpha <= 0f || !canvas.isHardwareAccelerated() || Backdrop.SET == null) return;
        int saved = canvas.save();
        try {
            canvas.translate(bounds.left, bounds.top);
            drawHardware(canvas, owner, bounds.width(), bounds.height(), radius, style, strength, alpha, 1f);
        } finally { canvas.restoreToCount(saved); }
    }

    private boolean configure(float w, float h, float r, float density, ControlCenterSurface style, float strength) {
        float shortSide = Math.min(w, h);
        float rounded = Math.min(shortSide * .5f, Math.max(0, r));
        float band = bandWidth(shortSide, density);
        float bend = switch (style) {
            case SOFT_GLASS -> .78f;
            case ADAPTIVE_GLASS -> 1.08f;
            default -> 1.36f;
        };
        float distance = band * bend * strength / 100f;
        if (shader != null && width == w && height == h && corner == rounded
                && depth == band && thickness == distance) return false;
        if (shader == null) shader = new RuntimeShader(PROGRAM);
        shader.setFloatUniform("extent", w, h);
        shader.setFloatUniform("radius", rounded);
        shader.setFloatUniform("depth", band);
        shader.setFloatUniform("thickness", distance);
        width = w;
        height = h;
        corner = rounded;
        depth = band;
        thickness = distance;
        return true;
    }

    private static float bandWidth(float shortSide, float density) {
        return Math.min(shortSide * .21f, density * 10f);
    }

    // HWUI can replay a display list with a different ancestor scale. Bound its output in
    // the local coordinate space shared with the surface, independent of the input texture.
    void clipToRim(Canvas canvas, float w, float h, float radius, float density) {
        float shortSide = Math.min(w, h);
        float r = Math.min(shortSide * .5f, Math.max(0f, radius));
        float band = bandWidth(shortSide, density);
        if (rimClip == null || clipWidth != w || clipHeight != h || clipRadius != r || clipDepth != band) {
            if (rimClip == null) rimClip = new Path();
            rimClip.rewind();
            rimClip.setFillType(Path.FillType.EVEN_ODD);
            rimClip.addRoundRect(0f, 0f, w, h, r, r, Path.Direction.CW);
            float inner = Math.max(0f, r - band);
            rimClip.addRoundRect(band, band, w - band, h - band, inner, inner, Path.Direction.CW);
            clipWidth = w;
            clipHeight = h;
            clipRadius = r;
            clipDepth = band;
        }
        canvas.clipPath(rimClip);
    }

    private void drawBitmap(Canvas canvas, View target, View backdrop, Bitmap bitmap, float radius,
            ControlCenterSurface style, float strength, float opacity) {
        if (opacity <= 0f || backdrop.getVisibility() != View.VISIBLE
                || backdrop.getWidth() <= 0 || backdrop.getHeight() <= 0) return;
        if (bitmap == null || bitmap.isRecycled()) return;
        transform.reset();
        backdrop.transformMatrixToGlobal(transform);
        target.transformMatrixToLocal(transform);
        transform.preScale((float) backdrop.getWidth() / bitmap.getWidth(),
                (float) backdrop.getHeight() / bitmap.getHeight());
        try {
            configure(target.getWidth(), target.getHeight(), radius, target.getResources().getDisplayMetrics().density,
                    style, strength);
            if (source != bitmap) {
                source = bitmap;
                texture = new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                texture.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
                lastMapping = null;
            }
            if (!transform.equals(lastMapping)) {
                texture.setLocalMatrix(transform);
                shader.setInputShader("scene", texture);
                if (lastMapping == null) lastMapping = new Matrix();
                lastMapping.set(transform);
            }
            if (paint == null) {
                paint = new Paint();
                paint.setShader(shader);
            }
            paint.setAlpha(Math.round(opacity * 255f));
            canvas.drawRect(0, 0, width, height, paint);
        } catch (RuntimeException | LinkageError error) { disable(error); }
    }

    private void drawHardware(Canvas canvas, View container, float w, float h, float radius,
            ControlCenterSurface style, float strength, float alpha, float localScale) {
        // HWUI filters a device-pixel subset of the destination, including the viewport scale.
        float scale = scaleOf(container, transform);
        if (w * scale < 2f || h * scale < 2f) return;
        try {
            float density = container.getResources().getDisplayMetrics().density * localScale;
            boolean changed = configure(w * scale, h * scale, radius * scale, density * scale, style, strength);
            if (node == null) node = new RenderNode("FusionGlass");
            int right = Math.round(w), bottom = Math.round(h);
            if (node.setPosition(0, 0, right, bottom) || !node.hasDisplayList()) {
                node.beginRecording(right, bottom);
                node.endRecording();
            }
            if (changed || source != null) {
                source = null;
                texture = null;
                paint = null;
                Backdrop.SET.invoke(node, RenderEffect.createRuntimeShaderEffect(shader, "scene"));
            }
            node.setAlpha(alpha);
            trackScale(container, scale);
            clipToRim(canvas, w, h, radius, density);
            canvas.drawRenderNode(node);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) { disable(error); }
    }

    private static float scaleOf(View owner, Matrix matrix) {
        matrix.reset();
        owner.transformMatrixToGlobal(matrix);
        return matrix.mapRadius(1f);
    }

    // All lenses recorded by a grid share its transform. Redraw only when its scale changes.
    private static final WeakHashMap<View, ScaleObserver> SCALES = new WeakHashMap<>();

    static void trackScale(View owner, float scale) {
        if (!owner.isAttachedToWindow()) return;
        ScaleObserver observer = SCALES.get(owner);
        if (observer == null) {
            observer = new ScaleObserver(owner);
            SCALES.put(owner, observer);
            owner.addOnAttachStateChangeListener(observer);
            owner.getViewTreeObserver().addOnPreDrawListener(observer);
        }
        observer.scale = scale;
    }

    static void stopTracking(View owner) {
        ScaleObserver observer = SCALES.remove(owner);
        if (observer == null) return;
        owner.removeOnAttachStateChangeListener(observer);
        ViewTreeObserver tree = owner.getViewTreeObserver();
        if (tree.isAlive()) tree.removeOnPreDrawListener(observer);
    }

    private static final class ScaleObserver implements ViewTreeObserver.OnPreDrawListener,
            View.OnAttachStateChangeListener {
        final WeakReference<View> owner;
        final Matrix matrix = new Matrix();
        float scale;

        ScaleObserver(View view) { owner = new WeakReference<>(view); }

        @Override public boolean onPreDraw() {
            View view = owner.get();
            if (view != null) {
                float next = scaleOf(view, matrix);
                if (scale != next) {
                    scale = next;
                    view.invalidate();
                }
            }
            return true;
        }

        @Override public void onViewAttachedToWindow(View view) { }
        @Override public void onViewDetachedFromWindow(View view) { stopTracking(view); }
    }

    private void disable(Throwable error) {
        failed = true;
        Log.w("FusionControlGrid", "Glass refraction unavailable on this surface", error);
    }

    private static final class Backdrop {
        static final Method SET = setter();
        private static Method setter() {
            try { return RenderNode.class.getMethod("setBackdropRenderEffect", RenderEffect.class); }
            catch (NoSuchMethodException | SecurityException unavailable) { return null; }
        }
    }
}
