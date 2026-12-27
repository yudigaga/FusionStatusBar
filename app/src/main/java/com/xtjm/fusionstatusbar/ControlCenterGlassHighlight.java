package com.xtjm.fusionstatusbar;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.util.Log;

/** Directional light along the contour, with a continuous falloff perpendicular to it. */
final class ControlCenterGlassHighlight {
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

    boolean draw(Canvas canvas, Path path, Paint rim, ControlCenterSurface style, int version,
            float left, float top, float right, float bottom, float radius, float[] corners) {
        if (unavailable) return false;
        try {
            if (shader == null) {
                shader = new RuntimeShader(PROGRAM);
                fill.setShader(shader);
            }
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
                    default -> shader.setFloatUniform("profile", width, .81f, 39f, .21f);
                }
            }
            fill.setAlpha(rim.getAlpha());
            fill.setColorFilter(rim.getColorFilter());
            canvas.drawPath(path, fill);
            return true;
        } catch (RuntimeException | LinkageError error) {
            unavailable = true;
            Log.w("FusionControlGrid", "Continuous glass highlight unavailable", error);
            return false;
        }
    }
}
