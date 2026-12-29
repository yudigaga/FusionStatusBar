package com.xtjm.fusionstatusbar;

import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** One local draft for the sheet, including multi-corner adjustments. */
final class ControlCenterCornerEditor {
    final LinearLayout content;
    private final MainActivity activity;
    private final Item source;
    private final List<Integer> keys;
    private final Map<Integer, Integer> values;
    private final Set<Integer> selection = new LinkedHashSet<>();
    private final int outer, inner, accent, ink, paper;
    private final Preview preview;
    private final LinearLayout numbers;
    private final HorizontalScrollView strip;
    private final MiuixControls.Range slider;
    private final TextView status, reading;
    private final MiuixControls.Command follow, reset;

    static void show(MainActivity activity, Item item, int canvasWidth, int columns, Predicate<Item> apply) {
        var editor = new ControlCenterCornerEditor(activity, item, canvasWidth, columns);
        activity.utilitySheets().showNative(activity.getString(R.string.cc_corner_edit), editor.content,
                activity.getString(R.string.ui_control_group_apply), () -> apply.test(editor.candidate()));
    }

    ControlCenterCornerEditor(MainActivity activity, Item item, int canvasWidth, int columns) {
        this.activity = activity;
        source = item;
        keys = ControlCenterCorners.keys(item);
        values = new HashMap<>(item.cornerRadii);
        var settings = activity.controlCenterSettings();
        outer = item.cornerRadius == 0 ? settings.cornerRadius : item.cornerRadius;
        inner = item.innerCornerRadius != ControlCenterLayoutPlan.FOLLOW_OUTER_RADIUS ? item.innerCornerRadius
                : settings.spacing > 0 ? Math.min(outer, settings.spacing * 4) : outer;
        boolean night = (activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        accent = night ? 0xff80b4ff : 0xff1365e2;
        ink = activity.textPrimaryColor();
        paper = night ? 0xff22242a : 0xffffffff;
        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        TextView hint = label(13, activity.textSecondaryColor());
        hint.setText(R.string.cc_corner_hint);
        content.addView(hint);
        int gap = ControlCenterGridGeometry.gapPx(activity, settings.spacing);
        int unit = ControlCenterGridGeometry.columnUnitPx(canvasWidth, columns, gap);
        preview = new Preview(ControlCenterGridGeometry.spanPx(unit, gap, item.width),
                ControlCenterGridGeometry.spanHeightPx(activity, gap, item.height), gap);
        content.addView(preview, new LinearLayout.LayoutParams(-1, dp(item.height < 2 ? 144 : 220)));
        strip = new HorizontalScrollView(activity);
        strip.setFillViewport(true);
        numbers = new LinearLayout(activity);
        numbers.setGravity(Gravity.CENTER);
        strip.addView(numbers);
        content.addView(strip, new LinearLayout.LayoutParams(-1, dp(50)));
        for (int i = 0; i < keys.size(); i++) {
            int key = keys.get(i);
            TextView button = number(i, 14);
            button.setTag(key);
            button.setContentDescription(activity.getString(R.string.cc_corner_number, i + 1));
            button.setOnClickListener(v -> toggle(key));
            numbers.addView(button, new LinearLayout.LayoutParams(dp(48), dp(48)));
            TextView dot = number(i, 11);
            dot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            dot.setTag("corner:" + key);
            dot.setOnClickListener(v -> {
                toggle(key);
                strip.smoothScrollTo(button.getLeft() - (strip.getWidth() - button.getWidth()) / 2, 0);
            });
            preview.addView(dot, new FrameLayout.LayoutParams(dp(28), dp(28)));
        }
        status = label(13, activity.textSecondaryColor());
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setPadding(0, dp(6), 0, 0);
        content.addView(status);
        LinearLayout range = MiuixControls.slider(content, activity.getString(R.string.cc_corner_radius), "",
                0, 64, 0, " dp", radius -> {
                    for (int key : selection) values.put(key, radius);
                    refresh();
                    preview.revealCurve();
                });
        slider = (MiuixControls.Range) range.getTag();
        reading = (TextView) ((LinearLayout) range.getChildAt(0)).getChildAt(1);
        LinearLayout actions = new LinearLayout(activity);
        content.addView(actions);
        follow = action(actions, R.string.cc_corner_follow, () -> values.keySet().removeAll(selection));
        reset = action(actions, R.string.cc_corner_reset, values::clear);
        refresh();
    }

    Item candidate() { return source.withCornerRadii(values); }

    private int radius(int key) {
        return values.getOrDefault(key, ControlCenterCorners.inner(key) ? inner : outer);
    }

    private void toggle(int key) {
        if (!selection.remove(key)) selection.add(key);
        refresh();
    }

    private void refresh() {
        boolean any = !selection.isEmpty();
        int first = any ? radius(selection.iterator().next()) : 0;
        boolean mixed = false, customized = false;
        for (int i = 0; i < keys.size(); i++) {
            int key = keys.get(i);
            boolean selected = selection.contains(key);
            boolean custom = values.containsKey(key);
            int current = radius(key);
            mixed |= selected && current != first;
            customized |= selected && custom;
            TextView button = (TextView) numbers.getChildAt(i);
            style(button, selected, custom, 6);
            style((TextView) preview.getChildAt(i), selected, custom, 0);
            button.setStateDescription(activity.getString(R.string.cc_corner_detail,
                    activity.getString(ControlCenterCorners.inner(key) ? R.string.cc_corner_inner : R.string.cc_corner_outer),
                    activity.getString(custom ? R.string.cc_corner_custom : R.string.cc_corner_default), current));
        }
        slider.setEnabled(any);
        slider.setProgress(first);
        if (mixed || !any) reading.setText("\u2014");
        else reading.setText(activity.getString(R.string.format_value_unit, first, " dp"));
        if (!any) status.setText(R.string.cc_corner_choose);
        else if (mixed) status.setText(R.string.cc_corner_mixed);
        else status.setText(activity.getString(R.string.cc_corner_selected, selection.size()));
        follow.setEnabled(customized);
        reset.setEnabled(!values.isEmpty());
        preview.bind(candidate());
    }

    private void style(TextView view, boolean selected, boolean custom, int inset) {
        if (view.getBackground() != null && view.isSelected() == selected && view.isActivated() == custom) return;
        view.setSelected(selected);
        view.setActivated(custom);
        view.setTextColor(custom ? paper : ink);
        var circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(custom ? ink : paper);
        circle.setStroke(dp(selected ? 3 : 1), selected ? accent : activity.textSecondaryColor());
        view.setBackground(inset == 0 ? circle : new InsetDrawable(circle, dp(inset)));
    }

    private TextView number(int index, int size) {
        TextView view = label(size, ink);
        view.setText(Integer.toString(index + 1));
        view.setGravity(Gravity.CENTER);
        view.setIncludeFontPadding(false);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setFocusable(true);
        return view;
    }

    private TextView label(int size, int color) {
        TextView text = new TextView(activity);
        text.setTextSize(size);
        text.setTextColor(color);
        return text;
    }

    private MiuixControls.Command action(LinearLayout row, int resource, Runnable update) {
        var button = new MiuixControls.Command(activity);
        button.setText(resource);
        button.setOnClickListener(v -> {
            update.run();
            refresh();
        });
        var params = new LinearLayout.LayoutParams(0, -2, 1);
        params.setMarginStart(row.getChildCount() == 0 ? 0 : dp(8));
        MiuixControls.attachButton(row, button, false, params);
        return button;
    }

    private int dp(int value) { return activity.dp(value); }

    private final class Preview extends FrameLayout {
        private final int width, height, gap;
        private final Path path = new Path();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Map<Integer, PointF> anchors = new HashMap<>();
        private final PointF[] centers = new PointF[keys.size()];
        private final Runnable restoreMarkers = () -> setMarkerAlpha(1f);
        private float scale, left, top;

        Preview(int width, int height, int gap) {
            super(activity);
            this.width = width;
            this.height = height;
            this.gap = gap;
            setWillNotDraw(false);
            for (int i = 0; i < centers.length; i++) centers[i] = new PointF();
        }

        void bind(Item item) {
            ControlCenterGroupContour.build(path, item, width, height, gap, dp(outer),
                    getResources().getDisplayMetrics().density, anchors);
            arrange();
            invalidate();
        }

        void revealCurve() {
            removeCallbacks(restoreMarkers);
            setMarkerAlpha(.2f);
            postDelayed(restoreMarkers, 400);
        }

        private void setMarkerAlpha(float alpha) {
            for (int i = 0; i < getChildCount(); i++) getChildAt(i).setAlpha(alpha);
        }

        @Override protected void onDetachedFromWindow() {
            removeCallbacks(restoreMarkers);
            setMarkerAlpha(1f);
            super.onDetachedFromWindow();
        }

        @Override protected void onSizeChanged(int w, int h, int oldWidth, int oldHeight) {
            arrange();
        }

        private void arrange() {
            int padding = dp(20);
            if (getWidth() <= 2 * padding || getHeight() <= 2 * padding) return;
            scale = Math.min((getWidth() - 2f * padding) / width, (getHeight() - 2f * padding) / height);
            left = (getWidth() - width * scale) / 2f;
            top = (getHeight() - height * scale) / 2f;
            for (int i = 0; i < centers.length; i++) {
                PointF anchor = anchors.get(keys.get(i));
                centers[i].set(left + anchor.x * scale, top + anchor.y * scale);
            }
            // A diagonal contact can contribute two distinct corners at one point.
            int pitch = dp(31);
            for (int pass = 0; pass < 12; pass++) {
                boolean moved = false;
                for (int i = 0; i < centers.length; i++) {
                    PointF a = centers[i];
                    for (int j = i + 1; j < centers.length; j++) {
                        PointF b = centers[j];
                        float dx = b.x - a.x, dy = b.y - a.y;
                        float distance = (float) Math.hypot(dx, dy);
                        if (distance >= pitch) continue;
                        float half = (pitch - distance) * .5f;
                        float shiftX = distance == 0 ? half : dx * half / distance;
                        float shiftY = distance == 0 ? 0 : dy * half / distance;
                        a.offset(-shiftX, -shiftY);
                        b.offset(shiftX, shiftY);
                        moved = true;
                    }
                    a.x = Math.max(dp(14), Math.min(getWidth() - dp(14), a.x));
                    a.y = Math.max(dp(14), Math.min(getHeight() - dp(14), a.y));
                }
                if (!moved) break;
            }
            for (int i = 0; i < centers.length; i++) {
                getChildAt(i).setTranslationX(centers[i].x - dp(14));
                getChildAt(i).setTranslationY(centers[i].y - dp(14));
            }
        }

        @Override protected void onDraw(Canvas canvas) {
            int save = canvas.save();
            canvas.translate(left, top);
            canvas.scale(scale, scale);
            paint.setColor(accent);
            paint.setAlpha(48);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawPath(path, paint);
            paint.setAlpha(255);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2) / scale);
            canvas.drawPath(path, paint);
            canvas.restoreToCount(save);
            paint.setStrokeWidth(dp(1));
            for (int i = 0; i < centers.length; i++) {
                PointF anchor = anchors.get(keys.get(i));
                canvas.drawLine(left + anchor.x * scale, top + anchor.y * scale, centers[i].x, centers[i].y, paint);
            }
        }
    }
}
