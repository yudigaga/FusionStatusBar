package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicLong;
import static com.xtjm.fusionstatusbar.ShortcutTileConfig.Gesture;

/** Per-grid gesture routing leaves unbound views and OEM listeners in place. */
final class ShortcutTileController {
    private static final RuntimeWorkQueue WORK = new RuntimeWorkQueue("fusion-control-shortcuts", 8);
    private static final AtomicLong SEQUENCE = new AtomicLong();
    private final ArrayList<Target> targets = new ArrayList<>();
    private Target active;

    void bind(View view, String spec, ShortcutTileConfig.Binding binding, ControlCenterConfig config) {
        if (binding == null || binding.unbound()) return;
        targets.add(new Target(view, spec, binding, config));
    }

    boolean dispatch(MotionEvent event) {
        if (targets.isEmpty()) return false;
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            if (active != null) active.cancelTouch();
            active = null;
            for (int i = targets.size() - 1; i >= 0; i--) {
                Target target = targets.get(i);
                if (target.hit(event)) {
                    active = target;
                    break;
                }
            }
        }
        if (active == null) return false;
        active.touch(event);
        if (event.getActionMasked() == MotionEvent.ACTION_CANCEL
                || event.getActionMasked() == MotionEvent.ACTION_UP) active = null;
        return true;
    }

    void detach() {
        active = null;
        for (Target target : targets) target.reset();
    }

    void release() {
        detach();
        for (Target target : targets) target.release();
        targets.clear();
    }

    static final class Submission {
        private volatile long running;
        private long availableAt;

        long begin(long now) {
            if (running != 0 || now < availableAt) return 0;
            running = SEQUENCE.incrementAndGet();
            availableAt = now + 350;
            return running;
        }
        boolean current(long id) { return id != 0 && running == id; }
        boolean finish(long id) {
            if (!current(id)) return false;
            running = 0;
            return true;
        }
        void cancel() { running = 0; availableAt = 0; }
    }

    private static final class Target implements ShortcutTileGestures.Clock {
        final View view;
        final String spec;
        final ShortcutTileConfig.Binding binding;
        final ControlCenterConfig source;
        final Context host;
        final Rect rect = new Rect();
        final Handler main = new Handler(Looper.getMainLooper());
        final Submission submission = new Submission();
        final Badge badge = new Badge();
        final ShortcutTileGestures gestures;
        final View.AccessibilityDelegate original;
        final Runnable clear = this::clearFeedback;
        View nativeClick, nativeHold;
        Runnable timeout;
        CharSequence previousState;
        CharSequence feedbackState;
        boolean showing;

        Target(View view, String spec, ShortcutTileConfig.Binding binding, ControlCenterConfig source) {
            this.view = view;
            this.spec = spec;
            this.binding = binding;
            this.source = source;
            host = view.getContext().getApplicationContext();
            var config = ViewConfiguration.get(view.getContext());
            gestures = new ShortcutTileGestures(this, this::gesture, config.getScaledTouchSlop(),
                    config.getScaledDoubleTapSlop(), ViewConfiguration.getDoubleTapTimeout(),
                    ViewConfiguration.getLongPressTimeout(), !binding.twice().isEmpty());
            original = view.getAccessibilityDelegate();
            if (view instanceof ShortcutTileView) {
                view.setClickable(true);
                view.setFocusable(true);
                view.setOnClickListener(v -> gesture(Gesture.SINGLE));
                if (!binding.hold().isEmpty()) view.setOnLongClickListener(v -> { gesture(Gesture.HOLD); return true; });
            }
            view.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View v, AccessibilityNodeInfo info) {
                    if (original != null) original.onInitializeAccessibilityNodeInfo(v, info);
                    else super.onInitializeAccessibilityNodeInfo(v, info);
                    if (!binding.single().isEmpty()) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK);
                    if (!binding.hold().isEmpty()) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_LONG_CLICK);
                    if (!binding.twice().isEmpty()) info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                            R.id.shortcut_tile_double_action, ModuleStrings.get(host, R.string.shortcut_tile_double)));
                }
                @Override public boolean performAccessibilityAction(View v, int action, Bundle args) {
                    if (action == R.id.shortcut_tile_double_action && !binding.twice().isEmpty()) {
                        gesture(Gesture.DOUBLE);
                        return true;
                    }
                    if (action == AccessibilityNodeInfo.ACTION_CLICK && !binding.single().isEmpty()) {
                        gesture(Gesture.SINGLE);
                        return true;
                    }
                    if (action == AccessibilityNodeInfo.ACTION_LONG_CLICK && !binding.hold().isEmpty()) {
                        gesture(Gesture.HOLD);
                        return true;
                    }
                    return original == null ? super.performAccessibilityAction(v, action, args)
                            : original.performAccessibilityAction(v, action, args);
                }
            });
        }

        boolean hit(MotionEvent e) {
            return view.isEnabled() && view.isShown() && view.getGlobalVisibleRect(rect)
                    && rect.contains((int) e.getRawX(), (int) e.getRawY()) && !ControlCenterNativeMode.isEditing(view);
        }

        private View listener(View candidate, boolean hold, MotionEvent event) {
            if (candidate instanceof ViewGroup group) {
                for (int i = group.getChildCount() - 1; i >= 0; i--) {
                    View child = group.getChildAt(i);
                    if (!child.isEnabled() || !child.isShown() || !child.getGlobalVisibleRect(rect)
                            || !rect.contains((int) event.getRawX(), (int) event.getRawY())) continue;
                    View found = listener(child, hold, event);
                    if (found != null) return found;
                }
            }
            return (hold ? candidate.hasOnLongClickListeners() : candidate.hasOnClickListeners()) ? candidate : null;
        }

        @Override public void post(Runnable task, long delay) { main.postDelayed(task, delay); }
        @Override public void remove(Runnable task) { main.removeCallbacks(task); }

        void touch(MotionEvent e) {
            if (e.getPointerCount() > 1 || ControlCenterNativeMode.isEditing(view)) {
                cancelTouch();
                return;
            }
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    nativeClick = listener(view, false, e);
                    nativeHold = listener(view, true, e);
                    view.setPressed(true);
                    gestures.down(e.getRawX(), e.getRawY(), e.getEventTime());
                }
                case MotionEvent.ACTION_MOVE -> gestures.move(e.getRawX(), e.getRawY());
                case MotionEvent.ACTION_UP -> {
                    view.setPressed(false);
                    gestures.up(e.getRawX(), e.getRawY(), e.getEventTime());
                }
                default -> cancelTouch();
            }
        }

        private boolean applies() {
            var active = SystemUiHooks.effectiveConfig().controlCenter;
            boolean horizontal = host.getResources().getConfiguration().orientation
                    == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
            return active.enabled && source.planFor(horizontal).equals(active.planFor(horizontal))
                    && source.shortcutActions.equals(active.shortcutActions)
                    && !active.isHidden(spec);
        }

        private void gesture(Gesture gesture) {
            if (!view.isShown() || !view.isAttachedToWindow() || !view.isEnabled()
                    || ControlCenterNativeMode.isEditing(view) || !applies()) return;
            var action = binding.action(gesture);
            if (action.isEmpty()) {
                if (gesture == Gesture.SINGLE && nativeClick != null) nativeClick.performClick();
                if (gesture == Gesture.HOLD && nativeHold != null) nativeHold.performLongClick();
                return;
            }
            if (!FingerprintQuickOpenExecution.unlocked(host)) return;
            long id = submission.begin(SystemClock.uptimeMillis());
            if (id == 0) return;
            if (gesture == Gesture.HOLD) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            show(R.string.shortcut_tile_busy);
            timeout = () -> complete(id, R.string.shortcut_tile_timeout);
            main.postDelayed(timeout, action.useRoot() ? 17000L : 5000L);
            boolean queued = WORK.execute(Long.toString(id), () -> {
                int status = ShortcutTileExecutor.execute(host, action, () -> submission.current(id) && applies());
                main.post(() -> complete(id, status));
            });
            if (!queued) complete(id, R.string.shortcut_tile_failed);
        }

        void complete(long id, int result) {
            if (!submission.finish(id)) return;
            if (timeout != null) main.removeCallbacks(timeout);
            timeout = null;
            if (!view.isAttachedToWindow() || !applies()) {
                clearFeedback();
                return;
            }
            show(result);
            main.postDelayed(clear, 1600L);
            if (result != R.string.shortcut_tile_completed && result != R.string.shortcut_tile_submitted) {
                Toast.makeText(host, ModuleStrings.get(host, result), Toast.LENGTH_SHORT).show();
            }
        }

        private void show(int result) {
            main.removeCallbacks(clear);
            if (!showing) {
                previousState = view.getStateDescription();
                view.getOverlay().add(badge);
                showing = true;
            }
            String label = ModuleStrings.get(host, result);
            feedbackState = label;
            view.setStateDescription(label);
            CharSequence title = view.getContentDescription();
            view.announceForAccessibility(TextUtils.isEmpty(title) ? label
                    : ModuleStrings.get(host, R.string.shortcut_tile_label_status, title, label));
            int size = Math.min(Math.min(view.getWidth(), view.getHeight()),
                    Math.round(22 * view.getResources().getDisplayMetrics().density));
            int right = (int) (view.getWidth() * .9f);
            int top = (int) (view.getHeight() * .12f);
            badge.setBounds(right - size, top, right, top + size);
            badge.state = result;
            badge.invalidateSelf();
        }

        private void clearFeedback() {
            if (!showing) return;
            showing = false;
            view.getOverlay().remove(badge);
            if (TextUtils.equals(view.getStateDescription(), feedbackState)) view.setStateDescription(previousState);
            previousState = feedbackState = null;
        }

        void cancelTouch() {
            gestures.cancel();
            view.setPressed(false);
            nativeClick = nativeHold = null;
        }

        void reset() {
            cancelTouch();
            submission.cancel();
            if (timeout != null) main.removeCallbacks(timeout);
            timeout = null;
            main.removeCallbacks(clear);
            clearFeedback();
        }

        void release() {
            view.setAccessibilityDelegate(original);
            if (view instanceof ShortcutTileView) {
                view.setOnClickListener(null);
                view.setOnLongClickListener(null);
            }
        }
    }

    private static final class Badge extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        int state;
        @Override public void draw(Canvas canvas) {
            Rect r = getBounds();
            float radius = r.width() / 2f;
            String symbol;
            if (state == R.string.shortcut_tile_busy) { paint.setColor(0xff265ed1); symbol = "…"; }
            else if (state == R.string.shortcut_tile_completed) { paint.setColor(0xff087254); symbol = "✓"; }
            else if (state == R.string.shortcut_tile_submitted) { paint.setColor(0xff265ed1); symbol = "↗"; }
            else if (state == R.string.shortcut_tile_timeout) { paint.setColor(0xffad5705); symbol = "⌛"; }
            else { paint.setColor(0xffbb2937); symbol = "!"; }
            canvas.drawCircle(r.exactCenterX(), r.exactCenterY(), radius, paint);
            paint.setColor(Color.WHITE);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(radius * 1.3f);
            canvas.drawText(symbol, r.exactCenterX(), r.exactCenterY() - (paint.ascent() + paint.descent()) / 2f, paint);
        }
        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
