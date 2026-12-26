package com.xtjm.fusionstatusbar;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import java.lang.reflect.Method;
import java.util.Arrays;

/** Draws in the notification area's own allocation. Native icon state stays owned by SystemUI. */
final class StatusNotificationOverflow implements ViewTreeObserver.OnPreDrawListener {
    private static final Class<?>[] NO_ARGS = new Class<?>[0];
    private static final int UNAVAILABLE = -2;
    private final ViewGroup slot;
    final View area;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix matrix = new Matrix();
    private final RectF bounds = new RectF();
    private final float padding;
    private ViewTreeObserver observer;
    private ViewGroup rail;
    private Class<?> iconClass;
    private Method visibleState;
    private Method isBlocked;
    private Method isVisible;
    private float[] starts = new float[8];
    private float[] ends = new float[8];
    private String[] labels = new String[starts.length + 1];
    private float[] badgeWidths = new float[labels.length];
    private int hidden;
    private float clipEdge;
    private float center;
    private boolean rtl;

    StatusNotificationOverflow(ViewGroup slot, View area) {
        this.slot = slot;
        this.area = area;
        padding = slot.getResources().getDisplayMetrics().density * 2f;
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setColor(Color.WHITE);
    }

    void start() {
        if (observer != null || !slot.isAttachedToWindow()) return;
        observer = slot.getViewTreeObserver();
        observer.addOnPreDrawListener(this);
    }

    void stop() {
        if (observer != null && observer.isAlive()) observer.removeOnPreDrawListener(this);
        observer = null;
        rail = null;
        hidden = 0;
        slot.invalidate();
    }

    void tint(int color) {
        if (paint.getColor() == color) return;
        paint.setColor(color);
        if (hidden > 0) slot.invalidate();
    }

    @Override public boolean onPreDraw() {
        float oldEdge = clipEdge, oldCenter = center;
        boolean oldRtl = rtl;
        int next = count();
        if (hidden != next || next != 0 && (clipEdge != oldEdge || center != oldCenter || rtl != oldRtl)) {
            hidden = next;
            slot.invalidate();
        }
        return true;
    }

    private int count() {
        if (area.getParent() != slot || !area.isShown() || area.getWidth() == 0
                || area.getAlpha() < .99f || area.hasTransientState()) return 0;
        if (rail == null || !rail.isAttachedToWindow()) rail = findRail(area);
        if (rail == null || !rail.isShown() || rail.getAlpha() < .99f || rail.getChildCount() == 0) return 0;
        map(area);
        float left = Math.max(slot.getPaddingLeft(), bounds.left);
        float right = Math.min(slot.getWidth() - slot.getPaddingRight(), bounds.right);
        float width = right - left;
        if (width <= 0) return 0;
        rtl = rail.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        float textSize = Math.min(11f * padding * .5f * area.getScaleY(), slot.getHeight() * .7f);
        if (textSize <= 0) return 0;
        if (paint.getTextSize() != textSize) {
            paint.setTextSize(textSize);
            Arrays.fill(badgeWidths, 0f);
            if (hidden > 0) slot.invalidate();
        }
        int total = 0, shown = 0;
        float dot = width;
        int children = rail.getChildCount();
        if (starts.length < children) {
            starts = new float[children];
            ends = new float[children];
            labels = Arrays.copyOf(labels, children + 1);
            badgeWidths = Arrays.copyOf(badgeWidths, children + 1);
        }
        for (int i = 0; i < children; i++) {
            View child = rail.getChildAt(i);
            if (child.getVisibility() == View.GONE || child.getWidth() == 0) continue;
            int state = state(child);
            if (state == UNAVAILABLE) return 0;
            if (state < 0) continue;
            total++;
            if (state == 2) continue;
            map(child);
            float start = rtl ? right - bounds.right : bounds.left - left;
            float end = rtl ? right - bounds.left : bounds.right - left;
            if (state == 1) {
                if (start < 0) return 0;
                dot = Math.min(dot, start);
            } else if (end <= width + .5f && start >= -.5f) {
                starts[shown] = start;
                ends[shown++] = end;
            } else if (start >= 0) {
                dot = Math.min(dot, start);
            } else {
                return 0;
            }
        }
        int overflow = total - shown;
        if (overflow <= 0) return 0;
        // Crossing 9→10 may require folding another icon to fit the extra digit.
        while (true) {
            if (labels[overflow] == null) labels[overflow] = "+" + overflow;
            if (badgeWidths[overflow] == 0f) {
                badgeWidths[overflow] = paint.measureText(labels[overflow]) + 2f * padding;
            }
            float badge = badgeWidths[overflow];
            if (badge > width) return 0;
            float limit = Math.min(width - badge, dot);
            int clipped = 0;
            float edge = limit;
            for (int i = 0; i < shown; i++) {
                if (ends[i] > limit + .5f) {
                    clipped++;
                    edge = Math.min(edge, starts[i]);
                }
            }
            int next = total - shown + clipped;
            if (next == overflow) {
                clipEdge = rtl ? right - edge : left + edge;
                center = rtl ? left + badge / 2f : right - badge / 2f;
                return overflow;
            }
            if (next < overflow) return 0;
            overflow = next;
        }
    }

    private int state(View child) {
        try {
            if (iconClass != child.getClass()) {
                iconClass = child.getClass();
                visibleState = null;
                isBlocked = RuntimeReflection.exact(iconClass, "isIconBlocked", NO_ARGS, false);
                isVisible = RuntimeReflection.exact(iconClass, "isIconVisible", NO_ARGS, false);
                visibleState = RuntimeReflection.exact(iconClass, "getVisibleState", NO_ARGS, false);
            }
            if (visibleState == null) return UNAVAILABLE;
            if (isBlocked != null && Boolean.TRUE.equals(isBlocked.invoke(child, (Object[]) NO_ARGS))
                    || isVisible != null && Boolean.FALSE.equals(isVisible.invoke(child, (Object[]) NO_ARGS))) return -1;
            Object value = visibleState.invoke(child, (Object[]) NO_ARGS);
            return value instanceof Integer state && state >= 0 && state <= 2 ? state : UNAVAILABLE;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unsupported) {
            // One unknown icon invalidates the count. Leave the native overflow indicator intact.
            return UNAVAILABLE;
        }
    }

    private void map(View view) {
        matrix.reset();
        view.transformMatrixToGlobal(matrix);
        slot.transformMatrixToLocal(matrix);
        bounds.set(0, 0, view.getWidth(), view.getHeight());
        matrix.mapRect(bounds);
    }

    private static ViewGroup findRail(View view) {
        if (!(view instanceof ViewGroup group)) return null;
        if (group.getClass().getName().endsWith("NotificationIconContainer")) return group;
        for (int i = 0; i < group.getChildCount(); i++) {
            ViewGroup match = findRail(group.getChildAt(i));
            if (match != null) return match;
        }
        return null;
    }

    int hiddenCount() { return hidden; }

    void clip(Canvas canvas) {
        if (rtl) canvas.clipRect(clipEdge, 0, slot.getWidth(), slot.getHeight());
        else canvas.clipRect(0, 0, clipEdge, slot.getHeight());
    }

    void draw(Canvas canvas) {
        canvas.drawText(labels[hidden], center, (slot.getHeight() - paint.ascent() - paint.descent()) / 2f, paint);
    }

    static String preview(float width, Paint paint) {
        String full = "●  ●  ●";
        if (paint.measureText(full) <= width) return full;
        for (String text : new String[]{"●  +2", "+3"}) {
            if (paint.measureText(text) <= width) return text;
        }
        return "";
    }
}
