package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Point;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import com.xtjm.fusionstatusbar.ControlCenterHighlightGlassMaterialsTest.QSCardItemView;
import java.util.ArrayList;
import java.util.List;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static com.xtjm.fusionstatusbar.ControlCenterManualGlassNativePathRuntimeTest.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "notnight-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ControlCenterUnifiedGlassRuntimeTest {
    private final Context context = RuntimeEnvironment.getApplication();
    private final ControlCenterConfig legacy = ControlCenterConfig.defaults().withEnabled(true)
            .withSurface(ControlCenterSurface.HIGHLIGHT_GLASS).withBlur(100, 100, 100);
    private final ControlCenterConfig glass = legacy.withUnifiedGlass(true).withGlassLevels(10, 12, 100);
    private final ControlCenterRuntimeGrid.GridView grid =
            new ControlCenterRuntimeGrid.GridView(context, 4, 8, 12, 0, 2);

    @After public void release() {
        grid.releaseMaterials();
        ControlCenterMaterials.clearForTest();
        ControlCenterWallpaperTone.update(null);
    }

    @Test public void releaseRestoresTheLastNativeCardRequestsEvenWithoutAnOriginalDrawable() throws Exception {
        var card = new QSCardItemView(context);
        installOem(card);
        grid.addTile(card, ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 2, 1), 0);
        apply(glass);
        request(card, "setMiBackgroundBlurRadius", 92, glass);
        assertEquals(0, card.radius);
        grid.releaseMaterials();
        assertNull(card.getBackground());
        assertEquals(1, card.viewMode);
        assertEquals(92, card.radius);
        assertTrue(card.mix);
        assertEquals(blend(Color.DKGRAY), card.colors);
    }

    @Test public void nativeTileWithoutAStoredGridKeepsExactlyOneGlassLayer() {
        var tile = new QSTileItemView(context);
        var icon = addIcon(tile);
        tile.setBackgroundColor(Color.DKGRAY);
        tile.measure(View.MeasureSpec.makeMeasureSpec(80, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(80, View.MeasureSpec.EXACTLY));
        tile.layout(0, 0, 80, 80);
        ControlCenterMaterials.bindSpec(tile, "wifi");
        ControlCenterMaterials.registerRoot(tile, glass);
        assertEquals(ControlCenterUnifiedGlass.base(context, glass), pixel(icon, 16, 32));
        assertEquals(Color.TRANSPARENT, pixel(tile, 2, 2));
        assertEquals(Color.BLUE, pixel(icon, 32, 32));
        ControlCenterMaterials.refresh(legacy.withEnabled(false));
        assertEquals(Color.DKGRAY, ((ColorDrawable) tile.getBackground()).getColor());
    }

    @Test public void togglingTheFeatureWhileTheGridIsVisibleUpdatesThePlateAndGlyph() {
        var tile = new QSTileItemView(context);
        var icon = addIcon(tile);
        grid.addTile(tile, ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 1, 1)
                .withShape(ControlCenterLayoutPlan.Shape.CIRCLE, 0), 0);
        tile.state = 2;
        apply(legacy);
        assertEquals(ControlCenterCardView.ACTIVE_SURFACE, pixel(icon, 16, 32));
        ControlCenterMaterials.refresh(glass);
        grid.updateDecorations(glass);
        pixel(grid, 1, 1);
        assertTrue(Color.alpha(pixel(icon, 16, 32)) < 128);
        assertEquals(Color.BLUE, pixel(icon, 32, 32));
        ControlCenterMaterials.refresh(legacy);
        grid.updateDecorations(legacy);
        pixel(grid, 1, 1);
        assertEquals(ControlCenterCardView.ACTIVE_SURFACE, pixel(icon, 16, 32));
    }

    @Test public void opaqueIconBackgroundCannotBleedThroughTheExternalPlate() {
        var tile = new QSTileItemView(context);
        var icon = addIcon(tile);
        ColorDrawable nativeBody = new ColorDrawable(Color.BLACK);
        icon.setBackground(nativeBody);
        grid.addTile(tile, ControlCenterLayoutPlan.Item.tile("airplane", 0, 0, 1, 1)
                .withShape(ControlCenterLayoutPlan.Shape.RECTANGLE, 24), 0);
        apply(glass);
        assertEquals(Color.TRANSPARENT, pixel(icon, 16, 32));
        assertEquals(Color.BLUE, pixel(icon, 32, 32));
        apply(legacy);
        assertSame(nativeBody, icon.getBackground());
    }

    @Test public void groupedFiveGDoesNotRepaintWhiteAfterClickOrReadback() {
        var radio = new ControlCenter5GTileViewTest.FakeRadio();
        radio.enabled = true;
        var tile = new ControlCenter5GTileView(context, new ControlCenter5GController(radio));
        var data = ControlCenterGroupData.empty().add(ControlCenterComponentSpec.FIVE_G)
                .arrange(ControlCenterGroupData.Arrangement.GRID);
        var item = ControlCenterLayoutPlan.Item.group("group:5g", data, 0, 0, 2, 1);
        var group = new ControlCenterGroupView(context, item, member ->
                new ControlCenterGroupEntry(context, tile, false, false, () -> new String[]{"5G", ""}));
        grid.addTile(group, item, -1);
        apply(glass);
        tile.onVisibilityAggregated(true);
        var body = (GradientDrawable) tile.getBackground();
        int on = ControlCenterUnifiedGlass.body(context, glass, true, ControlCenterUnifiedGlass.accent("control:5g"));
        assertEquals(on, body.getColor().getDefaultColor());
        assertTrue(group.getChildAt(0).performClick());
        assertFalse(radio.enabled);
        assertEquals(ControlCenterUnifiedGlass.base(context, glass), body.getColor().getDefaultColor());
        assertTrue(tile.performClick());
        assertEquals(on, body.getColor().getDefaultColor());
        ControlCenterMaterials.refresh(glass.withEnabled(false));
        assertEquals(ControlCenterCardView.ACTIVE_SURFACE, body.getColor().getDefaultColor());
        tile.release();
    }

    @Test public void edgeAndTintAreIndependentAndZeroDoesNotRemoveIcons() {
        var data = ControlCenterGroupData.empty();
        var item = ControlCenterLayoutPlan.Item.group("group:rim", data, 0, 0, 2, 1);
        var group = new ControlCenterGroupView(context, item, member -> new View(context));
        grid.addTile(group, item, -1);
        apply(glass.withGlassLevels(10, 90, 0));
        int base = pixel(group, 70, 30);
        assertEquals(base, pixel(group, 70, 0));
        apply(glass.withGlassLevels(10, 0, 100));
        int normal = Color.alpha(pixel(group, 70, 0));
        assertTrue(normal > Color.alpha(base));
        apply(glass.withGlassLevels(10, 90, 200));
        assertTrue(Color.alpha(pixel(group, 70, 0)) >= normal);
        assertEquals(base, pixel(group, 70, 30));
        apply(glass.withGlassLevels(0, 0, 100));
        assertEquals(0, Color.alpha(pixel(group, 70, 30)));
        assertTrue(Color.alpha(pixel(group, 70, 0)) > 0);
    }

    @Test public void shortcutUsesGlassAndRestoresItsOwnCustomBackground() {
        var tile = new ShortcutTileView(context);
        tile.bind(new ShortcutTileConfig.Binding("Star", "star", Color.MAGENTA,
                ShortcutTileAction.system(DesktopConfig.ACTION_NOTIFICATIONS),
                ShortcutTileAction.none(), ShortcutTileAction.none()));
        grid.addTile(tile, ControlCenterLayoutPlan.Item.tile("shortcut:star", 0, 0, 2, 1), 0);
        apply(glass);
        assertEquals(ControlCenterUnifiedGlass.base(context, glass), pixel(tile, 15, 35));
        ControlCenterMaterials.refresh(legacy);
        grid.updateDecorations(legacy);
        assertEquals(Color.MAGENTA, pixel(tile, 15, 35));
    }

    @Test public void brightWallpaperDarkensOnlyTheIdleStockGlyphAndPreservesItsOriginal() {
        var tile = new QSTileItemView(context);
        var icon = addIcon(tile);
        var white = new ColorDrawable(Color.WHITE);
        ((LayerDrawable) icon.getDrawable()).setDrawable(1, white);
        grid.addTile(tile, ControlCenterLayoutPlan.Item.tile("night", 0, 0, 1, 1)
                .withShape(ControlCenterLayoutPlan.Shape.CIRCLE, 0), 0);
        ControlCenterWallpaperTone.update(new android.app.WallpaperColors(Color.valueOf(Color.WHITE), null, null));
        apply(glass);
        assertTrue(Color.luminance(pixel(icon, 32, 32)) < .1f);
        assertEquals(ControlCenterUnifiedGlass.base(context, glass), pixel(icon, 16, 32));
        apply(legacy);
        assertEquals(Color.WHITE, pixel(icon, 32, 32));
        assertNull(white.getColorFilter());
    }

    @Test public void sliderReleaseReturnsTheOriginalProgressToTheHost() {
        var slider = new ToggleSliderView(context);
        var progress = new View(context);
        progress.setId(android.R.id.progress);
        progress.setBackgroundColor(Color.WHITE);
        slider.addView(progress, new FrameLayout.LayoutParams(80, 40));
        grid.addTile(slider, ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.VOLUME,
                0, 0, 1, 2), -1);
        apply(glass);
        assertTrue(Color.alpha(((ColorDrawable) progress.getBackground()).getColor()) < 255);
        grid.releaseMaterials();
        assertEquals(Color.WHITE, ((ColorDrawable) progress.getBackground()).getColor());
    }

    @Test public void roundTileUsesTranslucentBodyAndKeepsTheColoredGlyphAcrossToggles() {
        QSTileItemView tile = new QSTileItemView(context);
        QSTileItemIconView icon = addIcon(tile);
        grid.addTile(tile, ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 1, 1)
                .withShape(ControlCenterLayoutPlan.Shape.CIRCLE, 0), 0);
        apply(glass);
        int base = pixel(icon, 16, 32);
        assertEquals(ControlCenterUnifiedGlass.base(context, glass), base);
        assertEquals(0, Color.alpha(pixel(icon, 0, 0)));
        tile.state = 2;
        apply(glass);
        int active = pixel(icon, 16, 32);
        assertTrue(Color.alpha(active) > Color.alpha(base) && Color.alpha(active) < 128);
        assertTrue(Color.blue(active) > Color.red(active));
        assertEquals(Color.BLUE, pixel(icon, 32, 32));
        apply(glass.withGlassLevels(10, 0, 100));
        assertEquals(base, pixel(icon, 16, 32));
        apply(legacy);
        assertEquals(ControlCenterCardView.ACTIVE_SURFACE, pixel(icon, 16, 32));
        assertEquals(Color.BLUE, pixel(icon, 32, 32));
    }

    @Test public void activeDataCardUsesOneGreenTintAcrossTwoUnlabelledNativeLayers() {
        var card = new QSCardItemView(context);
        card.state = 2;
        var lower = new GradientDrawable();
        var upper = new GradientDrawable();
        lower.setColor(Color.WHITE);
        upper.setColor(Color.GRAY);
        card.setBackground(new LayerDrawable(new Drawable[]{lower, upper}));
        grid.addTile(card, ControlCenterLayoutPlan.Item.tile("cell", 0, 0, 2, 1)
                .withShape(ControlCenterLayoutPlan.Shape.CAPSULE, 0), 0);
        apply(glass);
        int active = pixel(grid, 90, 40);
        int expected = ControlCenterUnifiedGlass.body(context, glass, true,
                ControlCenterUnifiedGlass.accent("cell"));
        assertEquals(Color.alpha(expected), Color.alpha(active));
        assertTrue(Color.green(active) > Color.blue(active));
        card.state = 1;
        apply(glass);
        assertEquals(ControlCenterUnifiedGlass.base(context, glass), pixel(grid, 90, 40));
        apply(legacy.withEnabled(false));
        assertEquals(Color.WHITE, lower.getColor().getDefaultColor());
        assertEquals(Color.GRAY, upper.getColor().getDefaultColor());
    }

    @Test public void nativeBlurOnlyCardGetsOneVisibleBodyAndRestoresMissingBackground() throws Exception {
        var card = new QSCardItemView(context);
        installOem(card);
        assertNull(card.getBackground());
        grid.addTile(card, ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 2, 1)
                .withShape(ControlCenterLayoutPlan.Shape.CAPSULE, 0), 0);
        apply(glass);
        assertEquals(ControlCenterUnifiedGlass.base(context, glass), pixel(grid, 90, 40));
        assertFalse(card.mix);
        assertTrue(card.colors.isEmpty());
        apply(legacy);
        assertNull(card.getBackground());
        assertEquals(1, card.viewMode);
        assertEquals(2, card.backgroundMode);
        assertEquals(180, card.radius);
        assertTrue(card.mix);
        assertEquals(blend(Color.DKGRAY), card.colors);
    }

    @Test public void squareAirplaneHasOneGlassPlateAndNoDarkInnerDisk() throws Exception {
        QSTileItemView tile = new QSTileItemView(context);
        QSTileItemIconView icon = addIcon(tile);
        installOem(icon);
        grid.addTile(tile, ControlCenterLayoutPlan.Item.tile("airplane", 0, 0, 1, 1)
                .withShape(ControlCenterLayoutPlan.Shape.RECTANGLE, 24), 0);
        apply(glass);
        int x = tile.getLeft() + icon.getLeft(), y = tile.getTop() + icon.getTop() + 32;
        int plate = pixel(grid, x - 3, y);
        assertEquals(ControlCenterUnifiedGlass.base(context, glass), plate);
        assertEquals(plate, pixel(grid, x + 16, y));
        assertEquals(Color.BLUE, pixel(grid, x + 32, y));
        assertEquals(0, icon.viewMode);
        assertFalse(icon.mix);
        assertTrue(icon.colors.isEmpty());
        apply(legacy);
        assertEquals(1, icon.viewMode);
        assertTrue(icon.mix);
        assertEquals(blend(Color.DKGRAY), icon.colors);
    }

    @Test public void groupMemberIsGlassButItsUnoccupiedCornerRemainsClear() throws Exception {
        QSTileItemView tile = new QSTileItemView(context);
        QSTileItemIconView icon = addIcon(tile);
        installOem(icon);
        var groupData = ControlCenterGroupData.empty().add("hotspot")
                .arrange(ControlCenterGroupData.Arrangement.GRID);
        var item = ControlCenterLayoutPlan.Item.group("group:network", groupData, 0, 0, 2, 2)
                .withFootprint(2, 2, ControlCenterFootprint.rectangle(2, 2) & ~ControlCenterFootprint.bit(1, 0));
        var group = new ControlCenterGroupView(context, item, member ->
                new ControlCenterGroupEntry(context, tile, false, true, () -> new String[]{"Hotspot", ""}));
        grid.addTile(group, item, -1);
        apply(glass);
        int outer = pixel(group, 145, 135);
        assertEquals(ControlCenterUnifiedGlass.base(context, glass), outer);
        assertEquals(0, Color.alpha(pixel(group, 145, 45)));
        assertEquals(outer, pixel(icon, 16, 32));
        assertEquals(Color.BLUE, pixel(icon, 32, 32));
        assertFalse(icon.mix);
        assertTrue(icon.colors.isEmpty());
    }

    @Test public void mediaRestoresMostRecentOemRequestsWithoutTouchingItsForeground() throws Exception {
        MediaPlayerPanel panel = new MediaPlayerPanel(context);
        panel.setBackgroundColor(Color.GRAY);
        NativePanel artwork = new NativePanel(context);
        artwork.setBackgroundColor(Color.MAGENTA);
        panel.addView(artwork, new FrameLayout.LayoutParams(24, 24, Gravity.CENTER));
        installOem(panel);
        request(artwork, "setMiViewBlurMode", 3, legacy);
        request(artwork, "setMixEffectEnabled", true, legacy);
        grid.addTile(panel, ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA,
                0, 0, 2, 2), -1);
        apply(glass);
        assertEquals(ControlCenterUnifiedGlass.base(context, glass), pixel(panel, 36, 60));
        assertEquals(0, panel.viewMode);
        assertFalse(panel.mix);
        assertTrue(panel.colors.isEmpty());
        assertEquals(3, artwork.viewMode);
        assertTrue(artwork.mix);
        assertEquals(Color.MAGENTA, pixel(panel, panel.getWidth() / 2, panel.getHeight() / 2));

        request(panel, "setMiViewBlurMode", 2, glass);
        request(panel, "setMiBackgroundBlurMode", 3, glass);
        request(panel, "setMiBackgroundBlurRadius", 240, glass);
        request(panel, "setMiBackgroundBlendColors", blend(Color.CYAN), glass);
        request(panel, "setMixEffectEnabled", true, glass);
        assertFalse(panel.mix);
        assertTrue(panel.colors.isEmpty());
        ControlCenterMaterials.refresh(legacy);
        assertEquals(2, panel.viewMode);
        assertEquals(3, panel.backgroundMode);
        assertEquals(240, panel.radius);
        assertEquals(blend(Color.CYAN), panel.colors);
        assertTrue(panel.mix);
    }

    @Test public void progressIsTranslucentOnlyInsideTheExistingLevelAndRestores() {
        ToggleSliderView slider = new ToggleSliderView(context);
        NativeTrack track = new NativeTrack(context);
        track.setBackgroundColor(Color.GRAY);
        slider.addView(track, new FrameLayout.LayoutParams(-1, -1));
        View progress = new View(context);
        progress.setId(android.R.id.progress);
        progress.setBackgroundColor(Color.WHITE);
        slider.addView(progress, new FrameLayout.LayoutParams(-1, 42, Gravity.BOTTOM));
        grid.addTile(slider, ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.BRIGHTNESS,
                0, 0, 1, 2), -1);
        apply(glass);
        int middle = slider.getWidth() / 2, level = slider.getHeight() - 42;
        assertEquals(level, progress.getTop());
        int body = pixel(slider, middle, level - 2);
        assertEquals(ControlCenterUnifiedGlass.base(context, glass), body);
        int fill = pixel(slider, middle, level + 2);
        assertTrue(Color.alpha(fill) > Color.alpha(body) && Color.alpha(fill) < 255);
        apply(legacy);
        assertEquals(level, progress.getTop());
        assertEquals(Color.WHITE, pixel(slider, middle, level + 2));
    }

    private QSTileItemIconView addIcon(QSTileItemView tile) {
        var icon = new QSTileItemIconView(context);
        var disk = new GradientDrawable();
        disk.setShape(GradientDrawable.OVAL);
        disk.setColor(Color.DKGRAY);
        disk.setSize(64, 64);
        LayerDrawable layers = new LayerDrawable(new Drawable[]{disk, new ColorDrawable(Color.BLUE)});
        layers.setLayerSize(1, 16, 16);
        layers.setLayerGravity(1, Gravity.CENTER);
        icon.setImageDrawable(layers);
        tile.addView(icon, new FrameLayout.LayoutParams(64, 64, Gravity.CENTER));
        return icon;
    }

    private static ArrayList<Point> blend(int color) {
        return new ArrayList<>(List.of(new Point(color, 3)));
    }

    private void installOem(View view) throws Exception {
        request(view, "setMiViewBlurMode", 1, legacy);
        request(view, "setMiBackgroundBlurMode", 2, legacy);
        request(view, "setMiBackgroundBlurRadius", 180, legacy);
        request(view, "setMiBackgroundBlendColors", blend(Color.DKGRAY), legacy);
        request(view, "setMixEffectEnabled", true, legacy);
    }

    private static void request(View view, String operation, Object argument, ControlCenterConfig config)
            throws Exception {
        Object[] actual = ControlCenterMaterials.nativeArguments(view, operation, new Object[]{argument}, config, false);
        ControlCenterMaterials.invoke(view, operation, actual);
    }

    private void apply(ControlCenterConfig settings) {
        grid.applyMaterials(settings);
        grid.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(240, View.MeasureSpec.EXACTLY));
        grid.layout(0, 0, 400, 240);
        pixel(grid, 1, 1);
    }

    private static int pixel(View view, int x, int y) {
        Bitmap image = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        try {
            view.draw(new Canvas(image));
            return image.getPixel(x, y);
        } finally { image.recycle(); }
    }
}
