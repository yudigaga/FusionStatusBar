package com.xtjm.fusionstatusbar;

import android.annotation.SuppressLint;
import android.content.Context;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.Supplier;

/** Uses the system's user 5G switch, or the default data SIM's NR mask on Android. */
final class ControlCenter5GController {
    interface RadioAccess {
        long supportedNetworkTypes();
        long allowedNetworkTypes();
        void setAllowedNetworkTypes(long value);
    }

    static final class State {
        final boolean available;
        final boolean enabled;
        final Boolean requested;
        final String error;

        private State(boolean enabled, Boolean requested, String error) {
            this.available = error == null;
            this.enabled = enabled;
            this.requested = requested;
            this.error = error;
        }

        static State unavailable(String reason) {
            return new State(false, null, reason);
        }
    }

    private static final long NR = TelephonyManager.NETWORK_TYPE_BITMASK_NR;
    private final Supplier<RadioAccess> radio;
    private final MiuiSwitch miui;

    ControlCenter5GController(Context context) {
        this(miuiManager(context), () -> systemRadio(context));
    }

    ControlCenter5GController(RadioAccess radio) {
        this(null, () -> radio);
    }

    ControlCenter5GController(Class<?> manager, Supplier<RadioAccess> radio) {
        this.radio = radio;
        this.miui = MiuiSwitch.find(manager);
    }

    String backend() { return miui != null ? "miui" : "android"; }
    State read() { return miui != null ? miui.access(false) : read(radio.get()); }
    State toggle() { return miui != null ? miui.access(true) : toggle(radio.get()); }

    private static Class<?> miuiManager(Context context) {
        if (context == null) return null;
        try {
            return Class.forName("miui.telephony.TelephonyManager", false, context.getClassLoader());
        } catch (ClassNotFoundException | LinkageError absent) {
            return null;
        }
    }

    private record MiuiSwitch(Method manager, Method get, Method set) {
        static MiuiSwitch find(Class<?> type) {
            if (type == null) return null;
            try {
                return new MiuiSwitch(type.getMethod("getDefault"), type.getMethod("isUserFiveGEnabled"),
                        type.getMethod("setUserFiveGEnabled", boolean.class));
            } catch (NoSuchMethodException | SecurityException | LinkageError unavailable) {
                return null;
            }
        }

        State access(boolean toggle) {
            String stage = "read";
            Boolean requested = null;
            try {
                Object phone = manager.invoke(null);
                if (phone == null) return State.unavailable("no-service");
                boolean enabled = (boolean) get.invoke(phone);
                if (!toggle) return new State(enabled, null, null);
                stage = "write";
                set.invoke(phone, !enabled);
                requested = !enabled;
                stage = "readback";
                return new State((boolean) get.invoke(phone), requested, null);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                // The service may already have accepted the write. Never issue a second one.
                Throwable cause = error instanceof InvocationTargetException ? error.getCause() : error;
                return new State(false, requested, stage + "-" + cause.getClass().getSimpleName());
            }
        }
    }

    static State read(RadioAccess radio) {
        return access(radio, false);
    }

    static State toggle(RadioAccess radio) {
        return access(radio, true);
    }

    private static State access(RadioAccess radio, boolean toggle) {
        if (radio == null) return State.unavailable("no-data-radio");
        String stage = "read";
        Boolean requested = null;
        try {
            long supported = radio.supportedNetworkTypes();
            if ((supported & NR) == 0) return State.unavailable("unsupported");
            long allowed = radio.allowedNetworkTypes();
            if (allowed == 0L) return State.unavailable("empty-user-mask");
            boolean enabled = (allowed & NR) != 0;
            if (!toggle) return new State(enabled, null, null);
            long next = enabled ? allowed & ~NR : allowed | NR;
            if (next == 0L) next = supported & ~NR;
            if (next == 0L) return State.unavailable("no-alternative");
            stage = "write";
            radio.setAllowedNetworkTypes(next);
            requested = !enabled;
            stage = "readback";
            return new State((radio.allowedNetworkTypes() & NR) != 0, requested, null);
        } catch (RuntimeException deniedOrUnavailable) {
            return new State(false, requested, stage + "-" + deniedOrUnavailable.getClass().getSimpleName());
        }
    }

    // The module tile is created with the SystemUI context, which owns the privileged
    // telephony access on supported ROMs. Calls still fail closed when the ROM denies them.
    @SuppressLint("MissingPermission")
    private static RadioAccess systemRadio(Context context) {
        if (context == null) return null;
        try {
            int subscriptionId = SubscriptionManager.getDefaultDataSubscriptionId();
            if (!SubscriptionManager.isValidSubscriptionId(subscriptionId)) return null;
            TelephonyManager manager = context.getSystemService(TelephonyManager.class);
            if (manager == null) return null;
            TelephonyManager subscription = manager.createForSubscriptionId(subscriptionId);
            if (subscription == null) return null;
            return new RadioAccess() {
                @Override public long supportedNetworkTypes() {
                    return subscription.getSupportedRadioAccessFamily();
                }
                @Override public long allowedNetworkTypes() {
                    return subscription.getAllowedNetworkTypesForReason(
                            TelephonyManager.ALLOWED_NETWORK_TYPES_REASON_USER);
                }
                @Override public void setAllowedNetworkTypes(long value) {
                    subscription.setAllowedNetworkTypesForReason(
                            TelephonyManager.ALLOWED_NETWORK_TYPES_REASON_USER, value);
                }
            };
        } catch (RuntimeException deniedOrUnavailable) {
            return null;
        }
    }
}
