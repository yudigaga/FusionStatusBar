package com.xtjm.fusionstatusbar;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.Bundle;
import android.os.Looper;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE, qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class StatusAdaptiveRenderingTest {
    private static final TelemetryConfig.Adaptive ACTIVE =
            TelemetryConfig.Adaptive.OFF.withOptions(true, true, true, true, true);

    @Test public void ordinaryCopiesAndBothStorageFormatsKeepTheRules() {
        TelemetryConfig settings = TelemetryConfig.defaults().withAdaptive(ACTIVE
                .withConditions(true, 50, 40).withSpace(0, new TelemetryConfig.Space(2, 51)))
                .withEnabled(0, true).withPosition(0, 3).withCurrentPositive(true).withBold(0, true);
        Bundle data = new Bundle();
        settings.writeTo(data);
        assertTrue(settings.sameAs(TelemetryConfig.fromBundle(data)));
        assertTrue(settings.sameAs(FusionConfig.fromBundle(
                FusionConfig.defaults().withTelemetry(settings).toBundle()).telemetry));
        var prefs = RuntimeEnvironment.getApplication().getSharedPreferences("test-rules", Context.MODE_PRIVATE);
        var editor = prefs.edit();
        settings.writeTo(editor);
        assertTrue(editor.commit());
        assertTrue(settings.sameAs(TelemetryConfig.read(prefs)));
        for (String key : new java.util.HashSet<>(data.keySet())) {
            if (key.startsWith("telemetry_adaptive_")) data.remove(key);
        }
        assertEquals(TelemetryConfig.Adaptive.OFF, TelemetryConfig.fromBundle(data).adaptive);
        assertTrue(TelemetryConfig.fromBundle(data).enabled(0));
    }

    @Test public void autoWidthTracksGrowthAndOnlyShrinksAfterTheReadingSettles() {
        var controller = Robolectric.buildActivity(Activity.class).setup();
        try {
            var reading = new StatusPairView(controller.get());
            controller.get().setContentView(reading);
            var settings = TelemetryConfig.defaults().withAdaptive(ACTIVE);
            reading.configureWidth(2, settings);
            reading.setSize(11f);
            setReading(reading, "9.8KB/s");
            int first = reading.preferredWidth();
            setReading(reading, "128.6KB/s");
            int peak = reading.preferredWidth();
            assertTrue(peak > first);
            setReading(reading, "1.2MB/s");
            shadowOf(Looper.getMainLooper()).idleFor(3, TimeUnit.SECONDS);
            assertEquals(peak, reading.preferredWidth());
            setReading(reading, "128.6KB/s");
            shadowOf(Looper.getMainLooper()).idleFor(2, TimeUnit.SECONDS);
            assertEquals(peak, reading.preferredWidth());
            setReading(reading, "1.2MB/s");
            shadowOf(Looper.getMainLooper()).idleFor(4, TimeUnit.SECONDS);
            assertEquals(reading.naturalWidth(), reading.preferredWidth());
            assertTrue(reading.preferredWidth() < peak);
            setReading(reading, "128.6KB/s");
            setReading(reading, "9.8KB/s");
            reading.configureWidth(2, settings.withFixedWidth(2, 80));
            reading.setPreferredWidth(80);
            shadowOf(Looper.getMainLooper()).idleFor(5, TimeUnit.SECONDS);
            assertEquals(80, reading.preferredWidth());
        } finally {
            controller.pause().stop().destroy();
        }
    }

    private static void setReading(StatusPairView view, String value) {
        view.setLines(value);
        view.setPreferredWidth(view.measuredPreference());
    }

    @Test public void oppositeShadowsFollowTheTwoRegionsAndRestoreTheOriginalPixels() {
        var controller = Robolectric.buildActivity(Activity.class).setup();
        try {
            var view = new StatusPairView(controller.get());
            controller.get().setContentView(view);
            checkContrast(view);
        } finally {
            controller.pause().stop().destroy();
        }
    }

    private static void checkContrast(StatusPairView view) {
        view.setSize(15);
        view.setLines("36.5℃\n↑128KB/s");
        view.measure(View.MeasureSpec.makeMeasureSpec(120, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(48, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, 120, 48);
        TextView text = (TextView) view.getChildAt(0);
        for (int tint : new int[]{Color.BLACK, Color.WHITE, Color.BLACK}) {
            view.setTint(tint, false);
            Bitmap before = render(view, tint);
            view.setTint(tint, true);
            assertEquals(tint, text.getCurrentTextColor());
            assertTrue(text.getShadowRadius() > 0f);
            Bitmap enhanced = render(view, tint);
            assertFalse("Expected a visible shadow at tint " + tint, before.sameAs(enhanced));
            view.setTint(tint, false);
            assertEquals(0f, text.getShadowRadius(), 0f);
            assertTrue(before.sameAs(render(view, tint)));
        }
        view.setTint(Color.BLUE, true);
        assertEquals(Color.BLUE, text.getCurrentTextColor());
        assertEquals(0f, text.getShadowRadius(), 0f);
    }

    private static Bitmap render(StatusPairView view, int tint) {
        // Single-line TextView only brings its centered paragraph into the viewport at pre-draw.
        assertFalse(view.getViewTreeObserver().dispatchOnPreDraw());
        TextView first = (TextView) view.getChildAt(0);
        float left = first.getLayout().getLineLeft(0) - first.getScrollX();
        assertTrue("Paragraph outside the viewport: " + left, left >= 0 && left < first.getWidth());
        var bitmap = Bitmap.createBitmap(120, 48, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint();
        paint.setShader(new LinearGradient(0, 0, 120, 0, tint,
                tint == Color.BLACK ? Color.WHITE : Color.BLACK, Shader.TileMode.CLAMP));
        canvas.drawPaint(paint);
        Bitmap background = bitmap.copy(Bitmap.Config.ARGB_8888, false);
        view.draw(canvas);
        assertFalse("The text must be visible before comparing shadows", background.sameAs(bitmap));
        return bitmap;
    }

    @Test public void countFollowsAvailableWidthRotationNativeDotsAndWithdrawal() {
        var controller = Robolectric.buildActivity(Activity.class).setup();
        try {
            FrameLayout slot = new FrameLayout(controller.get());
            FakeNotificationIconContainer rail = new FakeNotificationIconContainer(controller.get());
            slot.addView(rail);
            controller.get().setContentView(slot);
            var badge = new StatusNotificationOverflow(slot, rail);
            badge.start();
            for (int count : new int[]{0, 1, 9, 10, 99, 0}) {
                populate(slot, rail, count, 120, false);
                badge.onPreDraw();
                assertEquals(count, badge.hiddenCount());
            }
            populate(slot, rail, 10, 120, true);
            badge.onPreDraw();
            assertEquals(10, badge.hiddenCount());
            populate(slot, rail, 3, 44, false);
            badge.onPreDraw();
            assertTrue(badge.hiddenCount() > 3);
            populate(slot, rail, 3, 8, false);
            badge.onPreDraw();
            assertEquals(0, badge.hiddenCount());
            badge.stop();
        } finally {
            controller.pause().stop().destroy();
        }
    }

    @Test public void failedNotificationProbeRestoresTheNativeAreaUntilTheNextValidPass() {
        var controller = Robolectric.buildActivity(Activity.class).setup();
        try {
            FrameLayout slot = new FrameLayout(controller.get());
            FakeNotificationIconContainer rail = new FakeNotificationIconContainer(controller.get());
            slot.addView(rail);
            controller.get().setContentView(slot);
            var badge = new StatusNotificationOverflow(slot, rail);
            badge.start();
            populate(slot, rail, 9, 120, false);
            assertTrue(badge.onPreDraw());
            assertEquals(9, badge.hiddenCount());
            FakeIcon dot = (FakeIcon) rail.getChildAt(2);
            dot.failProbe = true;
            assertTrue(badge.onPreDraw());
            assertEquals(0, badge.hiddenCount());
            assertEquals(View.VISIBLE, dot.getVisibility());
            assertEquals(1f, dot.getAlpha(), 0f);
            dot.failProbe = false;
            assertTrue(badge.onPreDraw());
            assertEquals(9, badge.hiddenCount());
            badge.stop();
            assertEquals(0, badge.hiddenCount());
        } finally {
            controller.pause().stop().destroy();
        }
    }

    private static void populate(FrameLayout slot, FakeNotificationIconContainer rail, int folded,
            int width, boolean rtl) {
        rail.removeAllViews();
        rail.setLayoutDirection(rtl ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        slot.layout(0, 0, width, 28);
        rail.layout(0, 0, width, 28);
        for (int index = 0; index < folded + 2; index++) {
            var icon = new FakeIcon(slot.getContext(), index < 2 ? 0 : index == 2 ? 1 : 2);
            rail.addView(icon);
            int x = Math.min(index, 2) * 18;
            if (rtl) x = width - x - 18;
            icon.layout(x, 0, x + 18, 28);
        }
    }

    private static final class FakeNotificationIconContainer extends FrameLayout {
        FakeNotificationIconContainer(Context context) { super(context); }
    }

    private static final class FakeIcon extends View {
        final int state;
        boolean failProbe;
        FakeIcon(Context context, int state) { super(context); this.state = state; }
        public int getVisibleState() {
            if (failProbe) throw new SecurityException("notification_icon_unavailable");
            return state;
        }
        public boolean isIconVisible() { return true; }
        public boolean isIconBlocked() { return false; }
    }
}
