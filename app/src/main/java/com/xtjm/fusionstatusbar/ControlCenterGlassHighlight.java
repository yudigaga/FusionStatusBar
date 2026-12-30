package com.xtjm.fusionstatusbar;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.graphics.ComposeShader;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.RuntimeShader;
import android.graphics.Shader;

/** Directional light along the contour, with a continuous falloff perpendicular to it. */
final class ControlCenterGlassHighlight {
    private static final float CREST = .81f, SHARPNESS = 39f, DIFFUSE = .21f;
    private static final String PROGRAM = """
            uniform shader light;
            uniform float4 box;
            uniform float4 radii;
            uniform float4 profile;

            half4 main(float2 xy) {
                float2 p = xy - box.xy;
                float r = p.y < 0.0 ? (p.x < 0.0 ? radii.x : radii.y)
                                    : (p.x < 0.0 ? radii.w : radii.z);
                float2 q = abs(p) - box.zw + r;
                float d = r - length(max(q, float2(0.0))) - min(max(q.x, q.y), 0.0);
                if (d >= profile.x) return half4(0.0);
                float x = max(0.0, d) / profile.x;
                float y = 1.0 - x;
                float glint = 1.0 / (1.0 + profile.z * x * x);
                float fade = profile.y * y * y * mix(glint, 1.0, profile.w);
                return light.eval(xy) * half(fade);
            }
            """;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private RuntimeShader shader;
    private Shader light;
    private int geometry = -1;
    private boolean unavailable;
    private BitmapShader contour;
    private int contourVersion = -1;
    private int contourWidth, contourHeight;
    private float contourDepth;
    private Shader contourLight;
    private ComposeShader contourShader;

    /** Cache only the normal falloff. Theme and strength can change without rasterizing the path again. */
    void drawContour(Canvas canvas, Path path, Paint rim, int version, int width, int height) {
        float depth = rim.getStrokeWidth();
        if (contourVersion != version || depth != contourDepth || width != contourWidth || height != contourHeight) {
            float scale = Math.min(1f, 1024f / Math.max(width, height));
            Bitmap mask = Bitmap.createBitmap((int) Math.ceil(width * scale), (int) Math.ceil(height * scale),
                    Bitmap.Config.ALPHA_8);
            Canvas target = new Canvas(mask);
            target.scale(scale, scale);
            Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            stroke.setBlendMode(BlendMode.SRC);
            // One sample per raster pixel. Overlapping edges take the closest edge's intensity.
            for (int i = (int) Math.ceil(depth * scale); i > 0; i--) {
                // Keep a narrow glint visible when its crest falls before the first pixel center.
                float x = i == 1 ? Math.min(.04f, .5f / (depth * scale))
                        : Math.min(1f, (i - .5f) / (depth * scale));
                float glint = 1f / (1f + SHARPNESS * x * x);
                float fade = CREST * (1f - x) * (1f - x) * (glint + DIFFUSE * (1f - glint));
                stroke.setAlpha(Math.round(255f * fade));
                stroke.setStrokeWidth(2f * i / scale);
                target.drawPath(path, stroke);
            }
            contour = new BitmapShader(mask, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            if (scale < 1f) {
                Matrix transform = new Matrix();
                transform.setScale(1f / scale, 1f / scale);
                contour.setLocalMatrix(transform);
                contour.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
            }
            contourDepth = depth;
            contourWidth = width;
            contourHeight = height;
            contourVersion = version;
            contourShader = null;
        }
        if (contourShader == null || rim.getShader() != contourLight) {
            contourLight = rim.getShader();
            contourShader = new ComposeShader(contourLight, contour, PorterDuff.Mode.DST_IN);
        }
        fill.setShader(contourShader);
        fill.setAlpha(rim.getAlpha());
        fill.setColorFilter(rim.getColorFilter());
        canvas.drawPath(path, fill);
    }

    boolean draw(Canvas canvas, Path path, Paint rim, ControlCenterSurface style, int version,
            float left, float top, float right, float bottom, float radius, float[] corners) {
        if (unavailable) return false;
        try {
            if (shader == null) {
                shader = new RuntimeShader(PROGRAM);
            }
            fill.setShader(shader);
            if (geometry != version) {
                float w = (right - left) * .5f, h = (bottom - top) * .5f;
                float limit = Math.min(w, h);
                shader.setFloatUniform("box", left + w, top + h, w, h);
                if (corners == null) {
                    float r = Math.min(radius, limit);
                    shader.setFloatUniform("radii", r, r, r, r);
                } else {
                    shader.setFloatUniform("radii", corners[0], corners[2], corners[4], corners[6]);
                }
                geometry = version;
            }
            if (light != rim.getShader()) {
                light = rim.getShader();
                shader.setInputShader("light", light);
                float width = rim.getStrokeWidth();
                switch (style) {
                    case SOFT_GLASS -> shader.setFloatUniform("profile", width, .58f, 12f, .38f);
                    case ADAPTIVE_GLASS -> shader.setFloatUniform("profile", width, .70f, 25f, .26f);
                    default -> shader.setFloatUniform("profile", width, CREST, SHARPNESS, DIFFUSE);
                }
            }
            fill.setAlpha(rim.getAlpha());
            fill.setColorFilter(rim.getColorFilter());
            canvas.drawPath(path, fill);
            return true;
        } catch (RuntimeException | LinkageError error) {
            unavailable = true;
            ModuleLog.w("FusionControlGrid", "Continuous glass highlight unavailable", error);
            return false;
        }
    }
}
