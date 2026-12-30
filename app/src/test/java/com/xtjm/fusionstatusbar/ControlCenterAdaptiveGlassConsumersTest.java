package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "notnight-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ControlCenterAdaptiveGlassConsumersTest {
    @After public void clear() { ControlCenterMaterials.clearForTest(); }

    @Test public void previewUsesItsOwnThemeAndUpdatesTheSameCardWithoutRebinding() {
        Context day = context(false), night = context(true);
        ControlCenterCardView light = fiveG(day), dark = fiveG(night);
        assertEquals(ControlCenterSurface.HIGHLIGHT_GLASS.color, surfaceColor(light));
        assertEquals(ControlCenterSurface.HIGHLIGHT_GLASS.colorFor(dark.getContext()), surfaceColor(dark));
        assertEquals(0xff181a1d, fiveGText(light).getCurrentTextColor());
        assertEquals(0xfff8f9fb, fiveGText(dark).getCurrentTextColor());

        changeTheme(light, true);
        assertEquals(ControlCenterSurface.HIGHLIGHT_GLASS.colorFor(light.getContext()), surfaceColor(light));
        assertEquals(0xfff8f9fb, fiveGText(light).getCurrentTextColor());
        changeTheme(light, false);
        assertEquals(ControlCenterSurface.HIGHLIGHT_GLASS.color, surfaceColor(light));
        assertEquals(0xff181a1d, fiveGText(light).getCurrentTextColor());
        assertEquals("Updating a different context must not change the night preview",
                ControlCenterSurface.HIGHLIGHT_GLASS.colorFor(dark.getContext()), surfaceColor(dark));
    }

    @Test public void runtimeGridUpdatesCompatibilityColorAndRestoresItsOemBackground() {
        Context context = context(false);
        ControlCenterRuntimeGrid.GridView grid = new ControlCenterRuntimeGrid.GridView(context, 4, 8, 12, 0, 2);
        MediaPlayerPanel panel = new MediaPlayerPanel(context);
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.GRAY);
        background.setCornerRadius(12);
        panel.setBackground(background);
        grid.addTile(panel, ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA,
                0, 0, 2, 2), -1);
        grid.applyMaterials(adaptive());
        render(grid, 400, 240).recycle();
        Drawable compatibility = panel.getBackground();
        assertNotSame(background, compatibility);
        assertCenter(panel, ControlCenterSurface.HIGHLIGHT_GLASS.color);
        changeTheme(grid, true);
        render(grid, 400, 240).recycle();
        assertSame(compatibility, panel.getBackground());
        assertCenter(panel, ControlCenterSurface.HIGHLIGHT_GLASS.colorFor(panel.getContext()));
        changeTheme(grid, false);
        render(grid, 400, 240).recycle();
        assertSame(compatibility, panel.getBackground());
        assertCenter(panel, ControlCenterSurface.HIGHLIGHT_GLASS.color);
        grid.releaseMaterials();
        assertSame(background, panel.getBackground());
        assertCenter(panel, Color.GRAY);
    }

    @Test public void wallpaperChangeRetintsAnAttachedGridBorderWithoutRebinding() {
        var activity = org.robolectric.Robolectric.buildActivity(android.app.Activity.class).setup().visible();
        Context context = activity.get();
        var grid = new ControlCenterRuntimeGrid.GridView(context, 4, 8, 12, 0, 1);
        View tile = new View(context);
        tile.setBackgroundColor(Color.GRAY);
        grid.addTile(tile, ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 1, 1), 0);
        try {
            activity.get().setContentView(grid);
            grid.applyMaterials(adaptive().withSurface(ControlCenterSurface.ADAPTIVE_GLASS)
                    .withGlobalBorder(true, 3).withBlur(0, 0, 0));
            render(grid, 400, 120).recycle();
            View border = grid.getChildAt(grid.getChildCount() - 1);
            for (int color : new int[]{Color.WHITE, Color.BLACK, Color.WHITE}) {
                ControlCenterWallpaperTone.update(new android.app.WallpaperColors(Color.valueOf(color), null, null));
                grid.getRootView().getViewTreeObserver().dispatchOnPreDraw();
                Bitmap bitmap = Bitmap.createBitmap(border.getWidth(), border.getHeight(), Bitmap.Config.ARGB_8888);
                border.draw(new Canvas(bitmap));
                int stroke = bitmap.getPixel(1, bitmap.getHeight() / 2);
                bitmap.recycle();
                assertTrue(Color.alpha(stroke) > 0);
                assertEquals(color == Color.WHITE ? 0 : 255, Color.red(stroke));
                assertSame(border, grid.getChildAt(grid.getChildCount() - 1));
            }
        } finally {
            grid.releaseMaterials();
            ControlCenterWallpaperTone.update(null);
            activity.pause().stop().destroy();
        }
    }

    @Test public void wallpaperChangeRepaintsTheExistingSoftwareTileAndItsLabel() {
        var activity = org.robolectric.Robolectric.buildActivity(android.app.Activity.class).setup().visible();
        Context context = activity.get();
        var grid = new ControlCenterRuntimeGrid.GridView(context, 4, 8, 12, 0, 2);
        var panel = new MediaPlayerPanel(context);
        var background = new GradientDrawable();
        background.setColor(Color.GRAY);
        panel.setBackground(background);
        var label = new TextView(context);
        label.setTextColor(Color.WHITE);
        panel.addView(label);
        grid.addTile(panel, ControlCenterLayoutPlan.Item.component(ControlCenterComponentSpec.MEDIA,
                0, 0, 2, 2), -1);
        var settings = adaptive().withSurface(ControlCenterSurface.ADAPTIVE_GLASS);
        try {
            activity.get().setContentView(grid);
            grid.applyMaterials(settings);
            ControlCenterWallpaperTone.update(new android.app.WallpaperColors(Color.valueOf(Color.WHITE), null, null));
            grid.getRootView().getViewTreeObserver().dispatchOnPreDraw();
            render(grid, 400, 240).recycle();
            assertCenter(panel, ControlCenterSurface.ADAPTIVE_GLASS.color);
            assertTrue(Color.luminance(label.getCurrentTextColor()) < .15f);
            ControlCenterWallpaperTone.update(new android.app.WallpaperColors(Color.valueOf(Color.BLACK), null, null));
            grid.getRootView().getViewTreeObserver().dispatchOnPreDraw();
            render(grid, 400, 240).recycle();
            assertCenter(panel, ControlCenterSurface.SOFT_GLASS.color);
            assertTrue(Color.luminance(label.getCurrentTextColor()) > .75f);
        } finally {
            grid.releaseMaterials();
            ControlCenterWallpaperTone.update(null);
            activity.pause().stop().destroy();
        }
        assertCenter(panel, Color.GRAY);
    }

    @Test public void dayGlassRetainsWallpaperColorWhileNightGlassDarkensIt() {
        FrameLayout surface = new FrameLayout(context(false));
        SystemSurfaceStyle.apply(surface, adaptive(), true);
        try {
            int redWallpaper = centerOver(surface, Color.RED);
            int blueWallpaper = centerOver(surface, Color.BLUE);
            int dayWhiteWallpaper = centerOver(surface, Color.WHITE);
            assertTrue("Day glass must retain over eighty percent of the wallpaper color variation",
                    Color.red(redWallpaper) - Color.red(blueWallpaper) > 204);
            assertTrue(Color.blue(blueWallpaper) - Color.blue(redWallpaper) > 204);
            assertTrue("Colorless glass must not impose a smoky gray tint on a white wallpaper",
                    Color.red(dayWhiteWallpaper) >= 245);
            int blackWallpaper = centerOver(surface, Color.BLACK);
            assertTrue("Soft reflection must not wash out a dark wallpaper",
                    Color.red(blackWallpaper) <= 32);
            assertTrue(Math.abs(Color.red(blackWallpaper) - Color.blue(blackWallpaper)) < 3);

            changeTheme(surface, true);
            surface.getViewTreeObserver().dispatchOnPreDraw();
            int nightWhiteWallpaper = centerOver(surface, Color.WHITE);
            assertTrue("Night mode must darken the same wallpaper further",
                    Color.luminance(nightWhiteWallpaper) < Color.luminance(dayWhiteWallpaper));
            assertTrue("Dark glass must still transmit some wallpaper color",
                    Color.red(centerOver(surface, Color.RED))
                            - Color.red(centerOver(surface, Color.BLUE)) > 32);
        } finally { SystemSurfaceStyle.restore(surface); }
    }

    // Generic menu content retains its existing tint contract. Notifications never call applyContent.
    @Test public void menuSurfacesRefreshContentAndTintOnTheNextFrameAndRestoreOriginals() {
        Context context = context(false);
        FrameLayout root = new FrameLayout(context);
        Drawable original = new android.graphics.drawable.ColorDrawable(Color.RED);
        root.setBackground(original);
        TextView label = new TextView(context);
        label.setTextColor(Color.BLUE);
        root.addView(label);
        SystemSurfaceStyle.apply(root, adaptive(), true);
        SystemSurfaceStyle.applyContent(root, adaptive(), true);
        assertEquals(Color.WHITE, label.getCurrentTextColor());
        assertCenter(root, ControlCenterSurface.HIGHLIGHT_GLASS.color);

        changeTheme(root, true);
        root.getViewTreeObserver().dispatchOnPreDraw();
        assertEquals(Color.WHITE, label.getCurrentTextColor());
        assertCenter(root, ControlCenterSurface.HIGHLIGHT_GLASS.colorFor(root.getContext()));
        changeTheme(root, false);
        root.getViewTreeObserver().dispatchOnPreDraw();
        assertEquals(Color.WHITE, label.getCurrentTextColor());
        assertCenter(root, ControlCenterSurface.HIGHLIGHT_GLASS.color);

        SystemSurfaceStyle.restore(root);
        SystemSurfaceStyle.applyContent(root, adaptive(), false);
        assertSame(original, root.getBackground());
        assertEquals(Color.BLUE, label.getCurrentTextColor());
        changeTheme(root, true);
        root.getViewTreeObserver().dispatchOnPreDraw();
        assertEquals("Restored content must no longer be recolored", Color.BLUE, label.getCurrentTextColor());
    }

    @Test public void groupLabelsAndPowerActionsFollowThemeWithoutReplacingTheirViews() {
        Context context = context(false);
        ControlCenterGroupEntry group = new ControlCenterGroupEntry(context, new View(context),
                true, false, () -> new String[] {"WLAN", "已关闭"});
        group.applySurface(ControlCenterSurface.HIGHLIGHT_GLASS);
        TextView title = (TextView) group.getChildAt(1);
        assertEquals(Color.WHITE, title.getCurrentTextColor());
        changeTheme(group, true);
        assertEquals(Color.WHITE, title.getCurrentTextColor());

        PowerMenuSideSlider slider = new PowerMenuSideSlider(context, "重启", R.drawable.cc_icon_swap_vert,
                "关机", R.drawable.cc_icon_swap_vert, direction -> { });
        slider.applyAppearance(adaptive());
        ImageView icon = (ImageView) slider.getChildAt(1);
        assertEquals(Color.WHITE, icon.getImageTintList().getDefaultColor());
        changeTheme(slider, false);
        assertEquals(Color.WHITE, icon.getImageTintList().getDefaultColor());
        changeTheme(slider, true);
        assertEquals(Color.WHITE, icon.getImageTintList().getDefaultColor());
        SystemSurfaceStyle.restore(slider.getChildAt(0));
    }

    private static ControlCenterConfig adaptive() {
        return ControlCenterConfig.defaults().withEnabled(true).withSurface(ControlCenterSurface.HIGHLIGHT_GLASS);
    }

    private static Context context(boolean night) {
        Context app = RuntimeEnvironment.getApplication();
        Configuration configuration = new Configuration(app.getResources().getConfiguration());
        configuration.uiMode = (configuration.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                | (night ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
        return app.createConfigurationContext(configuration);
    }

    @SuppressWarnings("deprecation")
    private static void changeTheme(View view, boolean night) {
        Configuration configuration = new Configuration(view.getResources().getConfiguration());
        configuration.uiMode = (configuration.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                | (night ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
        view.getResources().updateConfiguration(configuration, view.getResources().getDisplayMetrics());
        view.dispatchConfigurationChanged(configuration);
    }

    private static ControlCenterCardView fiveG(Context context) {
        ControlCenterCardView card = new ControlCenterCardView(context);
        card.bind(new ControlCenterCardView.Model(ControlCenterComponentSpec.FIVE_G, "", "5G", null,
                false, false, false, false, ControlCenterLayoutPlan.Shape.CIRCLE, 12, 100));
        card.setSurface(ControlCenterSurface.HIGHLIGHT_GLASS);
        return card;
    }

    private static int surfaceColor(ControlCenterCardView card) {
        return ((GradientDrawable) card.getChildAt(0).getBackground()).getColor().getDefaultColor();
    }

    private static TextView fiveGText(ControlCenterCardView card) {
        return (TextView) ((ViewGroup) card.getChildAt(0)).getChildAt(0);
    }

    private static void assertCenter(View view, int expected) {
        Drawable background = view.getBackground();
        Bitmap bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888);
        background.setBounds(0, 0, 100, 100);
        background.draw(new Canvas(bitmap));
        int actual = bitmap.getPixel(50, 50);
        assertEquals(Color.alpha(expected), Color.alpha(actual));
        assertEquals(Color.red(expected), Color.red(actual), 1);
        assertEquals(Color.green(expected), Color.green(actual), 1);
        assertEquals(Color.blue(expected), Color.blue(actual), 1);
        bitmap.recycle();
    }

    private static Bitmap render(View view, int width, int height) {
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        return bitmap;
    }

    private static int centerOver(View view, int wallpaper) {
        view.measure(View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, 100, 100);
        Bitmap bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888);
        try {
            bitmap.eraseColor(wallpaper);
            view.draw(new Canvas(bitmap));
            return bitmap.getPixel(50, 50);
        } finally { bitmap.recycle(); }
    }

    public static final class MediaPlayerPanel extends FrameLayout {
        MediaPlayerPanel(Context context) { super(context); }
    }
}
