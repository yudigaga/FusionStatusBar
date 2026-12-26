package com.xtjm.fusionstatusbar;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.ActivityManager;
import android.content.Context;
import android.os.Handler;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.accessibility.AccessibilityManager;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

final class FingerprintQuickOpenTiming {
    private static final String FOD = "com.miui.keyguard.biometrics.fod.";
    private static final long FAST_LOADING_DURATION_MS = 80;
    private static final long NATIVE_MIN_DELAY_MS = 500;

    private FingerprintQuickOpenTiming() { }

    static void install(ClassLoader loader, SystemMenuHooks.Registrar registrar,
            Supplier<FingerprintQuickOpenConfig> settings) {
        try {
            Class<?> panel = Class.forName(FOD + "MiuiGxzwQuickOpenView", false, loader);
            Field showing = panel.getField("mShowed");
            Method currentUser = ActivityManager.class.getDeclaredMethod("getCurrentUser");
            Timing timing = new Timing(panel, showing, currentUser, registrar, settings);
            timing.installDelay(loader);
            timing.installLoading(loader);
            timing.installExpansion(loader);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unsupported) {
            ModuleLog.w(FusionModule.TAG, "fingerprint quick open timing unavailable", unsupported);
        }
    }

    private record Timing(Class<?> panel, Field showing, Method currentUser,
                          SystemMenuHooks.Registrar registrar, Supplier<FingerprintQuickOpenConfig> settings) {
        private void installDelay(ClassLoader loader) {
            try {
                Class<?> manager = Class.forName(FOD + "MiuiGxzwManager", false, loader);
                Field active = manager.getField("mShowed");
                Field icon = manager.getField("mMiuiGxzwIconView");
                Field quickOpen = icon.getType().getField("mMiuiGxzwQuickOpenView");
                Field showHandler = panel.getField("mHandler");
                Field showTask = panel.getField("mShowRunnable");
                Object token = new Object();
                registrar.install("fingerprint-quick-open-delay", manager.getDeclaredMethod("dismissGxzwView"),
                        chain -> {
                            boolean dismissing = active.getBoolean(chain.getThisObject());
                            Object result = chain.proceed();
                            if (!dismissing) return result;
                            FingerprintQuickOpenConfig config = settings.get();
                            Object iconView = icon.get(chain.getThisObject());
                            if (config != null && iconView != null && quickOpen.get(iconView) instanceof View view
                                    && showing.getBoolean(view)) {
                                scheduleShow((Handler) showHandler.get(view), (Runnable) showTask.get(view),
                                        token, config.showDelayMs(), () -> config.equals(settings.get()) && eligible(view));
                            }
                            return result;
                        });
            } catch (ReflectiveOperationException | RuntimeException | LinkageError unsupported) {
                ModuleLog.w(FusionModule.TAG, "fingerprint quick open delay unavailable", unsupported);
            }
        }

        private void installLoading(ClassLoader loader) {
            try {
                Class<?> listener = Class.forName(panel.getName() + "$5", false, loader);
                Field loading = panel.getField("mLoadingAnimator");
                Field owner = listener.getDeclaredField("this$0");
                owner.setAccessible(true);
                registrar.install("fingerprint-quick-open-loading",
                        listener.getDeclaredMethod("onAnimationStart", Animator.class), chain -> {
                            Animator animation = (Animator) chain.getArg(0);
                            if (settings.get() != null && owner.get(chain.getThisObject()) instanceof View view
                                    && loading.get(view) == animation && animation.getDuration() > FAST_LOADING_DURATION_MS
                                    && eligible(view)) {
                                animation.setDuration(FAST_LOADING_DURATION_MS);
                            }
                            return chain.proceed();
                        });
            } catch (ReflectiveOperationException | RuntimeException | LinkageError unsupported) {
                ModuleLog.w(FusionModule.TAG, "fingerprint quick open loading unavailable", unsupported);
            }
        }

        private void installExpansion(ClassLoader loader) {
            try {
                Field first = panel.getField("mItemExpandAnimator");
                Field items = panel.getField("mQuickOpenItemList");
                Method getView = Class.forName(FOD + "item.IQuickOpenItem", false, loader).getMethod("getView");
                registrar.install("fingerprint-quick-open-expand",
                        panel.getDeclaredMethod("startShowQuickOpenItemAnimation"), chain -> {
                            Object result = chain.proceed();
                            FingerprintQuickOpenConfig config = settings.get();
                            if (config == null || config.expandDurationMs() == FingerprintQuickOpenConfig.DEFAULT_EXPAND_DURATION_MS
                                    || !(chain.getThisObject() instanceof View view) || !eligible(view)) return result;
                            if (!(first.get(view) instanceof AnimatorSet anchor)
                                    || !(items.get(view) instanceof List<?> nativeItems)) return result;
                            List<View> icons = new ArrayList<>(nativeItems.size());
                            for (Object item : nativeItems) icons.add((View) getView.invoke(item));
                            if (!retimeExpansion(anchor, icons, config.expandDurationMs(), () -> {
                                try {
                                    Object active = first.get(view);
                                    return showing.getBoolean(view) && (active == null || active == anchor);
                                } catch (IllegalAccessException unavailable) {
                                    return false;
                                }
                            })) {
                                ModuleLog.w(FusionModule.TAG, "fingerprint quick open expansion group unavailable");
                            }
                            return result;
                        });
            } catch (ReflectiveOperationException | RuntimeException | LinkageError unsupported) {
                ModuleLog.w(FusionModule.TAG, "fingerprint quick open expansion unavailable", unsupported);
            }
        }

        private boolean eligible(View view) {
            try {
                Context context = view.getContext();
                AccessibilityManager accessibility = context.getSystemService(AccessibilityManager.class);
                return showing.getBoolean(view) && accessibility != null
                        && !accessibility.isTouchExplorationEnabled()
                        && FingerprintQuickOpenHooks.unlockedPrimaryUser(context, currentUser);
            } catch (ReflectiveOperationException | RuntimeException unavailable) {
                ModuleLog.w(FusionModule.TAG, "fingerprint quick open timing state unavailable", unavailable);
                return false;
            }
        }
    }

