package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item;
import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Mode;
import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Shape;
import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Type;
import com.xtjm.fusionstatusbar.ControlCenterRuntimeGrid.GridView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE, qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ControlCenterFoldedCardRuntimeTest {
    private final Context context = RuntimeEnvironment.getApplication();
    private final ControlCenterConfig settings = ControlCenterConfig.defaults().withEnabled(true)
            .withCollapseMedia(true).withGlobalBorder(true, 2);
    private final Item media = Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2);
    private final Item brightness = Item.component(ControlCenterComponentSpec.BRIGHTNESS, 2, 0, 1, 2);
    private final Item volume = Item.component(ControlCenterComponentSpec.VOLUME, 3, 0, 1, 2);
    private final List<String> hits = new ArrayList<>();

    @After public void cleanup() { ControlCenterMaterials.clearForTest(); }

    @Test public void wideTileReturnsToThreeColumnsWithItsOriginalRadius() {
        verifyCard(Item.tile("wifi", 0, 2, 3, 1).withShape(Shape.RECTANGLE, 22));
    }

    @Test public void capsulePairKeepsBothHitTargetsInsideOneShorterRim() {
        verifyCard(Item.pair("wifi", "bt", ControlCenterLayoutPlan.Direction.HORIZONTAL, 0, 2, 3, 1)
                .withShape(Shape.CAPSULE, 0));
    }

    @Test public void rectangularGroupKeepsMemberOrderAndItsRightCornerWhenTheEdgeMoves() {
        var data = ControlCenterGroupData.empty().add("wifi").add("bt")
                .arrange(ControlCenterGroupData.Arrangement.HORIZONTAL);
        verifyCard(Item.group("group:network", data, 0, 2, 3, 1)
                .withCornerRadii(Map.of(ControlCenterCorners.key(0, 0, 3, false), 0,
                        ControlCenterCorners.key(3, 0, 0, false), 36)));
    }

    private void verifyCard(Item card) {
        for (int scale : new int[]{80, 125}) {
            var config = settings.withTileScale(scale);
            var grid = new GridView(context, 4, 4, 12, 0, 3);
            var viewport = new ControlCenterScaleViewport(context, grid, grid::scalePercent);
            var player = target("player");
            var light = target("brightness");
            var sound = target("volume");
            var small = target("torch");
            grid.addTile(player, media, -1);
            grid.addTile(light, brightness, -1);
            grid.addTile(sound, volume, -1);
            View start, end;
            if (card.type == Type.GROUP) {
                start = end = new ControlCenterGroupView(context, card, 12, 4, member -> target(member.spec));
                grid.addTile(start, card, -1);
            } else {
                start = end = target("wifi");
                grid.addTile(start, card, 0);
                if (card.type == Type.PAIR) {
                    end = target("bt");
                    grid.addTile(end, card, 1);
                }
            }
            grid.addTile(small, Item.tile("torch", 3, 2, 1, 1), 0);
            grid.applyMaterials(config);
            try {
                Mode source = grid.captureMode();
                Mode projection = ControlCenterFoldedLayout.resolve(source, config, false, false);
                var preview = preview(projection, scale);
                layout(viewport, grid.renderedHeight());
                int pitch = small.getTop() / 2;
                assertEquals(308, end.getRight() - start.getLeft());
                assertEquals(2 * pitch, start.getTop());
                grid.setMediaFolded(true);
                layout(viewport, grid.renderedHeight());
                assertEquals(View.GONE, player.getVisibility());
                assertEquals(0, start.getTop());
                assertEquals(0, start.getLeft());
                assertEquals(204, end.getRight());
                assertEquals(208, light.getLeft());
                assertEquals(312, sound.getLeft());
                assertEquals(0, small.getLeft());
                assertEquals(pitch, small.getTop());
                assertEquals(2 * pitch - 4, grid.getHeight());
                assertEquals(preview.getHeight(), grid.getHeight());
                View host = preview.findViewWithTag(card.id);
                assertEquals(end.getRight(), host.getRight());
                assertEquals(start.getTop(), host.getTop());
                assertEquals(start.getHeight(), host.getHeight());
                assertEquals(scale / 100f, grid.getScaleX(), .001f);
                if (card.type == Type.PAIR) {
                    assertEquals(102, start.getRight());
                    assertEquals(start.getRight(), end.getLeft());
                }
                if (start instanceof ControlCenterGroupView group) {
                    View content = host;
                    while (!(content instanceof ControlCenterGroupView)) content = ((ViewGroup) content).getChildAt(0);
                    var expected = (ControlCenterGroupView) content;
                    assertEquals(2, expected.item().width);
                    assertEquals(36f, group.rectangleRadii()[2], 0f);
                    assertArrayEquals(expected.rectangleRadii(), group.rectangleRadii(), 0f);
                    assertEquals(expected.getChildAt(1).getLeft(), group.getChildAt(1).getLeft());
                }
                checkCorners(grid, start, end, card.type == Type.GROUP);
                tap(viewport, grid, 50, 40, "wifi");
                tap(viewport, grid, 134, 40, card.type == Type.TILE ? "wifi" : "bt");
                tap(viewport, grid, 258, 40, "brightness");
                tap(viewport, grid, 362, 40, "volume");
                tap(viewport, grid, 50, pitch + 40, "torch");
                assertSame(card, grid.captureMode().items.get(3));
                grid.setMediaFolded(false);
                layout(viewport, grid.renderedHeight());
                assertEquals(View.VISIBLE, player.getVisibility());
                assertEquals(308, end.getRight());
                assertEquals(2 * pitch, start.getTop());
                assertEquals(312, small.getLeft());
                assertEquals(3 * pitch - 4, grid.getHeight());
                checkCorners(grid, start, end, card.type == Type.GROUP);
                tap(viewport, grid, 50, 40, "player");
                tap(viewport, grid, 134, 2 * pitch + 40, "wifi");
                tap(viewport, grid, 258, 2 * pitch + 40, card.type == Type.TILE ? "wifi" : "bt");
                tap(viewport, grid, 362, 2 * pitch + 40, "torch");
            } finally { grid.releaseMaterials(); }
        }
    }

    @Test public void twoWideCardsWithoutCompanionsFillTheMusicSlotAndRestoreBothRows() {
        var grid = new GridView(context, 4, 4, 12, 0, 4);
        var upper = target("wifi");
        var lower = target("bt");
        grid.addTile(target("music"), media, -1);
        grid.addTile(target("brightness"), brightness, -1);
        grid.addTile(target("volume"), volume, -1);
        grid.addTile(upper, Item.tile("wifi", 0, 2, 3, 1), 0);
        grid.addTile(lower, Item.tile("bt", 0, 3, 3, 1), 0);
        grid.applyMaterials(settings);
        try {
            layout(grid, grid.renderedHeight());
            int pitch = lower.getTop() - upper.getTop();
            grid.setMediaFolded(true);
            layout(grid, grid.renderedHeight());
            assertEquals(0, upper.getTop());
            assertEquals(pitch, lower.getTop());
            assertEquals(204, upper.getWidth());
            assertEquals(204, lower.getWidth());
            assertEquals(2 * pitch - 4, grid.getHeight());
            grid.setMediaFolded(false);
            layout(grid, grid.renderedHeight());
            assertEquals(308, upper.getWidth());
            assertEquals(308, lower.getWidth());
            assertEquals(2 * pitch, upper.getTop());
            assertEquals(3 * pitch, lower.getTop());
        } finally { grid.releaseMaterials(); }
    }

    private ControlCenterGridEditor preview(Mode projection, int scale) {
        var preview = new ControlCenterGridEditor(context, new ControlCenterGridEditor.Listener() {
            @Override public void onItemClicked(String id) { }
            @Override public void onItemMoved(String id, int x, int y) { }
        });
        preview.setGeometry(4, 12);
        preview.setMoveOnly();
        var cells = new ArrayList<ControlCenterGridEditor.Cell>();
        for (Item item : projection.items) {
            var cell = new ControlCenterGridEditor.Cell(item.id, item.firstSpec, item.secondSpec,
                    item.firstSpec, item.type == Type.PAIR ? item.secondSpec : null,
                    item.x, item.y, item.width, item.height, true, null, null, item.shape, item.cornerRadius,
                    item.locked, item.hidden, item.zIndex, scale);
            if (item.type == Type.GROUP) cell.withGroup(item, Map.of(), Map.of());
            cells.add(cell);
        }
        preview.setCells(projection.columns, cells);
        preview.measure(View.MeasureSpec.makeMeasureSpec(412, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        preview.layout(0, 0, 412, preview.getMeasuredHeight());
        return preview;
    }

    private static void checkCorners(GridView grid, View start, View end, boolean squareLeft) {
        var image = Bitmap.createBitmap(412, grid.getHeight(), Bitmap.Config.ARGB_8888);
        grid.draw(new Canvas(image));
        int y = start.getTop();
        assertEquals(squareLeft, Color.alpha(image.getPixel(1, y + 1)) > 0);
        assertEquals(0, Color.alpha(image.getPixel(end.getRight() - 2, y + 1)));
        assertTrue(Color.alpha(image.getPixel(end.getRight() - 3, y + start.getHeight() / 2)) > 0);
        assertEquals(0, Color.alpha(image.getPixel(end.getRight() + 1, y + start.getHeight() / 2)));
        image.recycle();
    }

    private View target(String id) {
        var view = new View(context);
        view.setBackgroundColor(Color.BLUE);
        view.setOnTouchListener((target, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_UP) hits.add(id);
            return true;
        });
        return view;
    }

    private void tap(ControlCenterScaleViewport viewport, GridView grid, int x, int y, String expected) {
        float px = grid.getLeft() + x * grid.getScaleX() - viewport.getScrollX();
        float py = y * grid.getScaleY();
        hits.clear();
        for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}) {
            var event = MotionEvent.obtain(0, 0, action, px, py, 0);
            try { assertTrue(viewport.dispatchTouchEvent(event)); }
            finally { event.recycle(); }
        }
        assertEquals(List.of(expected), hits);
    }

    private static void layout(View view, int height) {
        view.measure(View.MeasureSpec.makeMeasureSpec(412, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, 412, height);
    }
}
