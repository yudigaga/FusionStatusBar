package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import java.util.function.UnaryOperator;

/** Edits only appearance; the caller returns the accepted draft, including rejected/locked edits. */
final class ControlCenterCardStylePicker extends LinearLayout {
    private final SettingsChoiceSelector presets;
    private final SeekBar radius;
    private final TextView value;
    private final int textColor;
    private final int surfaceColor;
    private final UnaryOperator<ControlCenterLayoutPlan.Item> update;
    private ControlCenterLayoutPlan.Item current;
    private Switch followOuter;
    private LinearLayout innerRange;
    private SeekBar innerRadius;
    private View cornerPreview;
    private android.widget.Button cornerButton;

    ControlCenterCardStylePicker(Context context, ControlCenterLayoutPlan.Item item, int textColor, int surfaceColor,
            UnaryOperator<ControlCenterLayoutPlan.Item> update) {
        super(context);
        this.update = update;
        this.textColor = textColor;
        this.surfaceColor = surfaceColor;
        setOrientation(VERTICAL);
        setPadding(0, dp(8), 0, dp(8));
        TextView heading = new TextView(context);
        heading.setText(tr(R.string.ui_control_picker_card_style));
        heading.setTextSize(16);
        heading.setTextColor(textColor);
        addView(heading, new LayoutParams(-1, -2));
        ControlCenterCardStyle[] styles = ControlCenterCardStyle.values();
        String[] labels = new String[styles.length];
        boolean[] disabled = new boolean[styles.length];
        for (int index = 0; index < styles.length; index++) {
            labels[index] = styles[index].label(context);
            disabled[index] = styles[index] == ControlCenterCardStyle.CUSTOM
                    || item.footprint != 0L && styles[index].shape != ControlCenterLayoutPlan.Shape.RECTANGLE;
        }
        presets = new SettingsChoiceSelector(context, tr(R.string.ui_control_picker_card_style), labels, 0, surfaceColor,
                textColor, Color.GRAY, Color.rgb(52, 130, 255), disabled,
                index -> styleSwatch(styles[index]), position -> {
            ControlCenterCardStyle style = styles[position];
            if (style != ControlCenterCardStyle.CUSTOM && style != ControlCenterCardStyle.of(current)) {
                bind(update.apply(style.apply(current)));
            }
        });
        addView(presets, new LayoutParams(-1, -2));
        String radiusTitle = tr(item.footprint == 0 ? R.string.ui_control_picker_corner_radius : R.string.cc_outer_radius);
        if (context instanceof androidx.activity.ComponentActivity) {
            heading.setVisibility(View.GONE);
            LinearLayout range = MiuixControls.slider(this, radiusTitle, "", 0, 64,
                    item.cornerRadius, " dp", next -> bind(update.apply(current.withShape(current.shape, next))));
            radius = (SeekBar) range.getTag();
            value = (TextView) ((LinearLayout) range.getChildAt(0)).getChildAt(1);
            bind(item);
            return;
        }
        LinearLayout radiusRow = new LinearLayout(context);
        radiusRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = new TextView(context);
        label.setText(radiusTitle);
        label.setTextSize(14);
        label.setTextColor(textColor);
        radiusRow.addView(label, new LayoutParams(0, -2, 1));
        value = new TextView(context);
        value.setTextSize(13);
        value.setTextColor(textColor);
        radiusRow.addView(value, new LayoutParams(-2, -2));
        addView(radiusRow, new LayoutParams(-1, dp(32)));
        radius = new SeekBar(context);
        radius.setContentDescription(radiusTitle);
        radius.setMax(64);
        radius.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(52, 130, 255)));
        radius.setThumbTintList(android.content.res.ColorStateList.valueOf(Color.rgb(52, 130, 255)));
        radius.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(
                Color.argb(72, Color.red(textColor), Color.green(textColor), Color.blue(textColor))));
        addView(radius, new LayoutParams(-1, dp(48)));
        bind(item);
        radius.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser && bar.isEnabled()) bind(update.apply(current.withShape(current.shape, progress)));
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
    }

    void addGroupCorners(ControlCenterConfig settings, int canvasWidth, int columns) {
        int gap = ControlCenterGridGeometry.gapPx(getContext(), settings.spacing);
        int unit = ControlCenterGridGeometry.columnUnitPx(canvasWidth, columns, gap);
        int width = ControlCenterGridGeometry.spanPx(unit, gap, current.width);
        int height = ControlCenterGridGeometry.spanHeightPx(getContext(), gap, current.height);
        followOuter = MiuixControls.toggle(this, tr(R.string.cc_inner_follow_outer), "",
                current.innerCornerRadius == ControlCenterLayoutPlan.FOLLOW_OUTER_RADIUS, follow -> {
                    if (follow == (current.innerCornerRadius == ControlCenterLayoutPlan.FOLLOW_OUTER_RADIUS)) return;
                    int outer = current.cornerRadius == 0 ? settings.cornerRadius : current.cornerRadius;
                    // Match the existing fillet on the first independent edit.
                    int initial = settings.spacing > 0 ? Math.min(outer, 4 * settings.spacing) : outer;
                    bind(update.apply(current.withInnerCornerRadius(follow
                            ? ControlCenterLayoutPlan.FOLLOW_OUTER_RADIUS : initial)));
                });
        cornerPreview = new View(getContext()) {
            private final Path contour = new Path();
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override protected void onDraw(Canvas canvas) {
                int outer = current.cornerRadius == 0 ? settings.cornerRadius : current.cornerRadius;
                ControlCenterGroupContour.build(contour, current, width, height, gap, dp(outer),
                        getResources().getDisplayMetrics().density);
                float scale = Math.min((getWidth() - dp(16f)) / (float) width, (getHeight() - dp(16f)) / (float) height);
                int save = canvas.save();
                canvas.translate((getWidth() - width * scale) / 2f, (getHeight() - height * scale) / 2f);
                canvas.scale(scale, scale);
                paint.setColor(Color.rgb(52, 130, 255));
                canvas.drawPath(contour, paint);
                canvas.restoreToCount(save);
            }
        };
        cornerPreview.setContentDescription(tr(R.string.cc_corner_preview));
        addView(cornerPreview, new LayoutParams(-1, dp(120)));
        innerRange = MiuixControls.slider(this, tr(R.string.cc_inner_radius), "", 0, 64,
                Math.max(0, current.innerCornerRadius), " dp",
                next -> bind(update.apply(current.withInnerCornerRadius(next))));
        innerRadius = (SeekBar) innerRange.getTag();
        bind(current);
    }

    void setCornerButton(android.widget.Button button) {
        cornerButton = button;
        updateCornerButton();
    }

    private void updateCornerButton() {
        if (cornerButton == null) return;
        cornerButton.setEnabled(!current.locked);
        int visibility = current.shape == ControlCenterLayoutPlan.Shape.RECTANGLE ? VISIBLE : GONE;
        if (cornerButton instanceof MiuixControls.Command) MiuixControls.buttonVisibility(cornerButton, visibility);
        else cornerButton.setVisibility(visibility);
    }

    private View styleSwatch(ControlCenterCardStyle style) {
        View swatch = new View(getContext());
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.rgb(136, 140, 147));
        shape.setShape(style == ControlCenterCardStyle.CIRCLE ? GradientDrawable.OVAL : GradientDrawable.RECTANGLE);
        shape.setCornerRadius(dp(style == ControlCenterCardStyle.CAPSULE ? 12
                : style == ControlCenterCardStyle.DEFAULT || style == ControlCenterCardStyle.CUSTOM ? 6
                : Math.min(11, style.radius / 4f)));
        swatch.setBackground(shape);
        return swatch;
    }

    void bind(ControlCenterLayoutPlan.Item item) {
        if (item == null) return;
        current = item;
        updateCornerButton();
        presets.setSelection(ControlCenterCardStyle.of(item).ordinal());
        presets.setEnabled(!item.locked);
        radius.setProgress(item.cornerRadius);
        radius.setEnabled(!item.locked && item.shape == ControlCenterLayoutPlan.Shape.RECTANGLE);
        value.setText(item.shape != ControlCenterLayoutPlan.Shape.RECTANGLE ? tr(R.string.ui_control_picker_automatic)
                : item.cornerRadius == 0 ? tr(R.string.ui_control_picker_default)
                        : tr(R.string.ui_control_picker_radius_value, item.cornerRadius));
        if (followOuter != null) {
            boolean follow = item.innerCornerRadius == ControlCenterLayoutPlan.FOLLOW_OUTER_RADIUS;
            followOuter.setChecked(follow);
            followOuter.setEnabled(!item.locked);
            innerRange.setVisibility(follow ? GONE : VISIBLE);
            innerRadius.setEnabled(!item.locked && !follow);
            if (!follow) innerRadius.setProgress(item.innerCornerRadius);
            cornerPreview.invalidate();
        }
    }

    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private String tr(int resource, Object... args) {
        return ModuleStrings.get(getContext(), resource, args);
    }
}
