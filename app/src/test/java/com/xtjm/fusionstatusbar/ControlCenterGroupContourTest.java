package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.Rect;
import android.graphics.Region;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static com.xtjm.fusionstatusbar.ControlCenterCorners.key;
import static com.xtjm.fusionstatusbar.ControlCenterFootprint.bit;
import static com.xtjm.fusionstatusbar.ControlCenterFootprint.rectangle;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE, qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ControlCenterGroupContourTest {
    private final Context context = RuntimeEnvironment.getApplication();
    private final Item base = Item.group("group:test", ControlCenterGroupData.empty(), 0, 0, 3, 3);
    private final Item ring = base.withFootprint(3, 3, rectangle(3, 3) ^ bit(1, 1));
    private final Item elbow = base.withFootprint(2, 2, rectangle(2, 2) ^ bit(1, 1));

    @After public void cleanup() { ControlCenterMaterials.clearForTest(); }

    @Test public void allConnectedThreeByThreeMasksFollowCellCentersAndSharedEdges() {
        var anchors = new LinkedHashMap<Integer, PointF>();
        for (int bits = 1; bits < 512; bits++) {
            long mask = 0;
            for (int i = 0; i < 9; i++) if ((bits & (1 << i)) != 0) mask |= bit(i % 3, i / 3);
            if (!ControlCenterFootprint.valid(3, 3, mask)) continue;
            var item = base.withFootprint(3, 3, mask);
            for (int gap : new int[]{0, 8}) {
                int width = 3 * 80 + gap * 2, height = 3 * 60 + gap * 2;
                Path path = new Path();
                ControlCenterGroupContour.build(path, item, width, height, gap, 24, 1f, anchors);
                assertEquals(Set.copyOf(ControlCenterCorners.keys(item)), anchors.keySet());
                Region cells = new Region();
                assertTrue(cells.setPath(path, new Region(0, 0, width, height)));
                for (int y = 0; y < 3; y++) {
                    for (int x = 0; x < 3; x++) {
                        int left = x * (80 + gap), top = y * (60 + gap);
                        boolean occupied = item.occupies(x, y);
                        assertEquals(occupied, cells.contains(left + 40, top + 30));
                        if (gap == 0) continue;
                        assertEquals(occupied && item.occupies(x + 1, y), cells.contains(left + 84, top + 30));
                        assertEquals(occupied && item.occupies(x, y + 1), cells.contains(left + 40, top + 64));
                    }
                }
            }
        }
    }

    @Test public void denseSixBySixGroupKeepsAllFortyAnchorsAcrossSpacingAndRotation() {
        String[] rows = {".##.##", "##.#.#", "#.####", "##.#.#", "#.#.##", "#####."};
        long mask = 0;
        for (int y = 0; y < 6; y++)
            for (int x = 0; x < 6; x++) if (rows[y].charAt(x) == '#') mask |= bit(x, y);
        var anchors = new LinkedHashMap<Integer, PointF>();
        Path path = new Path();
        for (int turn = 0; turn < 4; turn++) {
            Item item = base.withFootprint(6, 6, mask);
            var keys = ControlCenterCorners.keys(item);
            assertEquals(40, keys.size());
            assertEquals(33, keys.stream().map(k -> k / 8).distinct().count());
            var overrides = new LinkedHashMap<Integer, Integer>();
            for (int key : keys) overrides.put(key, key % 65);
            for (int gap : new int[]{0, 1, 8}) {
                ControlCenterGroupContour.build(path, item.withCornerRadii(overrides),
                        420 + 5 * gap, 540 + 5 * gap, gap, 24, 1f, anchors);
                assertEquals(Set.copyOf(keys), anchors.keySet());
            }
            mask = 0;
            for (int y = 0; y < 6; y++)
                for (int x = 0; x < 6; x++) if (item.occupies(x, y)) mask |= bit(5 - y, x);
        }
    }

    @Test public void touchingDiagonalsExposeTwoIndependentlyRoundedCornersAtTheSameGridPoint() {
        var diagonal = base.withFootprint(3, 3, ring.footprint ^ bit(0, 0));
        int southwest = key(1, 1, 0, false), northeast = key(1, 1, 2, false);
        var anchors = new LinkedHashMap<Integer, PointF>();
        var path = new Path();
        for (int gap : new int[]{0, 5}) {
            int size = 300 + 2 * gap;
            var item = diagonal.withCornerRadii(Map.of(southwest, 0, northeast, 12));
            ControlCenterGroupContour.build(path, item, size, size, gap, 20, 2f, anchors);
            assertEquals(new PointF(100, 100 + gap), anchors.get(southwest));
            assertEquals(new PointF(106 + gap, 94), anchors.get(northeast));
            assertTrue(ControlCenterGroupContour.contains(item, size, size, gap, 99, 101 + gap, 20, 2f));
            assertFalse(ControlCenterGroupContour.contains(item, size, size, gap, 101 + gap, 99, 20, 2f));
        }
        var sharp = diagonal.withCornerRadii(Map.of(southwest, 0, northeast, 0));
        ControlCenterGroupContour.build(path, sharp, 300, 300, 0, 20, 1f, anchors);
        assertEquals(new PointF(100, 100), anchors.get(southwest));
        assertEquals(anchors.get(southwest), anchors.get(northeast));
    }

    @Test public void oneConcaveOverrideChangesOnlyItsOwnCurveAndProtectsTheHole() {
        int topLeft = key(1, 1, 2, true);
        var square = ring.withInnerCornerRadius(0);
        var one = square.withCornerRadii(Map.of(topLeft, 40));
        for (int gap : new int[]{0, 1, 12}) {
            int size = 300 + gap * 2;
            var path = new Path();
            var anchors = new LinkedHashMap<Integer, PointF>();
            ControlCenterGroupContour.build(path, square, size, size, gap, 24, 1f, anchors);
            var previous = new LinkedHashMap<>(anchors);
            Region before = new Region(), area = new Region(0, 0, size, size);
            before.setPath(path, area);
            ControlCenterGroupContour.build(path, one, size, size, gap, 24, 1f, anchors);
            assertNotEquals(previous.remove(topLeft), anchors.remove(topLeft));
            assertEquals(previous, anchors);
            Region after = new Region();
            after.setPath(path, area);
            assertFalse(new Region(after).op(100 + gap, 100 + gap, 200 + gap, 200 + gap, Region.Op.INTERSECT));
            assertTrue(after.op(before, Region.Op.XOR));
            assertFalse(after.op(60, 60, 140, 140, Region.Op.DIFFERENCE));
        }
        checkTileBehindHole(one, 1);
    }

    @Test public void rectangularGroupKeepsUneditedArcsAndMembersInsideItsCustomSilhouette() {
        int topLeft = key(0, 0, 3, false), topRight = key(2, 0, 0, false);
        var data = ControlCenterGroupData.empty().add("wifi").add("bt").add("cell").add("gps")
                .arrange(ControlCenterGroupData.Arrangement.GRID);
        var item = base.withSize(2, 2).withGroup(data).withShape(ControlCenterLayoutPlan.Shape.RECTANGLE, 28)
                .withCornerRadii(Map.of(topLeft, 64, topRight, 0));
        var grid = new ControlCenterRuntimeGrid.GridView(context, 3, 0, 28, 0, 2);
        var group = new ControlCenterGroupView(context, item, 28, 0, member -> new View(context));
        grid.addTile(group, item, -1);
        grid.applyMaterials(ControlCenterConfig.defaults().withEnabled(true).withGlobalBorder(true, 2)
                .withSurface(ControlCenterSurface.SOFT_GLASS));
        layout(grid, 288, grid.contentHeight());
        int w = group.getWidth(), h = group.getHeight();
        var card = new ControlCenterCardView(context);
        card.bindGroup(item, Map.of(), Map.of(), 28, 0);
        card.setSurface(ControlCenterSurface.SOFT_GLASS);
        card.setGlobalBorder(true, 2);
        layout(card, w, h);
        var anchors = new LinkedHashMap<Integer, PointF>();
        ControlCenterGroupContour.build(new Path(), item, w, h, 0, 28, 1f, anchors);
        assertEquals(Set.copyOf(ControlCenterCorners.keys(item)), anchors.keySet());
        assertEquals((float) (64 * (1 - Math.sqrt(.5))), anchors.get(topLeft).x, .001f);
        assertEquals(new PointF(w, 0), anchors.get(topRight));
        Region shape = new Region(), original = new Region(), area = new Region(0, 0, w, h);
        shape.setPath(group.contour(), area);
        var path = new Path();
        path.addRoundRect(0, 0, w, h, 28, 28, Path.Direction.CW);
        original.setPath(path, area);
        assertTrue(original.op(shape, Region.Op.XOR));
        assertFalse(original.op(0, 0, w, 64, Region.Op.DIFFERENCE));
        for (int i = 0; i < group.getChildCount(); i++) {
            var member = new Rect();
            group.getChildAt(i).getHitRect(member);
            assertFalse(member.isEmpty());
            assertFalse(new Region(member).op(shape, Region.Op.DIFFERENCE));
        }
        for (View view : List.of(card, grid)) {
            Bitmap image = draw(view);
            assertEquals(0, image.getPixel(12, 12));
            assertNotEquals(0, image.getPixel(w - 2, 1));
            image.recycle();
        }
        grid.releaseMaterials();
    }

    @Test public void zeroGapRoundsInsideTheGroupAndKeepsTheRestOfEachEdgeFlush() {
        var group = new ControlCenterGroupView(context, elbow, 32, 0, member -> new View(context));
        group.setBackgroundColor(Color.WHITE);
        layout(group, 200, 200);
        var image = draw(group);
        assertEquals(0, image.getPixel(108, 99));
        assertEquals(0, image.getPixel(99, 108));
        assertEquals(Color.WHITE, image.getPixel(108, 91));
        assertEquals(Color.WHITE, image.getPixel(91, 108));
        assertEquals(Color.WHITE, image.getPixel(150, 99));
        assertEquals(Color.WHITE, image.getPixel(99, 150));
        for (int y = 100; y < 200; y++)
            for (int x = 100; x < 200; x++) assertEquals(0, image.getPixel(x, y));
        image.recycle();
    }

    @Test public void manualCornersKeepChangingBeyondTheGapAndStayOutOfTheEmptyCell() {
        Bitmap follow = silhouette(elbow, 2);
        Bitmap sharp = silhouette(elbow.withInnerCornerRadius(0), 2);
        Region outside = contourRegion(elbow.withInnerCornerRadius(0), 2);
        outside.op(50, 50, 150, 150, Region.Op.DIFFERENCE);
        assertEquals(0, sharp.getPixel(100, 100));
        assertNotEquals(0, follow.getPixel(100, 100));
        Bitmap previous = sharp;
        for (int dp : new int[]{8, 16, 28, 44, 64}) {
            Item item = elbow.withInnerCornerRadius(dp);
            Bitmap current = silhouette(item, 2);
            if (dp == 8) assertTrue(follow.sameAs(current));
            assertFalse("The inner contour must respond to " + dp + " dp", previous.sameAs(current));
            Region changed = contourRegion(item, 2);
            changed.op(50, 50, 150, 150, Region.Op.DIFFERENCE);
            assertFalse("Outer contour moved at " + dp + " dp", changed.op(outside, Region.Op.XOR));
            for (int y = 102; y < 202; y++)
                for (int x = 102; x < 202; x++) assertEquals(0, current.getPixel(x, y));
            if (previous != sharp) previous.recycle();
            previous = current;
        }
        previous.recycle();
        follow.recycle();
        sharp.recycle();
    }

    @Test public void manualCornersScaleWithDensityAndIgnoreOuterRadiusChanges() {
        var manual = elbow.withInnerCornerRadius(32);
        for (int gap : new int[]{0, 2, 10}) {
            Bitmap small = silhouette(manual.withShape(manual.shape, 4), gap);
            Bitmap large = silhouette(manual.withShape(manual.shape, 48), gap);
            assertFalse(small.sameAs(large));
            Path scaled = new Path();
            int size = 200 + gap;
            ControlCenterGroupContour.build(scaled, elbow.withInnerCornerRadius(16), size, size, gap, 4, 2f);
            Path reference = new Path();
            ControlCenterGroupContour.build(reference, manual, size, size, gap, 4, 1f);
            assertArrayEquals(reference.approximate(.25f), scaled.approximate(.25f), .001f);
            Region changed = contourRegion(manual.withShape(manual.shape, 4), gap);
            changed.op(contourRegion(manual.withShape(manual.shape, 48), gap), Region.Op.XOR);
            assertFalse("Outer radius changed the inner contour", changed.op(50, 50, 150, 150, Region.Op.INTERSECT));
            for (int y = 100 + gap; y < size; y++) {
                for (int x = 100 + gap; x < size; x++) {
                    assertEquals(0, small.getPixel(x, y));
                    assertEquals(0, large.getPixel(x, y));
                }
            }
            small.recycle();
            large.recycle();
        }
        Bitmap zeroGap = silhouette(elbow, 0);
        Bitmap explicit = silhouette(elbow.withInnerCornerRadius(elbow.cornerRadius), 0);
        assertTrue(zeroGap.sameAs(explicit));
        zeroGap.recycle();
        explicit.recycle();
    }

    private Bitmap silhouette(Item item, int gap) {
        var group = new ControlCenterGroupView(context, item, 24, gap, member -> new View(context));
        group.setBackgroundColor(Color.WHITE);
        layout(group, 200 + gap, 200 + gap);
        return draw(group);
    }

    private Region contourRegion(Item item, int gap) {
        var group = new ControlCenterGroupView(context, item, 24, gap, member -> new View(context));
        layout(group, 200 + gap, 200 + gap);
        var region = new Region();
        region.setPath(group.contour(), new Region(0, 0, group.getWidth(), group.getHeight()));
        return region;
    }

    @Test public void rebindChangesThePreviewAndGlassProfileButKeepsMemberBounds() {
        var source = elbow.withGroup(ControlCenterGroupData.empty().add("wifi").add("cell").add("bt"));
        var card = new ControlCenterCardView(context);
        List<Rect> original = new ArrayList<>();
        Bitmap first = null, firstProfile = null;
        for (int inner : new int[]{0, 40}) {
            var item = source.withInnerCornerRadius(inner);
            card.bindGroup(item, Map.of(), Map.of(), 24, 1);
            card.setSurface(ControlCenterSurface.SOFT_GLASS);
            card.setGlobalBorder(true, 2);
            layout(card, 201, 201);
            var preview = (ControlCenterGroupView) ((ViewGroup) card.getChildAt(0)).getChildAt(0);
            var runtime = new ControlCenterGroupView(context, item, 24, 1, member -> new View(context));
            layout(runtime, 201, 201);
            for (int i = 0; i < preview.getChildCount(); i++) {
                var rect = new Rect();
                preview.getChildAt(i).getHitRect(rect);
                if (inner == 0) original.add(rect);
                else assertEquals(original.get(i), rect);
                var runtimeRect = new Rect();
                runtime.getChildAt(i).getHitRect(runtimeRect);
                assertEquals(original.get(i), runtimeRect);
            }
            var image = draw(card);
            var profile = new ControlCenterLiquidGlass.GroupProfile(runtime.contour(), 201, 201, 1f);
            if (inner == 0) {
                first = image;
                firstProfile = profile.map;
            } else {
                assertFalse(first.sameAs(image));
                assertFalse(firstProfile.sameAs(profile.map));
                assertEquals(0, image.getPixel(108, 99));
                assertEquals(0, Color.alpha(profile.map.getPixel(108, 99)));
                assertNotEquals(0, first.getPixel(108, 99));
                image.recycle();
                first.recycle();
            }
        }
    }

    @Test public void previewAndRuntimeHaveRoundedCornersContinuousSurfacesAndTransparentNotches() {
        var card = new ControlCenterCardView(context);
        card.bindGroup(elbow, Map.of(), Map.of(), 24, 8);
        card.setSurface(ControlCenterSurface.SOFT_GLASS);
        card.setGlobalBorder(true, 3);
        var runtime = new ControlCenterGroupView(context, elbow, 24, 8, member -> new View(context));
        ControlCenterSoftGlass.apply(runtime, true, 100);
        ControlCenterGlobalBorder.apply(runtime, true, 3, false);
        for (View view : List.of(card, runtime)) {
            layout(view, 208, 188);
            var image = draw(view);
            assertEquals(0, image.getPixel(0, 0));
            assertNotEquals(0, image.getPixel(104, 45));
            assertEquals(image.getPixel(50, 45), image.getPixel(104, 45));
            assertNotEquals(image.getPixel(50, 45), image.getPixel(99, 145));
            assertNotEquals(0, image.getPixel(102, 92));
            for (int y = 98; y < 188; y++)
                for (int x = 108; x < 208; x++) assertEquals(0, image.getPixel(x, y));
            image.recycle();
        }
        Path original = runtime.contour();
        layout(runtime, 258, 220);
        assertNotSame(original, runtime.contour());
        var resized = draw(runtime);
        assertNotEquals(0, resized.getPixel(240, 48));
        assertEquals(0, resized.getPixel(180, 180));
        resized.recycle();
    }

    @Test public void aTileBehindTheHoleKeepsItsOwnPixelsAndTouchTargetAtBothScales() {
        checkTileBehindHole(ring, 8);
        checkTileBehindHole(ring, 0);
        checkTileBehindHole(ring.withInnerCornerRadius(64), 1);
        checkTileBehindHole(ring.withInnerCornerRadius(0), 0);
    }

    private void checkTileBehindHole(Item ring, int gap) {
        int width = 300 + 2 * gap;
        var grid = new ControlCenterRuntimeGrid.GridView(context, 3, gap, 24, 0, 3);
        var behind = new View(context);
        behind.setBackgroundColor(Color.BLUE);
        var top = new ControlCenterGroupView(context, ring, 24, gap, member -> new View(context));
        List<String> hits = new ArrayList<>();
        for (var view : List.of(behind, top)) {
            view.setOnTouchListener((v, event) -> {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) hits.add(v == behind ? "tile" : "group");
                return true;
            });
        }
        grid.addTile(behind, Item.tile("wifi", 1, 1, 1, 1), 0);
        grid.addTile(top, ring, -1);
        grid.applyMaterials(ControlCenterConfig.defaults().withEnabled(true).withGlobalBorder(true, 2)
                .withSurface(ControlCenterSurface.SOFT_GLASS));
        var viewport = new ControlCenterScaleViewport(context, grid, grid::scalePercent);
        try {
            for (int scale : new int[]{80, 125}) {
                grid.updateDecorations(ControlCenterConfig.defaults().withEnabled(true).withGlobalBorder(true, 2)
                        .withSurface(ControlCenterSurface.SOFT_GLASS).withTileScale(scale));
                layout(viewport, width, grid.renderedHeight());
                int cx = grid.getWidth() / 2, cy = grid.getHeight() / 2;
                assertFalse(ControlCenterGroupContour.contains(ring, width, grid.getHeight(), gap, cx, cy, 24, 1f));
                assertTrue(ControlCenterGroupContour.contains(ring, width, grid.getHeight(), gap, 50, cy, 24, 1f));
                var image = draw(grid);
                top.setVisibility(View.INVISIBLE);
                var plain = draw(grid);
                top.setVisibility(View.VISIBLE);
                assertNotEquals(0, plain.getPixel(cx, cy));
                assertEquals(100, behind.getWidth());
                for (int y = behind.getTop(); y < behind.getBottom(); y++)
                    for (int x = behind.getLeft(); x < behind.getRight(); x++)
                        assertEquals(plain.getPixel(x, y), image.getPixel(x, y));
                image.recycle();
                plain.recycle();
                tap(viewport, cx, viewport.getHeight() / 2f);
                float factor = scale / 100f;
                for (int dx : new int[]{-1, 1}) {
                    for (int dy : new int[]{-1, 1}) {
                        tap(viewport, cx + dx * (behind.getWidth() / 2f - 2) * factor,
                                viewport.getHeight() / 2f + dy * (behind.getHeight() / 2f - 2) * factor);
                    }
                }
                tap(viewport, cx, 42 * factor);
                assertEquals(List.of("tile", "tile", "tile", "tile", "tile", "group"), hits);
                hits.clear();
            }
        } finally {
            grid.releaseMaterials();
        }
    }

    @Test public void extraMembersStayOrderedAndReachableInsideOccupiedCells() {
        var data = ControlCenterGroupData.empty();
        for (int i = 0; i < 7; i++) data = data.add("entry" + i);
        var group = new ControlCenterGroupView(context, elbow.withGroup(data), 24, 8,
                member -> new ControlCenterGroupEntry(context, new View(context), member.showLabel, true,
                        member.iconScale, () -> new String[]{member.spec, ""}));
        layout(group, 208, 188);
        assertEquals(7, group.getChildCount());
        Rect previous = new Rect();
        for (int index = 0; index < group.getChildCount(); index++) {
            var member = (ViewGroup) group.getChildAt(index);
            Rect cell = new Rect();
            member.getHitRect(cell);
            assertFalse(cell.isEmpty());
            assertFalse(Rect.intersects(previous, cell));
            assertTrue(ControlCenterGroupContour.contains(elbow, 208, 188, 8, cell.centerX(), cell.centerY(), 24, 1f));
            assertTrue(member.getContentDescription().toString().startsWith("entry" + index));
            assertEquals(index >= 3 && index < 5, cell.left >= 108);
            assertEquals(index >= 5, cell.top >= 98);
            previous.set(cell);
        }
    }

    @Test public void refractionFollowsTheTransformedInnerAndOuterRimsOnly() {
        Path contour = new Path();
        ControlCenterGroupContour.build(contour, ring, 316, 316, 8, 24, 1f);
        var profile = new ControlCenterLiquidGlass.GroupProfile(contour, 316, 316, 1f);
        assertEquals(0, Color.alpha(profile.map.getPixel(158, 158)));
        assertEquals(255, Color.alpha(profile.map.getPixel(50, 158)));
        assertTrue(Color.alpha(profile.map.getPixel(98, 158)) < Color.alpha(profile.map.getPixel(94, 158)));
        var image = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888);
        var matrix = new Matrix();
        matrix.setScale(.5f, .5f);
        matrix.postTranslate(20, 30);
        var canvas = new Canvas(image);
        profile.clip(canvas, matrix);
        canvas.drawColor(Color.WHITE);
        assertEquals(Color.WHITE, image.getPixel(21, 109));
        assertEquals(Color.WHITE, image.getPixel(68, 109));
        assertEquals(0, image.getPixel(45, 109));
        assertEquals(0, image.getPixel(99, 109));
        assertEquals(0, image.getPixel(70, 109));
        image.recycle();
    }

    private static void tap(View target, float x, float y) {
        for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}) {
            var event = MotionEvent.obtain(0, 0, action, x, y, 0);
            try { assertTrue(target.dispatchTouchEvent(event)); }
            finally { event.recycle(); }
        }
    }

    private static void layout(View view, int width, int height) {
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, width, height);
    }

    private static Bitmap draw(View view) {
        var image = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(image));
        return image;
    }
}
