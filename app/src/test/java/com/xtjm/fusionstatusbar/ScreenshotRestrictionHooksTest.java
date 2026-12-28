package com.xtjm.fusionstatusbar;

import android.view.WindowManager.LayoutParams;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import io.github.libxposed.api.XposedInterface;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class ScreenshotRestrictionHooksTest {
    private final LayoutParams attrs = new LayoutParams();
    private final MiscConfig enabled = MiscConfig.defaults().withRemoveScreenshotRestrictions(true);
    private boolean policyBlocksCapture;

    private Field attributes() throws NoSuchFieldException {
        Field field = getClass().getDeclaredField("attrs");
        field.setAccessible(true);
        return field;
    }

    @Test public void toggleReevaluatesAppWindowsAndPreservesOtherFlagsAndPolicy() throws Throwable {
        attrs.type = LayoutParams.TYPE_APPLICATION;
        attrs.flags = LayoutParams.FLAG_SECURE | LayoutParams.FLAG_KEEP_SCREEN_ON;
        assertTrue(check(MiscConfig.defaults()));
        assertFalse(check(enabled));
        assertEquals(LayoutParams.FLAG_SECURE | LayoutParams.FLAG_KEEP_SCREEN_ON, attrs.flags);
        policyBlocksCapture = true;
        assertTrue(check(enabled));
        policyBlocksCapture = false;
        assertTrue(check(enabled.withRemoveScreenshotRestrictions(false)));
        attrs.type = LayoutParams.TYPE_APPLICATION_PANEL;
        assertFalse(check(enabled));
        attrs.type = LayoutParams.TYPE_INPUT_METHOD;
        assertTrue(check(enabled));
    }

    @Test public void nativeFailureRestoresTheWindowFlags() {
        attrs.type = LayoutParams.TYPE_APPLICATION;
        attrs.flags = LayoutParams.FLAG_SECURE;
        assertThrows(IllegalStateException.class, () -> ScreenshotRestrictionHooks.checkWindow(
                chain(() -> { throw new IllegalStateException(); }), attributes(), enabled));
        assertEquals(LayoutParams.FLAG_SECURE, attrs.flags);
    }

    private boolean check(MiscConfig config) throws Throwable {
        return (boolean) ScreenshotRestrictionHooks.checkWindow(
                chain(() -> policyBlocksCapture || (attrs.flags & LayoutParams.FLAG_SECURE) != 0),
                attributes(), config);
    }

    private XposedInterface.Chain chain(java.util.function.BooleanSupplier nativeCheck) {
        return (XposedInterface.Chain) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {XposedInterface.Chain.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getThisObject" -> this;
                    case "proceed" -> nativeCheck.getAsBoolean();
                    default -> throw new AssertionError(method);
                });
    }
}
