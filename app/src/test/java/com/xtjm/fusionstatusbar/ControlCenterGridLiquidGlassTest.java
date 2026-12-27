package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import java.util.ArrayList;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import static com.xtjm.fusionstatusbar.ControlCenterLayoutPlan.Shape.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "mdpi", shadows = ControlCenterGridLiquidGlassTest.Lens.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ControlCenterGridLiquidGlassTest {
    private final Context context = RuntimeEnvironment.getApplication();
    private final ControlCenterRuntimeGrid.GridView grid =
            new ControlCenterRuntimeGrid.GridView(context, 4, 8, 13, 0, 4);
    private final ControlCenterConfig glass = ControlCenterConfig.defaults().withEnabled(true)
            .withSurface(ControlCenterSurface.ADAPTIVE_GLASS).withCornerRadius(13).withBlur(100, 75, 35);
    private static final ArrayList<Call> calls = new ArrayList<>();

    record Call(Lens lens, View target, float radius, float strength, float opacity) { }

    @Implements(value = ControlCenterLiquidGlass.class, isInAndroidSdk = false)
    public static class Lens {
        @Implementation protected void draw(Canvas canvas, View container, View target, float radius,
                ControlCenterSurface style, float strength, float opacity, View backdrop) {
            assertTrue(container instanceof ControlCenterRuntimeGrid.GridView);
            assertNull(backdrop);
            assertSame(ControlCenterSurface.ADAPTIVE_GLASS, style);
            calls.add(new Call(this, target, radius, strength, opacity));
        }

        @Implementation protected void drawBackground(Canvas canvas, View owner, Rect bounds, float radius,
                ControlCenterSurface style, float strength, float opacity) {
            calls.add(new Call(this, owner, radius, strength, opacity));
        }
    }

    @After public void clear() {
        calls.clear();
        grid.releaseMaterials();
        ControlCenterMaterials.clearForTest();
    }

    @Test public void wideNativeCircleAndSharedPairPlateUseIndependentStableLenses() {
        var tile = new ControlCenterManualGlassNativePathRuntimeTest.QSTileItemView(context);
        var icon = new ImageView(context);
        icon.setImageResource(android.R.drawable.ic_menu_camera);
        icon.setAlpha(.5f);
        tile.addView(icon, new FrameLayout.LayoutParams(48, 48, Gravity.CENTER));
        grid.addTile(tile, ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 2, 1).withShape(CIRCLE, 0), 0);
        var pair = ControlCenterLayoutPlan.Item.pair("bt", "mute", ControlCenterLayoutPlan.Direction.HORIZONTAL,
                2, 0, 2, 1).withShape(CAPSULE, 0);
        grid.addTile(new View(context), pair, 0);
        grid.addTile(new View(context), pair, 1);
        grid.applyMaterials(glass);
        draw();
        assertEquals(2, calls.size());
        Call circle = calls.get(0), capsule = calls.get(1);
        assertNotSame(circle.lens, capsule.lens);
        assertEquals(24f, circle.radius, 0f);
        assertEquals(35f, circle.strength, 0f);
        assertEquals(.5f, circle.opacity, .001f);
        assertEquals(capsule.target.getHeight() / 2f, capsule.radius, 0f);
        assertEquals(75f, capsule.strength, 0f);
        draw();
        assertEquals(circle, calls.get(0));
        assertEquals(capsule, calls.get(1));
        grid.updateDecorations(glass.withBlur(100, 0, 35));
        draw();
        assertEquals(1, calls.size());
        assertEquals(circle, calls.get(0));
    }

    @Test public void groupFiveGAndSliderUseTheirOwnBackgroundAndRespectFolding() {
        var media = new ControlCenterManualGlassNativePathRuntimeTest.MediaPlayerPanel(context);
        media.setBackgroundColor(Color.GRAY);
        grid.addTile(media, ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA, 0, 0, 2, 2), -1);
        var groupItem = ControlCenterLayoutPlan.Item.group("group:left", ControlCenterGroupData.empty(),
                0, 2, 2, 2).withShape(RECTANGLE, 19);
        var group = new ControlCenterGroupView(context, groupItem, member -> new View(context));
        grid.addTile(group, groupItem, -1);
        var fiveG = new ControlCenter5GTileView(context);
        grid.addTile(fiveG, ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.FIVE_G,
                2, 0, 1, 1).withShape(CIRCLE, 0), -1);
        var slider = new ControlCenterManualGlassNativePathRuntimeTest.ToggleSliderView(context);
        var track = new ControlCenterManualGlassNativePathRuntimeTest.NativeTrack(context);
        slider.addView(track, new FrameLayout.LayoutParams(52, 130, Gravity.CENTER));
        slider.setAlpha(.6f);
        grid.addTile(slider, ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.VOLUME,
                3, 0, 1, 2).withShape(CAPSULE, 0), -1);
        grid.applyMaterials(glass);
        draw();
        assertEquals(4, calls.size());
        assertSame(media, calls.get(0).target);
        assertEquals(13f, calls.get(0).radius, 0f);
        assertSame(group, calls.get(1).target);
        assertEquals(19f, calls.get(1).radius, 0f);
        assertSame(fiveG, calls.get(2).target);
        assertEquals(35f, calls.get(2).strength, 0f);
        assertSame(track, calls.get(3).target);
        assertEquals(26f, calls.get(3).radius, 0f);
        assertEquals(.6f, calls.get(3).opacity, .001f);
        grid.setMediaFolded(true);
        draw();
        assertEquals(3, calls.size());
        assertSame(group, calls.get(0).target);
        assertEquals(0, group.getTop());
    }

    @Test public void refractionSliderScalesBothLayersWithoutChangingTheirMaterialOpacity() {
        grid.addTile(new View(context), ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 2, 1), 0);
        grid.addTile(new View(context), ControlCenterLayoutPlan.Item.tile("bt", 2, 0, 1, 1), 0);
        grid.applyMaterials(glass);
        draw();
        int cardAlpha = grid.getChildAt(0).getBackground().getAlpha();
        int tileAlpha = grid.getChildAt(2).getBackground().getAlpha();
        for (int percent : new int[]{50, 200, 0, 1, 100}) {
            grid.updateDecorations(glass.withRefractionPercent(percent));
            draw();
            assertEquals(cardAlpha, grid.getChildAt(0).getBackground().getAlpha());
            assertEquals(tileAlpha, grid.getChildAt(2).getBackground().getAlpha());
            assertEquals(percent == 0 ? 0 : 2, calls.size());
            if (percent > 0) {
                assertEquals(75f * percent / 100f, calls.get(0).strength, 0f);
                assertEquals(35f * percent / 100f, calls.get(1).strength, 0f);
            }
        }
    }

    @Test public void menuSliderUsesTileStrengthAndZeroKeepsTheGlassHighlight() {
        View track = new View(context);
        track.layout(0, 0, 120, 80);
        Bitmap image = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888);
        try {
            Canvas canvas = new Canvas(image);
            for (var style : new ControlCenterSurface[] {ControlCenterSurface.SOFT_GLASS,
                    ControlCenterSurface.HIGHLIGHT_GLASS, ControlCenterSurface.ADAPTIVE_GLASS}) {
                calls.clear();
                var settings = glass.withSurface(style);
                SystemSurfaceStyle.applyTrack(track, settings.withRefractionPercent(150), true);
                image.eraseColor(Color.TRANSPARENT);
                track.draw(canvas);
                assertEquals(1, calls.size());
                assertEquals(52.5f, calls.get(0).strength, 0f);
                int edge = image.getPixel(32, 0);
                int center = image.getPixel(32, 40);
                assertNotEquals(center, edge);
                calls.clear();
                SystemSurfaceStyle.applyTrack(track, settings.withRefractionPercent(0), true);
                image.eraseColor(Color.TRANSPARENT);
                track.draw(canvas);
                assertTrue(calls.isEmpty());
                assertEquals(edge, image.getPixel(32, 0));
                assertEquals(center, image.getPixel(32, 40));
            }
        } finally {
            SystemSurfaceStyle.restore(track);
            image.recycle();
        }
    }

    @Test public void editDisabledOrdinaryAndReleasedGridsDoNotRefract() {
        class Panel extends FrameLayout {
            String mode = "NORMAL";
            Panel(Context context) { super(context); }
        }
        var panel = new Panel(context);
        panel.addView(grid);
        grid.addTile(new View(context), ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 2, 1), 0);
        grid.applyMaterials(glass);
        draw();
        assertEquals(1, calls.size());
        panel.mode = "EDIT";
        draw();
        assertTrue(calls.isEmpty());
        panel.mode = "NORMAL";
        grid.updateDecorations(glass.withEnabled(false));
        draw();
        assertTrue(calls.isEmpty());
        grid.updateDecorations(glass.withSurface(ControlCenterSurface.ICE));
        draw();
        assertTrue(calls.isEmpty());
        grid.updateDecorations(glass);
        draw();
        assertEquals(1, calls.size());
        grid.releaseMaterials();
        draw();
        assertTrue(calls.isEmpty());
    }

    private void draw() {
        calls.clear();
        grid.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.AT_MOST));
        grid.layout(0, 0, grid.getMeasuredWidth(), grid.getMeasuredHeight());
        Bitmap frame = Bitmap.createBitmap(400, 500, Bitmap.Config.ARGB_8888);
        try { grid.draw(new Canvas(frame)); }
        finally { frame.recycle(); }
    }
}
