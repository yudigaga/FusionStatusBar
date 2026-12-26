package com.xtjm.fusionstatusbar;

import static com.xtjm.fusionstatusbar.TelemetryConfig.*;

/** Deadlines share one worker. Stable, hidden readings still get sampled for recovery. */
final class TelemetryCadence {
    static final long BASE_MS = 2_000L;
    private final long[] next = new long[COUNT];
    private final int[] stable = new int[COUNT];
    private TelemetryReadings last = TelemetryReadings.EMPTY;

    boolean due(TelemetryConfig settings, int group, long now) {
        return settings.enabled(group) && (!settings.adaptive.dynamic() || now >= next[group]);
    }

    TelemetryReadings update(TelemetryConfig settings, long now, TelemetryReadings fresh) {
        if (!settings.adaptive.dynamic()) return fresh;
        boolean temp = due(settings, TEMPERATURES, now);
        boolean power = due(settings, POWER_CURRENT, now);
        boolean speed = due(settings, NET_SPEED, now);
        TelemetryReadings result = new TelemetryReadings(
                temp ? fresh.batteryCelsius : last.batteryCelsius,
                temp ? fresh.gpuCelsius : last.gpuCelsius,
                power ? fresh.powerWatts : last.powerWatts,
                power ? fresh.currentMilliamps : last.currentMilliamps,
                speed ? fresh.txBytesPerSecond : last.txBytesPerSecond,
                speed ? fresh.rxBytesPerSecond : last.rxBytesPerSecond,
                speed ? fresh.speedValid : last.speedValid,
                power ? fresh.charging : last.charging);
        if (temp) advance(TEMPERATURES, now, 16_000L,
                close(result.batteryCelsius, last.batteryCelsius, 0.3)
                        && close(result.gpuCelsius, last.gpuCelsius, 0.5));
        if (power) advance(POWER_CURRENT, now, 8_000L, result.charging == last.charging
                && (!result.charging && settings.adaptive.chargingOnly()
                || close(result.powerWatts, last.powerWatts, 0.1)
                && close(result.currentMilliamps, last.currentMilliamps, 25)));
        if (speed) advance(NET_SPEED, now, 6_000L, result.speedValid && last.speedValid
                && Math.max(result.txBytesPerSecond, result.rxBytesPerSecond) < 1024);
        last = result;
        return result;
    }

    long delay(TelemetryConfig settings, long now) {
        if (!settings.adaptive.dynamic()) return BASE_MS;
        long earliest = Long.MAX_VALUE;
        for (int group = 0; group < COUNT; group++) {
            if (settings.enabled(group)) earliest = Math.min(earliest, next[group]);
        }
        return earliest <= now || earliest == Long.MAX_VALUE ? BASE_MS : earliest - now;
    }

    private void advance(int group, long now, long maximum, boolean unchanged) {
        stable[group] = unchanged ? Math.min(5, stable[group] + 1) : 0;
        long interval = stable[group] < 2 ? BASE_MS : Math.min(maximum, BASE_MS << (stable[group] - 1));
        next[group] = now + interval;
    }

    private static boolean close(Double a, Double b, double tolerance) {
        return a == null || b == null ? a == b : Math.abs(a - b) <= tolerance;
    }
}
