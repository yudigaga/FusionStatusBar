package com.xtjm.fusionstatusbar;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.BlendMode;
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
import android.view.View;
import android.view.ViewTreeObserver;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.WeakHashMap;

/** A lens drawn before the material and its contents. The surface owns no screen capture. */
final class ControlCenterLiquidGlass {
    private static final String UNIFORMS = """
            uniform shader scene;
            uniform float2 extent;
            uniform float depth;
            uniform float thickness;
            """;
    private static final String ROUND_RECT = """
            uniform float4 radii;
            half4 main(float2 xy) {
                float2 center = extent * 0.5;
                float2 p = xy - center;
                float radius = p.y < 0.0 ? (p.x < 0.0 ? radii.x : radii.y)
                                         : (p.x < 0.0 ? radii.w : radii.z);
                float2 q = abs(p) - (center - radius);
                float2 corner = max(q, float2(0.0));
                float arc = length(corner);
                float d = radius - arc - min(max(q.x, q.y), 0.0);
                if (d <= 0.0 || d >= depth) return half4(0.0);

                float2 axis = q.x > q.y ? float2(1.0, 0.0) : float2(0.0, 1.0);
                float2 normal = sign(p) * (arc > 0.0001 ? corner / arc : axis);
            """;
    private static final String CONTOUR = """
            uniform shader profile;
            uniform float2 profileSize;
            half4 main(float2 xy) {
                float2 p = xy * profileSize / extent;
                float d = float(profile.eval(p).a) * depth;
                if (d <= 0.0 || d >= depth) return half4(0.0);
                float2 dx = float2(1.0, 0.0), dy = float2(0.0, 1.0);
                float2 gradient = float2(profile.eval(p - dx).a - profile.eval(p + dx).a,
                                         profile.eval(p - dy).a - profile.eval(p + dy).a);
                float2 normal = gradient / max(length(gradient), 0.0001);
            """;
    private static final String REFRACT = """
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
    private static final String PROGRAM = UNIFORMS + ROUND_RECT + REFRACT;
    private static final String GROUP_PROGRAM = UNIFORMS + CONTOUR + REFRACT;

    private final Matrix transform = new Matrix();
    private final RectF frame = new RectF();
    private RuntimeShader shader;
    private RenderNode node;
    private Paint paint;
    private Bitmap source;
    private BitmapShader texture;
    private Matrix lastMapping;
    private float width, height, depth, thickness;
    private final float[] shaderRadii = new float[8];
    private Path rimClip;
    private GroupProfile profile;
    private float clipWidth, clipHeight, clipDepth;
    private float[] clipRadii, innerRadii;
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
            ControlCenterGroupView group = target instanceof ControlCenterGroupView view ? view : null;
            float[] radii = group == null ? null : group.rectangleRadii();
            Path shape = group == null || radii != null ? null : group.contour();
            if (shape != (profile == null ? null : profile.path)) {
                profile = shape == null ? null : new GroupProfile(shape, target.getWidth(), target.getHeight(),
                        target.getResources().getDisplayMetrics().density);
                shader = null;
                paint = null;
                lastMapping = null;
            }
            if (profile != null) profile.clip(canvas, transform);
            if (backdrop != null) {
                canvas.concat(transform);
                if (sample == null) {
                    if (!(backdrop.getBackground() instanceof BitmapDrawable image)) return;
                    sample = image.getBitmap();
                    alpha *= image.getAlpha() / 255f;
                }
                drawBitmap(canvas, target, backdrop, sample, radiusPx, radii, style, strength, alpha);
            } else {
                canvas.translate(frame.left, frame.top);
                float scale = Math.min(frame.width() / target.getWidth(), frame.height() / target.getHeight());
                drawHardware(canvas, container, frame.width(), frame.height(), scale * radiusPx, radii,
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
            drawHardware(canvas, owner, bounds.width(), bounds.height(), radius, null, style, strength, alpha, 1f);
        } finally { canvas.restoreToCount(saved); }
    }

    // Each arc is confined to one quadrant, so changing one radius never rescales another.
    private static boolean updateRadii(float[] target, float shortSide, float radius, float[] radii, float scale) {
        boolean changed = false;
        for (int i = 0; i < 8; i += 2) {
            float r = Math.min(shortSide * .5f, Math.max(0f, radii == null ? radius : radii[i] * scale));
            if (target[i] == r) continue;
            target[i] = target[i + 1] = r;
            changed = true;
        }
        return changed;
    }

    private boolean configure(float w, float h, float r, float[] radii, float scale, float density,
            ControlCenterSurface style, float strength) {
        float shortSide = Math.min(w, h);
        boolean radiiChanged = updateRadii(shaderRadii, shortSide, r, radii, scale);
        float band = bandWidth(shortSide, density);
        float bend = switch (style) {
            case SOFT_GLASS -> .78f;
            case ADAPTIVE_GLASS -> 1.08f;
            default -> 1.36f;
        };
        float distance = band * bend * strength / 100f;
        if (shader != null && width == w && height == h && !radiiChanged
                && depth == band && thickness == distance) return false;
        if (shader == null) {
            shader = new RuntimeShader(profile == null ? PROGRAM : GROUP_PROGRAM);
            if (profile != null) {
                shader.setFloatUniform("profileSize", profile.map.getWidth(), profile.map.getHeight());
                var input = new BitmapShader(profile.map, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                input.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
                shader.setInputShader("profile", input);
            }
        }
        shader.setFloatUniform("extent", w, h);
        if (profile == null) shader.setFloatUniform("radii", shaderRadii[0], shaderRadii[2],
                shaderRadii[4], shaderRadii[6]);
        shader.setFloatUniform("depth", band);
        shader.setFloatUniform("thickness", distance);
        width = w;
        height = h;
        depth = band;
        thickness = distance;
        return true;
    }

    private static float bandWidth(float shortSide, float density) {
        return Math.min(shortSide * .21f, density * 10f);
    }

    // A small alpha field records distance from every edge, including the inner edges of holes.
    // Local coordinates keep it reusable across scroll, canvas scaling and media transitions.
    static final class GroupProfile {
        final Path path;
        final Bitmap map;
        private final Path rim = new Path();
        private final Path transformed = new Path();

        GroupProfile(Path path, int w, int h, float density) {
            this.path = path;
            float band = bandWidth(Math.min(w, h), density);
            float scale = Math.min(1f, 1f / density);
            map = Bitmap.createBitmap(Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)),
                    Bitmap.Config.ALPHA_8);
            Canvas canvas = new Canvas(map);
            canvas.scale((float) map.getWidth() / w, (float) map.getHeight() / h);
            canvas.clipPath(path);
            Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
            canvas.drawPath(path, ink);
            ink.setStyle(Paint.Style.STROKE);
            ink.setStrokeJoin(Paint.Join.ROUND);
            ink.setStrokeWidth(2 * band);
            ink.getFillPath(path, rim);
            ink.setBlendMode(BlendMode.SRC);
            for (int layer = 10; layer > 0; layer--) {
                ink.setStrokeWidth(2 * band * layer / 10);
                ink.setAlpha(Math.round(255 * (layer - .5f) / 10));
                canvas.drawPath(path, ink);
            }
        }

        void clip(Canvas canvas, Matrix transform) {
            path.transform(transform, transformed);
            canvas.clipPath(transformed);
            rim.transform(transform, transformed);
            canvas.clipPath(transformed);
        }
    }

    // HWUI can replay a display list with a different ancestor scale. Bound its output in
    // the local coordinate space shared with the surface, independent of the input texture.
    void clipToRim(Canvas canvas, float w, float h, float radius, float density) {
        clipToRim(canvas, w, h, radius, density, null, 1f);
    }

    void clipToRim(Canvas canvas, float w, float h, float radius, float density, float[] radii, float scale) {
        float shortSide = Math.min(w, h);
        float band = bandWidth(shortSide, density);
        if (rimClip == null) {
            rimClip = new Path();
            clipRadii = new float[8];
            innerRadii = new float[8];
        }
        if (updateRadii(clipRadii, shortSide, radius, radii, scale)
                || clipWidth != w || clipHeight != h || clipDepth != band) {
            rimClip.rewind();
            rimClip.setFillType(Path.FillType.EVEN_ODD);
            rimClip.addRoundRect(0f, 0f, w, h, clipRadii, Path.Direction.CW);
            for (int i = 0; i < 8; i++) innerRadii[i] = Math.max(0f, clipRadii[i] - band);
            rimClip.addRoundRect(band, band, w - band, h - band, innerRadii, Path.Direction.CW);
            clipWidth = w;
            clipHeight = h;
            clipDepth = band;
        }
        canvas.clipPath(rimClip);
    }

    private void drawBitmap(Canvas canvas, View target, View backdrop, Bitmap bitmap, float radius, float[] radii,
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
            configure(target.getWidth(), target.getHeight(), radius, radii, 1f, target.getResources().getDisplayMetrics().density,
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

    private void drawHardware(Canvas canvas, View container, float w, float h, float radius, float[] radii,
            ControlCenterSurface style, float strength, float alpha, float localScale) {
        // HWUI filters a device-pixel subset of the destination, including the viewport scale.
        float scale = scaleOf(container, transform);
        if (w * scale < 2f || h * scale < 2f) return;
        try {
            float density = container.getResources().getDisplayMetrics().density * localScale;
            boolean changed = configure(w * scale, h * scale, radius * scale, radii, localScale * scale,
                    density * scale, style, strength);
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
            if (profile == null) clipToRim(canvas, w, h, radius, density, radii, localScale);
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
        ModuleLog.w("FusionControlGrid", "Glass refraction unavailable on this surface", error);
    }

    private static final class Backdrop {
        static final Method SET = setter();
        private static Method setter() {
            try { return RenderNode.class.getMethod("setBackdropRenderEffect", RenderEffect.class); }
            catch (NoSuchMethodException | SecurityException unavailable) { return null; }
        }
    }
}
