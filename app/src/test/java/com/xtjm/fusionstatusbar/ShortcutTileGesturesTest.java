package com.xtjm.fusionstatusbar;

import org.junit.Test;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import static org.junit.Assert.*;
import static com.xtjm.fusionstatusbar.ShortcutTileConfig.Gesture;

public class ShortcutTileGesturesTest {
    private final List<Gesture> dispatched = new ArrayList<>();
    private final LinkedHashMap<Runnable, Long> scheduled = new LinkedHashMap<>();
    private long now;

    private ShortcutTileGestures build(boolean secondAction) {
        return new ShortcutTileGestures(new ShortcutTileGestures.Clock() {
            @Override public void post(Runnable task, long delay) { scheduled.put(task, now + delay); }
            @Override public void remove(Runnable task) { scheduled.remove(task); }
        }, dispatched::add, 10, 40, 300, 500, secondAction);
    }

    private void advance(long ms) {
        now += ms;
        for (var task : new ArrayList<>(scheduled.keySet())) {
            if (scheduled.getOrDefault(task, Long.MAX_VALUE) <= now) {
                scheduled.remove(task);
                task.run();
            }
        }
    }

    private void tap(ShortcutTileGestures gestures) {
        gestures.down(30, 30, now);
        advance(60);
        gestures.up(32, 31, now);
    }

    @Test public void noDoubleActionMeansImmediateSingle() {
        tap(build(false));
        assertEquals(List.of(Gesture.SINGLE), dispatched);
        assertTrue(scheduled.isEmpty());
    }

    @Test public void doubleTapConsumesBothSinglesAndSubsequentSingleIsIndependent() {
        var touch = build(true);
        tap(touch);
        assertTrue(dispatched.isEmpty());
        advance(80);
        tap(touch);
        advance(500);
        assertEquals(List.of(Gesture.DOUBLE), dispatched);
        tap(touch);
        advance(305);
        assertEquals(List.of(Gesture.DOUBLE, Gesture.SINGLE), dispatched);
    }

    @Test public void holdDragAndCancellationNeverLeakASingle() {
        var touch = build(true);
        touch.down(30, 30, now);
        advance(501);
        touch.up(30, 30, now);
        touch.down(30, 30, now);
        touch.move(45, 30);
        touch.up(30, 30, now);
        tap(touch);
        touch.cancel();
        advance(600);
        assertEquals(List.of(Gesture.HOLD), dispatched);
        assertTrue(scheduled.isEmpty());
    }

    @Test public void aLateCallbackCannotFinishANewerRequest() {
        var state = new ShortcutTileController.Submission();
        long first = state.begin(10);
        assertTrue(state.current(first));
        assertEquals(0, state.begin(4000));
        assertTrue(state.finish(first));
        long next = state.begin(5000);
        assertFalse(state.finish(first));
        assertTrue(state.current(next));
        assertTrue(state.finish(next));
        assertEquals(0, state.begin(5005));
        long pending = state.begin(5600);
        state.cancel();
        assertFalse(state.finish(pending));
    }
}
