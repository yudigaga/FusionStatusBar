package com.xtjm.fusionstatusbar;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Item;
import com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Mode;
import com.xtjm.fusionstatusbar.ControlCenterRuntimeGrid.GridView;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import miui.systemui.controlcenter.panel.main.qs.QSCardsController;
import miui.systemui.controlcenter.panel.main.qs.QSListController;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.LooperMode;
import org.robolectric.util.ReflectionHelpers;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE, qualifiers = "mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class ControlCenterFoldedRuntimeTest {
    private final Context context = RuntimeEnvironment.getApplication();
    private final Item media = Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2);
    private final Item volume = Item.component(ControlCenterComponentSpec.VOLUME, 3, 0, 1, 2);
    private final ControlCenterConfig settings = ControlCenterConfig.defaults().withEnabled(true)
            .withCollapseMedia(true);

    @Test public void fourTilesMoveAcrossAFullWidthCardAndReturnToTheirOriginalHitTargets() {
        var grid = new GridView(context, 4, 4, 12, 0, 4);
        var player = new View(context);
        var devices = new View(context);
        grid.addTile(player, media, -1);
        grid.addTile(new View(context), volume, -1);
        grid.addTile(new View(context), Item.component(ControlCenterComponentSpec.BRIGHTNESS, 2, 0, 1, 2), -1);
        grid.addTile(devices, Item.component(ControlCenterComponentSpec.DEVICE_CENTER, 0, 2, 4, 1), -1);
        var tiles = new View[4];
        var hits = new ArrayList<Integer>();
        for (int i = 0; i < tiles.length; i++) {
            int index = i;
            tiles[i] = new View(context);
            tiles[i].setOnTouchListener((view, event) -> {
                if (event.getActionMasked() == MotionEvent.ACTION_UP) hits.add(index);
                return true;
            });
            grid.addTile(tiles[i], Item.tile("tile" + i, i, 3, 1, 1), 0);
        }
        grid.applyMaterials(settings);
        layout(grid);
        int full = grid.getHeight(), pitch = devices.getTop() / 2;
        grid.setMediaFolded(true);
        layout(grid);
        assertEquals(View.GONE, player.getVisibility());
        assertEquals(full - pitch, grid.getHeight());
        assertEquals(2 * pitch, devices.getTop());
        for (int i = 0; i < tiles.length; i++) {
            assertEquals(104 * (i % 2), tiles[i].getLeft());
            assertEquals(pitch * (i / 2), tiles[i].getTop());
        }
        tap(grid, 150, pitch + 30);
        grid.setMediaFolded(false);
        layout(grid);
        assertEquals(full, grid.getHeight());
        assertEquals(View.VISIBLE, player.getVisibility());
        tap(grid, 350, 3 * pitch + 30);
        assertEquals(List.of(3, 3), hits);
        grid.releaseMaterials();
    }

    @Test public void aManualMoveCarriesBothPairHalvesAndTheirSharedDecoration() {
        var grid = new GridView(context, 4, 4, 12, 0, 3);
        var pair = Item.pair("wifi", "bt", ControlCenterLayoutPlan.Direction.HORIZONTAL, 2, 2, 2, 1);
        var first = new View(context);
        var second = new View(context);
        grid.addTile(new View(context), media, -1);
        grid.addTile(first, pair, 0);
        grid.addTile(second, pair, 1);
        var custom = new Mode(4, List.of(pair.withPosition(0, 1)));
        grid.applyMaterials(ControlCenterFoldedLayout.save(settings, false, false, custom));
        layout(grid);
        int originalTop = first.getTop();
        grid.setMediaFolded(true);
        layout(grid);
        assertEquals(0, first.getLeft());
        assertEquals(originalTop / 2, first.getTop());
        assertEquals(first.getRight(), second.getLeft());
        var rim = grid.getChildAt(grid.getChildCount() - 1);
        assertEquals(first.getLeft(), rim.getLeft());
        assertEquals(second.getRight(), rim.getRight());
        assertEquals(second.getTop(), rim.getTop());
        assertSame(pair, grid.captureMode().items.get(1));
        grid.setMediaFolded(false);
        layout(grid);
        assertEquals(208, first.getLeft());
        assertEquals(originalTop, first.getTop());
        grid.releaseMaterials();
    }

    @Test public void playbackChangesWaitForTheLastFingerAndKeepOnlyTheLatestRequest() {
        var grid = new GridView(context, 4, 4, 12, 0, 2);
        var player = new View(context);
        var slider = new View(context);
        slider.setClickable(true);
        grid.addTile(player, media, -1);
        grid.addTile(slider, volume, -1);
        grid.applyMaterials(settings);
        layout(grid);
        assertTrue(touch(grid, MotionEvent.ACTION_DOWN, 350, 30));
        grid.setMediaFolded(true);
        assertEquals(View.VISIBLE, player.getVisibility());
        grid.setMediaFolded(false);
        touch(grid, MotionEvent.ACTION_UP, 350, 30);
        assertEquals(View.VISIBLE, player.getVisibility());
        assertTrue(touch(grid, MotionEvent.ACTION_DOWN, 350, 30));
        grid.setMediaFolded(true);
        touch(grid, MotionEvent.ACTION_CANCEL, 350, 30);
        assertEquals(View.GONE, player.getVisibility());
        grid.releaseMaterials();
        assertEquals(View.VISIBLE, player.getVisibility());
    }

    @Test public void compactLandscapeUsesTheSelectedCanvasAndRebindsWhenOnlyItChanges() throws Exception {
        var controller = new ControlCenterLandscapeRuntimeTest.Controller();
        var cards = new QSCardsController();
        cards.cards.add(new QSListController.QSRecord("wifi"));
        var qs = new QSListController();
        qs.bindViews = true;
        qs.qsCardsController = cards;
        var right = new ControlCenterLandscapeRuntimeTest.Adapter(controller, qs);
        var owner = new ControlCenterLandscapeRuntimeTest.ComponentOwner(63342, true);
        var tile = Item.tile("wifi", 3, 0, 1, 1);
        var mode = new Mode(4, List.of(media, tile));
        var plan = ControlCenterLayoutPlan.of(mode, mode);
        var source = settings.withLayoutPlan(plan.forPublication(false).encode())
                .withLandscapePlan(plan.forPublication(true).encode());
        var custom = ControlCenterFoldedLayout.save(source, true, true,
                new Mode(4, List.of(tile.withPosition(1, 0))));
        try {
            Object previous = null;
            for (var config : List.of(source, custom)) {
                right.contentMap.clear();
                right.contentMap.put(cards, new ArrayList<>(cards.cards));
                right.contentMap.put(owner, new ArrayList<>(owner.getListItems()));
                assertTrue(ControlCenterRuntimeGrid.apply(right, config, getClass().getClassLoader()));
                Object state = ControlCenterRuntimeGrid.retain(right);
                assertNotSame(previous, state);
                previous = state;
                var holder = new QSListController.Holder(context);
                holder.itemView.setLayoutParams(new FrameLayout.LayoutParams(412, 400));
                ReflectionHelpers.setField(state, "outerHolder", holder);
                ReflectionHelpers.callInstanceMethod(state, "bind");
                GridView grid = ReflectionHelpers.getField(state, "grid");
                layout(grid);
                var view = grid.getChildAt(1);
                assertEquals(3 * 104, view.getLeft());
                grid.setMediaFolded(true);
                layout(grid);
                assertEquals(config == source ? 3 * 104 : 104, view.getLeft());
            }
        } finally {
            ControlCenterRuntimeGrid.clear(right, false);
        }
    }

    @Test public void visibleTransitionPreservesNativeAlphaAndCancelsOnPlaybackReversalAndRelease() {
        var activity = Robolectric.buildActivity(Activity.class).setup().visible();
        var grid = new GridView(activity.get(), 4, 4, 12, 0, 2);
        var player = new View(context);
        var slider = new View(context);
        var shortcut = new View(context);
        var tile = Item.tile("bt", 2, 0, 1, 1);
        grid.addTile(player, media, -1);
        grid.addTile(slider, volume, -1);
        grid.addTile(shortcut, tile, 0);
        grid.applyMaterials(ControlCenterFoldedLayout.save(settings, false, false,
                new Mode(4, List.of(volume, tile.withPosition(1, 0)))));
        int height = grid.renderedHeight();
        var carrier = new FrameLayout(activity.get());
        carrier.addView(new ControlCenterScaleViewport(activity.get(), grid, grid::scalePercent),
                new FrameLayout.LayoutParams(412, height));
        try {
            activity.get().setContentView(carrier, new FrameLayout.LayoutParams(412, height));
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(300));
            assertEquals(View.GONE, player.getVisibility());
            var decor = activity.get().getWindow().getDecorView();
            ReflectionHelpers.setField(ReflectionHelpers.getField(grid, "mAttachInfo"), "mWindowVisibility", View.VISIBLE);
            decor.measure(View.MeasureSpec.makeMeasureSpec(480, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, 480, 800);
            var frame = Bitmap.createBitmap(412, height, Bitmap.Config.ARGB_8888);
            grid.draw(new Canvas(frame));
            frame.recycle();
            shortcut.setAlpha(.7f);
            shortcut.setTransitionAlpha(.8f);
            grid.setMediaFolded(false);
            ValueAnimator fade = animator(grid);
            fade.setCurrentFraction(.25f);
            assertTrue(shortcut.getTransitionAlpha() < .8f);
            assertEquals(.7f, shortcut.getAlpha(), .001f);
            assertEquals(1f, slider.getTransitionAlpha(), 0f);
            grid.setMediaFolded(true);
            assertFalse(fade.isRunning());
            assertEquals(.8f, shortcut.getTransitionAlpha(), .001f);
            grid.setMediaFolded(false);
            fade = animator(grid);
            fade.setCurrentFraction(.6f);
            assertEquals(View.VISIBLE, player.getVisibility());
            grid.releaseMaterials();
            assertFalse(fade.isRunning());
            assertEquals(.8f, shortcut.getTransitionAlpha(), .001f);
        } finally {
            activity.pause().stop().destroy();
        }
    }

    private static ValueAnimator animator(GridView grid) {
        Object transition = ReflectionHelpers.getField(grid, "mediaTransition");
        assertNotNull(transition);
        return ReflectionHelpers.getField(transition, "animator");
    }

    private static void layout(GridView grid) {
        grid.measure(View.MeasureSpec.makeMeasureSpec(412, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        grid.layout(0, 0, grid.getMeasuredWidth(), grid.getMeasuredHeight());
    }

    private static boolean touch(GridView grid, int action, float x, float y) {
        var event = MotionEvent.obtain(0, 0, action, x, y, 0);
        try { return grid.dispatchTouchEvent(event); }
        finally { event.recycle(); }
    }

    private static void tap(GridView grid, float x, float y) {
        assertTrue(touch(grid, MotionEvent.ACTION_DOWN, x, y));
        assertTrue(touch(grid, MotionEvent.ACTION_UP, x, y));
    }
}
