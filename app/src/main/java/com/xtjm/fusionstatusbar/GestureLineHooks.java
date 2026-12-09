package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.graphics.drawable.Drawable;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;

import io.github.libxposed.api.XposedInterface;

final class GestureLineHooks {
    private static final String TAG = "FusionStatusBar";
    private static final String NAVIGATION_BAR =
            "com.android.systemui.navigationbar.views.NavigationBar";
    private static final String BAR_BACKGROUND =
            "com.android.systemui.shared.statusbar.phone.BarTransitions$BarBackgroundDrawable";
    private static final String GESTURAL = "com.android.systemui.navigationbar.gestural.";
    private static final String DECORATION_BOTTOM =
            "com.android.wm.shell.multitasking.miuimultiwinswitch.miuiwindowdecor.decoration."
                    + "MiuiDecorationBottomView";
    private static final int GESTURAL_MODE = 2;
    private static final int IME_VISIBLE = 2;

    interface Registrar {
        boolean hook(String id, Method method, XposedInterface.Hooker hooker);
    }

    private final Set<View> handles = Collections.newSetFromMap(new WeakHashMap<>());
    private WeakReference<Object> defaultNavigationBar = new WeakReference<>(null);
    private Field frame;
    private Method updateLayout;
    private boolean imeVisible;

    int install(ClassLoader loader, Registrar registrar, BooleanSupplier hidden) {
        try {
            Class<?> nav = Class.forName(NAVIGATION_BAR, false, loader);
            Field context = nav.getField("mContext");
            Method displayId = Context.class.getMethod("getDisplayId");
            Field mode = nav.getField("mNavBarMode");
            Field windowManager = nav.getField("mWindowManager");
            Field edgeBack = nav.getField("mEdgeBackGestureHandler");
            Field forcedButtons = edgeBack.getType().getField("mIsButtonForcedVisible");
            frame = nav.getField("mFrame");
            updateLayout = nav.getMethod("updateViewLayout", int.class);
            Method layout = nav.getMethod("getBarLayoutParamsForRotation", int.class);
            Method ime = nav.getMethod("setImeWindowStatus", int.class, int.class,
                    int.class, boolean.class);
            if (!registrar.hook("gesture-line-insets", layout, chain -> {
                Object result = chain.proceed();
                Object bar = chain.getThisObject();
                if ((int) displayId.invoke(context.get(bar)) == Display.DEFAULT_DISPLAY) {
                    if (defaultNavigationBar.get() != bar) {
                        defaultNavigationBar = new WeakReference<>(bar);
                        imeVisible = windowManager.get(bar) instanceof WindowManager manager
                                && manager.getCurrentWindowMetrics().getWindowInsets()
                                        .isVisible(WindowInsets.Type.ime());
                    }
                    if (hidden.getAsBoolean() && !imeVisible && mode.getInt(bar) == GESTURAL_MODE
                            && !forcedButtons.getBoolean(edgeBack.get(bar))
                            && result instanceof WindowManager.LayoutParams params) {
                        removeBottomInset(params);
                    }
                }
                return result;
            })) return 0;

            boolean imeHook = registrar.hook("gesture-line-ime", ime, chain -> {
                int imeDisplayId = (int) chain.getArg(0);
                boolean visible = ((int) chain.getArg(1) & IME_VISIBLE) != 0;
                boolean changed = imeDisplayId == Display.DEFAULT_DISPLAY && imeVisible != visible;
                if (changed) imeVisible = visible;
                Object result = chain.proceed();
                if (changed && hidden.getAsBoolean()) refresh();
                return result;
            });
            return 1 + (imeHook ? 1 : 0)
                    + hookDrawing(loader, GESTURAL + "NavigationHandle", registrar, hidden, false)
                    + hookDrawing(loader, GESTURAL + "QuickswitchOrientedNavHandle", registrar,
                            hidden, false)
                    + hookDrawing(loader, DECORATION_BOTTOM, registrar, hidden, true)
                    + hookBackground(loader, registrar, hidden, forcedButtons);
        } catch (ReflectiveOperationException | RuntimeException error) {
            ModuleLog.w(TAG, "gesture navigation window unavailable", error);
            return 0;
        }
    }

    private int hookDrawing(ClassLoader loader, String name, Registrar registrar,
            BooleanSupplier hidden, boolean decoration) {
        try {
            Class<?> type = Class.forName(name, false, loader);
            Method draw = type.getDeclaredMethod("onDraw", Canvas.class);
            draw.setAccessible(true);
            return registrar.hook("gesture-line-draw:" + name, draw, chain -> {
                View view = (View) chain.getThisObject();
                track(view);
                // Floating windows use the same decoration class for a clickable handle.
                if (hidden.getAsBoolean() && (!decoration || !view.hasOnClickListeners())) {
                    return null;
                }
                return chain.proceed();
            }) ? 1 : 0;
        } catch (ClassNotFoundException | NoSuchMethodException unavailable) {
            return 0;
        }
    }

    private int hookBackground(ClassLoader loader, Registrar registrar, BooleanSupplier hidden,
            Field forcedButtons) {
        try {
            Class<?> background = Class.forName(BAR_BACKGROUND, false, loader);
            Class<?> navView = Class.forName(NAVIGATION_BAR + "View", false, loader);
            Field mode = navView.getField("mNavBarMode");
            Field edgeBack = navView.getField("mEdgeBackGestureHandler");
            return registrar.hook("gesture-line-background", background.getMethod("draw", Canvas.class),
                    chain -> {
                        Drawable drawable = (Drawable) chain.getThisObject();
                        if (drawable.getCallback() instanceof View view && navView.isInstance(view)
                                && view.getBackground() == drawable) {
                            track(view);
                            if (hidden.getAsBoolean() && !imeVisible) {
                                Display display = view.getDisplay();
                                Object handler = edgeBack.get(view);
                                if (display != null && display.getDisplayId() == Display.DEFAULT_DISPLAY
                                        && mode.getInt(view) == GESTURAL_MODE
                                        && handler != null && !forcedButtons.getBoolean(handler)) {
                                    return null;
                                }
                            }
                        }
                        return chain.proceed();
                    }) ? 1 : 0;
        } catch (ReflectiveOperationException unavailable) {
            return 0;
        }
    }

    private void track(View view) {
        synchronized (handles) { handles.add(view); }
    }

    void refresh() {
        refreshLayout();
        synchronized (handles) {
            for (View view : handles) view.postInvalidate();
        }
    }

    private void refreshLayout() {
        Object bar = defaultNavigationBar.get();
        if (bar == null) return;
        try {
            if (frame.get(bar) instanceof View view && view.isAttachedToWindow()
                    && view.getDisplay() != null) {
                updateLayout.invoke(bar, view.getDisplay().getRotation());
            }
        } catch (ReflectiveOperationException | RuntimeException error) {
            ModuleLog.w(TAG, "gesture navigation layout refresh failed", error);
        }
    }

    static void removeBottomInset(WindowManager.LayoutParams params)
            throws ReflectiveOperationException {
        if ((params.gravity & Gravity.VERTICAL_GRAVITY_MASK) != Gravity.BOTTOM) return;
        Object[] providers =
                (Object[]) WindowManager.LayoutParams.class.getField("providedInsets").get(params);
        if (providers == null) return;
        for (Object provider : providers) {
            Class<?> type = provider.getClass();
            if ((int) type.getMethod("getType").invoke(provider)
                    == WindowInsets.Type.navigationBars()) {
                type.getMethod("setInsetsSize", Insets.class).invoke(provider, Insets.NONE);
                return;
            }
        }
    }
}
