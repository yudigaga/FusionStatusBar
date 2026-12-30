package com.xtjm.fusionstatusbar;

import android.telephony.TelephonyManager;
import org.junit.Test;
import static org.junit.Assert.*;

public class ControlCenter5GControllerTest {
    @Test public void vendorSwitchIsReadAndToggledWithoutTouchingTheRadioMask() {
        Vendor.manager = new Vendor();
        ControlCenter5GController controller = new ControlCenter5GController(
                Vendor.class, () -> { throw new AssertionError("unexpected radio access"); });
        assertFalse(controller.read().enabled);
        assertTrue(controller.toggle().enabled);
        assertTrue(Vendor.manager.enabled);
        assertFalse(controller.toggle().enabled);
        assertEquals(2, Vendor.manager.writes);
    }

    @Test public void rejectedVendorWriteDoesNotTriggerAnotherNetworkChange() {
        Vendor.manager = new Vendor();
        Vendor.manager.denied = true;
        ControlCenter5GController controller = new ControlCenter5GController(
                Vendor.class, () -> { throw new AssertionError("unexpected radio access"); });
        ControlCenter5GController.State result = controller.toggle();
        assertFalse(result.available);
        assertTrue(result.error.contains("SecurityException"));
        assertEquals(1, Vendor.manager.writes);
        Vendor.manager.denied = false;
        assertTrue(controller.toggle().enabled);
    }

    @Test public void fallbackResolvesCurrentDataSimOncePerOperation() {
        long supported = TelephonyManager.NETWORK_TYPE_BITMASK_NR | TelephonyManager.NETWORK_TYPE_BITMASK_LTE;
        FakeRadio first = new FakeRadio(supported, supported);
        FakeRadio second = new FakeRadio(supported, TelephonyManager.NETWORK_TYPE_BITMASK_LTE);
        FakeRadio[] sims = {null, first, second};
        java.util.concurrent.atomic.AtomicInteger index = new java.util.concurrent.atomic.AtomicInteger();
        ControlCenter5GController controller = new ControlCenter5GController(
                Object.class, () -> sims[index.getAndIncrement()]);
        assertFalse(controller.read().available);
        assertTrue(controller.read().enabled);
        assertTrue(controller.toggle().enabled);
        assertEquals(0, first.writes);
        assertEquals(1, second.writes);
        assertEquals(supported, second.allowed);
    }

    public static final class Vendor {
        static Vendor manager;
        boolean enabled, denied;
        int writes;
        public static Vendor getDefault() { return manager; }
        public boolean isUserFiveGEnabled() { return enabled; }
        public void setUserFiveGEnabled(boolean next) {
            writes++;
            if (denied) throw new SecurityException();
            enabled = next;
        }
    }

    @Test public void toggleOnlyChangesTheNrBitAndPreservesOtherAllowedModes() {
        FakeRadio radio = new FakeRadio(TelephonyManager.NETWORK_TYPE_BITMASK_NR
                | TelephonyManager.NETWORK_TYPE_BITMASK_LTE, TelephonyManager.NETWORK_TYPE_BITMASK_LTE);

        ControlCenter5GController.State enabled = ControlCenter5GController.toggle(radio);
        assertTrue(enabled.available);
        assertTrue(enabled.enabled);
        assertEquals(TelephonyManager.NETWORK_TYPE_BITMASK_NR
                        | TelephonyManager.NETWORK_TYPE_BITMASK_LTE,
                radio.allowed);

        ControlCenter5GController.State disabled = ControlCenter5GController.toggle(radio);
        assertTrue(disabled.available);
        assertFalse(disabled.enabled);
        assertEquals(TelephonyManager.NETWORK_TYPE_BITMASK_LTE, radio.allowed);
    }

    @Test public void unsupportedNrAndDeniedRadioAccessAreReportedUnavailable() {
        FakeRadio unsupported = new FakeRadio(TelephonyManager.NETWORK_TYPE_BITMASK_LTE,
                TelephonyManager.NETWORK_TYPE_BITMASK_LTE);
        assertFalse(ControlCenter5GController.read(unsupported).available);
        assertFalse(ControlCenter5GController.toggle(unsupported).available);
        assertEquals(0, unsupported.writes);

        FakeRadio denied = new FakeRadio(0, 0);
        denied.deny = true;
        assertFalse(ControlCenter5GController.read(denied).available);
        assertFalse(ControlCenter5GController.toggle(denied).available);
        assertEquals(0, denied.writes);
    }

    @Test public void emptyUserMaskCannotBeTurnedIntoNrOnlyMode() {
        FakeRadio radio = new FakeRadio(TelephonyManager.NETWORK_TYPE_BITMASK_NR
                | TelephonyManager.NETWORK_TYPE_BITMASK_LTE, 0L);
        assertFalse(ControlCenter5GController.toggle(radio).available);
        assertEquals(0, radio.writes);
    }

    @Test public void disablingNrFallsBackToOtherSupportedTypesWhenNrWasTheOnlyAllowedMode() {
        FakeRadio radio = new FakeRadio(TelephonyManager.NETWORK_TYPE_BITMASK_NR
                | TelephonyManager.NETWORK_TYPE_BITMASK_LTE, TelephonyManager.NETWORK_TYPE_BITMASK_NR);

        ControlCenter5GController.State disabled = ControlCenter5GController.toggle(radio);

        assertTrue(disabled.available);
        assertFalse(disabled.enabled);
        assertEquals(TelephonyManager.NETWORK_TYPE_BITMASK_LTE, radio.allowed);
    }

    private static final class FakeRadio implements ControlCenter5GController.RadioAccess {
        final long supported;
        long allowed;
        int writes;
        boolean deny;

        FakeRadio(long supported, long allowed) {
            this.supported = supported;
            this.allowed = allowed;
        }

        @Override public long supportedNetworkTypes() {
            if (deny) throw new SecurityException("denied");
            return supported;
        }

        @Override public long allowedNetworkTypes() {
            if (deny) throw new SecurityException("denied");
            return allowed;
        }

        @Override public void setAllowedNetworkTypes(long value) {
            if (deny) throw new SecurityException("denied");
            writes++;
            allowed = value;
        }
    }
}