    static void scheduleShow(Handler handler, Runnable task, Object token, int delay, BooleanSupplier eligible) {
        handler.removeCallbacksAndMessages(token);
        if (!handler.hasCallbacks(task)) return;
        long now = SystemClock.uptimeMillis();
        long deadline = now + delay;
        // For a longer delay, move the pending native task before the launcher can run it at 500 ms.
        long checkAt = delay >= NATIVE_MIN_DELAY_MS ? now : deadline;
        handler.postAtTime(new Runnable() {
            @Override public void run() {
                if (!handler.hasCallbacks(task)) return;
                long time = SystemClock.uptimeMillis();
                if (eligible.getAsBoolean()) {
                    handler.removeCallbacks(task);
                    handler.postAtTime(task, Math.max(time, deadline));
                } else if (time < now + NATIVE_MIN_DELAY_MS) {
                    handler.postAtTime(this, token, time + 50);
                }
            }
        }, token, checkAt);
    }

    static boolean retimeExpansion(AnimatorSet first, List<View> icons, int duration, BooleanSupplier active) {
        if (icons.isEmpty() || !first.isStarted() || first.getDuration() < 0) return false;
        List<Animator> children = first.getChildAnimations();
        if (children.size() != 2 || !(children.get(0) instanceof ObjectAnimator x)
                || !(children.get(1) instanceof ObjectAnimator y)
                || x.getTarget() != icons.get(0) || y.getTarget() != icons.get(0)
                || !View.TRANSLATION_X.getName().equals(x.getPropertyName())
                || !View.TRANSLATION_Y.getName().equals(y.getPropertyName())) return false;
        if (icons.size() > 1) {
            Expansion sync = new Expansion(first, x, y, icons, active);
            sync.attach(duration);
        }
        if (duration == 0) first.end();
        else {
            first.setDuration(duration);
            first.getTotalDuration();
        }
        return true;
    }

    // The host exposes only the first item's animation. Synchronize the other translations
    // just before drawing so the native selection scale and touch regions stay independent.
    private static final class Expansion extends AnimatorListenerAdapter
            implements ViewTreeObserver.OnPreDrawListener, View.OnAttachStateChangeListener {
        private record Offset(View view, float x, float y) { }

        private final AnimatorSet first;
        private final ObjectAnimator x;
        private final ObjectAnimator y;
        private final View anchor;
        private final BooleanSupplier active;
        private final List<Offset> offsets = new ArrayList<>();
        private ValueAnimator nativeTime;

        Expansion(AnimatorSet first, ObjectAnimator x, ObjectAnimator y, List<View> icons, BooleanSupplier active) {
            this.first = first;
            this.x = x;
            this.y = y;
            this.active = active;
            anchor = icons.get(0);
            for (int i = 1; i < icons.size(); i++) {
                View icon = icons.get(i);
                offsets.add(new Offset(icon, icon.getTranslationX(), icon.getTranslationY()));
            }
        }

        void attach(int duration) {
            anchor.addOnAttachStateChangeListener(this);
            anchor.getViewTreeObserver().addOnPreDrawListener(this);
            first.addListener(this);
            if (duration < first.getDuration()) {
                // Other native animators may keep writing until the original (scaled) deadline.
                nativeTime = ValueAnimator.ofFloat(0f, 1f).setDuration(first.getDuration());
                nativeTime.start();
            }
            if (duration == 0) position(0, 0);
        }

        @Override public boolean onPreDraw() {
            if (!active.getAsBoolean()) {
                detach();
            } else if (first.isStarted()) {
                position(1 - x.getAnimatedFraction(), 1 - y.getAnimatedFraction());
            } else {
                position(0, 0);
                if (nativeTime == null || !nativeTime.isStarted()) detach();
            }
            return true;
        }

        private void position(float remainingX, float remainingY) {
            for (Offset offset : offsets) {
                offset.view().setTranslationX(offset.x() * remainingX);
                offset.view().setTranslationY(offset.y() * remainingY);
            }
        }

        @Override public void onAnimationCancel(Animator animator) { detach(); }
        @Override public void onViewDetachedFromWindow(View view) { detach(); }
        @Override public void onViewAttachedToWindow(View view) { }

        private void detach() {
            first.removeListener(this);
            anchor.removeOnAttachStateChangeListener(this);
            ViewTreeObserver observer = anchor.getViewTreeObserver();
            if (observer.isAlive()) observer.removeOnPreDrawListener(this);
            if (nativeTime != null) nativeTime.cancel();
        }
    }
}
