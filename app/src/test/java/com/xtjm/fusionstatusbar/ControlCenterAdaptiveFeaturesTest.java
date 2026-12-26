package com.xtjm.fusionstatusbar;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.shadow.api.Shadow;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE, qualifiers = "notnight-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ControlCenterAdaptiveFeaturesTest {
    @After public void clear() {
        ControlCenterMaterials.clearForTest();
        ControlCenterWallpaperTone.update(null);
    }

    @Test public void independentDraftSurvivesRestoreUndoAndReturnToProjection() throws Exception {
        var portrait = ControlCenterLayoutPlan.blank(4).withItem(false,
                ControlCenterLayoutPlan.Item.tile("bt", 0, 0, 1, 1)).forPublication(false);
        var initial = ControlCenterConfig.defaults().withLayoutPlan(portrait.encode());
        var session = new ControlCenterEditorSession(initial);
        session.edit(initial.withLandscapePlan(portrait.encode()));
        session.selectLandscape(true);
        session.selectMode(true);
        var landscape = ControlCenterLayoutPlan.decode(session.draft().landscapePlan).withItem(true,
                ControlCenterLayoutPlan.Item.tile("wifi", 3, 0, 1, 1).withLocked(true));
        session.edit(session.draft().withLandscapePlan(landscape.encode()).withLandscapeSide(true, "wifi", "left")
                .withCollapseMedia(true).withSnapGuides(true).withSpacing(7).withSurface(ControlCenterSurface.ADAPTIVE_GLASS));
        var restored = ControlCenterEditorSession.restore(initial, session.serialize());
        assertTrue(restored.landscape());
        assertTrue(restored.compact());
        assertFalse(restored.portraitCompact());
        var settings = restored.draft();
        assertEquals(portrait.encode(), settings.planFor(false));
        assertEquals("left", settings.landscapeSide(true, "wifi"));
        assertEquals("", settings.landscapeSide(false, "wifi"));
        assertTrue(ControlCenterLayoutPlan.decode(settings.planFor(true)).compact.items.get(0).locked);
        restored.selectLandscape(false);
        assertFalse(restored.compact());
        restored.selectLandscape(true);
        restored.edit(settings.withLandscapePlan(""));
        assertFalse(restored.landscape());
        assertEquals("", restored.draft().landscapeSides);
        assertEquals(portrait.encode(), restored.draft().planFor(true));
        assertTrue(restored.undo());
        assertTrue(restored.landscape());
        assertEquals(settings.landscapePlan, restored.draft().landscapePlan);
        assertTrue(restored.redo());
        assertFalse(restored.landscape());
        var bundle = new Bundle();
        settings.writeTo(bundle);
        assertTrue(ControlCenterEditorSession.sameConfig(settings, ControlCenterConfig.fromBundle(bundle)));
        var prefs = RuntimeEnvironment.getApplication().getSharedPreferences("adaptive", Context.MODE_PRIVATE);
        var edit = prefs.edit();
        settings.writeTo(edit);
        assertTrue(edit.commit());
        assertTrue(ControlCenterEditorSession.sameConfig(settings, ControlCenterConfig.read(prefs)));
        var backup = ConfigurationBackupCodec.controlCenterFromJson(ConfigurationBackupCodec.configJson(settings));
        assertTrue(ControlCenterEditorSession.sameConfig(settings, backup));
    }

    @Test public void playbackMovesOnlyTilesWithRoomAboveAndLeavesCapturedCanvasIntact() {
        Context context = RuntimeEnvironment.getApplication();
        var grid = new ControlCenterRuntimeGrid.GridView(context, 4, 4, 14, 0, 3);
        View media = new View(context), slider = new View(context), tile = new View(context);
        grid.addTile(media, ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2), -1);
        grid.addTile(slider, ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.BRIGHTNESS, 2, 0, 1, 2), -1);
        grid.addTile(tile, ControlCenterLayoutPlan.Item.tile("bt", 0, 2, 2, 1), 0);
        String before = ControlCenterLayoutPlan.of(grid.captureMode(), grid.captureMode()).encode();
        grid.applyMaterials(ControlCenterConfig.defaults().withEnabled(true).withCollapseMedia(true));
        layout(grid);
        int full = grid.getHeight(), tileTop = tile.getTop();
        grid.setMediaFolded(true);
        layout(grid);
        assertEquals(View.GONE, media.getVisibility());
        assertEquals(0, tile.getTop());
        assertEquals(0, slider.getTop());
        assertTrue(grid.getHeight() < full);
        assertEquals(before, ControlCenterLayoutPlan.of(grid.captureMode(), grid.captureMode()).encode());
        grid.setMediaFolded(false);
        layout(grid);
        assertEquals(full, grid.getHeight());
        assertEquals(tileTop, tile.getTop());
        assertEquals(View.VISIBLE, media.getVisibility());
        grid.setMediaFolded(true);
        grid.releaseMaterials();
        assertEquals(View.VISIBLE, media.getVisibility());
        assertFalse(ControlCenterPlayback.playing(PlaybackState.STATE_PAUSED));
        assertFalse(ControlCenterPlayback.playing(PlaybackState.STATE_STOPPED));
        assertTrue(ControlCenterPlayback.playing(PlaybackState.STATE_PLAYING));
        assertTrue(ControlCenterPlayback.playing(PlaybackState.STATE_SKIPPING_TO_NEXT));
        assertTrue(ControlCenterPlayback.playing(PlaybackState.STATE_BUFFERING));
    }

    @Test public void sameColumnCardsKeepTheirRowOrderAfterPausing() {
        var shared = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2);
        var slider = ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.VOLUME, 2, 0, 1, 2);
        var bottom = ControlCenterLayoutPlan.Item.tile("wifi", 0, 2, 4, 1);
        var mode = new ControlCenterLayoutPlan.Mode(4, List.of(bottom, slider, shared));
        var result = ControlCenterMediaLayout.folded(mode);
        assertTrue(result.validate().isEmpty());
        assertEquals(2, result.items.size());
        assertEquals(2, result.items.get(1).y);
    }

    @Test @Config(shadows = Player.class)
    public void playerHandoffCancelsPendingFoldAndReleaseRemovesAllCallbacks() {
        Context context = RuntimeEnvironment.getApplication();
        var manager = Shadows.shadowOf(context.getSystemService(MediaSessionManager.class));
        var main = Shadows.shadowOf(Looper.getMainLooper());
        var states = new ArrayList<Boolean>();
        var listener = new ControlCenterPlayback(states::add);
        var first = Shadow.newInstanceOf(MediaController.class);
        var second = Shadow.newInstanceOf(MediaController.class);
        Player a = Shadow.extract(first), b = Shadow.extract(second);
        a.change(PlaybackState.STATE_PLAYING);
        b.change(PlaybackState.STATE_PLAYING);
        manager.addController(first);
        listener.start(context);
        assertEquals(List.of(false), states);
        a.change(PlaybackState.STATE_PAUSED);
        main.idleFor(Duration.ofMillis(100));
        manager.clearControllers();
        manager.addController(second);
        main.idleFor(Duration.ofMillis(350));
        assertFalse(states.contains(true));
        assertNull(a.callback);
        b.change(PlaybackState.STATE_PAUSED);
        main.idleFor(Duration.ofMillis(300));
        assertEquals(Boolean.TRUE, states.get(states.size() - 1));
        b.change(PlaybackState.STATE_PLAYING);
        assertEquals(Boolean.FALSE, states.get(states.size() - 1));
        b.change(PlaybackState.STATE_PAUSED);
        listener.close();
        assertNull(b.callback);
        int afterClose = states.size();
        manager.clearControllers();
        main.idleFor(Duration.ofMillis(300));
        assertEquals(afterClose, states.size());
    }

    @Implements(MediaController.class)
    public static class Player {
        private PlaybackState state;
        private MediaController.Callback callback;
        void change(int value) {
            state = new PlaybackState.Builder().setState(value, 0, 1f).build();
            if (callback != null) callback.onPlaybackStateChanged(state);
        }
        @Implementation protected PlaybackState getPlaybackState() { return state; }
        @Implementation protected void registerCallback(MediaController.Callback next, Handler handler) { callback = next; }
        @Implementation protected void unregisterCallback(MediaController.Callback current) {
            if (callback == current) callback = null;
        }
    }

    @Test public void adaptiveGlassMaintainsLegibilityAndKeepsManualSurfacesStable() {
        Context context = RuntimeEnvironment.getApplication();
        var style = ControlCenterSurface.ADAPTIVE_GLASS;
        for (int wallpaper : new int[]{Color.BLACK, Color.WHITE, Color.BLUE, Color.YELLOW}) {
            ControlCenterWallpaperTone.update(new WallpaperColors(Color.valueOf(wallpaper), null, null));
            var resolved = style.resolve(context);
            Bitmap image = Bitmap.createBitmap(12, 12, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(image);
            canvas.drawColor(wallpaper);
            canvas.drawColor(resolved.stateColor(false));
            float body = Color.luminance(image.getPixel(6, 6));
            float text = Color.luminance(resolved.neutralForeground());
            assertTrue((Math.max(text, body) + .05f) / (Math.min(text, body) + .05f) >= 4.5f);
            assertNotEquals(resolved.stateColor(false), resolved.stateColor(true));
            assertSame(ControlCenterSurface.ICE, ControlCenterSurface.ICE.resolve(context));
            for (int i = 0; i < 60; i++) assertSame(resolved, style.resolve(context));
            image.recycle();
        }
    }

    @Test @Config(shadows = Palette.class)
    public void attachedCanvasesShareOnePaletteAndStaticFramesDoNotReadItAgain() {
        var activity = Robolectric.buildActivity(Activity.class).setup().visible();
        var context = activity.get();
        Palette palette = Shadow.extract(context.getSystemService(WallpaperManager.class));
        var editor = new ControlCenterGridEditor(context, new ControlCenterGridEditor.Listener() {
            @Override public void onItemClicked(String id) { }
            @Override public void onItemMoved(String id, int x, int y) { }
        });
        context.setContentView(editor);
        editor.setSurface(ControlCenterSurface.ADAPTIVE_GLASS);
        layout(editor);
        assertNotNull(palette.listener);
        assertEquals(Boolean.TRUE, ControlCenterWallpaperTone.bright());
        var bitmap = Bitmap.createBitmap(400, 160, Bitmap.Config.ARGB_8888);
        var canvas = new Canvas(bitmap);
        for (int i = 0; i < 60; i++) editor.draw(canvas);
        assertEquals(1, palette.reads);
        palette.listener.onColorsChanged(new WallpaperColors(Color.valueOf(Color.BLACK), null, null),
                WallpaperManager.FLAG_SYSTEM);
        assertEquals(Boolean.FALSE, ControlCenterWallpaperTone.bright());
        assertSame(ControlCenterSurface.SOFT_GLASS, ControlCenterSurface.ADAPTIVE_GLASS.resolve(context));
        editor.setSurface(ControlCenterSurface.ICE);
        assertNull(palette.listener);
        bitmap.recycle();
        activity.pause().stop().destroy();
    }

    @Implements(WallpaperManager.class)
    public static class Palette {
        int reads;
        WallpaperManager.OnColorsChangedListener listener;
        @Implementation protected WallpaperColors getWallpaperColors(int which) {
            reads++;
            return new WallpaperColors(Color.valueOf(Color.WHITE), null, null);
        }
        @Implementation protected void addOnColorsChangedListener(
                WallpaperManager.OnColorsChangedListener next, Handler handler) { listener = next; }
        @Implementation protected void removeOnColorsChangedListener(WallpaperManager.OnColorsChangedListener current) {
            if (current == listener) listener = null;
        }
    }

    @Test public void guidesDetectEqualGapsAndReleaseOutsideTheMagnetRadius() {
        var first = new ControlCenterGridEditor.Cell("a", "A", null, 0, 0, 1, 1, false);
        var last = new ControlCenterGridEditor.Cell("b", "B", null, 4, 0, 1, 1, false);
        var card = new ControlCenterGridEditor.Cell("c", "C", null, 1, 1, 1, 1, false);
        var cells = List.of(first, last, card);
        var snap = new ControlCenterSnapGuide();
        assertEquals(100f, snap.align(cells, card, true, 2, 0, 6, 94, 100, 4, 8), .01f);
        assertEquals(100f, snap.align(cells, card, true, 2, 0, 6, 111, 100, 4, 8), .01f);
        assertEquals(125f, snap.align(cells, card, true, 2, 0, 6, 125, 100, 4, 8), .01f);
        assertEquals(111f, snap.align(cells, card, true, 2, 0, 6, 111, 100, 4, 8), .01f);
    }

    private static void layout(View grid) {
        grid.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        grid.layout(0, 0, grid.getMeasuredWidth(), grid.getMeasuredHeight());
    }
}
