package com.xtjm.fusionstatusbar;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import java.util.Arrays;
import java.util.Collections;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class ControlCenterGridEditorShapeTest {
    private String clicked;
    private int edits;
    private int movedX, movedY;
    private ControlCenterGridEditor editor() {
        ControlCenterGridEditor editor = new ControlCenterGridEditor(RuntimeEnvironment.getApplication(),
                new ControlCenterGridEditor.Listener() {
                    public void onItemClicked(String id) { clicked = id; }
                    public void onItemMoved(String id, int x, int y) { edits++; movedX = x; movedY = y; }
                    public void onItemResized(String id, int width, int height) { edits++; }
                });
        editor.setGeometry(4, 24);
        return editor;
    }
    private ControlCenterGridEditor.Cell cell(String id, String spec,
            ControlCenterLayoutPlan.Shape shape, int radius, int x, int width, int height,
            boolean locked, boolean hidden, int z, String second, boolean horizontal) {
        return new ControlCenterGridEditor.Cell(id, spec, "bt", id, second, x, 0,
                width, height, horizontal, null, null, shape, radius, locked, hidden, z, 100);
    }
    private ControlCenterGridEditor.Cell simple(String id, String spec,
            ControlCenterLayoutPlan.Shape shape, int radius) {
        return cell(id, spec, shape, radius, 0, 1, 1, false, false, 0, null, false);
    }
    private void layout(View view) {
        view.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void upperGroupPassesTapsThroughItsNotchToTheIndependentTile() {
        var grid = editor();
        var group = corner(true);
        var tile = simple("wifi", "wifi", ControlCenterLayoutPlan.Shape.RECTANGLE, 0);
        grid.setCells(4, Arrays.asList(tile, group));
        layout(grid);
        tap(grid, 45, 40);
        assertEquals("wifi", clicked);
        tap(grid, 145, 40);
        assertEquals(group.id, clicked);
        grid.setCells(4, Collections.singletonList(group));
        layout(grid);
        clicked = null;
        tap(grid, 45, 40);
        assertNull(clicked);
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void changingOnlyTheInnerCornerUpdatesEditorHitTesting() {
        var grid = editor();
        grid.setGeometry(0, 24);
        for (int radius : new int[]{0, 40, 0}) {
            var group = corner(false);
            group.groupItem = group.groupItem.withInnerCornerRadius(radius);
            grid.setCells(4, Collections.singletonList(group));
            layout(grid);
            View host = grid.getChildAt(0);
            clicked = null;
            tap(grid, host.getWidth() / 2f + 1, host.getHeight() / 2f - 10);
            assertEquals(radius == 0 ? group.id : null, clicked);
            tap(grid, host.getWidth() * .75f, host.getHeight() * .25f);
            assertEquals(group.id, clicked);
        }
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void rectangularGroupRebindsIndependentLeftAndRightCornerHits() {
        var grid = editor();
        int tl = ControlCenterCorners.key(0, 0, 3, false), tr = ControlCenterCorners.key(2, 0, 0, false);
        for (int left : new int[]{64, 0}) {
            var item = ControlCenterLayoutPlan.Item.group("group:rect", ControlCenterGroupData.empty(), 0, 0, 2, 2)
                    .withCornerRadii(java.util.Map.of(tl, left, tr, 64 - left));
            var group = cell(item.id, "", item.shape, item.cornerRadius, 0, 2, 2, false, false, 0, null, false)
                    .withGroup(item, Collections.emptyMap(), Collections.emptyMap());
            grid.setCells(4, Collections.singletonList(group));
            layout(grid);
            clicked = null;
            tap(grid, 2, 2);
            assertEquals(left == 0 ? group.id : null, clicked);
            clicked = null;
            tap(grid, grid.getChildAt(0).getWidth() - 2, 2);
            assertEquals(left == 64 ? group.id : null, clicked);
        }
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void droppingIntoALockedNotchUsesOnlyTheOccupiedCells() {
        var grid = editor();
        var tile = cell("bt", "bt", ControlCenterLayoutPlan.Shape.RECTANGLE,
                0, 3, 1, 1, false, false, 0, null, true);
        grid.setCells(4, Arrays.asList(tile, corner(true)));
        layout(grid);
        View view = grid.findViewWithTag("bt");
        touch(grid, MotionEvent.ACTION_DOWN, view.getLeft() + 35, 40);
        assertTrue(view.performLongClick());
        touch(grid, MotionEvent.ACTION_MOVE, 35, 40);
        touch(grid, MotionEvent.ACTION_UP, 35, 40);
        assertEquals(1, edits);
        assertEquals(0, movedX);
        assertEquals(0, movedY);
    }

    private ControlCenterGridEditor.Cell corner(boolean locked) {
        long shape = ControlCenterFootprint.rectangle(2, 2) ^ ControlCenterFootprint.bit(0, 0);
        var item = ControlCenterLayoutPlan.Item.group("group:test", ControlCenterGroupData.empty().add("mute"),
                0, 0, 2, 2).withFootprint(2, 2, shape).withLocked(locked).withZIndex(8);
        return cell(item.id, "", item.shape, item.cornerRadius, 0, 2, 2, locked, false, 8, null, false)
                .withGroup(item, Collections.emptyMap(), Collections.emptyMap());
    }

    private static void tap(View grid, float x, float y) {
        touch(grid, MotionEvent.ACTION_DOWN, x, y);
        touch(grid, MotionEvent.ACTION_UP, x, y);
    }

    private static void touch(View grid, int action, float x, float y) {
        MotionEvent event = MotionEvent.obtain(0, 0, action, x, y, 0);
        try { grid.dispatchTouchEvent(event); }
        finally { event.recycle(); }
    }
    private FrameLayout surface(ControlCenterGridEditor editor, int index) {
        ViewGroup host = (ViewGroup) editor.getChildAt(index);
        assertNull("The interaction shell must not paint a surface", host.getBackground());
        assertFalse(host.getClipToOutline());
        assertEquals("No permanent resize arrow", 1, host.getChildCount());
        assertTrue(host.getChildAt(0) instanceof ControlCenterCardView);
        return (FrameLayout) ((ViewGroup) host.getChildAt(0)).getChildAt(0);
    }
    private GradientDrawable material(FrameLayout surface) {
        return (GradientDrawable) surface.getBackground();
    }
    @Test public void rectangleHasOneSurfaceWithIndependentRadiusAndNoFixedTileBox() {
        ControlCenterGridEditor editor = editor();
        editor.setCells(4, Collections.singletonList(simple("wifi", "wifi",
                ControlCenterLayoutPlan.Shape.RECTANGLE, 3)));
        layout(editor);
        FrameLayout surface = surface(editor, 0);
        assertEquals(GradientDrawable.RECTANGLE, material(surface).getShape());
        assertEquals(3f, material(surface).getCornerRadius(), 0f);
        assertTrue(surface.getClipToOutline());
        View content = surface.getChildAt(0);
        assertNull(content.getBackground());
        assertEquals(surface.getMeasuredWidth(), content.getMeasuredWidth());
        assertEquals(surface.getMeasuredHeight(), content.getMeasuredHeight());
        assertEquals(0, edits);
    }
    @Test public void circleInWideSlotIsAnInscribedCircleNotAnEllipse() {
        ControlCenterGridEditor editor = editor();
        editor.setCells(4, Collections.singletonList(cell("bt", "bt",
                ControlCenterLayoutPlan.Shape.CIRCLE, 0, 0, 2, 1, false, false, 0, null, false)));
        layout(editor);
        FrameLayout surface = surface(editor, 0);
        assertEquals(GradientDrawable.OVAL, material(surface).getShape());
        assertEquals(surface.getMeasuredWidth(), surface.getMeasuredHeight());
        assertEquals(editor.getChildAt(0).getMeasuredHeight(), surface.getMeasuredHeight());
        assertTrue(surface.getLeft() > 0);
    }
    @Test public void wideCircleAndFiveGUseTileStrengthWhileWideCapsuleUsesCardStrength() {
        ControlCenterGridEditor editor = editor();
        editor.setCells(5, Arrays.asList(
                cell("wifi", "wifi", ControlCenterLayoutPlan.Shape.CIRCLE, 0, 0, 2, 1, false, false, 0, null, false),
                cell("bt", "bt", ControlCenterLayoutPlan.Shape.CAPSULE, 0, 2, 2, 1, false, false, 0, null, false),
                cell("5g", ControlCenterComponentSpec.FIVE_G, ControlCenterLayoutPlan.Shape.CIRCLE,
                        0, 4, 1, 1, false, false, 0, null, false)));
        layout(editor);
        for (ControlCenterSurface style : new ControlCenterSurface[] {ControlCenterSurface.SOFT_GLASS,
                ControlCenterSurface.HIGHLIGHT_GLASS, ControlCenterSurface.ADAPTIVE_GLASS}) {
            editor.setSurface(style);
            editor.setMaterialStrength(0, 100);
            assertEquals(255, material(surface(editor, 0)).getAlpha());
            assertEquals(0, material(surface(editor, 1)).getAlpha());
            assertEquals(255, material(surface(editor, 2)).getAlpha());
            assertEquals(ControlCenterCardView.ACTIVE_SURFACE, material(surface(editor, 2)).getColor().getDefaultColor());
            editor.setMaterialStrength(100, 0);
            assertEquals(0, material(surface(editor, 0)).getAlpha());
            assertEquals(255, material(surface(editor, 1)).getAlpha());
            assertEquals(0, material(surface(editor, 2)).getAlpha());
        }
    }
    @Test public void capsuleRadiusIsHalfTheShortEdge() {
        ControlCenterGridEditor editor = editor();
        editor.setCells(4, Collections.singletonList(simple("wifi", "wifi",
                ControlCenterLayoutPlan.Shape.CAPSULE, 3)));
        layout(editor);
        FrameLayout surface = surface(editor, 0);
        assertEquals(Math.min(surface.getWidth(), surface.getHeight()) / 2f,
                material(surface).getCornerRadius(), 0f);
    }
    @Test public void globalRadiusRebindsExistingCardWithoutChangingIndependentRadius() {
        ControlCenterGridEditor editor = editor();
        editor.setCells(4, Arrays.asList(simple("a", "wifi", ControlCenterLayoutPlan.Shape.RECTANGLE, 0),
                simple("b", "bt", ControlCenterLayoutPlan.Shape.RECTANGLE, 3)));
        layout(editor);
        View original = editor.getChildAt(0);
        assertEquals(24f, material(surface(editor, 0)).getCornerRadius(), 0f);
        editor.setGeometry(8, 20);
        layout(editor);
        assertSame(original, editor.getChildAt(0));
        assertEquals(20f, material(surface(editor, 0)).getCornerRadius(), 0f);
        assertEquals(3f, material(surface(editor, 1)).getCornerRadius(), 0f);
    }
    @Test public void zeroGlobalRadiusRemainsAnExplicitSquareSetting() {
        ControlCenterGridEditor editor = editor();
        editor.setGeometry(4, 0);
        editor.setCells(4, Collections.singletonList(simple("a", "wifi", ControlCenterLayoutPlan.Shape.RECTANGLE, 0)));
        layout(editor);
        assertEquals(0f, material(surface(editor, 0)).getCornerRadius(), 0f);
    }
    @Test public void capturedImageIsNotStretchedIntoTheEditableSurface() {
        ControlCenterGridEditor editor = editor();
        Bitmap capture = Bitmap.createBitmap(68, 68, Bitmap.Config.ARGB_8888);
        editor.setCells(4, Collections.singletonList(new ControlCenterGridEditor.Cell("a", "wifi", "",
                "WLAN", null, 0, 0, 1, 1, false, capture, null,
                ControlCenterLayoutPlan.Shape.RECTANGLE, 4, false, false, 0, 100)));
        layout(editor);
        assertFalse(containsImage(surface(editor, 0)));
        assertFalse("Renderer does not own capture lifecycle", capture.isRecycled());
    }
    private boolean containsImage(View view) {
        if (view instanceof ImageView) return true;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) if (containsImage(group.getChildAt(i))) return true;
        }
        return false;
    }
    @Test public void activeAndInactiveSurfacesHaveDistinctPalettes() {
        ControlCenterGridEditor editor = editor();
        editor.setCells(4, Arrays.asList(simple("off", "wifi", ControlCenterLayoutPlan.Shape.CIRCLE, 0),
                simple("on", "bt", ControlCenterLayoutPlan.Shape.CIRCLE, 0)));
        layout(editor);
        assertEquals(ControlCenterCardView.INACTIVE_SURFACE, material(surface(editor, 0)).getColor().getDefaultColor());
        assertEquals(ControlCenterCardView.ACTIVE_SURFACE, material(surface(editor, 1)).getColor().getDefaultColor());
    }
    @Test public void hostAndRendererIdentitySurvivePositionAndZChanges() {
        ControlCenterGridEditor editor = editor();
        editor.setCells(4, Arrays.asList(simple("a", "wifi", ControlCenterLayoutPlan.Shape.RECTANGLE, 0),
                simple("b", "bt", ControlCenterLayoutPlan.Shape.RECTANGLE, 0)));
        layout(editor);
        View host = editor.getChildAt(0);
        FrameLayout surface = surface(editor, 0);
        View content = surface.getChildAt(0);
        editor.setCells(4, Arrays.asList(cell("a", "wifi", ControlCenterLayoutPlan.Shape.RECTANGLE,
                        0, 2, 1, 1, false, false, 5, null, false),
                simple("b", "bt", ControlCenterLayoutPlan.Shape.RECTANGLE, 0)));
        layout(editor);
        assertSame(host, editor.getChildAt(1));
        assertSame(surface, surface(editor, 1));
        assertSame(content, surface.getChildAt(0));
        assertEquals(2 * (ControlCenterGridGeometry.columnUnitPx(400, 4, 4) + 4), host.getLeft());
        assertEquals(0, edits);
    }
    @Test @Config(qualifiers = "zh-rCN")
    public void reboundHostUsesCurrentLockAndHiddenStateAndStillOpensProperties() {
        ControlCenterGridEditor editor = editor();
        editor.setCells(4, Collections.singletonList(simple("a", "wifi", ControlCenterLayoutPlan.Shape.RECTANGLE, 0)));
        View host = editor.getChildAt(0);
        editor.setCells(4, Collections.singletonList(cell("a", "wifi", ControlCenterLayoutPlan.Shape.RECTANGLE,
                0, 0, 1, 1, true, true, 0, null, false)));
        assertSame(host, editor.getChildAt(0));
        assertEquals(0.36f, host.getAlpha(), 0f);
        assertTrue("Locked items can be selected to expose unlock", host.performLongClick());
        host.performClick();
        assertEquals("a", clicked);
        assertTrue(host.getContentDescription().toString().contains("已锁定"));
        assertTrue(host.getContentDescription().toString().contains("已隐藏"));
        assertTrue(host.getContentDescription().toString().contains("示意预览"));
        assertEquals(0, edits);
    }
    @Test public void pairDirectionChangesInsideTheSameRenderer() {
        ControlCenterGridEditor editor = editor();
        editor.setCells(4, Collections.singletonList(cell("pair", "wifi", ControlCenterLayoutPlan.Shape.RECTANGLE,
                20, 0, 2, 1, false, false, 0, "BT", true)));
        layout(editor);
        FrameLayout surface = surface(editor, 0);
        assertEquals(LinearLayout.HORIZONTAL, ((LinearLayout) surface.getChildAt(0)).getOrientation());
        editor.setCells(4, Collections.singletonList(cell("pair", "wifi", ControlCenterLayoutPlan.Shape.RECTANGLE,
                20, 0, 1, 2, false, false, 0, "BT", false)));
        layout(editor);
        assertSame(surface, surface(editor, 0));
        assertEquals(LinearLayout.VERTICAL, ((LinearLayout) surface.getChildAt(0)).getOrientation());
    }
    @Test public void specialComponentsHaveOneClippedSurfaceAndFillTheirSlot() {
        for (String spec : new String[] {ControlCenterComponentSpec.VOLUME,
                ControlCenterComponentSpec.MEDIA, ControlCenterComponentSpec.DEVICE_CENTER}) {
            ControlCenterGridEditor editor = editor();
            editor.setCells(4, Collections.singletonList(simple(spec, spec, ControlCenterLayoutPlan.Shape.RECTANGLE, 20)));
            layout(editor);
            FrameLayout surface = surface(editor, 0);
            assertTrue(surface.getClipToOutline());
            assertNull(surface.getChildAt(0).getBackground());
            assertEquals(surface.getWidth(), surface.getChildAt(0).getWidth());
        }
    }
    @Test public void squareTilesUseIconOnlyContentLikeTheRuntime() {
        ControlCenterGridEditor editor = editor();
        editor.setCells(4, Collections.singletonList(cell("wifi", "wifi", ControlCenterLayoutPlan.Shape.RECTANGLE,
                28, 0, 2, 2, false, false, 0, null, false)));
        layout(editor);
        ViewGroup tile = (ViewGroup) surface(editor, 0).getChildAt(0);
        assertFalse(tile.getChildAt(0) instanceof LinearLayout);
    }
    @Test public void removedItemsAndEmptyLayoutsDoNotLeaveStaleViews() {
        ControlCenterGridEditor editor = editor();
        editor.setCells(4, Arrays.asList(simple("a", "wifi", ControlCenterLayoutPlan.Shape.RECTANGLE, 0),
                simple("b", "bt", ControlCenterLayoutPlan.Shape.RECTANGLE, 0)));
        View retained = editor.getChildAt(1);
        editor.setCells(3, Collections.singletonList(simple("b", "bt", ControlCenterLayoutPlan.Shape.RECTANGLE, 0)));
        assertEquals(1, editor.getChildCount());
        assertSame(retained, editor.getChildAt(0));
        editor.setCells(3, null);
        layout(editor);
        assertEquals(0, editor.getChildCount());
        assertTrue(editor.getMeasuredHeight() > 0);
        assertEquals(0, edits);
    }
    @Test public void canvasHasOnlyALowOpacityScrim() {
        ControlCenterGridEditor editor = editor();
        assertTrue(editor.getBackground() instanceof ColorDrawable);
        assertEquals(10, Color.alpha(((ColorDrawable) editor.getBackground()).getColor()));
    }
}
