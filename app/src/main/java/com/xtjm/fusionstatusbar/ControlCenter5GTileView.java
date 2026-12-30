package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Module-owned circular NR network-mode tile. */
@android.annotation.SuppressLint("ViewConstructor")
final class ControlCenter5GTileView extends FrameLayout {
    private final ControlCenter5GController controller;
    private final GradientDrawable surface = new GradientDrawable();
    private final TextView label;
    private ControlCenter5GController.State state = ControlCenter5GController.State.unavailable("initial");
    private final Runnable verifyChange = this::verifyChange;
    private boolean requested;
    private ControlCenterLayoutPlan.Shape shape = ControlCenterLayoutPlan.Shape.CIRCLE;
    private int cornerRadiusDp;
    private boolean released;
    private ControlCenterConfig glass;
    private boolean visible;

    ControlCenter5GTileView(Context context) {
        this(context, new ControlCenter5GController(context));
    }

    ControlCenter5GTileView(Context context, ControlCenter5GController controller) {
        super(context);
        this.controller = controller;
        surface.setShape(GradientDrawable.OVAL);
        setBackground(surface);
        label = new TextView(context);
        label.setText(ControlCenterComponentSpec.label(context, ControlCenterComponentSpec.FIVE_G));
        label.setTextSize(24);
        label.setTypeface(label.getTypeface(), android.graphics.Typeface.BOLD);
        label.setGravity(Gravity.CENTER);
        label.setIncludeFontPadding(false);
        addView(label, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        setClickable(true);
        setFocusable(true);
        setOnClickListener(view -> {
            if (released) return;
            removeCallbacks(verifyChange);
            state = controller.toggle();
            updateAppearance();
            if (state.requested == null) {
                report("toggle", state.error);
                showMessage(R.string.ui_shared_bec88ec9dd);
                return;
            }
            requested = state.requested;
            report("toggle requested=" + requested, state.error);
            postDelayed(verifyChange, 1500);
        });
        updateAppearance();
    }

    void setShape(ControlCenterLayoutPlan.Shape shape, int cornerRadiusDp) {
        this.shape = shape == null ? ControlCenterLayoutPlan.Shape.CIRCLE : shape;
        this.cornerRadiusDp = Math.max(0, cornerRadiusDp);
        updateShape();
    }

    boolean networkEnabled() { return state.available && state.enabled; }

    private void updateShape() {
        if (shape == ControlCenterLayoutPlan.Shape.CIRCLE) {
            surface.setShape(GradientDrawable.OVAL);
        } else {
            surface.setShape(GradientDrawable.RECTANGLE);
            float radius = shape == ControlCenterLayoutPlan.Shape.CAPSULE
                    ? Math.min(getWidth(), getHeight()) / 2f
                    : cornerRadiusDp > 0
                    ? cornerRadiusDp * getResources().getDisplayMetrics().density : 0f;
            surface.setCornerRadius(radius);
        }
        invalidate();
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        updateShape();
    }

    void release() {
        released = true;
        glass = null;
        removeCallbacks(verifyChange);
        setOnClickListener(null);
    }

    private void verifyChange() {
        if (released) return;
        refreshState();
        String error = !state.available ? state.error : state.enabled != requested ? "unchanged" : null;
        report("verify requested=" + requested, error);
        if (error != null && isShown()) showMessage(state.available
                ? R.string.ui_control_five_g_unchanged : R.string.ui_shared_bec88ec9dd);
    }

    private void report(String action, String error) {
        SystemUiHooks.runtimeGridLog(error == null ? Log.INFO : Log.WARN,
                "5G " + controller.backend() + " " + action
                        + (state.available ? " enabled=" + state.enabled : "")
                        + (error == null ? "" : " error=" + error), null);
    }

    private void showMessage(int resource) {
        Toast.makeText(getContext(), ModuleStrings.get(getContext(), resource), Toast.LENGTH_SHORT).show();
    }

    private void refreshState() {
        if (!released) {
            state = controller.read();
            updateAppearance();
        }
    }

    void setGlass(ControlCenterConfig settings) {
        if (settings == null && glass == null) return;
        glass = settings;
        surface.setAlpha(settings == null ? 255 : Math.round(255f * settings.tileBlur / 100f));
        updateAppearance();
    }

    private void updateAppearance() {
        boolean enabled = state.available && state.enabled;
        int accent = ControlCenterUnifiedGlass.accent(ControlCenterComponentSpec.FIVE_G);
        surface.setColor(glass != null ? ControlCenterUnifiedGlass.body(getContext(), glass, enabled, accent)
                : !state.available ? 0xff43474e : enabled ? 0xfff8f9fb : 0xff5e636b);
        label.setTextColor(enabled ? accent : glass != null
                ? ControlCenterUnifiedGlass.foreground(getContext(), glass)
                : !state.available ? 0xffaeb3bc : Color.WHITE);
        setAlpha(state.available ? 1f : 0.7f);
        String status = ModuleStrings.get(getContext(), !state.available ? R.string.ui_shared_beff4a1cd1
                : state.enabled ? R.string.backup_enabled : R.string.backup_disabled);
        setContentDescription(state.available ? "5G " + status
                : ModuleStrings.get(getContext(), R.string.ui_shared_bec88ec9dd));
        setStateDescription(status);
        if (getParent() instanceof ControlCenterGroupEntry entry) entry.refreshLabels();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        visible = isShown() && getWindowVisibility() == VISIBLE;
        refreshState();
    }

    @Override public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        if (isVisible && !visible) refreshState();
        visible = isVisible;
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(verifyChange);
        super.onDetachedFromWindow();
    }
}
