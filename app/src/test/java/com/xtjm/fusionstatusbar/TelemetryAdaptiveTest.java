package com.xtjm.fusionstatusbar;

import org.junit.Test;
import java.util.Properties;
import static com.xtjm.fusionstatusbar.TelemetryConfig.*;
import static org.junit.Assert.*;

public class TelemetryAdaptiveTest {
    private static final TelemetryConfig ALL = TelemetryConfig.defaults()
            .withEnabled(TEMPERATURES, true).withEnabled(POWER_CURRENT, true).withEnabled(NET_SPEED, true);
    private static final Adaptive ENABLED = Adaptive.OFF.withOptions(true, true, true, true, true);

    @Test public void priorityRemovesWholeGroupsBeforeMakingAnySurvivorUnreadable() {
        int[] preferred = {40, 45, 60};
        int[] groups = {TEMPERATURES, POWER_CURRENT, NET_SPEED};
        TelemetryConfig config = ALL.withAdaptive(ENABLED);
        assertArrayEquals(new int[]{0, 0, 52},
                StatusBarWidthAllocator.allocatePreview(52, preferred, groups, config, 1));
        assertArrayEquals(new int[]{0, 28, 42},
                StatusBarWidthAllocator.allocatePreview(70, preferred, groups, config, 1));
        assertArrayEquals(preferred, StatusBarWidthAllocator.allocatePreview(145, preferred, groups, config, 1));
        assertArrayEquals(new int[3], StatusBarWidthAllocator.allocatePreview(18, preferred, groups, config, 1));
        int[] reversed = {NET_SPEED, POWER_CURRENT, TEMPERATURES};
        int[] allocated = new int[3];
        StatusBarWidthAllocator.allocateByPriority(70, new int[]{60, 45, 40}, reversed, 3, allocated, config, 1f);
        assertArrayEquals(new int[]{42, 28, 0}, allocated);
        TelemetryConfig fixed = config.withFixedWidth(NET_SPEED, 60);
        assertArrayEquals(new int[]{0, 45, 0},
                StatusBarWidthAllocator.allocatePreview(50, preferred, groups, fixed, 1));
        assertArrayEquals(StatusBarWidthAllocator.allocate(50, preferred),
                StatusBarWidthAllocator.allocatePreview(50, preferred, groups, ALL, 1));
    }

    @Test public void thresholdsHaveSeparateEntryAndExitPointsAndRecoverAfterMissingData() {
        TelemetryConfig settings = ALL.withAdaptive(ENABLED.withConditions(true, 50, 40));
        var below = new TelemetryReadings(39.9, 62d, null, null, 49 * 1024, 0, true);
        assertFalse(below.shouldShow(TEMPERATURES, settings, false));
        assertTrue(below.shouldShow(TEMPERATURES, settings, true));
        assertFalse(below.shouldShow(NET_SPEED, settings, false));
        assertTrue(below.shouldShow(NET_SPEED, settings, true));
        var exit = new TelemetryReadings(37.9, 70d, 10d, 300d, 35 * 1024, 39 * 1024, true);
        assertFalse(exit.shouldShow(TEMPERATURES, settings, true));
        assertFalse(exit.shouldShow(NET_SPEED, settings, true));
        assertFalse(exit.shouldShow(POWER_CURRENT, settings, true));
        Properties properties = new Properties();
        properties.setProperty("POWER_SUPPLY_STATUS", "Charging");
        properties.setProperty("POWER_SUPPLY_TEMP", "400");
        properties.setProperty("POWER_SUPPLY_CURRENT_NOW", "-2000000");
        var restored = TelemetryReadings.fromBattery(properties, false, true, null, 0, 50 * 1024L, true);
        for (int group = 0; group < COUNT; group++) {
            assertFalse(TelemetryReadings.EMPTY.shouldShow(group, settings, true));
            assertTrue(restored.shouldShow(group, settings, false));
            assertTrue(TelemetryReadings.EMPTY.shouldShow(group, ALL, false));
        }
        properties.setProperty("POWER_SUPPLY_STATUS", "Discharging");
        var unplugged = TelemetryReadings.fromBattery(properties, false, true, null, 0, 50 * 1024L, true);
        assertFalse(restored.sameValues(unplugged));
        assertFalse(unplugged.shouldShow(POWER_CURRENT, settings, true));
        assertFalse(restored.withoutSpeed().shouldShow(NET_SPEED, settings, true));
    }

    @Test public void stableSourcesBackOffIndependentlyAndActiveDataResumesFastSampling() {
        TelemetryReadings quiet = new TelemetryReadings(36d, 43d, 1d, 250d, 0, 0, true);
        TelemetryConfig dynamic = ALL.withAdaptive(ENABLED);
        int[] baseline = samples(ALL, quiet);
        int[] adaptive = samples(dynamic, quiet);
        System.out.println("[telemetry-budget] 60s fixed=" + java.util.Arrays.toString(baseline)
                + " adaptive=" + java.util.Arrays.toString(adaptive));
        assertArrayEquals(new int[]{30, 30, 30}, baseline);
        assertTrue(adaptive[0] < adaptive[1] && adaptive[1] < adaptive[2] && adaptive[2] < 30);
        assertArrayEquals(new int[]{0, 0, adaptive[2]},
                samples(dynamic.withEnabled(TEMPERATURES, false).withEnabled(POWER_CURRENT, false), quiet));
        var cadence = new TelemetryCadence();
        for (long now = 0; now < 18_000; now += cadence.delay(dynamic, now)) {
            cadence.update(dynamic, now, quiet);
        }
        long now = 18_000;
        while (!cadence.due(dynamic, NET_SPEED, now)) now += 1_000;
        var active = new TelemetryReadings(null, null, null, null, 1024 * 200L, 0, true);
        TelemetryReadings combined = cadence.update(dynamic, now, active);
        assertEquals(1024 * 200L, combined.txBytesPerSecond);
        assertTrue(cadence.due(dynamic, NET_SPEED, now + 2000));
        assertFalse(cadence.due(dynamic, NET_SPEED, now + 1000));
    }

    private static int[] samples(TelemetryConfig settings, TelemetryReadings readings) {
        TelemetryCadence cadence = new TelemetryCadence();
        int[] calls = new int[COUNT];
        for (long now = 0; now < 60_000; now += cadence.delay(settings, now)) {
            for (int i = 0; i < COUNT; i++) if (cadence.due(settings, i, now)) calls[i]++;
            cadence.update(settings, now, readings);
        }
        return calls;
    }
}
