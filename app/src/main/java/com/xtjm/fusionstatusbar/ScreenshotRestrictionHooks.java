package com.xtjm.fusionstatusbar;

import android.view.WindowManager.LayoutParams;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;

final class ScreenshotRestrictionHooks {
    private ScreenshotRestrictionHooks() { }

    static void install(XposedModule module, ClassLoader loader) throws ReflectiveOperationException {
        Class<?> window = Class.forName("com.android.server.wm.WindowState", false, loader);
        Method check = window.getDeclaredMethod("isSecureLocked");
        Field attrs = window.getDeclaredField("mAttrs");
        check.setAccessible(true);
        attrs.setAccessible(true);
        module.hook(check).setId("fusion-statusbar:screenshot:window")
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE).intercept(chain -> {
                    return checkWindow(chain, attrs, MiscSystemConfigExchange.current());
                });
    }

    static Object checkWindow(XposedInterface.Chain chain, Field attributes, MiscConfig config) throws Throwable {
        if (!config.removeScreenshotRestrictions) return chain.proceed();
        LayoutParams attrs = (LayoutParams) attributes.get(chain.getThisObject());
        int flags = attrs.flags;
        boolean appWindow = attrs.type >= LayoutParams.FIRST_APPLICATION_WINDOW
                && attrs.type <= LayoutParams.LAST_APPLICATION_WINDOW;
        boolean subWindow = attrs.type >= LayoutParams.FIRST_SUB_WINDOW && attrs.type <= LayoutParams.LAST_SUB_WINDOW;
        if ((flags & LayoutParams.FLAG_SECURE) == 0 || !(appWindow || subWindow)) return chain.proceed();

        // Let the native check still evaluate sensitive content and device policy under the window lock.
        attrs.flags = flags & ~LayoutParams.FLAG_SECURE;
        try {
            return chain.proceed();
        } finally {
            attrs.flags = flags;
        }
    }

    static void refreshWindows() {
        try {
            Object service = Class.forName("android.view.WindowManagerGlobal")
                    .getMethod("getWindowManagerService").invoke(null);
            Class.forName("android.view.IWindowManager").getMethod("refreshScreenCaptureDisabled").invoke(service);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            ModuleLog.w(FusionModule.TAG, "screenshot window refresh failed", error);
        }
    }
}
