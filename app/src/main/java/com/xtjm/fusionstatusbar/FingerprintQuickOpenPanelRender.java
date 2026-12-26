package com.xtjm.fusionstatusbar;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

final class FingerprintQuickOpenPanelRender {
    private static final long RETRY_DELAY_MS = 50;
    private static final int MAX_RETRIES = 16;

    enum Readiness { WAITING, READY, STOP }

    interface Scheduler { void postDelayed(Runnable action, long delayMillis); }

    private FingerprintQuickOpenPanelRender() { }

    static void whenReady(BooleanSupplier currentPanel, Supplier<Readiness> readiness,
            Runnable render, Scheduler scheduler, Runnable timedOut) {
        Runnable check = new Runnable() {
            private int retries = MAX_RETRIES;

            @Override public void run() {
                if (!currentPanel.getAsBoolean()) return;
                switch (readiness.get()) {
                    case READY -> render.run();
                    case WAITING -> {
                        if (retries-- > 0) scheduler.postDelayed(this, RETRY_DELAY_MS);
                        else timedOut.run();
                    }
                    case STOP -> { }
                }
            }
        };
        check.run();
    }
}
