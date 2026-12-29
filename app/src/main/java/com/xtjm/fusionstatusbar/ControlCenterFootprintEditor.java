package com.xtjm.fusionstatusbar;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.content.res.Configuration;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.function.Predicate;

import static com.xtjm.fusionstatusbar.ControlCenterFootprint.bit;
import static com.xtjm.fusionstatusbar.ControlCenterFootprint.rectangle;
import static com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.MAX_HEIGHT;

/** Edits a local grid until the user confirms a connected shape. */
final class ControlCenterFootprintEditor {
    private final MainActivity activity;
    private ControlCenterLayoutPlan.Item item;
    private final int columns, accent;
    private final boolean night;
    final LinearLayout content;
    private final ArrayList<View> presets = new ArrayList<>();
    private final ArrayList<CheckBox> cells = new ArrayList<>();
    private final TextView status, rotate;
    private long mask;

    static void show(MainActivity activity, ControlCenterLayoutPlan.Item item, int columns,
            Predicate<ControlCenterLayoutPlan.Item> apply) {
        var editor = new ControlCenterFootprintEditor(activity, item, columns);
        activity.utilitySheets().showNative(activity.getString(R.string.cc_footprint_edit), editor.content,
                activity.getString(R.string.ui_control_group_apply), () -> editor.confirm(apply));
    }

