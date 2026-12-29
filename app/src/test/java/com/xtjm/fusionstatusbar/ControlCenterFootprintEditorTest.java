package com.xtjm.fusionstatusbar;

import android.view.View;
import android.widget.CheckBox;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicReference;

import static com.xtjm.fusionstatusbar.ControlCenterFootprint.bit;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "zh-rCN-w360dp-h800dp-mdpi")
public class ControlCenterFootprintEditorTest {
    private MainActivity activity;
    private ControlCenterLayoutPlan.Item source;
    private ControlCenterFootprintEditor editor;

    @Before public void prepare() {
        activity = Robolectric.buildActivity(MainActivity.class).get();
        source = ControlCenterLayoutPlan.Item.group("group:test", ControlCenterGroupData.empty(),
                0, 0, 3, 2).withShape(ControlCenterLayoutPlan.Shape.RECTANGLE, 16);
        editor = new ControlCenterFootprintEditor(activity, source, 6);
    }

    @Test public void presetsRotateClockwiseAndRestoreOriginalRectangle() {
        assertTrue(view(R.string.cc_footprint_rectangle).isSelected());
        view(R.string.cc_footprint_top_left).performClick();
        int[] corners = {R.string.cc_footprint_top_left, R.string.cc_footprint_top_right,
                R.string.cc_footprint_bottom_right, R.string.cc_footprint_bottom_left};
        for (int corner : corners) {
            assertTrue(view(corner).isSelected());
            assertEquals(3, Long.bitCount(candidate().footprint));
            view(R.string.cc_footprint_rotate).performClick();
        }
        assertEquals(bit(0, 0) | bit(1, 0) | bit(0, 1), candidate().footprint);
        view(R.string.cc_footprint_t).performClick();
        assertEquals(3, candidate().width);
        assertEquals(2, candidate().height);
        view(R.string.cc_footprint_rotate).performClick();
        assertEquals(2, candidate().width);
        assertEquals(3, candidate().height);
        view(R.string.cc_footprint_rotate).performClick();
        assertTrue(view(R.string.cc_footprint_inverted_t).isSelected());
        view(R.string.cc_footprint_u).performClick();
        assertEquals(7, Long.bitCount(candidate().footprint));
        view(R.string.cc_footprint_cross).performClick();
        assertEquals(5, Long.bitCount(candidate().footprint));
        view(R.string.cc_footprint_rectangle).performClick();
        var restored = candidate();
        assertEquals(source.width, restored.width);
        assertEquals(source.height, restored.height);
        assertEquals(0, restored.footprint);
        assertEquals(16, restored.cornerRadius);
    }

    @Test public void rotatingUShapeCarriesEachInnerCornerToItsOwnNewPosition() {
        long shape = ControlCenterFootprint.rectangle(3, 3) ^ bit(1, 0) ^ bit(1, 1);
        var original = source.withFootprint(3, 3, shape).withInnerCornerRadius(22)
                .withCornerRadii(java.util.Map.of(
                        ControlCenterCorners.key(1, 2, 1, true), 12,
                        ControlCenterCorners.key(2, 2, 0, true), 28,
                        ControlCenterCorners.key(0, 0, 3, false), 0));
        editor = new ControlCenterFootprintEditor(activity, original, 4);
        view(R.string.cc_footprint_rotate).performClick();
        assertEquals(java.util.Map.of(
                ControlCenterCorners.key(1, 1, 2, true), 12,
                ControlCenterCorners.key(1, 2, 1, true), 28,
                ControlCenterCorners.key(3, 0, 0, false), 0), candidate().cornerRadii);
        assertEquals(22, candidate().innerCornerRadius);
        for (int i = 0; i < 3; i++) view(R.string.cc_footprint_rotate).performClick();
        assertEquals(original.footprint, candidate().footprint);
        assertEquals(original.cornerRadii, candidate().cornerRadii);
    }

    @Test public void tapsRejectEmptyAndDiagonalThenTrimUnusedOuterRowsAndColumns() {
        view(R.string.cc_footprint_clear).performClick();
        assertFalse(view(R.string.cc_footprint_rotate).isEnabled());
        assertFalse(editor.confirm(v -> { throw new AssertionError(); }));
        cell(5, 5).performClick();
        cell(6, 6).performClick();
        assertFalse(editor.confirm(v -> { throw new AssertionError(); }));
        cell(6, 5).performClick();
        assertFalse(editor.confirm(v -> false));
        assertTrue(cell(6, 6).isChecked());
        var result = candidate();
        assertEquals(2, result.width);
        assertEquals(2, result.height);
        assertEquals(bit(0, 0) | bit(0, 1) | bit(1, 1), result.footprint);
        assertEquals(0, source.footprint);
        cell(5, 6).performClick();
        assertEquals(0, candidate().footprint);
        cell(5, 6).performClick();
        assertEquals(result.footprint, candidate().footprint);
    }

    @Test public void narrowCanvasPreservesTallShapesWhenRotationWouldOverflow() {
        long original = ControlCenterFootprint.rectangle(1, 6) | bit(1, 5);
        editor = new ControlCenterFootprintEditor(activity, source.withFootprint(2, 6, original), 3);
        view(R.string.cc_footprint_rotate).performClick();
        assertEquals(original, candidate().footprint);
        assertTrue(cell(6, 2).isChecked());
    }

    @Test public void sixColumnsFitNarrowSheetsWithSquareCells() {
        editor.content.measure(View.MeasureSpec.makeMeasureSpec(264, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        editor.content.layout(0, 0, 264, editor.content.getMeasuredHeight());
        assertTrue(view(R.string.cc_footprint_bottom_left).getHeight() >= 40);
        var last = cell(6, 6);
        assertEquals(40, last.getWidth());
        assertEquals(last.getWidth(), last.getHeight());
    }

    private CheckBox cell(int row, int column) {
        return (CheckBox) view(R.string.cc_footprint_cell, row, column);
    }

    private View view(int resource, Object... args) {
        var found = new ArrayList<View>();
        String text = activity.getString(resource, args);
        editor.content.findViewsWithText(found, text, View.FIND_VIEWS_WITH_TEXT | View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
        found.removeIf(view -> !text.equals(view.getContentDescription())
                && !(view instanceof android.widget.TextView label && text.contentEquals(label.getText())));
        assertEquals(text, 1, found.size());
        return found.get(0);
    }

    private ControlCenterLayoutPlan.Item candidate() {
        AtomicReference<ControlCenterLayoutPlan.Item> value = new AtomicReference<>();
        assertTrue(editor.confirm(item -> {
            value.set(item);
            return true;
        }));
        return value.get();
    }
}
