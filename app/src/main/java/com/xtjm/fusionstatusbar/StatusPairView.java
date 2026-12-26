package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A fixed-width readout with two values stacked inside its selected row. */
final class StatusPairView extends LinearLayout {
    private final TextView first;
    private final TextView second;
    private String lastText = "";
    private int tint = Color.WHITE;
    private int shadowColor;
    private int preferredWidth;
    private int preferredLeftMargin;
    private int preferredRightMargin;
    private boolean layingOutLiveTextLocally;
    private static final long HOLD_WIDTH_MS = 4_000L;
    private boolean stableWidth;
    private int shrinkTarget;
    private int metric;
    private final Runnable shrink = () -> {
        shrinkTarget = 0;
        if (stableWidth && getVisibility() == VISIBLE && updatePreferredWidth(naturalWidth())) {
            DualRowStatusBarLayout.widthSettled(this);
        }
    };

    @Override public void requestLayout() {
        if (layingOutLiveTextLocally) {
            forceLayout();
        } else {
            super.requestLayout();
        }
    }

    @Override public void setLayoutParams(android.view.ViewGroup.LayoutParams params) {
        // Configuration owns preferred spacing; measurement only owns its temporary budget.
        if (params instanceof android.view.ViewGroup.MarginLayoutParams margins) {
            preferredLeftMargin = margins.leftMargin;
            preferredRightMargin = margins.rightMargin;
        }
        super.setLayoutParams(params);
    }

    int preferredLeftMargin() { return preferredLeftMargin; }
    int preferredRightMargin() { return preferredRightMargin; }
    int metric() { return metric; }

    void configureWidth(int group, TelemetryConfig settings) {
        metric = group;
        boolean requested = settings.adaptive.stable() && settings.fixedWidth(group) == 0;
        if (stableWidth != requested) cancelShrink();
        stableWidth = requested;
    }

    int measuredPreference() {
        int width = naturalWidth();
        if (!stableWidth || width >= preferredWidth || getVisibility() != VISIBLE) {
            cancelShrink();
            return width;
        }
        if (shrinkTarget != width) {
            cancelShrink();
            shrinkTarget = width;
            postDelayed(shrink, HOLD_WIDTH_MS);
        }
        return preferredWidth;
    }

    private void cancelShrink() {
        if (shrinkTarget > 0) removeCallbacks(shrink);
        shrinkTarget = 0;
    }

    @Override protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (changedView == this && visibility != VISIBLE) cancelShrink();
    }

    @Override protected void onDetachedFromWindow() {
        cancelShrink();
        super.onDetachedFromWindow();
    }


    StatusPairView(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        first = line(context);
        second = line(context);
        addView(first, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
        addView(second, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
        second.setVisibility(GONE);
    }

    private static TextView line(Context context) {
        TextView view = new TextView(context);
        view.setGravity(Gravity.CENTER);
        view.setIncludeFontPadding(false);
        view.setSingleLine(true);
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setTextColor(Color.WHITE);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    void setLines(String text) {
        String value = text == null ? "" : text;
        if (value.equals(lastText)) return;
        lastText = value;
        int divider = value.indexOf('\n');
        String firstLine = divider < 0 ? value : value.substring(0, divider);
        if (!TextUtils.equals(firstLine, first.getText())) first.setText(firstLine);
        if (divider < 0) {
            if (second.getVisibility() != GONE) second.setVisibility(GONE);
        } else {
            String secondLine = value.substring(divider + 1);
            if (!TextUtils.equals(secondLine, second.getText())) second.setText(secondLine);
            if (second.getVisibility() != VISIBLE) second.setVisibility(VISIBLE);
        }
        setContentDescription(value.replace('\n', ' '));
    }

    void setLinesForLocalLayout(String text) {
        // A zero-width TextView requests layout even when its host slot has fixed bounds.
        layingOutLiveTextLocally = true;
        try {
            setLines(text);
        } finally {
            layingOutLiveTextLocally = false;
        }
    }

    void setTint(int color) {
        setTint(color, false);
    }

    void setTint(int color, boolean adaptive) {
        if (tint != color) {
            tint = color;
            first.setTextColor(color);
            second.setTextColor(color);
        }
        int shadow = adaptive ? StatusBarContrast.shadow(color) : Color.TRANSPARENT;
        if (shadowColor == shadow) return;
        shadowColor = shadow;
        StatusBarContrast.apply(first, shadow);
        StatusBarContrast.apply(second, shadow);
        invalidate();
    }

    void setSize(float sp) {
        first.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        second.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
    }

    int naturalWidth() {
        float width = Math.max(first.getPaint().measureText(
                        String.valueOf(first.getText())),
                second.getVisibility() == GONE ? 0f
                        : second.getPaint().measureText(String.valueOf(second.getText())));
        return Math.max(1, (int) Math.ceil(width));
    }

    void setAlignment(int alignment) {
        int horizontal = alignment == TelemetryConfig.ALIGN_LEFT
                ? Gravity.START
                : alignment == TelemetryConfig.ALIGN_RIGHT
                ? Gravity.END : Gravity.CENTER_HORIZONTAL;
        int gravity = Gravity.CENTER_VERTICAL | horizontal;
        first.setGravity(gravity);
        second.setGravity(gravity);
    }

    void setBold(boolean value) {
        int style = value ? Typeface.BOLD : Typeface.NORMAL;
        first.setTypeface(Typeface.DEFAULT, style);
        second.setTypeface(Typeface.DEFAULT, style);
    }

    void setLineSpacing(int spacingDp) {
        float offset = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                spacingDp / 2f, getResources().getDisplayMetrics());
        first.setTranslationY(-offset);
        second.setTranslationY(offset);
    }

    void setPreferredWidth(int width) {
        if (updatePreferredWidth(width)) requestLayout();
    }

    boolean updatePreferredWidth(int width) {
        int value = Math.max(0, width);
        if (preferredWidth == value) return false;
        preferredWidth = value;
        return true;
    }

    int preferredWidth() {
        return preferredWidth;
    }
}
