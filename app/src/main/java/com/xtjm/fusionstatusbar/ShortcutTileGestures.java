package com.xtjm.fusionstatusbar;

import java.util.function.Consumer;
import static com.xtjm.fusionstatusbar.ShortcutTileConfig.Gesture;

final class ShortcutTileGestures {
    interface Clock {
        void post(Runnable task, long delay);
        void remove(Runnable task);
    }

    private final Clock clock;
    private final Consumer<Gesture> dispatch;
    private final int tapSlop, doubleSlop, doubleDelay, holdDelay;
    private final boolean doubleBound;
    private boolean down, pending, second, held;
    private float x, y;
    private long previousUp;

    ShortcutTileGestures(Clock clock, Consumer<Gesture> dispatch, int slop, int doubleSlop,
                         int doubleDelay, int holdDelay, boolean doubleBound) {
        this.clock = clock;
        this.dispatch = dispatch;
        this.tapSlop = slop;
        this.doubleSlop = doubleSlop;
        this.doubleDelay = doubleDelay;
        this.holdDelay = holdDelay;
        this.doubleBound = doubleBound;
    }

    private final Runnable single = this::completeSingle;
    private final Runnable hold = this::completeHold;

    void down(float px, float py, long now) {
        second = pending && now >= previousUp && now - previousUp <= doubleDelay && close(px, py, doubleSlop);
        if (pending) {
            clock.remove(single);
            if (!second) completeSingle();
        }
        pending = false;
        down = true;
        held = false;
        x = px;
        y = py;
        clock.post(hold, holdDelay);
    }

    void move(float px, float py) {
        if (down && !close(px, py, tapSlop)) cancel();
    }

    void up(float px, float py, long now) {
        if (!down) return;
        clock.remove(hold);
        down = false;
        if (held || !close(px, py, tapSlop)) return;
        if (second) dispatch.accept(Gesture.DOUBLE);
        else if (!doubleBound) dispatch.accept(Gesture.SINGLE);
        else {
            previousUp = now;
            pending = true;
            clock.post(single, doubleDelay);
        }
    }

    void cancel() {
        clock.remove(single);
        clock.remove(hold);
        pending = second = down = held = false;
    }

    private boolean close(float px, float py, int slop) {
        float dx = px - x, dy = py - y;
        return dx * dx + dy * dy <= (float) slop * slop;
    }

    private void completeSingle() {
        if (!pending) return;
        pending = false;
        dispatch.accept(Gesture.SINGLE);
    }

    private void completeHold() {
        if (!down || held) return;
        held = true;
        dispatch.accept(Gesture.HOLD);
    }
}
