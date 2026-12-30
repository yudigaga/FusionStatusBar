package com.xtjm.fusionstatusbar;

import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.HardwareRenderer;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RenderNode;
import android.graphics.drawable.BitmapDrawable;
import android.hardware.HardwareBuffer;
import android.media.ImageReader;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.FrameLayout;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.Map;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ControlCenterLiquidGlassTest {
    private static final int DARK = 0xff0c2036, LIGHT = 0xffe2ca74;
    private FrameLayout panel;
    private View card;
    private final ControlCenterLiquidGlass lens = new ControlCenterLiquidGlass();
    private final Bitmap source = Bitmap.createBitmap(240, 160, Bitmap.Config.ARGB_8888);
    private final RenderNode scene = new RenderNode("Glass test");
    private final HardwareRenderer renderer = new HardwareRenderer();
    private final ImageReader frames = ImageReader.newInstance(240, 160, PixelFormat.RGBA_8888, 2,
            HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE | HardwareBuffer.USAGE_GPU_COLOR_OUTPUT);
    private Bitmap output;

    @Before public void setup() {
        // The sampling coordinates below assume a 10 px optical band at mdpi.
        Configuration config = new Configuration();
        config.densityDpi = DisplayMetrics.DENSITY_DEFAULT;
        panel = new FrameLayout(InstrumentationRegistry.getInstrumentation().getTargetContext()
                .createConfigurationContext(config));
        card = new View(panel.getContext());
        panel.addView(card);
        panel.layout(0, 0, 240, 160);
        card.layout(24, 24, 184, 124);
        panel.setBackground(new BitmapDrawable(panel.getResources(), source));
        scene.setPosition(0, 0, 240, 160);
        renderer.setSurface(frames.getSurface());
        renderer.setContentRoot(scene);
    }

    @After public void release() {
        scene.discardDisplayList();
        renderer.destroy();
        frames.close();
    }

    private void stripe(int x, int y, int w, int h) {
        source.eraseColor(DARK);
        Paint paint = new Paint();
        paint.setColor(LIGHT);
        new Canvas(source).drawRect(x, y, x + w, y + h, paint);
    }

    private void render(ControlCenterSurface style, float strength, int radius) {
        render(style, strength, radius, null);
    }

    private void render(ControlCenterSurface style, float strength, int radius, Bitmap sampled) {
        Canvas canvas = scene.beginRecording();
        try {
            canvas.drawBitmap(source, 0, 0, null);
            if (sampled == null) lens.draw(canvas, panel, card, radius, style, strength, 1f, panel);
            else lens.drawSampled(canvas, panel, card, radius, style, strength, 1f, sampled);
        } finally { scene.endRecording(); }
        readFrame();
    }

    private void readFrame() {
        renderer.createRenderRequest().setWaitForPresent(true).syncAndDraw();
        try (var frame = frames.acquireNextImage()) {
            assertNotNull(frame);
            try (var buffer = frame.getHardwareBuffer()) {
                assertNotNull(buffer);
                Bitmap pixels = Bitmap.wrapHardwareBuffer(buffer, null);
                assertNotNull(pixels);
                output = pixels.copy(Bitmap.Config.ARGB_8888, false);
                pixels.recycle();
            }
        }
    }

    private void renderRim(ControlCenterSoftGlass.GlassDrawable glass, Rect bounds, float radius) {
        Canvas canvas = scene.beginRecording();
        try {
            canvas.drawColor(DARK);
            glass.drawRoundRect(canvas, bounds, radius);
        } finally { scene.endRecording(); }
        readFrame();
    }

    @Test public void unifiedEdgeLevelScalesTheHardwareRimAndLeavesTheBodyAlone() {
        Configuration config = new Configuration();
        config.densityDpi = DisplayMetrics.DENSITY_XXXHIGH;
        config.uiMode = Configuration.UI_MODE_NIGHT_NO;
        View owner = new View(panel.getContext().createConfigurationContext(config));
        var glass = new ControlCenterSoftGlass.GlassDrawable(owner);
        var settings = ControlCenterConfig.defaults().withEnabled(true)
                .withSurface(ControlCenterSurface.HIGHLIGHT_GLASS).withUnifiedGlass(true);
        Rect bounds = new Rect(10, 10, 230, 150);
        int previous = -1;
        for (int level : new int[]{0, 100, 200}) {
            int amount = ControlCenterUnifiedGlass.edge(settings.withGlassLevels(10, 12, level), 100);
            glass.configureBackground(owner, amount, settings.surface);
            renderRim(glass, bounds, 24f);
            int light = Color.green(output.getPixel(160, bounds.top));
            if (level == 0) assertEquals(DARK, output.getPixel(160, bounds.top));
            else assertTrue("Increasing rim strength must not wrap alpha", light > previous + 8);
            previous = light;
            assertEquals(DARK, output.getPixel(bounds.centerX(), bounds.centerY()));
            assertEquals(DARK, output.getPixel(160, bounds.top - 1));
        }
    }

    @Test public void highDensityGlassFadesContinuouslyInsideTheLiveNotificationBounds() {
        Configuration config = new Configuration();
        config.densityDpi = DisplayMetrics.DENSITY_XXXHIGH;
        for (int mode : new int[]{Configuration.UI_MODE_NIGHT_NO, Configuration.UI_MODE_NIGHT_YES}) {
            config.uiMode = mode;
            View owner = new View(panel.getContext().createConfigurationContext(config));
            var glass = new ControlCenterSoftGlass.GlassDrawable(owner);
            glass.configureBackground(owner, 100, ControlCenterSurface.HIGHLIGHT_GLASS);
            for (Rect bounds : new Rect[]{new Rect(10, 10, 230, 150), new Rect(36, 12, 204, 140)}) {
                int x = bounds.left + bounds.width() / 4;
                renderRim(glass, bounds, 32f);
                int peak = Color.green(output.getPixel(x, bounds.top));
                assertTrue(peak > Color.green(DARK) + 100);
                int previous = peak;
                int levels = 1;
                for (int i = 1; i < 18; i++) {
                    int value = Color.green(output.getPixel(x, bounds.top + i));
                    assertTrue("Brightness must decay towards the card body", value <= previous + 1);
                    if (i >= 4) assertTrue("A visible inner step would form a ring", previous - value <= 20);
                    if (value < previous) levels++;
                    previous = value;
                }
                assertTrue("The rim must spread the reflection across distinct levels", levels >= 11);
                assertEquals(DARK, output.getPixel(x, bounds.top - 1));
                assertEquals(DARK, output.getPixel(bounds.left + 1, bounds.top + 1));
                assertEquals(DARK, output.getPixel(x, bounds.top + 20));
                assertEquals(DARK, output.getPixel(bounds.centerX(), bounds.centerY()));
                glass.setAlpha(128);
                renderRim(glass, bounds, 32f);
                assertEquals((peak + Color.green(DARK)) / 2, Color.green(output.getPixel(x, bounds.top)), 2);
                glass.setAlpha(255);
                renderRim(glass, bounds, 0f);
                assertTrue(Color.green(output.getPixel(bounds.left + 1, bounds.top + 1)) > Color.green(DARK));
            }
        }
    }

    @Test public void concaveHighlightMatchesTheStraightCardEdgeAndLeavesTheSlotClear() {
        Configuration config = new Configuration();
        config.densityDpi = DisplayMetrics.DENSITY_XXXHIGH;
        config.uiMode = Configuration.UI_MODE_NIGHT_NO;
        var context = panel.getContext().createConfigurationContext(config);
        long footprint = ControlCenterFootprint.rectangle(3, 2) & ~ControlCenterFootprint.bit(1, 0);
        var item = ControlCenterLayoutPlan.Item.group("group:rim", ControlCenterGroupData.empty(), 0, 0, 3, 2)
                .withFootprint(3, 2, footprint).withShape(ControlCenterLayoutPlan.Shape.RECTANGLE, 5);
        var owner = new ControlCenterGroupView(context, item, member -> new View(context));
        owner.layout(0, 0, 240, 160);
        assertNotNull(owner.contour());
        var glass = new ControlCenterSoftGlass.GlassDrawable(owner);
        glass.configure(owner, 100, ControlCenterSurface.HIGHLIGHT_GLASS);
        renderRim(glass, new Rect(0, 0, 240, 160), 20f);
        int[] reference = new int[18];
        for (int i = 0; i < reference.length; i++) reference[i] = Color.green(output.getPixel(40, i));
        Canvas canvas = scene.beginRecording();
        try {
            canvas.drawColor(DARK);
            glass.draw(canvas);
        } finally { scene.endRecording(); }
        readFrame();
        for (int i = 0; i < reference.length; i++) {
            assertEquals("Matched rim at depth " + i, reference[i], Color.green(output.getPixel(40, i)), 4);
        }
        assertEquals(DARK, output.getPixel(120, 79));
        assertTrue(Color.green(output.getPixel(120, 80)) > Color.green(DARK) + 12);
        assertEquals(DARK, output.getPixel(120, 106));
    }

    @Test public void translucentWindowShadowsDoNotBecomeASecondGlassContour() {
        source.eraseColor(0xfff5f5f7);
        Bitmap shadow = Bitmap.createBitmap(240, 160, Bitmap.Config.ARGB_8888);
        try {
            for (int y = 0; y < 160; y++)
                for (int x = 0; x < 240; x++)
                    shadow.setPixel(x, y, Color.argb(12 + ((x * 7 + y * 11) % 18), 0, 0, 0));
            for (var style : new ControlCenterSurface[] {ControlCenterSurface.HIGHLIGHT_GLASS,
                    ControlCenterSurface.SOFT_GLASS, ControlCenterSurface.ADAPTIVE_GLASS}) {
                render(style, 200, 32, shadow);
                assertTrue(style + " must leave translucent shadow noise untouched", output.sameAs(source));
            }
        } finally { shadow.recycle(); }
    }

    @Test public void allThreeStylesMovePixelsInwardAtTheRimAndLeaveTheCenterAndCornersAlone() {
        for (var style : new ControlCenterSurface[] {ControlCenterSurface.SOFT_GLASS,
                ControlCenterSurface.HIGHLIGHT_GLASS, ControlCenterSurface.ADAPTIVE_GLASS}) {
            for (int radius : new int[] {0, 24, 50}) {
                stripe(0, 28, 240, 10);
                render(style, 100, radius);
                assertEquals("A displaced stripe must appear at the upper rim of " + style,
                        LIGHT, output.getPixel(104, 25));
                assertEquals(DARK, source.getPixel(104, 25));
                assertEquals(DARK, output.getPixel(104, 23));
                if (radius > 0) assertEquals(DARK, output.getPixel(25, 25));
                for (int y = 49; y < 99; y++)
                    for (int x = 49; x < 159; x++)
                        assertEquals(source.getPixel(x, y), output.getPixel(x, y));
                stripe(28, 0, 10, 160);
                render(style, 100, radius);
                assertEquals(LIGHT, output.getPixel(25, 74));
                assertEquals(DARK, output.getPixel(104, 25));
            }
        }
    }

    @Test public void refractionPercentScalesOnlyTheRimAndRestoresTheSamePixelsAtOneHundred() {
        int[] gradient = new int[240 * 160];
        for (int y = 0; y < 160; y++) {
            for (int x = 0; x < 240; x++) {
                // Encode both sampling coordinates with nine channel levels per pixel.
                gradient[y * 240 + x] = Color.rgb(((x - 24) * 9) & 255, ((y - 24) * 9) & 255, 80);
            }
        }
        source.setPixels(gradient, 0, 240, 0, 0, 240, 160);
        int[] actual = new int[gradient.length];
        for (var style : new ControlCenterSurface[] {ControlCenterSurface.SOFT_GLASS,
                ControlCenterSurface.HIGHLIGHT_GLASS, ControlCenterSurface.ADAPTIVE_GLASS}) {
            render(style, 100, 24);
            Bitmap normal = output;
            int bend = Color.green(normal.getPixel(104, 25)) - Color.green(source.getPixel(104, 25));
            assertTrue(style + " must sample further inside the card", bend > 10);
            for (int percent : new int[] {0, 50, 100, 200, 100}) {
                render(style, ControlCenterLiquidGlass.strength(100, percent), 24, source);
                if (percent == 0) assertTrue(source.sameAs(output));
                if (percent == 100) assertTrue(normal.sameAs(output));
                float expected = bend * percent / 100f;
                assertEquals(expected, Color.green(output.getPixel(104, 25))
                        - Color.green(source.getPixel(104, 25)), 2f);
                assertEquals(expected, Color.red(output.getPixel(25, 74))
                        - Color.red(source.getPixel(25, 74)), 2f);
                output.getPixels(actual, 0, 240, 0, 0, 240, 160);
                for (int y = 0; y < 160; y++) {
                    for (int x = 0; x < 240; x++) {
                        if (actual[y * 240 + x] == gradient[y * 240 + x]) continue;
                        // The card is a 112 x 52 core expanded by its 24 px corner radius.
                        double dx = Math.max(0, Math.abs(x + .5 - 104) - 56);
                        double dy = Math.max(0, Math.abs(y + .5 - 74) - 26);
                        double distance = Math.hypot(dx, dy);
                        assertTrue("Only the 10 px inner rim may change", distance > 14 && distance < 24);
                    }
                }
            }
            render(style, ControlCenterLiquidGlass.strength(50, 200), 24);
            assertTrue(normal.sameAs(output));
        }
    }

    @Test public void sampledGlassBendsPixelsAlongTheGroupsInnerWallButNotInItsHole() {
        var ring = ControlCenterLayoutPlan.Item.group("group:ring", ControlCenterGroupData.empty(), 0, 0, 3, 3)
                .withFootprint(3, 3, ControlCenterFootprint.rectangle(3, 3) ^ ControlCenterFootprint.bit(1, 1));
        panel.removeView(card);
        card = new ControlCenterGroupView(panel.getContext(), ring, 14, 8, member -> new View(panel.getContext()));
        panel.addView(card);
        card.layout(24, 24, 184, 124);
        stripe(57, 0, 12, 160);
        // The inner wall is at x = 72. Its reflection samples toward the occupied cell on the left.
        render(ControlCenterSurface.SOFT_GLASS, 100, 14, source);
        assertTrue(Color.green(output.getPixel(70, 74)) > Color.green(DARK) + 10);
        assertEquals(source.getPixel(48, 74), output.getPixel(48, 74));
        for (int y = 60; y < 88; y++) {
            for (int x = 80; x < 128; x++) assertEquals(source.getPixel(x, y), output.getPixel(x, y));
        }
    }

    @Test public void zeroGapGroupKeepsItsEntireHoleClearAndRefractsInsideTheRoundedWalls() {
        var ring = ControlCenterLayoutPlan.Item.group("group:ring", ControlCenterGroupData.empty(), 0, 0, 3, 3)
                .withFootprint(3, 3, ControlCenterFootprint.rectangle(3, 3) ^ ControlCenterFootprint.bit(1, 1));
        panel.removeView(card);
        card = new ControlCenterGroupView(panel.getContext(), ring, 18, 0, member -> new View(panel.getContext()));
        panel.addView(card);
        card.layout(48, 17, 192, 143);
        int cellWidth = card.getWidth() / 3, cellHeight = card.getHeight() / 3;
        Rect hole = new Rect(card.getLeft() + cellWidth, card.getTop() + cellHeight,
                card.getRight() - cellWidth, card.getBottom() - cellHeight);

        // Record the actual card silhouette independently of the lens and its distance field.
        card.setBackgroundColor(Color.WHITE);
        Canvas canvas = scene.beginRecording();
        try {
            canvas.drawColor(Color.BLACK);
            canvas.translate(card.getLeft(), card.getTop());
            card.draw(canvas);
        } finally { scene.endRecording(); }
        readFrame();
        int[] body = new int[240 * 160], gradient = new int[body.length], actual = new int[body.length];
        output.getPixels(body, 0, 240, 0, 0, 240, 160);
        output.recycle();
        for (int y = 0; y < 160; y++)
            for (int x = 0; x < 240; x++) gradient[y * 240 + x] = Color.rgb((x * 11) & 255, (y * 11) & 255, 80);
        source.setPixels(gradient, 0, 240, 0, 0, 240, 160);
        render(ControlCenterSurface.SOFT_GLASS, 100, 18, source);
        output.getPixels(actual, 0, 240, 0, 0, 240, 160);

        boolean wall = false;
        boolean[] curved = new boolean[4], refracted = new boolean[4];
        for (int y = 0; y < 160; y++) {
            for (int x = 0; x < 240; x++) {
                int i = y * 240 + x;
                if (hole.contains(x, y)) assertEquals("Card intrudes into the empty cell", Color.BLACK, body[i]);
                if (body[i] == Color.BLACK) assertEquals("Refraction outside the card", gradient[i], actual[i]);
                if (hole.contains(x, y)) continue;
                boolean changed = actual[i] != gradient[i];
                if (y == hole.centerY() && x >= hole.left - cellWidth / 2 && x < hole.left) wall |= changed;
                int dx = Math.min(Math.abs(x - hole.left), Math.abs(x - hole.right));
                int dy = Math.min(Math.abs(y - hole.top), Math.abs(y - hole.bottom));
                if (dx >= cellWidth / 4 || dy >= cellHeight / 4) continue;
                int corner = (x < hole.centerX() ? 0 : 1) + (y < hole.centerY() ? 0 : 2);
                curved[corner] |= body[i] != Color.WHITE;
                refracted[corner] |= changed;
            }
        }
        assertTrue("The inner wall must bend the sampled gradient", wall);
        for (int corner = 0; corner < 4; corner++) {
            assertTrue("Rounded inner corner " + corner, curved[corner]);
            assertTrue("Refraction near inner corner " + corner, refracted[corner]);
        }
    }

    @Test public void manualInnerRadiusChangesOnlyTheInnerLensEvenAcrossANarrowGap() {
        var ring = ControlCenterLayoutPlan.Item.group("group:ring", ControlCenterGroupData.empty(), 0, 0, 3, 3)
                .withFootprint(3, 3, ControlCenterFootprint.rectangle(3, 3) ^ ControlCenterFootprint.bit(1, 1))
                .withShape(ControlCenterLayoutPlan.Shape.RECTANGLE, 12);
        int[] gradient = new int[240 * 160];
        for (int y = 0; y < 160; y++)
            for (int x = 0; x < 240; x++) gradient[y * 240 + x] = Color.rgb((x * 11) & 255, (y * 11) & 255, 80);
        source.setPixels(gradient, 0, 240, 0, 0, 240, 160);
        int[] previous = null;
        for (int radius : new int[]{0, 4, 18}) {
            panel.removeView(card);
            card = new ControlCenterGroupView(panel.getContext(), ring.withInnerCornerRadius(radius),
                    12, 1, member -> new View(panel.getContext()));
            panel.addView(card);
            card.layout(47, 16, 193, 144);
            render(ControlCenterSurface.SOFT_GLASS, 100, 12, source);
            int[] pixels = new int[gradient.length];
            output.getPixels(pixels, 0, 240, 0, 0, 240, 160);
            output.recycle();
            boolean changed = false;
            for (int y = 0; y < 160; y++) {
                for (int x = 0; x < 240; x++) {
                    int i = y * 240 + x;
                    // Three 48 × 42 cells per axis with one pixel between adjacent cells.
                    if (x >= 96 && x < 144 && y >= 59 && y < 101) assertEquals(gradient[i], pixels[i]);
                    if (previous == null) continue;
                    if (x < 64 || x >= 176 || y < 30 || y >= 130) assertEquals(previous[i], pixels[i]);
                    changed |= previous[i] != pixels[i];
                }
            }
            if (previous != null) assertTrue("Inner lens must update at " + radius + " dp", changed);
            previous = pixels;
        }
    }

    @Test public void changingOneCornerRefreshesTheCardAndItsLensWithoutMovingTheOtherCorners() {
        var rectangle = ControlCenterLayoutPlan.Item.group("group:corners", ControlCenterGroupData.empty(),
                0, 0, 3, 3).withShape(ControlCenterLayoutPlan.Shape.RECTANGLE, 12);
        var ring = rectangle.withFootprint(3, 3, ControlCenterFootprint.rectangle(3, 3)
                ^ ControlCenterFootprint.bit(1, 1)).withInnerCornerRadius(0);
        int[] gradient = new int[240 * 160];
        for (int y = 0; y < 160; y++)
            for (int x = 0; x < 240; x++) gradient[y * 240 + x] = Color.rgb((x * 11) & 255, (y * 11) & 255, 80);
        source.setPixels(gradient, 0, 240, 0, 0, 240, 160);
        for (var item : new ControlCenterLayoutPlan.Item[]{rectangle, ring}) {
            boolean inner = item == ring;
            int corner = inner ? ControlCenterCorners.key(1, 1, 2, true) : ControlCenterCorners.key(0, 0, 3, false);
            // The edited outer arc can cover a one-pixel antialias fringe above and left of the card.
            Rect affected = inner ? new Rect(62, 25, 128, 91) : new Rect(46, 15, 112, 81);
            int[] initialBody = null, initialLens = null;
            for (int radius : new int[]{0, inner ? 20 : 52}) {
                panel.removeView(card);
                card = new ControlCenterGroupView(panel.getContext(), item.withCornerRadii(Map.of(corner, radius)),
                        12, 1, member -> new View(panel.getContext()));
                panel.addView(card);
                card.layout(47, 16, 193, 144);
                card.setBackgroundColor(Color.WHITE);
                Canvas canvas = scene.beginRecording();
                try {
                    canvas.drawColor(Color.BLACK);
                    canvas.translate(card.getLeft(), card.getTop());
                    card.draw(canvas);
                } finally { scene.endRecording(); }
                readFrame();
                int[] body = new int[gradient.length], pixels = new int[gradient.length];
                output.getPixels(body, 0, 240, 0, 0, 240, 160);
                output.recycle();
                render(ControlCenterSurface.SOFT_GLASS, 100, 12, source);
                output.getPixels(pixels, 0, 240, 0, 0, 240, 160);
                output.recycle();
                boolean cut = false, bent = false;
                for (int y = 0; y < 160; y++) {
                    for (int x = 0; x < 240; x++) {
                        int i = y * 240 + x;
                        boolean inHole = inner && x >= 96 && x < 144 && y >= 59 && y < 101;
                        if (inHole) assertCornerPixel("hole", corner, radius, x, y, Color.BLACK, body[i], 0);
                        if (inHole || body[i] == Color.BLACK)
                            assertCornerPixel("clip", corner, radius, x, y, gradient[i], pixels[i], 0);
                        if (initialBody == null) continue;
                        if (!affected.contains(x, y)) {
                            assertCornerPixel("silhouette", corner, radius, x, y, initialBody[i], body[i], 0);
                            // Only the refracted color inside the unchanged silhouette can vary with GPU rounding.
                            if (body[i] != Color.BLACK)
                                assertCornerPixel("lens", corner, radius, x, y, initialLens[i], pixels[i], 2);
                        } else {
                            cut |= initialBody[i] == Color.WHITE && body[i] == Color.BLACK;
                            bent |= pixels[i] != gradient[i] && (Math.abs(Color.red(pixels[i]) - Color.red(initialLens[i])) > 2
                                    || Math.abs(Color.green(pixels[i]) - Color.green(initialLens[i])) > 2);
                        }
                    }
                }
                if (radius > 0) {
                    assertTrue("The selected corner must change its silhouette", cut);
                    assertTrue("The selected corner must refract along its new rim", bent);
                }
                initialBody = body;
                initialLens = pixels;
            }
        }
    }

    private static void assertCornerPixel(String layer, int corner, int radius, int x, int y,
            int expected, int actual, int rgbTolerance) {
        if (expected == actual) return;
        for (int shift = 24; shift >= 0; shift -= 8) {
            int before = (expected >>> shift) & 255, after = (actual >>> shift) & 255;
            int limit = shift == 24 ? 0 : rgbTolerance;
            if (Math.abs(before - after) > limit)
                fail(layer + " corner=" + corner + " radius=" + radius + " pixel=(" + x + "," + y
                        + ") channel=" + "ARGB".charAt(3 - shift / 8) + " expected=" + before
                        + " actual=" + after + " tolerance=" + limit);
        }
    }

    @Test public void zeroStrengthDisabledStylesAndFlatBackdropsStayUnchanged() {
        stripe(0, 28, 240, 10);
        render(ControlCenterSurface.HIGHLIGHT_GLASS, 0, 20);
        assertTrue(source.sameAs(output));
        render(ControlCenterSurface.CLEAR, 100, 20);
        assertTrue(source.sameAs(output));
        Bitmap software = source.copy(Bitmap.Config.ARGB_8888, true);
        lens.draw(new Canvas(software), panel, card, 20, ControlCenterSurface.HIGHLIGHT_GLASS, 100, 1f, panel);
        assertTrue(source.sameAs(software));
        render(ControlCenterSurface.HIGHLIGHT_GLASS, 100, 20);
        assertFalse(source.sameAs(output));
        panel.getBackground().setAlpha(0);
        render(ControlCenterSurface.HIGHLIGHT_GLASS, 100, 20);
        assertTrue(source.sameAs(output));
        panel.getBackground().setAlpha(255);
        source.eraseColor(DARK);
        render(ControlCenterSurface.HIGHLIGHT_GLASS, 100, 20);
        assertTrue(source.sameAs(output));
    }

    @Test public void halfSizeWindowSampleTracksAnOffsetPanelWithoutABackgroundDrawable() {
        FrameLayout window = new FrameLayout(panel.getContext());
        panel.setBackground(null);
        window.addView(panel);
        window.layout(0, 0, 320, 200);
        panel.layout(40, 20, 280, 180);
        card.layout(24, 24, 184, 124);
        stripe(0, 28, 240, 10);
        Bitmap sample = Bitmap.createBitmap(160, 100, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(sample);
        canvas.scale(.5f, .5f);
        canvas.drawBitmap(source, 40, 20, null);
        render(ControlCenterSurface.HIGHLIGHT_GLASS, 100, 20, sample);
        assertEquals(LIGHT, output.getPixel(104, 25));
        assertEquals(DARK, output.getPixel(104, 23));
        assertEquals(DARK, output.getPixel(104, 74));
        render(ControlCenterSurface.HIGHLIGHT_GLASS, 0, 20, sample);
        assertTrue(output.sameAs(source));
        card.setTranslationY(20);
        render(ControlCenterSurface.HIGHLIGHT_GLASS, 100, 20, sample);
        assertTrue(output.sameAs(source));
    }

    @Test public void movingAndScalingTheSameCardResamplesTheWallpaperInItsOwnCoordinates() {
        stripe(0, 28, 240, 10);
        render(ControlCenterSurface.HIGHLIGHT_GLASS, 100, 20);
        assertEquals(LIGHT, output.getPixel(104, 25));
        card.setTranslationY(20);
        render(ControlCenterSurface.HIGHLIGHT_GLASS, 100, 20);
        assertTrue(output.sameAs(source));
        card.setPivotX(0);
        card.setPivotY(0);
        card.setScaleX(1.3f);
        card.setScaleY(1.3f);
        stripe(0, 49, 240, 14);
        render(ControlCenterSurface.HIGHLIGHT_GLASS, 100, 20);
        assertEquals(LIGHT, output.getPixel(104, 46));
        assertEquals(DARK, output.getPixel(104, 43));
    }
}
