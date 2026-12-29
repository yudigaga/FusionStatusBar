package com.xtjm.fusionstatusbar;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.List;
import java.util.Map;

import static com.xtjm.fusionstatusbar.ControlCenterFootprint.bit;
import static com.xtjm.fusionstatusbar.ControlCenterFootprint.rectangle;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "zh-rCN-w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ControlCenterCornerEditorTest {
    private MainActivity activity;
    private Item rectangle;
    private ControlCenterCornerEditor editor;
    private MiuixControls.Range slider;
    private ViewGroup preview;

    @Before public void prepare() {
        activity = Robolectric.buildActivity(MainActivity.class).get();
        rectangle = Item.group("group:shape", ControlCenterGroupData.empty(), 0, 0, 3, 3)
                .withShape(ControlCenterLayoutPlan.Shape.RECTANGLE, 0);
    }

    @Test public void tapBothInnerCornersAndRestoreOnlyOne() {
        var item = rectangle.withFootprint(3, 3, rectangle(3, 3) ^ bit(1, 0) ^ bit(1, 1));
        open(item);
        List<Integer> inner = ControlCenterCorners.keys(item).stream().filter(ControlCenterCorners::inner).toList();
        assertEquals(2, inner.size());
        int a = inner.get(0), b = inner.get(1);
        assertFalse(slider.isEnabled());
        tap(a);
        assertTrue(number(a).isSelected());
        assertTrue(slider.isEnabled());
        assertEquals(16, slider.getProgress());
        tap(b);
        slider.changeFromUi(0);
        assertEquals(Map.of(a, 0, b, 0), editor.candidate().cornerRadii);
        assertTrue(number(a).isActivated());
        assertTrue(item.cornerRadii.isEmpty());
        number(b).performClick();
        assertFalse(dot(b).isSelected());
        action(R.string.cc_corner_follow).performClick();
        assertEquals(Map.of(b, 0), editor.candidate().cornerRadii);
        assertFalse(number(a).isActivated());
        assertEquals(16, slider.getProgress());
        action(R.string.cc_corner_reset).performClick();
        assertTrue(editor.candidate().cornerRadii.isEmpty());
        assertFalse(action(R.string.cc_corner_reset).isEnabled());
        tap(a);
        assertFalse(slider.isEnabled());
    }

    @Test public void rectangularGroupKeepsUnselectedOverridesUntilReset() {
        var keys = ControlCenterCorners.keys(rectangle);
        int a = keys.get(0), b = keys.get(1), c = keys.get(2);
        var item = rectangle.withCornerRadii(Map.of(a, 7, c, 42));
        open(item);
        assertTrue(number(a).isActivated());
        number(b).performClick();
        assertEquals(activity.controlCenterSettings().cornerRadius, slider.getProgress());
        number(a).performClick();
        assertNotNull(find(editor.content, TextView.class, R.string.cc_corner_mixed));
        assertEquals(item.cornerRadii, editor.candidate().cornerRadii);
        slider.changeFromUi(64);
        assertEquals(Map.of(a, 64, b, 64, c, 42), editor.candidate().cornerRadii);
        assertEquals(Map.of(a, 7, c, 42), item.cornerRadii);
        action(R.string.cc_corner_follow).performClick();
        assertEquals(Map.of(c, 42), editor.candidate().cornerRadii);
    }

    @Test public void numberedControlsReachEveryCornerOfAHole() {
        var item = rectangle.withFootprint(3, 3, rectangle(3, 3) ^ bit(1, 1)).withInnerCornerRadius(29);
        open(item);
        int i = 0;
        for (int key : ControlCenterCorners.keys(item)) {
            View button = number(key);
            assertEquals(activity.getString(R.string.cc_corner_number, ++i), button.getContentDescription());
            button.performClick();
            assertTrue(dot(key).isSelected());
            assertEquals(ControlCenterCorners.inner(key) ? 29 : activity.controlCenterSettings().cornerRadius,
                    slider.getProgress());
            slider.changeFromUi(i);
            button.performClick();
        }
        assertEquals(8, editor.candidate().cornerRadii.size());
    }

    @Test public void touchingVerticesHaveSeparateTapTargets() {
        var item = rectangle.withFootprint(3, 3, rectangle(3, 3) ^ bit(1, 1) ^ bit(2, 2));
        List<Integer> contact = ControlCenterCorners.keys(item).stream()
                .filter(k -> ControlCenterCorners.x(k) == 2 && ControlCenterCorners.y(k) == 2).toList();
        assertEquals(2, contact.size());
        int a = contact.get(0), b = contact.get(1);
        open(item.withCornerRadii(Map.of(a, 0, b, 0)));
        assertTrue(Math.hypot(dot(a).getX() - dot(b).getX(), dot(a).getY() - dot(b).getY())
                >= dot(a).getWidth());
        tap(a);
        assertTrue(number(a).isSelected());
        assertFalse(number(b).isSelected());
        tap(b);
        assertTrue(number(b).isSelected());
    }

    private void open(Item item) {
        editor = new ControlCenterCornerEditor(activity, item, 328, 4);
        slider = find(editor.content, MiuixControls.Range.class, 0);
        preview = (ViewGroup) dot(ControlCenterCorners.keys(item).get(0)).getParent();
        preview.measure(View.MeasureSpec.makeMeasureSpec(264, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(220, View.MeasureSpec.EXACTLY));
        preview.layout(0, 0, 264, 220);
        Bitmap bitmap = Bitmap.createBitmap(264, 220, Bitmap.Config.ARGB_8888);
        preview.draw(new Canvas(bitmap));
        bitmap.recycle();
    }

    private View dot(int key) { return editor.content.findViewWithTag("corner:" + key); }
    private View number(int key) { return editor.content.findViewWithTag(key); }

    private void tap(int key) {
        View dot = dot(key);
        assertTrue(dot.getWidth() > 0 && dot.getHeight() > 0);
        assertTrue(dot.getX() >= 0 && dot.getY() >= 0);
        assertTrue(dot.getX() + dot.getWidth() <= preview.getWidth());
        assertTrue(dot.getY() + dot.getHeight() <= preview.getHeight());
        assertTrue(dot.performClick());
    }

    private View action(int title) { return find(editor.content, MiuixControls.Command.class, title); }

    private <T extends View> T find(View root, Class<T> type, int text) {
        if (type.isInstance(root) && (text == 0 || root instanceof TextView label
                && activity.getString(text).contentEquals(label.getText()))) {
            return type.cast(root);
        }
        if (root instanceof ViewGroup parent) {
            for (int i = 0; i < parent.getChildCount(); i++) {
                T child = find(parent.getChildAt(i), type, text);
                if (child != null) return child;
            }
        }
        return null;
    }
}
