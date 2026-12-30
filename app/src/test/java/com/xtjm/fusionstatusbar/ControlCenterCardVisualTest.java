package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w440dp-h960dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ControlCenterCardVisualTest {
    private final Context context = RuntimeEnvironment.getApplication();

    @Test public void referenceCompositionRendersAtTwoWidthsWithoutChangingItsItems() throws Exception {
        ArrayList<ControlCenterGridEditor.Cell> cells = new ArrayList<>();
        cells.add(cell("wifi", "WLAN", 0, 0, 2, 1, ControlCenterCardStyle.SOFT));
        cells.add(cell("cell", "中国联通", 2, 0, 2, 1, ControlCenterCardStyle.SOFT));
        cells.add(cell(ControlCenterComponentSpec.MEDIA, "音乐", 0, 1, 2, 2, ControlCenterCardStyle.SOFT));
        cells.add(cell(ControlCenterComponentSpec.BRIGHTNESS, "亮度", 2, 1, 1, 2, ControlCenterCardStyle.SOFT));
        cells.add(cell(ControlCenterComponentSpec.VOLUME, "音量", 3, 1, 1, 2, ControlCenterCardStyle.SOFT));
        cells.add(cell(ControlCenterComponentSpec.DEVICE_CENTER, "融合设备中心", 0, 3, 4, 1, ControlCenterCardStyle.SOFT));
        String[] specs = {"bt", "airplane", "mute", "flashlight", "screenshot", "batterysaver", "nfc", "rotation",
                "custom(com.miui.screenrecorder/.service.QuickService)", "cast", "hotspot", "search"};
        for (int i = 0; i < specs.length; i++) cells.add(cell(specs[i], "", i % 4, 4 + i / 4, 1, 1, ControlCenterCardStyle.CIRCLE));
        for (int width : new int[] {440, 360}) {
            ControlCenterGridEditor editor = editor(cells);
            FrameLayout root = root(editor);
            Bitmap bitmap = render(root, width);
            assertEquals(18, editor.getChildCount());
            assertOpaqueAndNonblank(bitmap);
            View media = editor.getChildAt(2), brightness = editor.getChildAt(3), volume = editor.getChildAt(4);
            assertEquals(media.getHeight(), brightness.getHeight());
            assertEquals(brightness.getHeight(), volume.getHeight());
            int sampleX = root.getPaddingLeft() + brightness.getLeft() + brightness.getWidth() / 2;
            int sampleY = root.getPaddingTop() + brightness.getTop() + brightness.getHeight() / 2;
            assertTrue(Color.red(bitmap.getPixel(sampleX, sampleY)) > 240);
            sampleX = root.getPaddingLeft() + volume.getLeft() + volume.getWidth() / 2;
            assertTrue(Color.red(bitmap.getPixel(sampleX, sampleY)) < 80);
            export(bitmap, "reference-" + width);
        }
    }

    @Test public void allPresetsHaveRenderableDistinctOutlines() throws Exception {
        ArrayList<ControlCenterGridEditor.Cell> cells = new ArrayList<>();
        for (ControlCenterCardStyle style : ControlCenterCardStyle.values()) {
            if (style == ControlCenterCardStyle.CUSTOM) continue;
            int index = style.ordinal();
            cells.add(cell("style-" + index, style.label, index % 2 * 2, index / 2, 2, 1, style));
        }
        Bitmap bitmap = render(root(editor(cells)), 440);
        assertOpaqueAndNonblank(bitmap);
        export(bitmap, "style-presets");
    }

    @Test public void largeAndCompactLabelsStaySeparateFromTheirIconsAtSmallWidths() {
        for (int mode : new int[] {ControlCenterPreviewTile.MODE_COMPACT, ControlCenterPreviewTile.MODE_LARGE}) {
            for (int scale : new int[] {70, 100, 130}) {
                ControlCenterPreviewTile tile = new ControlCenterPreviewTile(context, "cell", "中国联通移动网络",
                        "已开启", mode, true, 24, scale, false);
                tile.measure(View.MeasureSpec.makeMeasureSpec(mode == ControlCenterPreviewTile.MODE_LARGE ? 140 : 80,
                                View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(72, View.MeasureSpec.EXACTLY));
                tile.layout(0, 0, tile.getMeasuredWidth(), tile.getMeasuredHeight());
                LinearLayout row = (LinearLayout) tile.getChildAt(0);
                LinearLayout labels = (LinearLayout) row.getChildAt(1);
                assertTrue(row.getChildAt(0).getRight() <= labels.getLeft());
                assertTrue(labels.getRight() <= row.getWidth());
                for (int i = 0; i < labels.getChildCount(); i++) {
                    TextView text = (TextView) labels.getChildAt(i);
                    assertEquals(1, text.getMaxLines());
                    assertTrue(text.getBottom() <= labels.getHeight());
                }
            }
        }
    }

    @Test public void keyIconsAreDistinctPackagedAssetsAndKeepStateColors() {
        java.util.Set<Integer> resources = new java.util.HashSet<>();
        for (String spec : Arrays.asList("wifi", "bt", "cell", "mute", "flashlight", "screenshot", "screenrecord", "rotation")) {
            int id = ControlCenterIcons.resource(spec);
            assertTrue(resources.add(id));
            Bitmap bitmap = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888);
            ControlCenterIcons.draw(new Canvas(bitmap), ControlCenterIcons.load(context, id, Color.WHITE), 24, 24, 40);
            int painted = 0;
            for (int y = 0; y < 48; y++) for (int x = 0; x < 48; x++) if (Color.alpha(bitmap.getPixel(x, y)) > 0) painted++;
            assertTrue(spec, painted > 50);
            bitmap.recycle();
        }
        assertEquals(ControlCenterIcons.resource("screenrecord"), ControlCenterIcons.resource(
                "custom(com.miui.screenrecorder/.service.QuickService)"));
        assertEquals(Color.rgb(36, 200, 66), ControlCenterIcons.color("cell", true));
        assertEquals(Color.rgb(255, 79, 70), ControlCenterIcons.color("mute", true));
        assertEquals(Color.rgb(248, 249, 251), ControlCenterIcons.color("mute", false));
    }

    @Test @Config(qualifiers = "zh-rCN-w440dp-h960dp-mdpi")
    public void pickerAndMenuRenderInLightAndDarkPalettesWithoutEditingOnOpen() throws Exception {
        ControlCenterLayoutPlan.Item item = ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 2, 1)
                .withShape(ControlCenterLayoutPlan.Shape.RECTANGLE, 17);
        for (boolean dark : new boolean[] {false, true}) {
            int text = dark ? Color.WHITE : Color.rgb(32, 33, 36);
            int background = dark ? Color.rgb(28, 29, 31) : Color.WHITE;
            ControlCenterCardStylePicker picker = new ControlCenterCardStylePicker(context, item, text, background,
                    proposed -> { fail("Opening styles cannot change the draft"); return proposed; });
            LinearLayout panel = new LinearLayout(context);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setBackgroundColor(background);
            panel.setPadding(16, 16, 16, 16);
            panel.addView(picker, new LinearLayout.LayoutParams(-1, -2));
            SettingsChoiceSelector selector = (SettingsChoiceSelector) picker.getChildAt(1);
            assertEquals(ControlCenterCardStyle.CUSTOM.ordinal(), selector.selectedIndex());
            selector.performClick();
            assertFalse(selector.optionView(ControlCenterCardStyle.CUSTOM.ordinal()).isEnabled());
            for (int i = 0; i < 7; i++) {
                ViewGroup row = (ViewGroup) selector.optionView(i);
                TextView label = null;
                for (int child = 0; child < row.getChildCount(); child++) {
                    if (row.getChildAt(child) instanceof TextView
                            && ((TextView) row.getChildAt(child)).getText().toString().equals(
                                    ControlCenterCardStyle.values()[i].label)) {
                        label = (TextView) row.getChildAt(child); break;
                    }
                }
                assertNotNull(label);
                assertEquals(text, label.getCurrentTextColor());
            }
            export(render(panel, 320), dark ? "picker-dark" : "picker-light");
        }
    }

    @Test public void capturedStateOverridesSampleTilesAndSliderFill() throws Exception {
        Bitmap icon = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        new Canvas(icon).drawColor(Color.BLUE);
        ControlCenterCapturedStyle wifi = new ControlCenterCapturedStyle(ControlCenterLayoutPlan.Shape.RECTANGLE,
                28, 2, "Native WLAN", "Connected", -1, icon);
        ControlCenterCapturedStyle bluetooth = new ControlCenterCapturedStyle(ControlCenterLayoutPlan.Shape.CIRCLE,
                0, 1, "Bluetooth", "Off", -1, null);
        ControlCenterCapturedStyle slider = new ControlCenterCapturedStyle(ControlCenterLayoutPlan.Shape.RECTANGLE,
                24, -1, "", "", 0.9f, null);
        ArrayList<ControlCenterGridEditor.Cell> cells = new ArrayList<>();
        cells.add(cell("wifi", "WLAN", 0, 0, 2, 1, ControlCenterCardStyle.SOFT).withCapturedStyles(wifi, null));
        cells.add(cell("bt", "Bluetooth", 2, 0, 1, 1, ControlCenterCardStyle.CIRCLE).withCapturedStyles(bluetooth, null));
        cells.add(cell(ControlCenterComponentSpec.VOLUME, "Volume", 3, 0, 1, 2,
                ControlCenterCardStyle.SOFT).withCapturedStyles(slider, null));
        ControlCenterGridEditor editor = editor(cells);
        Bitmap bitmap = render(root(editor), 440);
        assertEquals(ControlCenterCardView.ACTIVE_SURFACE, surfaceColor(editor.getChildAt(0)));
        assertEquals(ControlCenterCardView.INACTIVE_SURFACE, surfaceColor(editor.getChildAt(1)));
        assertTrue(containsText(editor, "Native WLAN"));
        assertTrue(containsText(editor, "Connected"));
        View volume = editor.getChildAt(2);
        assertTrue(Color.red(bitmap.getPixel(24 + volume.getLeft() + volume.getWidth() / 2,
                24 + volume.getTop() + volume.getHeight() / 2)) > 240);
        export(bitmap, "captured-state");
    }

    @Test public void highlightForegroundFollowsTheSettingsCardAndWallpaperWithoutRebinding() {
        var cells = new ArrayList<ControlCenterGridEditor.Cell>();
        cells.add(cell("airplane", "", 0, 0, 1, 1, ControlCenterCardStyle.CIRCLE));
        cells.add(cell("flashlight", "Flashlight", 1, 0, 2, 1, ControlCenterCardStyle.SOFT));
        cells.add(cell(ControlCenterComponentSpec.MEDIA, "Music", 0, 1, 2, 2, ControlCenterCardStyle.SOFT));
        cells.add(cell(ControlCenterComponentSpec.DEVICE_CENTER, "Device center", 0, 3, 4, 1, ControlCenterCardStyle.SOFT));
        var editor = editor(cells);
        FrameLayout page = root(editor);
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        page.setBackground(background);
        editor.setSurface(ControlCenterSurface.HIGHLIGHT_GLASS);
        Bitmap light = render(page, 440);
        View original = editor.getChildAt(0);
        assertInk(light, original, false, .20f, .80f);
        assertInk(light, editor.getChildAt(1), false, .20f, .80f);
        assertInk(light, editor.getChildAt(2), false, .36f, .56f);
        assertInk(light, editor.getChildAt(3), false, .25f, .75f);

        page.setBackgroundResource(R.drawable.control_center_canvas_background);
        editor.setGlassBackdrop(page);
        Bitmap dark = render(page, 440);
        assertSame(original, editor.getChildAt(0));
        assertInk(dark, original, true, .20f, .80f);
        assertInk(dark, editor.getChildAt(2), true, .36f, .56f);
        assertInk(dark, editor.getChildAt(3), true, .25f, .75f);

        page.setBackgroundColor(Color.WHITE);
        editor.setGlassBackdrop(null);
        assertInk(render(page, 440), original, false, .20f, .80f);
        editor.setSurface(ControlCenterSurface.SOFT_GLASS);
        assertInk(render(page, 440), original, true, .20f, .80f);
        editor.setMaterialStrength(0, 0);
        assertInk(render(page, 440), original, false, .20f, .80f);
    }

    private void assertInk(Bitmap image, View host, boolean bright, float fromY, float toY) {
        int count = 0;
        for (int y = Math.round(host.getHeight() * fromY); y < host.getHeight() * toY; y++) {
            for (int x = host.getWidth() / 5; x < host.getWidth() * 4 / 5; x++) {
                int pixel = image.getPixel(24 + host.getLeft() + x, 24 + host.getTop() + y);
                if (bright ? Color.luminance(pixel) > .50f : Color.luminance(pixel) < .15f) count++;
            }
        }
        assertTrue(host.getTag() + " readable foreground pixels=" + count, count > 10);
    }

    @Test public void groupLabelsFollowContainerIndependentlyOfTheMemberIcon() {
        String spec = ControlCenterComponentSpec.FIVE_G;
        var data = ControlCenterGroupData.empty().add(spec)
                .edit(new ControlCenterGroupData.Member(spec, 0, 0, 12, 12, true));
        var group = ControlCenterLayoutPlan.Item.group("group:mobile", data, 0, 0, 2, 2);
        var cell = cell(group.id, "", 0, 0, 2, 2, ControlCenterCardStyle.SOFT)
                .withGroup(group, java.util.Map.of(), java.util.Map.of());
        var editor = editor(new ArrayList<>(java.util.List.of(cell)));
        FrameLayout page = root(editor);
        page.setBackgroundColor(Color.WHITE);
        editor.setSurface(ControlCenterSurface.HIGHLIGHT_GLASS);
        render(page, 440);
        var card = (ControlCenterCardView) ((ViewGroup) editor.getChildAt(0)).getChildAt(0);
        var contents = (ControlCenterGroupView) ((FrameLayout) card.getChildAt(0)).getChildAt(0);
        var entry = (ControlCenterGroupEntry) contents.getChildAt(0);
        var title = (TextView) entry.getChildAt(1);
        var status = (TextView) entry.getChildAt(2);
        assertTrue(Color.luminance(title.getCurrentTextColor()) < .1f);
        assertTrue(Color.luminance(status.getCurrentTextColor()) < .2f);
        page.setBackgroundColor(Color.BLACK);
        editor.refreshGlassTone();
        assertTrue(Color.luminance(title.getCurrentTextColor()) > .8f);
        assertTrue(Color.luminance(status.getCurrentTextColor()) > .3f);
    }

    @Test public void groupedFiveGShowsItsNameAndUsesCapturedStateWhenAvailable() {
        String spec = ControlCenterComponentSpec.FIVE_G;
        var data = ControlCenterGroupData.empty().add(spec)
                .edit(new ControlCenterGroupData.Member(spec, 0, 0, 12, 12, true));
        var group = ControlCenterLayoutPlan.Item.group("group:mobile", data, 0, 0, 2, 2);
        var card = new ControlCenterCardView(context);
        card.bindGroup(group, java.util.Map.of(), java.util.Map.of());
        assertTrue(containsText(card, "5G"));
        assertTrue(containsText(card, context.getString(R.string.ui_control_card_enabled)));
        var off = new ControlCenterCapturedStyle(ControlCenterLayoutPlan.Shape.CIRCLE, 0, 1, "", "", -1, null);
        card.bindGroup(group, java.util.Map.of(spec, off), java.util.Map.of());
        assertTrue(containsText(card, "5G"));
        assertTrue(containsText(card, context.getString(R.string.ui_control_card_disabled)));
    }

    @Test public void fiveGCanvasPreviewUsesTheRuntimeLabelAndEnabledFill() {
        ControlCenterCardView card = new ControlCenterCardView(context);
        card.bind(new ControlCenterCardView.Model(ControlCenterComponentSpec.FIVE_G, "",
                "5G", null, true, true, false, false,
                ControlCenterLayoutPlan.Shape.CIRCLE, 0, 100));

        View surface = ((FrameLayout) card.getChildAt(0)).getChildAt(0);
        assertTrue(surface instanceof TextView);
        assertEquals("5G", ((TextView) surface).getText());
        assertEquals(0xfff8f9fb, ((GradientDrawable) card.getChildAt(0).getBackground())
                .getColor().getDefaultColor());
        assertEquals(0xff3482f6, ((TextView) surface).getCurrentTextColor());
    }

    private ControlCenterConfig unified() {
        return ControlCenterConfig.defaults().withEnabled(true)
                .withSurface(ControlCenterSurface.HIGHLIGHT_GLASS).withUnifiedGlass(true);
    }

    private static ViewGroup surface(View host) {
        return (ViewGroup) ((ViewGroup) ((ViewGroup) host).getChildAt(0)).getChildAt(0);
    }

    @Test public void unifiedControlsRetintExistingTilesAndRestoreOriginalStateFills() {
        var settings = unified();
        var editor = editor(new ArrayList<>(java.util.List.of(
                cell("cell", "Mobile", 0, 0, 2, 1, ControlCenterCardStyle.SOFT),
                cell("airplane", "", 2, 0, 1, 1, ControlCenterCardStyle.CIRCLE),
                cell(ControlCenterComponentSpec.FIVE_G, "", 3, 0, 1, 1, ControlCenterCardStyle.CIRCLE))));
        editor.setSurface(settings.surface);
        View mobile = editor.getChildAt(0), airplane = editor.getChildAt(1), fiveG = editor.getChildAt(2);
        assertEquals(ControlCenterCardView.ACTIVE_SURFACE, surfaceColor(mobile));
        editor.setGlassOptions(settings);
        assertEquals(ControlCenterUnifiedGlass.base(context, settings), surfaceColor(airplane));
        assertEquals(ControlCenterUnifiedGlass.body(context, settings, true,
                ControlCenterUnifiedGlass.accent("cell")), surfaceColor(mobile));
        assertNotEquals(surfaceColor(mobile), surfaceColor(fiveG));
        assertTrue(Color.alpha(surfaceColor(fiveG)) < 96);
        editor.setGlassOptions(settings.withGlassLevels(10, 0, 100));
        assertEquals(surfaceColor(airplane), surfaceColor(fiveG));
        assertEquals(surfaceColor(airplane), surfaceColor(mobile));
        editor.setGlassOptions(settings.withGlassLevels(0, 0, 0));
        assertEquals(0, Color.alpha(surfaceColor(airplane)));
        assertEquals(0, Color.alpha(surfaceColor(mobile)));
        editor.setSurface(ControlCenterSurface.SOFT_GLASS);
        assertEquals(ControlCenterSurface.SOFT_GLASS.color, surfaceColor(airplane));
        editor.setSurface(settings.surface);
        editor.setGlassOptions(settings.withUnifiedGlass(false));
        assertSame(mobile, editor.getChildAt(0));
        assertEquals(ControlCenterCardView.ACTIVE_SURFACE, surfaceColor(mobile));
        assertEquals(ControlCenterCardView.ACTIVE_SURFACE, surfaceColor(fiveG));
    }

    @Test public void unifiedSliderHasTranslucentProgressAndIndependentEdge() {
        var settings = unified();
        var editor = editor(new ArrayList<>(java.util.List.of(
                cell(ControlCenterComponentSpec.BRIGHTNESS, "", 0, 0, 1, 2, ControlCenterCardStyle.CAPSULE))));
        editor.setSurface(settings.surface);
        editor.setGlassOptions(settings.withGlassLevels(10, 12, 0));
        render(root(editor), 440).recycle();
        ViewGroup content = surface(editor.getChildAt(0));
        int x = content.getWidth() / 2, y = content.getHeight() / 2;
        Bitmap bitmap = Bitmap.createBitmap(content.getWidth(), content.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        try {
            int previousEdge = -1;
            int progress = Color.TRANSPARENT;
            for (int amount : new int[]{0, 100, 200}) {
                editor.setGlassOptions(settings.withGlassLevels(10, 12, amount));
                bitmap.eraseColor(Color.TRANSPARENT);
                content.draw(canvas);
                int edge = Color.alpha(bitmap.getPixel(x, 0));
                int body = Color.alpha(bitmap.getPixel(x, 12));
                assertEquals(26, body, 1);
                assertTrue("Increasing edge strength must affect only the rim", edge > previousEdge);
                previousEdge = edge;
                if (amount == 0) progress = bitmap.getPixel(x, y);
                assertEquals(progress, bitmap.getPixel(x, y));
                assertTrue(Color.alpha(progress) > body && Color.alpha(progress) < 255);
            }
            editor.setGlassOptions(settings.withUnifiedGlass(false));
            bitmap.eraseColor(Color.TRANSPARENT);
            content.draw(canvas);
            assertEquals(ControlCenterCardView.ACTIVE_SURFACE, bitmap.getPixel(x, y));
        } finally { bitmap.recycle(); }
    }

    @Test public void unifiedPairRetainsDistinctActiveAndInactiveMemberBodies() {
        var card = new ControlCenterCardView(context);
        card.bind(new ControlCenterCardView.Model("cell", "bt", "Mobile data", "Bluetooth",
                true, true, false, false, ControlCenterLayoutPlan.Shape.RECTANGLE, 24, 100));
        var settings = unified();
        card.setSurface(settings.surface);
        card.setGlassOptions(settings);
        var pair = (LinearLayout) ((ViewGroup) card.getChildAt(0)).getChildAt(0);
        GradientDrawable active = (GradientDrawable) pair.getChildAt(0).getBackground();
        GradientDrawable inactive = (GradientDrawable) pair.getChildAt(1).getBackground();
        assertEquals(ControlCenterUnifiedGlass.body(context, settings, true,
                ControlCenterUnifiedGlass.accent("cell")), active.getColor().getDefaultColor());
        assertEquals(ControlCenterUnifiedGlass.base(context, settings), inactive.getColor().getDefaultColor());
        card.setGlassOptions(settings.withUnifiedGlass(false));
        assertEquals(ControlCenterCardView.ACTIVE_SURFACE, active.getColor().getDefaultColor());
        assertEquals(ControlCenterSurface.HIGHLIGHT_GLASS.colorFor(context), inactive.getColor().getDefaultColor());
    }

    @Test @Config(qualifiers = "zh-rCN-w440dp-h960dp-mdpi")
    public void unifiedGroupSharesItsTintWithIndependentTilesAndKeepsCutoutsClear() throws Exception {
        var settings = unified();
        var cells = new ArrayList<ControlCenterGridEditor.Cell>();
        var active = new ControlCenterCapturedStyle(ControlCenterLayoutPlan.Shape.CIRCLE, 0, 2, "", "", -1, null);
        cells.add(cell("wifi", "WLAN", 0, 0, 2, 1, ControlCenterCardStyle.SOFT).withCapturedStyles(active, null));
        cells.add(cell("cell", "移动数据", 2, 0, 2, 1, ControlCenterCardStyle.SOFT));
        cells.add(cell(ControlCenterComponentSpec.BRIGHTNESS, "亮度", 0, 1, 1, 2, ControlCenterCardStyle.CAPSULE));
        cells.add(cell(ControlCenterComponentSpec.MEDIA, "音乐", 1, 1, 2, 2, ControlCenterCardStyle.SOFT));
        cells.add(cell(ControlCenterComponentSpec.VOLUME, "音量", 3, 1, 1, 2, ControlCenterCardStyle.CAPSULE));
        var data = ControlCenterGroupData.empty().arrange(ControlCenterGroupData.Arrangement.GRID)
                .add(ControlCenterComponentSpec.FIVE_G).add("hotspot").add("cast").add("gps").add("wirelesspower");
        var group = ControlCenterLayoutPlan.Item.group("group:network", data, 0, 3, 4, 2)
                .withFootprint(4, 2, 0x1ccL).withShape(ControlCenterLayoutPlan.Shape.RECTANGLE, 24)
                .withInnerCornerRadius(34);
        cells.add(cell(group.id, "", 0, 3, 4, 2, ControlCenterCardStyle.CLASSIC)
                .withGroup(group, java.util.Map.of("gps", active), java.util.Map.of()));
        cells.add(cell("bt", "蓝牙", 0, 3, 2, 1, ControlCenterCardStyle.CLASSIC));
        cells.add(cell("airplane", "", 3, 4, 1, 1, ControlCenterCardStyle.CLASSIC));
        cells.add(cell("autobrightness", "", 0, 5, 1, 1, ControlCenterCardStyle.CIRCLE).withCapturedStyles(active, null));
        cells.add(cell("night", "", 1, 5, 1, 1, ControlCenterCardStyle.CIRCLE));
        cells.add(cell("papermode", "", 2, 5, 1, 1, ControlCenterCardStyle.CIRCLE));
        cells.add(cell("screenrecord", "", 3, 5, 1, 1, ControlCenterCardStyle.CIRCLE));
        cells.add(cell(ControlCenterComponentSpec.DEVICE_CENTER, "融合设备中心", 0, 6, 4, 1, ControlCenterCardStyle.SOFT));
        var editor = editor(cells);
        var page = root(editor);
        editor.setGeometry(10, 24);
        editor.setSurface(settings.surface);
        editor.setGlassOptions(settings);
        int body = ControlCenterUnifiedGlass.base(context, settings);
        for (boolean light : new boolean[]{true, false}) {
            GradientDrawable backdrop = new GradientDrawable(GradientDrawable.Orientation.TL_BR, light
                    ? new int[]{0xffb4cbea, 0xfff5ece4, 0xff9abfcb}
                    : new int[]{0xff283954, 0xff55506b, 0xff123d42});
            page.setBackground(backdrop);
            editor.setGlassBackdrop(light ? null : page);
            editor.refreshGlassTone();
            Bitmap bitmap = render(page, 440);
            assertOpaqueAndNonblank(bitmap);
            assertInk(bitmap, editor.getChildAt(0), !light, .18f, .82f);
            assertInk(bitmap, editor.getChildAt(7), !light, .20f, .80f);
            View groupHost = editor.getChildAt(5);
            View first = ((ViewGroup) surface(groupHost).getChildAt(0)).getChildAt(0);
            int x = page.getPaddingLeft() + groupHost.getLeft() + first.getLeft() + first.getWidth() / 2;
            int y = page.getPaddingTop() + groupHost.getTop() + first.getTop() + first.getHeight() / 2;
            int plate = bitmap.getPixel(x, y - 16);
            double contrast = 1;
            for (int i = -12; i <= 12; i++) for (int j = -9; j <= 9; j++) {
                int pixel = bitmap.getPixel(x + i, y + j);
                if (Color.blue(pixel) > Color.red(pixel) + 40)
                    contrast = Math.max(contrast, androidx.core.graphics.ColorUtils.calculateContrast(pixel, plate));
            }
            assertTrue("5G must retain a legible blue glyph on its own tinted plate: " + contrast,
                    contrast >= 3.0);
            export(bitmap, light ? "unified-highlight-light" : "unified-highlight-dark");
        }
        for (int index : new int[]{2, 3, 4, 7, 9, 10, 11, 12}) assertEquals(body, surfaceColor(editor.getChildAt(index)));
        ViewGroup frame = surface(editor.getChildAt(5));
        var container = (ControlCenterGroupView) frame.getChildAt(0);
        assertEquals(Color.TRANSPARENT, surfaceColor(editor.getChildAt(5)));
        assertEquals(body, ((GradientDrawable) container.getBackground()).getColor().getDefaultColor());
        container.visitMemberViews((spec, icon) -> {
            int expected = spec.equals("gps") || spec.equals(ControlCenterComponentSpec.FIVE_G)
                    ? surfaceColor(editor.getChildAt(0)) : body;
            assertEquals(spec, expected, ((GradientDrawable) icon.getBackground()).getColor().getDefaultColor());
        });
        Bitmap layer = Bitmap.createBitmap(frame.getWidth(), frame.getHeight(), Bitmap.Config.ARGB_8888);
        try {
            frame.draw(new Canvas(layer));
            assertEquals(Color.TRANSPARENT, layer.getPixel(frame.getWidth() / 4, frame.getHeight() / 4));
            assertEquals(Color.TRANSPARENT, layer.getPixel(frame.getWidth() * 7 / 8, frame.getHeight() * 3 / 4));
        } finally { layer.recycle(); }
    }

    private int surfaceColor(View host) {
        ViewGroup renderer = (ViewGroup) ((ViewGroup) host).getChildAt(0);
        return ((android.graphics.drawable.GradientDrawable) renderer.getChildAt(0).getBackground()).getColor().getDefaultColor();
    }

    @Test public void nativeFixedSizeLayersRemainCompleteInTheRenderedCanvas() throws Exception {
        ArrayList<ControlCenterGridEditor.Cell> cells = new ArrayList<>();
        String[] specs = {"wifi", "cell", "bt", "airplane", "mute", "flashlight", "screenshot", "batterysaver"};
        for (int i = 0; i < specs.length; i++) {
            boolean active = i == 0 || i == 4;
            android.graphics.drawable.Drawable glyph = ControlCenterIcons.load(context,
                    ControlCenterIcons.resource(specs[i]), ControlCenterIcons.color(specs[i], active));
            android.graphics.drawable.LayerDrawable layers = new android.graphics.drawable.LayerDrawable(
                    new android.graphics.drawable.Drawable[] {new android.graphics.drawable.ColorDrawable(Color.MAGENTA), glyph});
            layers.setLayerSize(1, 192, 192);
            layers.setLayerGravity(1, android.view.Gravity.CENTER);
            android.widget.ImageView image = new android.widget.ImageView(context);
            image.setImageDrawable(layers);
            layers.setBounds(0, 0, 256, 256);
            FrameLayout nativeView = new FrameLayout(context);
            nativeView.addView(image);
            ControlCenterCapturedStyle captured = ControlCenterStyleSampler.read(nativeView, specs[i]);
            assertNotNull(specs[i], captured.icon);
            ControlCenterCapturedStyle style = new ControlCenterCapturedStyle(ControlCenterLayoutPlan.Shape.CIRCLE,
                    0, active ? 2 : 1, "", "", -1, captured.icon);
            cells.add(cell(specs[i], "", i % 4, i / 4, 1, 1, ControlCenterCardStyle.CIRCLE)
                    .withCapturedStyles(style, null));
        }
        for (int width : new int[] {360, 440}) {
            ControlCenterGridEditor editor = editor(cells);
            Bitmap bitmap = render(root(editor), width);
            assertOpaqueAndNonblank(bitmap);
            assertTrue(editor.getChildAt(1).getLeft() - editor.getChildAt(0).getRight() >= 14);
            export(bitmap, "native-layer-icons-" + width);
        }
    }
    private boolean containsText(View view, String expected) {
        if (view instanceof TextView text && expected.contentEquals(text.getText())) return true;
        if (view instanceof ViewGroup group) for (int i = 0; i < group.getChildCount(); i++) {
            if (containsText(group.getChildAt(i), expected)) return true;
        }
        return false;
    }

    private ControlCenterGridEditor.Cell cell(String spec, String label, int x, int y, int w, int h, ControlCenterCardStyle style) {
        return new ControlCenterGridEditor.Cell(spec, spec, "", label, null, x, y, w, h, false,
                null, null, style.shape, style.radius, false, false, 0, 100);
    }
    private ControlCenterGridEditor editor(ArrayList<ControlCenterGridEditor.Cell> cells) {
        ControlCenterGridEditor editor = new ControlCenterGridEditor(context, new ControlCenterGridEditor.Listener() {
            @Override public void onItemClicked(String id) { }
            @Override public void onItemMoved(String id, int x, int y) { fail("Rendering cannot edit a draft"); }
        });
        editor.setGeometry(16, 24);
        editor.setCells(4, cells);
        return editor;
    }
    private FrameLayout root(ControlCenterGridEditor editor) {
        FrameLayout root = new FrameLayout(context);
        root.setBackgroundResource(R.drawable.control_center_canvas_background);
        root.setPadding(24, 24, 24, 24);
        root.addView(editor, new FrameLayout.LayoutParams(-1, -2));
        return root;
    }
    private Bitmap render(View view, int width) {
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        view.layout(0, 0, width, view.getMeasuredHeight());
        Bitmap bitmap = Bitmap.createBitmap(width, view.getHeight(), Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        return bitmap;
    }
    private void assertOpaqueAndNonblank(Bitmap bitmap) {
        int bright = 0;
        for (int y = 0; y < bitmap.getHeight(); y += 4) for (int x = 0; x < bitmap.getWidth(); x += 4) {
            int pixel = bitmap.getPixel(x, y);
            assertEquals(255, Color.alpha(pixel));
            if (Color.red(pixel) > 200) bright++;
        }
        assertTrue(bright > 20);
    }
    private void export(Bitmap bitmap, String name) throws Exception {
        File directory = new File("build/reports/control-center-styles");
        assertTrue(directory.isDirectory() || directory.mkdirs());
        try (FileOutputStream out = new FileOutputStream(new File(directory, name + ".png"))) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out));
        }
        bitmap.recycle();
    }
}
