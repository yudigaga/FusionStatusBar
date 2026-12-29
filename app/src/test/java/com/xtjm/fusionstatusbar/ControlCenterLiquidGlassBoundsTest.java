package com.xtjm.fusionstatusbar;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.FrameLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ControlCenterLiquidGlassBoundsTest {
    @Test public void aReplayedSmallerLensCannotLeaveItsInnerRightOrBottomEdgeOnTheFullTrack() {
        var lens = new ControlCenterLiquidGlass();
        Bitmap image = Bitmap.createBitmap(420, 590, Bitmap.Config.ARGB_8888);
        try {
            Canvas canvas = new Canvas(image);
            canvas.translate(27, 31);
            for (int[] size : new int[][] {{212, 520, 74}, {212, 212, 106}, {360, 196, 24}, {212, 520, 0}}) {
                int w = size[0], h = size[1], r = size[2];
                image.eraseColor(Color.TRANSPARENT);
                int saved = canvas.save();
                lens.clipToRim(canvas, w, h, r, 3.5f);
                canvas.drawColor(Color.WHITE);
                canvas.restoreToCount(saved);
                assertEquals(Color.WHITE, image.getPixel(27 + w - 2, 31 + h / 2));
                assertEquals(Color.WHITE, image.getPixel(27 + w / 2, 31 + h - 2));
                assertEquals(0, image.getPixel(27 + w * 4 / 5, 31 + h / 2));
                assertEquals(0, image.getPixel(27 + w / 2, 31 + h * 4 / 5));
                assertEquals(0, image.getPixel(27 + w / 2, 31 + h / 2));
                assertEquals(0, image.getPixel(27 + w, 31 + h / 2));
                assertEquals(r == 0 ? Color.WHITE : 0, image.getPixel(28, 32));
            }
        } finally { image.recycle(); }
    }

    @Test public void changingAncestorScaleInvalidatesOnceAndReleasesWhenTheOwnerDetaches() {
        var activity = Robolectric.buildActivity(Activity.class).setup().visible();
        FrameLayout panel = new FrameLayout(activity.get());
        View owner = new View(activity.get());
        panel.addView(owner);
        activity.get().setContentView(panel);
        var shadow = Shadows.shadowOf(owner);
        var observer = panel.getViewTreeObserver();
        try {
            panel.setScaleX(.8f);
            panel.setScaleY(.8f);
            for (int i = 0; i < 12; i++) ControlCenterLiquidGlass.trackScale(owner, .8f);
            shadow.clearWasInvalidated();
            observer.dispatchOnPreDraw();
            assertFalse(shadow.wasInvalidated());
            panel.setScaleX(1f);
            panel.setScaleY(1f);
            shadow.clearWasInvalidated();
            observer.dispatchOnPreDraw();
            assertTrue(shadow.wasInvalidated());
            shadow.clearWasInvalidated();
            for (int i = 0; i < 30; i++) observer.dispatchOnPreDraw();
            assertFalse(shadow.wasInvalidated());
            panel.removeView(owner);
            panel.addView(owner);
            panel.setScaleX(.8f);
            panel.setScaleY(.8f);
            shadow.clearWasInvalidated();
            observer.dispatchOnPreDraw();
            assertFalse(shadow.wasInvalidated());
        } finally {
            ControlCenterLiquidGlass.stopTracking(owner);
            activity.pause().stop().destroy();
        }
    }

    @Test public void rectangularRimRebuildsOnlyTheEditedQuadrantAndTracksItsScale() {
        var lens = new ControlCenterLiquidGlass();
        var image = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888);
        var canvas = new Canvas(image);
        float[] radii = {0, 0, 0, 0, 12, 12, 12, 12};
        try {
            for (int frame = 0; frame < 4; frame++) {
                image.eraseColor(Color.TRANSPARENT);
                int saved = canvas.save();
                if (frame == 1) radii[0] = radii[1] = 64;
                if (frame == 3) lens.clipToRim(canvas, 160, 120, 0, 1f);
                else lens.clipToRim(canvas, 160, 120, 12, 1f, radii, frame == 2 ? .5f : 1f);
                canvas.drawColor(Color.WHITE);
                canvas.restoreToCount(saved);
                assertEquals(frame == 0 || frame == 3 ? Color.WHITE : 0, image.getPixel(1, 1));
                assertEquals(frame == 1 ? Color.WHITE : 0, image.getPixel(22, 22));
                assertEquals(frame == 2 ? Color.WHITE : 0, image.getPixel(13, 13));
                assertEquals(Color.WHITE, image.getPixel(158, 1));
                assertEquals(frame == 3 ? Color.WHITE : 0, image.getPixel(0, 119));
                assertEquals(frame == 3 ? Color.WHITE : 0, image.getPixel(159, 119));
                assertEquals(0, image.getPixel(80, 60));
            }
        } finally { image.recycle(); }
    }
}
