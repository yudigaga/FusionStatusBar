package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.Region;
import android.graphics.drawable.GradientDrawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import java.util.function.Function;

/** One surface, one normalized layout algorithm, different preview/native member factories. */
@android.annotation.SuppressLint("ViewConstructor")
final class ControlCenterGroupView extends ViewGroup {
    private final ControlCenterLayoutPlan.Item item;
    private final GradientDrawable surface = new GradientDrawable();
    private Path clip = new Path();
    private float[] rectangleRadii;
    private final int defaultRadius;
    private final int gap;
    private final Region hitRegion;
    private final Rect memberPadding = new Rect();

    ControlCenterLayoutPlan.Item item() { return item; }
    Path contour() { return hitRegion == null ? null : clip; }
    float[] rectangleRadii() { return rectangleRadii; }

    void visitMemberViews(java.util.function.BiConsumer<String, View> visitor) {
        for (int i = 0; i < getChildCount(); i++) {
            View view = getChildAt(i);
            if (view instanceof ControlCenterGroupEntry entry) visitor.accept(item.group.members.get(i).spec, entry.iconView());
        }
    }

    ControlCenterGroupView(Context context, ControlCenterLayoutPlan.Item item,
            Function<ControlCenterGroupData.Member, View> factory) {
        this(context, item, 24, factory);
    }

    ControlCenterGroupView(Context context, ControlCenterLayoutPlan.Item item, int defaultRadius,
            Function<ControlCenterGroupData.Member, View> factory) {
        this(context, item, defaultRadius, 0, factory);
    }

    ControlCenterGroupView(Context context, ControlCenterLayoutPlan.Item item, int defaultRadius, int gap,
            Function<ControlCenterGroupData.Member, View> factory) {
        super(context);
        this.item = item;
        this.defaultRadius = defaultRadius;
        this.gap = gap;
        hitRegion = ControlCenterGroupContour.usesContour(item) ? new Region() : null;
        surface.setColor(ControlCenterSurface.defaultGroupColor());
        setBackground(surface);
        if (hitRegion != null) {
            setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View view, Outline outline) {
                    if (clip.isEmpty()) outline.setEmpty();
                    else outline.setPath(clip);
                }
            });
            setClipToOutline(true);
        }
        setClipChildren(true);
        for (ControlCenterGroupData.Member member : item.group.members) addView(factory.apply(member));
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec), height = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(width, height);
        if (item.footprint == 0 && hitRegion != null) {
            ControlCenterGroupContour.rectanglePadding(memberPadding, item, width, height, radiusPx(),
                    getResources().getDisplayMetrics().density);
        }
        for (int i = 0; i < getChildCount(); i++) {
            android.graphics.Rect r = bounds(i, width, height);
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(r.width(), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(r.height(), MeasureSpec.EXACTLY));
        }
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        if (hitRegion == null) return;
        clip = new Path();
        float density = getResources().getDisplayMetrics().density;
        if (item.footprint == 0) {
            rectangleRadii = ControlCenterGroupContour.rectangleRadii(item, width, height, radiusPx(), density, null);
            clip.addRoundRect(0, 0, width, height, rectangleRadii, Path.Direction.CW);
        } else {
            ControlCenterGroupContour.build(clip, item, width, height, gap, radiusPx(), density);
        }
        hitRegion.setPath(clip, new Region(0, 0, width, height));
        invalidateOutline();
    }

    @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        for (int i = 0; i < getChildCount(); i++) {
            android.graphics.Rect r = bounds(i, getWidth(), getHeight());
            getChildAt(i).layout(r.left, r.top, r.right, r.bottom);
        }
        if (hitRegion != null) return;
        float radius = item.shape == ControlCenterLayoutPlan.Shape.CIRCLE || item.shape == ControlCenterLayoutPlan.Shape.CAPSULE
                ? Math.min(getWidth(), getHeight()) / 2f : Math.min(radiusPx(),
                Math.min(getWidth(), getHeight()) / 2f);
        surface.setShape(item.shape == ControlCenterLayoutPlan.Shape.CIRCLE ? GradientDrawable.OVAL : GradientDrawable.RECTANGLE);
        surface.setCornerRadius(radius);
        clip.reset();
        if (item.shape == ControlCenterLayoutPlan.Shape.CIRCLE) clip.addOval(0, 0, getWidth(), getHeight(), Path.Direction.CW);
        else clip.addRoundRect(0, 0, getWidth(), getHeight(), radius, radius, Path.Direction.CW);
    }

    private Rect bounds(int index, int width, int height) {
        if (item.footprint != 0) {
            return ControlCenterGroupContour.member(item, index, width, height, gap, radiusPx(), dp(8),
                    getResources().getDisplayMetrics().density);
        }
        ControlCenterGroupData.Member member = item.group.members.get(index);
        int padding = Math.min(dp(10), Math.min(width, height) / 8);
        int startX = Math.max(padding, memberPadding.left), startY = Math.max(padding, memberPadding.top);
        int w = Math.max(1, width - startX - Math.max(padding, memberPadding.right));
        int h = Math.max(1, height - startY - Math.max(padding, memberPadding.bottom));
        int left = startX + member.x * w / 12, top = startY + member.y * h / 12;
        int right = startX + (member.x + member.width) * w / 12, bottom = startY + (member.y + member.height) * h / 12;
        int inset = Math.min(dp(3), Math.min(right - left, bottom - top) / 6);
        return new Rect(left + inset, top + inset, Math.max(left + inset + 1, right - inset),
                Math.max(top + inset + 1, bottom - inset));
    }

    private int radiusPx() { return dp(item.cornerRadius > 0 ? item.cornerRadius : defaultRadius); }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (hitRegion != null && event.getActionMasked() == MotionEvent.ACTION_DOWN
                && !hitRegion.contains((int) event.getX(), (int) event.getY())) return false;
        return super.dispatchTouchEvent(event);
    }

    @Override public void draw(Canvas canvas) {
        if (hitRegion == null) {
            super.draw(canvas);
            return;
        }
        int save = canvas.save();
        canvas.clipPath(clip);
        super.draw(canvas);
        canvas.restoreToCount(save);
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        if (hitRegion != null) {
            super.dispatchDraw(canvas);
            return;
        }
        int save = canvas.save();
        canvas.clipPath(clip);
        super.dispatchDraw(canvas);
        canvas.restoreToCount(save);
    }

    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
