package com.xtjm.fusionstatusbar;

import android.Manifest;
import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Looper;
import android.widget.FrameLayout;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, shadows = {ControlCenterBackdropTest.Source.class, ControlCenterBackdropTest.Lock.class})
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ControlCenterBackdropTest {
    private ActivityController<Activity> activity;
    private FrameLayout window;
    private ControlCenterRuntimeGrid.GridView grid;
    private ControlCenterConfig settings;
    private static int reads;
    private static Bitmap sample;
    private static CountDownLatch began, finish;
    private static KeyguardManager.KeyguardLockedStateListener listener;

    @Implements(value = KeyguardManager.class)
    public static class Lock {
        @Implementation protected void addKeyguardLockedStateListener(Executor executor,
                KeyguardManager.KeyguardLockedStateListener next) { listener = next; }
        @Implementation protected void removeKeyguardLockedStateListener(
                KeyguardManager.KeyguardLockedStateListener current) {
            if (listener == current) listener = null;
        }
    }

    @Implements(value = ControlCenterBackdropFrame.class, isInAndroidSdk = false)
    public static class Source {
        @Implementation protected static boolean allowed(Context context) { return true; }
        @Implementation protected static Bitmap read(Context context, Object root, int w, int h, int blur,
                BooleanSupplier current) throws InterruptedException {
            reads++;
            sample = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888);
            began.countDown();
            assertTrue(finish.await(5, TimeUnit.SECONDS));
            return sample;
        }
    }

    @Before public void setup() {
        reads = 0;
        sample = null;
        began = new CountDownLatch(1);
        finish = new CountDownLatch(0);
        activity = Robolectric.buildActivity(Activity.class).setup().visible();
        var context = activity.get();
        Shadows.shadowOf(context.getApplication()).grantPermissions(Manifest.permission.SUBSCRIBE_TO_KEYGUARD_LOCKED_STATE);
        window = new FrameLayout(context);
        grid = new ControlCenterRuntimeGrid.GridView(context, 4, 8, 12, 0, 1);
        window.addView(grid);
        context.setContentView(window);
        var plan = ControlCenterLayoutPlan.blank(4).withItem(false,
                ControlCenterLayoutPlan.Item.tile("wifi", 0, 0, 1, 1));
        settings = ControlCenterConfig.defaults().withEnabled(true).withLayoutPlan(plan.encode())
                .withSurface(ControlCenterSurface.HIGHLIGHT_GLASS).withSampleGlassBackdrop(true);
        grid.applyMaterials(settings);
    }

    @After public void clear() {
        finish.countDown();
        ControlCenterBackdrop.close(window);
        grid.releaseMaterials();
        activity.pause().stop().destroy();
    }

    private void awaitDelivery() throws Exception {
        assertTrue(began.await(3, TimeUnit.SECONDS));
        for (int i = 0; i < 100 && !sample.isRecycled() && ControlCenterBackdrop.frame(grid) == null; i++) {
            Thread.sleep(10);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
        }
    }

    @Test public void oneRequestPerExpansionAndNoFrameSurvivesCollapseOrLock() throws Exception {
        ControlCenterBackdrop.open(window, settings);
        ControlCenterBackdrop.open(window, settings);
        awaitDelivery();
        assertSame(sample, ControlCenterBackdrop.frame(grid));
        assertEquals(1, reads);
        ControlCenterBackdrop.close(window);
        assertNull(ControlCenterBackdrop.frame(grid));
        assertTrue(sample.isRecycled());
        assertNull(listener);
        began = new CountDownLatch(1);
        ControlCenterBackdrop.open(window, settings);
        awaitDelivery();
        assertEquals(2, reads);
        assertSame(sample, ControlCenterBackdrop.frame(grid));
        listener.onKeyguardLockedStateChanged(true);
        assertNull(listener);
        assertNull(ControlCenterBackdrop.frame(grid));
        assertTrue(sample.isRecycled());
    }

    @Test public void lateResultAfterClosingIsDiscarded() throws Exception {
        finish = new CountDownLatch(1);
        ControlCenterBackdrop.open(window, settings);
        assertTrue(began.await(3, TimeUnit.SECONDS));
        ControlCenterBackdrop.close(window);
        finish.countDown();
        awaitDelivery();
        assertTrue(sample.isRecycled());
        assertNull(ControlCenterBackdrop.frame(grid));
    }

    @Test public void noRequestWithoutAnEnabledGlassSurfaceAndConsent() throws Exception {
        ControlCenterBackdrop.open(window, settings.withSampleGlassBackdrop(false));
        ControlCenterBackdrop.open(window, settings.withEnabled(false));
        ControlCenterBackdrop.open(window, settings.withSurface(ControlCenterSurface.CLEAR));
        ControlCenterBackdrop.open(window, settings.withRefractionPercent(0));
        ControlCenterBackdrop.open(window, settings.withBlur(100, 0, 0));
        assertNull(listener);
        assertEquals(0, reads);
        ControlCenterBackdrop.open(window, settings);
        awaitDelivery();
        assertSame(sample, ControlCenterBackdrop.frame(grid));
        ControlCenterBackdrop.settingsChanged(settings.withSampleGlassBackdrop(false));
        assertTrue(sample.isRecycled());
        assertNull(ControlCenterBackdrop.frame(grid));
    }

    @Test public void changingRefractionReusesTheFrameUntilTheEffectIsTurnedOff() throws Exception {
        ControlCenterBackdrop.open(window, settings);
        awaitDelivery();
        for (int percent : new int[]{50, 200, 100}) {
            ControlCenterBackdrop.settingsChanged(settings.withRefractionPercent(percent));
            assertSame(sample, ControlCenterBackdrop.frame(grid));
        }
        ControlCenterBackdrop.settingsChanged(settings.withRefractionPercent(0));
        assertNull(ControlCenterBackdrop.frame(grid));
        assertTrue(sample.isRecycled());
        assertNull(listener);
        assertEquals(1, reads);
    }

    @Test @Config(shadows = {})
    public void evenMinimumBlurSoftensAHighContrastEdgeAndPreservesFlatColors() {
        Bitmap image = Bitmap.createBitmap(48, 32, Bitmap.Config.ARGB_8888);
        for (int blur : new int[]{0, 100}) {
            image.eraseColor(Color.BLACK);
            for (int y = 0; y < 32; y++) for (int x = 24; x < 48; x++) image.setPixel(x, y, Color.WHITE);
            ControlCenterBackdropFrame.blurInPlace(image, blur);
            assertTrue(Color.red(image.getPixel(23, 12)) > 0);
            assertTrue(Color.red(image.getPixel(24, 12)) < 255);
            assertEquals(Color.BLACK, image.getPixel(0, 0));
            assertEquals(Color.WHITE, image.getPixel(47, 31));
        }
        image.recycle();
    }
}
