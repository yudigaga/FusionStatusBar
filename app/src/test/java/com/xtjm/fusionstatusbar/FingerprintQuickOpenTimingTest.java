package com.xtjm.fusionstatusbar;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.LooperMode;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
@LooperMode(LooperMode.Mode.PAUSED)
public class FingerprintQuickOpenTimingTest {
    @Test public void releasingDuringAnOrdinaryUnlockCancelsEvenALegacyFastPanel() {
        Handler handler = new Handler(Looper.getMainLooper());
        for (int savedDelay : new int[] {0, 120, 250}) {
            String saved = "{\"enabled\":true,\"entries\":[],\"showDelayMs\":" + savedDelay + "}";
            var config = FingerprintQuickOpenConfig.decode(saved);
            AtomicInteger calls = new AtomicInteger();
            Runnable show = calls::incrementAndGet;
            handler.postDelayed(show, 500);
            FingerprintQuickOpenTiming.scheduleShow(handler, show, new Object(), config.showDelayMs(), () -> true);
            idle(300);
            handler.removeCallbacks(show);
            idle(1000);
            assertEquals("delay " + savedDelay, 0, calls.get());
        }
    }

    @Test public void nativeTaskRunsOnceAtTheConfiguredShortOrLongDelay() {
        Handler handler = new Handler(Looper.getMainLooper());
        for (int delay : new int[] {400, 500, 1000}) {
            AtomicInteger calls = new AtomicInteger();
            Runnable show = calls::incrementAndGet;
            handler.postDelayed(show, 500);
            FingerprintQuickOpenTiming.scheduleShow(handler, show, new Object(), delay, () -> true);
            idle(delay - 1);
            assertEquals(0, calls.get());
            idle(1);
            assertEquals(1, calls.get());
            idle(1000);
            assertEquals(1, calls.get());
        }
    }

    @Test public void respectsOriginalCancellationAndUnlockEligibility() {
        Handler handler = new Handler(Looper.getMainLooper());
        Object token = new Object();
        AtomicInteger calls = new AtomicInteger();
        Runnable show = calls::incrementAndGet;
        handler.postDelayed(show, 500);
        FingerprintQuickOpenTiming.scheduleShow(handler, show, token, 400, () -> true);
        handler.removeCallbacks(show);
        idle(600);
        assertEquals(0, calls.get());
        handler.postDelayed(show, 500);
        FingerprintQuickOpenTiming.scheduleShow(handler, show, token, 850, () -> true);
        idle(10);
        handler.removeCallbacks(show);
        idle(1000);
        assertEquals(0, calls.get());
        handler.postDelayed(show, 500);
        FingerprintQuickOpenTiming.scheduleShow(handler, show, token, 400, () -> false);
        idle(499);
        assertEquals(0, calls.get());
        idle(1);
        assertEquals(1, calls.get());
    }

    @Test public void followsBothTranslationAxesAndDetachesWhenThePanelCloses() {
        View left = new View(RuntimeEnvironment.getApplication());
        View right = new View(RuntimeEnvironment.getApplication());
        AnimatorSet first = expand(left);
        AnimatorSet second = expand(right);
        AtomicBoolean active = new AtomicBoolean(true);
        try {
            right.setTranslationX(-40);
            right.setTranslationY(60);
            right.setScaleX(1.2f);
            assertFalse(FingerprintQuickOpenTiming.retimeExpansion(first, List.of(right, left), 450, active::get));
            assertTrue(FingerprintQuickOpenTiming.retimeExpansion(first, List.of(left, right), 450, active::get));
            for (Animator child : first.getChildAnimations()) {
                assertEquals(450, child.getDuration());
                ((ObjectAnimator) child).setCurrentFraction(0.5f);
            }
            second.end();
            left.getViewTreeObserver().dispatchOnPreDraw();
            assertEquals(-20f, right.getTranslationX(), .01f);
            assertEquals(30f, right.getTranslationY(), .01f);
            assertEquals(1.2f, right.getScaleX(), 0f);
            active.set(false);
            right.setTranslationX(123f);
            left.getViewTreeObserver().dispatchOnPreDraw();
            assertEquals(123f, right.getTranslationX(), 0f);
            active.set(true);
            left.getViewTreeObserver().dispatchOnPreDraw();
            assertEquals(123f, right.getTranslationX(), 0f);
        } finally {
            first.cancel();
            second.cancel();
        }
    }

    @Test public void zeroDurationPositionsEveryIconBeforeCompletionAndPreventsRebound() {
        View left = new View(RuntimeEnvironment.getApplication());
        View right = new View(RuntimeEnvironment.getApplication());
        AnimatorSet first = expand(left);
        AnimatorSet second = expand(right);
        AtomicBoolean completed = new AtomicBoolean();
        first.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                completed.set(right.getTranslationX() == 0f && right.getTranslationY() == 0f);
            }
        });
        assertTrue(FingerprintQuickOpenTiming.retimeExpansion(first, List.of(left, right), 0, () -> true));
        assertTrue(completed.get());
        right.setTranslationY(13);
        left.getViewTreeObserver().dispatchOnPreDraw();
        assertEquals(0f, left.getTranslationX(), 0f);
        assertEquals(0f, right.getTranslationY(), 0f);
        second.end();
        idle(300);
        left.getViewTreeObserver().dispatchOnPreDraw();
        right.setTranslationY(7);
        left.getViewTreeObserver().dispatchOnPreDraw();
        assertEquals(7f, right.getTranslationY(), 0f);
    }

    @Test public void cancellationHandsTheIconBackToTheNativeDismissal() {
        View left = new View(RuntimeEnvironment.getApplication());
        View right = new View(RuntimeEnvironment.getApplication());
        AnimatorSet first = expand(left);
        assertTrue(FingerprintQuickOpenTiming.retimeExpansion(first, List.of(left, right), 20, () -> true));
        first.cancel();
        right.setTranslationX(31f);
        left.getViewTreeObserver().dispatchOnPreDraw();
        assertEquals(31f, right.getTranslationX(), 0f);
    }

    private static AnimatorSet expand(View view) {
        AnimatorSet group = new AnimatorSet();
        group.playTogether(ObjectAnimator.ofFloat(view, View.TRANSLATION_X, 20f, 0f),
                ObjectAnimator.ofFloat(view, View.TRANSLATION_Y, 30f, 0f));
        group.setDuration(150);
        group.start();
        return group;
    }

    private static void idle(long millis) {
        shadowOf(Looper.getMainLooper()).idleFor(millis, TimeUnit.MILLISECONDS);
    }
}
