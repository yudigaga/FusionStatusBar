package com.xtjm.fusionstatusbar;

import android.graphics.Insets;
import android.os.Binder;
import android.os.IBinder;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.WindowManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Array;

import static org.junit.Assert.assertEquals;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class GestureLineHooksTest {
    @Test public void clearsOnlyTheBottomNavigationInsetWithoutResizingTheWindow() throws Exception {
        Class<?> providerType = Class.forName("android.view.InsetsFrameProvider");
        IBinder owner = new Binder();
        Insets bottom = Insets.of(0, 0, 0, 24);
        Object navigation = provider(providerType, owner, WindowInsets.Type.navigationBars(), bottom);
        Object gestures = provider(providerType, owner, WindowInsets.Type.mandatorySystemGestures(), bottom);
        Object tappable = provider(providerType, owner, WindowInsets.Type.tappableElement(), bottom);
        Object providers = Array.newInstance(providerType, 3);
        Array.set(providers, 0, gestures);
        Array.set(providers, 1, navigation);
        Array.set(providers, 2, tappable);
        WindowManager.LayoutParams params = new WindowManager.LayoutParams();
        params.height = 24;
        params.gravity = Gravity.RIGHT;
        WindowManager.LayoutParams.class.getField("providedInsets").set(params, providers);

        GestureLineHooks.removeBottomInset(params);
        assertEquals(bottom, providerType.getMethod("getInsetsSize").invoke(navigation));

        params.gravity = Gravity.BOTTOM;
        GestureLineHooks.removeBottomInset(params);
        assertEquals(Insets.NONE, providerType.getMethod("getInsetsSize").invoke(navigation));
        assertEquals(bottom, providerType.getMethod("getInsetsSize").invoke(gestures));
        assertEquals(bottom, providerType.getMethod("getInsetsSize").invoke(tappable));
        assertEquals(24, params.height);
    }

    private static Object provider(Class<?> type, IBinder owner, int insetType, Insets size)
            throws ReflectiveOperationException {
        Object provider = type.getConstructor(Object.class, int.class, int.class)
                .newInstance(owner, 0, insetType);
        type.getMethod("setInsetsSize", Insets.class).invoke(provider, size);
        return provider;
    }
}
