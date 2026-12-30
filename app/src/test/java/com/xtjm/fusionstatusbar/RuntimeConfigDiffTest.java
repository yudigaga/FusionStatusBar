package com.xtjm.fusionstatusbar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {33, 34, 35})
public class RuntimeConfigDiffTest {
    @Test public void unifiedGlassOnlyRefreshesTheActiveControlCenterMaterial() {
        var high = ControlCenterConfig.defaults().withEnabled(true).withSurface(ControlCenterSurface.HIGHLIGHT_GLASS);
        var enabled = high.withUnifiedGlass(true);
        var current = FusionConfig.defaults().withControlCenter(enabled);
        for (var change : new ControlCenterConfig[]{high, enabled.withGlassLevels(0, 12, 100),
                enabled.withGlassLevels(10, 0, 100), enabled.withGlassLevels(10, 12, 200)}) {
            var diff = RuntimeConfigDiff.between(current, current.withControlCenter(change));
            assertTrue(diff.controlCenterMaterials);
            assertTrue(RuntimeConfigDiff.materialsChanged(change, enabled));
            assertFalse(diff.controlCenterLayout);
            assertFalse(diff.notificationSurfaces);
            assertFalse(diff.systemMenus);
        }
        assertFalse(RuntimeConfigDiff.materialsChanged(high, high.withGlassLevels(0, 0, 0)));
        var soft = enabled.withSurface(ControlCenterSurface.SOFT_GLASS);
        assertFalse(RuntimeConfigDiff.materialsChanged(soft, soft.withUnifiedGlass(false)));
    }

    @Test public void onlyActiveRefractionStrengthRefreshesTheRenderedMaterials() {
        var current = ControlCenterConfig.defaults().withEnabled(true).withSurface(ControlCenterSurface.ADAPTIVE_GLASS);
        var base = FusionConfig.defaults().withControlCenter(current);
        var other = current.withSurface(ControlCenterSurface.SOFT_GLASS).withRefractionPercent(30)
                .withSurface(current.surface);
        var inactive = RuntimeConfigDiff.between(base, base.withControlCenter(other));
        assertFalse(inactive.controlCenter());
        assertFalse(RuntimeConfigDiff.materialsChanged(current, other));
        var changed = other.withRefractionPercent(0);
        var active = RuntimeConfigDiff.between(base, base.withControlCenter(changed));
        assertTrue(active.controlCenterMaterials);
        assertTrue(RuntimeConfigDiff.materialsChanged(current, changed));
        assertFalse(active.controlCenterLayout);
        assertTrue(active.systemMenus);
        assertTrue(active.notificationSurfaces);
    }

    @Test public void backdropConsentUpdatesOnlyControlCenterMaterials() {
        var original = FusionConfig.defaults();
        var next = original.withControlCenter(original.controlCenter.withSampleGlassBackdrop(true));
        var diff = RuntimeConfigDiff.between(original, next);
        assertTrue(diff.controlCenterMaterials);
        assertTrue(RuntimeConfigDiff.materialsChanged(next.controlCenter, original.controlCenter));
        assertFalse(diff.controlCenterLayout);
        assertFalse(diff.systemMenus);
        assertFalse(diff.notificationSurfaces);
    }

    @Test public void fusionContentOrderAndSizeRefreshOnlyTheStatusBar() {
        for (FusionConfig changed : new FusionConfig[] {
                FusionConfig.defaults().withFusionContentPosition(FusionContentConfig.SIGNAL, FusionContentConfig.TOP),
                FusionConfig.defaults().withFusionContentScale(FusionContentConfig.NETWORK, 125),
                FusionConfig.defaults().withFusionWifiOffsetYPercent(-5),
                FusionConfig.defaults().withFusionMobileOffsetYPercent(7)}) {
            RuntimeConfigDiff diff = RuntimeConfigDiff.between(FusionConfig.defaults(), changed);
            assertTrue(diff.statusBar);
            assertFalse(diff.statusClock);
            assertFalse(diff.notificationClock);
            assertFalse(diff.controlCenter());
            assertFalse(diff.controlCenterHeader);
            assertFalse(diff.systemMenus);
            assertFalse(diff.notificationSurfaces);
        }
    }

    @Test public void identicalConfigDoesNotInvalidateAnySurface() {
        RuntimeConfigDiff diff = RuntimeConfigDiff.between(FusionConfig.defaults(),
                FusionConfig.defaults().withRevision(19));
        assertFalse(diff.statusBar);
        assertFalse(diff.statusClock);
        assertFalse(diff.notificationClock);
        assertFalse(diff.controlCenter());
        assertFalse(diff.systemMenus);
        assertFalse(diff.notificationSurfaces);
    }

    @Test public void statusOnlyChangeDoesNotRefreshControlCenterOrMenus() {
        RuntimeConfigDiff diff = RuntimeConfigDiff.between(FusionConfig.defaults(),
                FusionConfig.defaults().withIconScale(115));
        assertTrue(diff.statusBar);
        assertFalse(diff.statusClock);
        assertFalse(diff.notificationClock);
        assertFalse(diff.controlCenter());
        assertFalse(diff.systemMenus);
        assertFalse(diff.notificationSurfaces);
    }

    @Test public void statusClockSizeOnlyRefreshesTheStatusClock() {
        RuntimeConfigDiff diff = RuntimeConfigDiff.between(FusionConfig.defaults(),
                FusionConfig.defaults().withStatusClockSizeSp(18));
        assertTrue(diff.statusClock);
        assertFalse(diff.statusBar);
        assertFalse(diff.notificationClock);
        assertFalse(diff.controlCenter());
        assertFalse(diff.systemMenus);
        assertFalse(diff.notificationSurfaces);
    }

    @Test public void surfaceChangeIsScopedToTheAffectedSurface() {
        ControlCenterConfig oldSettings = ControlCenterConfig.defaults();
        ControlCenterConfig next = oldSettings.withSystemSurfaces(
                oldSettings.systemSurfaces.withNotifications(false));
        RuntimeConfigDiff diff = RuntimeConfigDiff.between(
                FusionConfig.defaults().withControlCenter(oldSettings),
                FusionConfig.defaults().withControlCenter(next));
        assertFalse(diff.statusBar);
        assertTrue(diff.notificationSurfaces);
        assertFalse(diff.systemMenus);
        assertFalse(diff.controlCenterLayout);
    }

    @Test public void controlCenterHeaderVisibilityChangeDoesNotRebuildTheTileGrid() {
        ControlCenterConfig oldSettings = ControlCenterConfig.defaults();
        ControlCenterConfig next = oldSettings.withHideDate(true).withHideCarrier(true);

        RuntimeConfigDiff diff = RuntimeConfigDiff.between(
                FusionConfig.defaults().withControlCenter(oldSettings),
                FusionConfig.defaults().withControlCenter(next));

        assertTrue(diff.controlCenterHeader);
        assertFalse(diff.controlCenterLayout);
        assertFalse(diff.controlCenterMaterials);
        assertFalse(diff.controlCenter());
        assertFalse(diff.systemMenus);
    }
}
