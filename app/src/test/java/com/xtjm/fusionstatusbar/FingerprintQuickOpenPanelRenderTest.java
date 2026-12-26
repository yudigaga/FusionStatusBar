package com.xtjm.fusionstatusbar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

public class FingerprintQuickOpenPanelRenderTest {
    @Test public void rendersTheExistingPanelAfterTheUnlockStateCatchesUp() {
        Deque<Runnable> callbacks = new ArrayDeque<>();
        AtomicBoolean unlocked = new AtomicBoolean();
        AtomicInteger applied = new AtomicInteger();
        FingerprintQuickOpenPanelRender.whenReady(() -> true,
                () -> unlocked.get() ? FingerprintQuickOpenPanelRender.Readiness.READY
                        : FingerprintQuickOpenPanelRender.Readiness.WAITING,
                applied::incrementAndGet, (action, delay) -> callbacks.add(action), () -> { });

        assertEquals(0, applied.get());
        assertFalse(callbacks.isEmpty());
        for (int step = 0; step < 9; step++) callbacks.remove().run();
        unlocked.set(true);
        callbacks.remove().run();

        assertEquals(1, applied.get());
        assertTrue(callbacks.isEmpty());
    }

    @Test public void discardsARetryAfterTheNativePanelCloses() {
        Deque<Runnable> callbacks = new ArrayDeque<>();
        AtomicBoolean visible = new AtomicBoolean(true);
        AtomicInteger applied = new AtomicInteger();
        FingerprintQuickOpenPanelRender.whenReady(visible::get,
                () -> FingerprintQuickOpenPanelRender.Readiness.WAITING,
                applied::incrementAndGet, (action, delay) -> callbacks.add(action), () -> { });

        visible.set(false);
        callbacks.remove().run();

        assertEquals(0, applied.get());
        assertTrue(callbacks.isEmpty());
    }

    @Test public void stopsWaitingWhenTheSystemDoesNotBecomeReady() {
        Deque<Runnable> callbacks = new ArrayDeque<>();
        AtomicInteger timedOut = new AtomicInteger();
        FingerprintQuickOpenPanelRender.whenReady(() -> true,
                () -> FingerprintQuickOpenPanelRender.Readiness.WAITING,
                () -> { throw new AssertionError("Panel should not render"); },
                (action, delay) -> callbacks.add(action), timedOut::incrementAndGet);

        for (int step = 0; step < 30 && !callbacks.isEmpty(); step++) callbacks.remove().run();

        assertEquals(1, timedOut.get());
        assertTrue(callbacks.isEmpty());
    }
}
