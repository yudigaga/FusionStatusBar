package com.xtjm.fusionstatusbar;

import static org.junit.Assert.*;

import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class StatusBarGesturesTest {
    private final StatusBarGestures.Tracker tracker = new StatusBarGestures.Tracker(8, 40, 300, 500);

    @Test public void onlyTwoNearbyShortTapsCanLock() {
        tracker.begin(100, 40, 12);
        assertFalse(tracker.finish(140, 42, 11));
        tracker.begin(180, 46, 10);
        assertTrue(tracker.finish(195, 44, 12));
        tracker.begin(215, 47, 11);
        assertFalse(tracker.finish(235, 47, 11));
        tracker.begin(560, 49, 10);
        assertFalse(tracker.finish(574, 49, 10));
        tracker.begin(630, 178, 10);
        assertFalse(tracker.finish(690, 178, 10));
    }

    @Test public void downwardDiagonalAndCancelledTouchesYieldToTheShade() {
        tracker.begin(0, 75, 9);
        assertFalse(tracker.move(80, 28, true));
        assertFalse(tracker.tracking);
        assertFalse(tracker.takeHold());
        tracker.begin(150, 75, 9);
        assertFalse(tracker.move(88, 17, true));
        assertFalse(tracker.move(152, 17, true));
        tracker.begin(300, 75, 9);
        tracker.cancel();
        assertFalse(tracker.takeHold());
        assertFalse(tracker.finish(400, 75, 9));
    }

    @Test public void aSwipeAndAHoldAreMutuallyExclusive() {
        tracker.begin(0, 100, 13);
        assertTrue(tracker.move(72, 14, true));
        assertFalse(tracker.takeHold());
        assertFalse(tracker.finish(650, 70, 15));
        tracker.begin(710, 100, 13);
        assertTrue(tracker.takeHold());
        assertFalse(tracker.takeHold());
        assertFalse(tracker.move(60, 14, true));
        assertFalse(tracker.finish(1300, 99, 12));
        tracker.begin(1600, 100, 13);
        assertFalse(tracker.move(140, 13, false));
    }

    @Test public void blankSpaceIsSeparatedFromIconsAndClickableChildren() {
        android.app.Activity activity = Robolectric.buildActivity(android.app.Activity.class).setup().get();
        FrameLayout bar = new FrameLayout(activity);
        TextView clock = new TextView(activity);
        bar.addView(clock, new FrameLayout.LayoutParams(55, 40));
        activity.setContentView(bar);
        bar.layout(0, 0, 300, 40);
        clock.layout(0, 0, 55, 40);
        int[] xy = new int[2];
        bar.getLocationOnScreen(xy);
        assertTrue(StatusBarGestures.occupied(bar, xy[0] + 30, xy[1] + 10));
        assertFalse(StatusBarGestures.occupied(bar, xy[0] + 100, xy[1] + 10));
        clock.setVisibility(View.GONE);
        assertFalse(StatusBarGestures.occupied(bar, xy[0] + 30, xy[1] + 10));
        View target = new View(activity);
        target.setClickable(true);
        bar.addView(target);
        target.layout(0, 0, 40, 40);
        assertTrue(StatusBarGestures.occupied(bar, xy[0] + 20, xy[1] + 15));
    }
}