    ControlCenterFootprintEditor(MainActivity activity, ControlCenterLayoutPlan.Item item, int columns) {
        this.activity = activity;
        this.item = item;
        this.columns = columns;
        night = (activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        accent = night ? 0xff72a7ff : 0xff2569ce;
        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = row();
        preset(top, R.string.cc_footprint_top_left, pattern("11", "10"));
        preset(top, R.string.cc_footprint_top_right, pattern("11", "01"));
        preset(top, R.string.cc_footprint_bottom_left, pattern("10", "11"));
        preset(top, R.string.cc_footprint_bottom_right, pattern("01", "11"));
        preset(top, R.string.cc_footprint_rectangle, rectangle(item.width, item.height));
        LinearLayout bottom = row();
        preset(bottom, R.string.cc_footprint_t, pattern("111", "010"));
        preset(bottom, R.string.cc_footprint_inverted_t, pattern("010", "111"));
        preset(bottom, R.string.cc_footprint_u, pattern("101", "101", "111"));
        preset(bottom, R.string.cc_footprint_cross, pattern("010", "111", "010"));
        rotate = label(26, accent);
        rotate.setText("\u21bb");
        rotate.setGravity(Gravity.CENTER);
        decorate(rotate, R.string.cc_footprint_rotate);
        rotate.setOnClickListener(v -> rotate());
        bottom.addView(rotate, slot());

        TextView hint = label(13, activity.textSecondaryColor());
        hint.setText(R.string.cc_footprint_hint);
        hint.setPadding(dp(4), dp(10), dp(4), 0);
        content.addView(hint);
        LinearLayout info = row();
        status = label(14, activity.textPrimaryColor());
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setPadding(dp(4), 0, 0, 0);
        info.addView(status, new LinearLayout.LayoutParams(0, -2, 1));
        TextView clear = label(14, accent);
        clear.setText(R.string.cc_footprint_clear);
        clear.setPadding(dp(10), 0, dp(10), 0);
        clear.setMinHeight(dp(48));
        clear.setGravity(Gravity.CENTER);
        clear.setOnClickListener(v -> update(0));
        info.addView(clear);
        buildGrid();
        update(item.footprint == 0 ? rectangle(item.width, item.height) : item.footprint);
    }

    private void buildGrid() {
        LinearLayout grid = new LinearLayout(activity) {
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                int size = Math.min(dp(48), MeasureSpec.getSize(widthSpec) / columns);
                super.onMeasure(MeasureSpec.makeMeasureSpec(size * columns, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(size * MAX_HEIGHT, MeasureSpec.EXACTLY));
            }
        };
        grid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.gravity = Gravity.CENTER_HORIZONTAL;
        content.addView(grid, params);
        for (int y = 0; y < MAX_HEIGHT; y++) {
            LinearLayout row = new LinearLayout(activity);
            grid.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
            for (int x = 0; x < columns; x++) {
                long cell = bit(x, y);
                CheckBox box = new CheckBox(activity);
                box.setButtonDrawable(null);
                box.setContentDescription(activity.getString(R.string.cc_footprint_cell, y + 1, x + 1));
                box.setBackground(background(android.R.attr.state_checked, 10));
                box.setOnClickListener(v -> update(mask ^ cell));
                cells.add(box);
                row.addView(box, slot());
            }
        }
    }

    private void preset(LinearLayout parent, int title, long shape) {
        Shape bounds = crop(shape);
        View icon = new View(activity) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas) {
                paint.setColor(isSelected() ? activity.inputColor() : activity.textPrimaryColor());
                float step = Math.min(dp(11), Math.min(getWidth(), getHeight()) * .68f
                        / Math.max(bounds.width, bounds.height));
                float left = (getWidth() - step * bounds.width) / 2;
                float top = (getHeight() - step * bounds.height) / 2;
                float gap = step * .07f, radius = step * .2f;
                for (int y = 0; y < bounds.height; y++) {
                    for (int x = 0; x < bounds.width; x++) {
                        if ((shape & bit(x, y)) == 0) continue;
                        float l = left + step * x, t = top + step * y;
                        canvas.drawRoundRect(l + gap, t + gap, l + step - gap, t + step - gap, radius, radius, paint);
                    }
                }
            }
        };
        decorate(icon, title);
        icon.setTag(shape);
        icon.setOnClickListener(v -> update(shape));
        parent.addView(icon, slot());
        presets.add(icon);
    }

    private void decorate(View view, int title) {
        view.setContentDescription(activity.getString(title));
        view.setTooltipText(activity.getString(title));
        view.setFocusable(true);
        view.setBackground(background(android.R.attr.state_selected, 14));
    }

    private RippleDrawable background(int state, int radius) {
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(new ColorStateList(new int[][]{{state}, {}}, new int[]{accent, activity.inputColor()}));
        fill.setCornerRadius(dp(radius));
        return new RippleDrawable(ColorStateList.valueOf(0x33777777), fill, null);
    }

    private void update(long next) {
        mask = next;
        Shape shape = crop(mask);
        for (View preset : presets) preset.setSelected((long) preset.getTag() == shape.mask);
        for (int i = 0; i < cells.size(); i++) {
            cells.get(i).setChecked((mask & bit(i % columns, i / columns)) != 0);
        }
        rotate.setEnabled(mask != 0);
        rotate.setAlpha(rotate.isEnabled() ? 1f : .4f);
        boolean valid = shape.valid();
        status.setTextColor(valid ? activity.textPrimaryColor() : night ? 0xffff948a : 0xffb83b35);
        if (mask == 0) status.setText(R.string.cc_footprint_empty);
        else if (!valid) status.setText(R.string.cc_footprint_disconnected);
        else status.setText(activity.getString(R.string.cc_footprint_size,
                shape.width, shape.height, Long.bitCount(mask)));
    }

    private void rotate() {
        Shape shape = crop(mask);
        if (shape.height > columns) {
            activity.rejectPageEdit(activity.getString(R.string.cc_footprint_rotate_limit, columns));
            return;
        }
        long next = 0;
        for (int y = 0; y < shape.height; y++) {
            for (int x = 0; x < shape.width; x++) {
                if ((shape.mask & bit(x, y)) != 0) next |= bit(shape.height - 1 - y, x);
            }
        }
        if (shape.valid() && !item.cornerRadii.isEmpty()) {
            var before = item.withFootprint(shape.width, shape.height, shape.mask);
            item = before.withFootprint(shape.height, shape.width, next)
                    .withCornerRadii(ControlCenterCorners.rotate(before.cornerRadii, shape.height));
        }
        update(next);
    }

    boolean confirm(Predicate<ControlCenterLayoutPlan.Item> apply) {
        Shape shape = crop(mask);
        if (!shape.valid()) {
            activity.rejectPageEdit(status.getText().toString());
            return false;
        }
        return apply.test(item.withFootprint(shape.width, shape.height, shape.mask));
    }

    private record Shape(int width, int height, long mask) {
        boolean valid() { return mask != 0 && ControlCenterFootprint.valid(width, height, mask); }
    }

    private static Shape crop(long mask) {
        if (mask == 0) return new Shape(0, 0, 0);
        int left = 6, top = 6, right = 0, bottom = 0;
        for (int y = 0; y < 6; y++) {
            for (int x = 0; x < 6; x++) {
                if ((mask & bit(x, y)) == 0) continue;
                left = Math.min(left, x);
                top = Math.min(top, y);
                right = Math.max(right, x);
                bottom = Math.max(bottom, y);
            }
        }
        return new Shape(right - left + 1, bottom - top + 1, mask >>> (top * 6 + left));
    }

    private static long pattern(String... rows) {
        long result = 0;
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) if (rows[y].charAt(x) == '1') result |= bit(x, y);
        }
        return result;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(48));
        content.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    private LinearLayout.LayoutParams slot() {
        var params = new LinearLayout.LayoutParams(0, -1, 1);
        params.setMargins(dp(2), dp(2), dp(2), dp(2));
        return params;
    }

    private TextView label(int size, int color) {
        TextView label = new TextView(activity);
        label.setTextSize(size);
        label.setTextColor(color);
        return label;
    }

    private int dp(int value) { return activity.dp(value); }
}
